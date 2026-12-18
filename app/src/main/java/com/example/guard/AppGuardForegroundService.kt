package com.example.guard

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.compat.AndroidCompat
import com.example.data.LocalPreferencesStore
import com.example.model.LockScope
import com.example.model.PasscodeRotationReason
import com.example.model.shouldAppGuardBlockPackage
import com.example.performance.PerformanceRuntime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class AppGuardForegroundService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var watchJob: Job? = null
    private var lastActivityLaunchAtMillis = 0L

    @Volatile
    private var lastKnownForegroundPkg: String? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ensureNotificationChannel()
        val notification = buildOngoingNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
        startWatchLoop()
        return START_STICKY
    }

    private fun startWatchLoop() {
        if (watchJob?.isActive == true) return
        val store = LocalPreferencesStore(applicationContext)
        val powerManager = getSystemService(Context.POWER_SERVICE) as? PowerManager
        val keyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as? android.app.KeyguardManager
        var loopCycle = 0
        watchJob = serviceScope.launch {
            while (isActive) {
                val snapshot = if (loopCycle % 6 == 0) {
                    AppGuardManager.evaluateActiveSnapshot(applicationContext, store)
                } else {
                    AppGuardManager.getCachedSnapshotFast(maxAgeMs = 3_000L)
                        ?: AppGuardManager.evaluateActiveSnapshot(applicationContext, store)
                }
                loopCycle++

                val shouldStayRunning = snapshot.isAnyLockActive ||
                    (snapshot.appGuardConfig.enabled && snapshot.appGuardConfig.lockedExtraPackages.isNotEmpty())

                if (!shouldStayRunning) {
                    AppGuardOverlayController.dismiss(applicationContext)
                    stopSelf()
                    break
                }

                // Ensure fresh passcode rotation if a new lock window just activated in background
                if (snapshot.isSleepLocked && snapshot.passcodeState.lockScope != LockScope.SLEEP_LOCK) {
                    AppGuardManager.rotateAndDeliverFromBackground(
                        context = applicationContext,
                        store = store,
                        reason = PasscodeRotationReason.SLEEP_LOCK_START,
                        lockScope = LockScope.SLEEP_LOCK,
                        lockTitle = "Bedtime Sleep Lock",
                        details = "Whole-phone Sleep Lock activated until ${snapshot.sleepLockStatus.unlockTimeFormatted}."
                    )
                }

                val isScreenOn = powerManager?.isInteractive ?: true
                val isKeyguard = keyguardManager?.isKeyguardLocked ?: false
                val a11yInstance = AppGuardAccessibilityService.activeInstanceOrNull()
                val inspection = a11yInstance?.inspectVisibleWindows(packageName, snapshot, isKeyguard)

                if (inspection?.blockedSystemUiDescriptor != null && isScreenOn && !isKeyguard) {
                    AppGuardOverlayController.show(
                        context = applicationContext,
                        blockedPackage = "com.android.systemui",
                        snapshot = snapshot
                    )
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        runCatching {
                            a11yInstance.performGlobalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_DISMISS_NOTIFICATION_SHADE)
                        }
                    }
                    delay(250L)
                    continue
                }

                val a11yPkg = inspection?.firstBlockedMultiWindowPackage ?: inspection?.topInteractivePackage
                val livePkg = if (a11yPkg.isNullOrBlank()) {
                    AppGuardManager.getRecentLiveForegroundPackage(ownPackageName = packageName, maxAgeMs = 1_500L)
                } else {
                    null
                }
                val usagePkg = if (a11yPkg.isNullOrBlank() && livePkg.isNullOrBlank() && !AppGuardManager.isOwnAppFocusedInForeground()) {
                    AppGuardManager.queryTopForegroundPackageFromUsageStats(
                        context = applicationContext,
                        lookbackMillis = 180_000L
                    )
                } else {
                    null
                }
                val detectedPkg = a11yPkg ?: livePkg ?: usagePkg
                if (!detectedPkg.isNullOrBlank()) {
                    lastKnownForegroundPkg = detectedPkg
                } else if (AppGuardManager.isOwnAppFocusedInForeground()) {
                    lastKnownForegroundPkg = packageName
                } else if (lastKnownForegroundPkg == packageName && !AppGuardManager.isOwnAppActivelyInForeground()) {
                    lastKnownForegroundPkg = null
                }

                val topPkg = when {
                    AppGuardManager.isOwnAppFocusedInForeground() &&
                        (detectedPkg.isNullOrBlank() || detectedPkg == packageName) -> packageName
                    !detectedPkg.isNullOrBlank() -> detectedPkg
                    lastKnownForegroundPkg == packageName && !AppGuardManager.isOwnAppActivelyInForeground() -> null
                    else -> lastKnownForegroundPkg
                }

                val ownFocused = AppGuardManager.isOwnAppFocusedInForeground()
                val externalGraceAll = AppGuardManager.isExternalLaunchGraceActive()
                val ownOrOverlayVisible = AppGuardOverlayController.isShowing() || ownFocused

                if (ownFocused && (topPkg.isNullOrBlank() || topPkg == packageName)) {
                    if (AppGuardOverlayController.isShowing()) {
                        AppGuardOverlayController.dismissOnlyIfOwnAppFocused(applicationContext)
                    }
                } else if (topPkg.isNullOrBlank()) {
                    // Default-deny when LifeBuddy lost focus during active lock (even if UsageStats/A11y is off/transitioning)
                    if (snapshot.isAnyLockActive && snapshot.appGuardConfig.enabled && isScreenOn && !isKeyguard && !externalGraceAll) {
                        AppGuardManager.recordLockEscapeAttempt()
                        AppGuardOverlayController.show(
                            context = applicationContext,
                            blockedPackage = "",
                            snapshot = snapshot
                        )
                        val now = System.currentTimeMillis()
                        if (now - lastActivityLaunchAtMillis > 850L) {
                            lastActivityLaunchAtMillis = now
                            AppGuardManager.bringLockScreenToFront(
                                context = applicationContext,
                                route = if (snapshot.isSleepLocked) "sleep_lock" else "habit_lockdown"
                            )
                        }
                    }
                } else {
                    val tempAllowed = !snapshot.isAnyLockActive &&
                        AppGuardManager.isExtraPackageTemporarilyAllowed(topPkg)
                    val externalGrace = AppGuardManager.isExternalLaunchGraceActive(topPkg) &&
                        (topPkg in snapshot.activeDialerPackages || topPkg in snapshot.appGuardConfig.allowlistedPackages)
                    val blocked = !tempAllowed && !externalGrace && shouldAppGuardBlockPackage(
                        packageName = topPkg,
                        ownPackageName = packageName,
                        isSleepLocked = snapshot.isSleepLocked,
                        isHabitLocked = snapshot.isHabitLocked,
                        appGuardConfig = snapshot.appGuardConfig,
                        activeDialerPackages = snapshot.activeDialerPackages,
                        activeImePackages = snapshot.activeImePackages,
                        isOwnUiOrOverlayVisible = ownOrOverlayVisible
                    )
                    if (blocked && isScreenOn && !isKeyguard) {
                        AppGuardManager.recordLockEscapeAttempt()
                        AppGuardOverlayController.show(
                            context = applicationContext,
                            blockedPackage = topPkg,
                            snapshot = snapshot
                        )
                        val now = System.currentTimeMillis()
                        if (now - lastActivityLaunchAtMillis > 850L) {
                            lastActivityLaunchAtMillis = now
                            AppGuardManager.bringLockScreenToFront(
                                context = applicationContext,
                                route = if (snapshot.isSleepLocked) "sleep_lock" else "habit_lockdown"
                            )
                        }
                    } else if ((ownFocused && topPkg == packageName) ||
                        topPkg in snapshot.activeDialerPackages ||
                        topPkg in snapshot.appGuardConfig.allowlistedPackages ||
                        tempAllowed
                    ) {
                        if (AppGuardOverlayController.isShowing() && (ownFocused && topPkg == packageName)) {
                            AppGuardOverlayController.dismissOnlyIfOwnAppFocused(applicationContext)
                        } else if (AppGuardOverlayController.isShowing() && topPkg != packageName) {
                            AppGuardOverlayController.dismiss(applicationContext)
                        }
                    }
                }
                val profile = PerformanceRuntime.currentProfile
                val pollDelayMs = when {
                    !isScreenOn -> profile.appGuardScreenOffPollMs
                    a11yInstance != null && profile.enableBatterySaverPolling -> profile.appGuardScreenOnPollMs
                    else -> if (profile.isUltraLite) profile.appGuardScreenOnPollMs else 250L
                }
                delay(pollDelayMs)
            }
        }
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Sleep Lock & App Guard",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Keeps Whole-Phone Sleep Lock and App Guard active across apps"
            setShowBadge(false)
        }
        nm.createNotificationChannel(channel)
    }

    private fun buildOngoingNotification(): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(MainActivity.EXTRA_NAV_ROUTE, "sleep_lock")
        }
        val pending = PendingIntent.getActivity(
            this,
            NOTIFICATION_ID,
            openIntent,
            AndroidCompat.updateCurrentImmutableFlags()
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_lifebuddy_icon)
            .setContentTitle("Sleep Lock & App Guard Active")
            .setContentText("Other apps stay locked with a rotating parent passcode.")
            .setOngoing(true)
            .setContentIntent(pending)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    override fun onDestroy() {
        super.onDestroy()
        AppGuardOverlayController.dismiss(applicationContext)
        watchJob?.cancel()
        serviceScope.cancel()
    }

    companion object {
        private const val CHANNEL_ID = "lifebuddy_app_guard"
        private const val NOTIFICATION_ID = 94102
    }
}
