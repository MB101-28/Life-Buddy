package com.example.guard

import android.accessibilityservice.AccessibilityServiceInfo
import android.app.ActivityOptions
import android.app.AppOpsManager
import android.app.PendingIntent
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import android.os.Process
import android.os.SystemClock
import androidx.core.net.toUri
import android.provider.Settings
import android.telecom.TelecomManager
import android.util.Log
import android.view.accessibility.AccessibilityManager
import android.view.inputmethod.InputMethodManager
import com.example.MainActivity
import com.example.background.AlarmScheduler
import com.example.background.NotificationHelper
import com.example.compat.AndroidCompat
import com.example.data.LifeBuddyRepository
import com.example.data.LocalPreferencesStore
import com.example.email.EmailSendResult
import com.example.email.GuardianEmailSender
import com.example.email.GuardianEmailSnapshot
import com.example.model.AppGuardConfig
import com.example.model.AppGuardPermissionStatus
import com.example.model.DEFAULT_KID_ID
import com.example.model.HabitLockdownState
import com.example.model.LockScope
import com.example.model.PasscodeRotationReason
import com.example.model.RotatingPasscodeState
import com.example.model.ScheduleType
import com.example.model.SleepLockConfig
import com.example.model.SleepLockStatus
import com.example.model.TamperEventType
import com.example.model.evaluateSleepLockSecure
import com.example.model.maskEmailAddress
import com.example.model.rotatePasscodeState
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.first

data class InstalledLaunchableApp(
    val packageName: String,
    val label: String
)

data class ActiveGuardSnapshot(
    val isSleepLocked: Boolean,
    val isHabitLocked: Boolean,
    val isAnyLockActive: Boolean,
    val lockScope: LockScope,
    val lockTitle: String,
    val lockReason: String,
    val sleepLockConfig: SleepLockConfig,
    val sleepLockStatus: SleepLockStatus,
    val habitLockdownState: HabitLockdownState,
    val appGuardConfig: AppGuardConfig,
    val passcodeState: RotatingPasscodeState,
    val activeDialerPackages: Set<String>,
    val activeImePackages: Set<String> = emptySet()
)

object AppGuardManager {
    private const val TAG = "AppGuardManager"

    @Volatile
    private var tempUnlockedExtraPackage: String? = null

    @Volatile
    private var tempUnlockedExtraUntilMillis: Long = 0L

    @Volatile
    private var cachedDialerPackages: Set<String> = emptySet()

    @Volatile
    private var cachedDialerAtElapsedMs: Long = 0L

    @Volatile
    private var cachedLauncherPackages: Set<String> = emptySet()

    @Volatile
    private var cachedLauncherAtElapsedMs: Long = 0L

    @Volatile
    private var cachedImePackages: Set<String> = emptySet()

    @Volatile
    private var cachedImeAtElapsedMs: Long = 0L

    @Volatile
    private var liveForegroundPackage: String = ""

    @Volatile
    private var liveForegroundAtElapsedMs: Long = 0L

    @Volatile
    private var ownAppResumed: Boolean = false

    @Volatile
    private var ownAppFocused: Boolean = false

    @Volatile
    private var ownAppFocusedAtElapsedMs: Long = 0L

    @Volatile
    private var lastLockEscapeAttemptElapsedMs: Long = 0L

    @Volatile
    private var ownAppPausedAtWallMs: Long = 0L

    @Volatile
    private var approvedExternalPackage: String = ""

    @Volatile
    private var approvedExternalUntilElapsedMs: Long = 0L

    @Volatile
    private var cachedSnapshot: ActiveGuardSnapshot? = null

    @Volatile
    private var cachedSnapshotAtElapsedMs: Long = 0L

    private const val DIALER_CACHE_TTL_MS = 60_000L

    private val KNOWN_LAUNCHER_PACKAGES = setOf(
        "com.google.android.apps.nexuslauncher",
        "com.android.launcher",
        "com.android.launcher3",
        "com.sec.android.app.launcher",
        "com.miui.home",
        "com.oppo.launcher",
        "com.oneplus.launcher",
        "com.huawei.android.launcher",
        "com.nothing.launcher"
    )

    fun getCachedSnapshotFast(maxAgeMs: Long = 10_000L): ActiveGuardSnapshot? {
        val snap = cachedSnapshot ?: return null
        val age = SystemClock.elapsedRealtime() - cachedSnapshotAtElapsedMs
        if (age !in 0L..maxAgeMs) return null
        val freshWindow = com.example.model.evaluateSleepLockWindow(
            config = snap.sleepLockConfig,
            nowMillis = System.currentTimeMillis()
        )
        val mergedSleepLocked = freshWindow.isLocked || snap.sleepLockStatus.isTamperLocked
        return snap.copy(
            isSleepLocked = mergedSleepLocked,
            isAnyLockActive = mergedSleepLocked || snap.isHabitLocked,
            sleepLockStatus = freshWindow.copy(
                isLocked = mergedSleepLocked,
                isTamperLocked = snap.sleepLockStatus.isTamperLocked,
                tamperReason = snap.sleepLockStatus.tamperReason
            )
        )
    }

    fun updateCachedSnapshot(snapshot: ActiveGuardSnapshot) {
        cachedSnapshot = snapshot
        cachedSnapshotAtElapsedMs = SystemClock.elapsedRealtime()
    }

    fun invalidateCachedSnapshot() {
        cachedSnapshot = null
        cachedSnapshotAtElapsedMs = 0L
    }

    fun setOwnAppForegroundState(ownPackageName: String, resumed: Boolean, focused: Boolean) {
        ownAppResumed = resumed
        ownAppFocused = focused
        if (resumed && focused) {
            if (ownAppFocusedAtElapsedMs == 0L) {
                ownAppFocusedAtElapsedMs = SystemClock.elapsedRealtime()
            }
            liveForegroundPackage = ownPackageName
            liveForegroundAtElapsedMs = SystemClock.elapsedRealtime()
        } else if (resumed) {
            ownAppFocusedAtElapsedMs = 0L
            liveForegroundPackage = ownPackageName
            liveForegroundAtElapsedMs = SystemClock.elapsedRealtime()
        } else {
            ownAppFocusedAtElapsedMs = 0L
            ownAppPausedAtWallMs = System.currentTimeMillis()
            if (liveForegroundPackage == ownPackageName) {
                liveForegroundPackage = ""
                liveForegroundAtElapsedMs = 0L
            }
        }
    }

    fun recordLockEscapeAttempt() {
        lastLockEscapeAttemptElapsedMs = SystemClock.elapsedRealtime()
    }

    fun canSafelyDismissOverlay(
        ownPackageName: String,
        topVisiblePkg: String? = null,
        hasBlockedWindow: Boolean = false
    ): Boolean {
        if (!ownAppResumed || !ownAppFocused) return false
        if (hasBlockedWindow) return false
        if (!topVisiblePkg.isNullOrBlank() && topVisiblePkg != ownPackageName) return false
        val now = SystemClock.elapsedRealtime()
        val focusedDuration = if (ownAppFocusedAtElapsedMs > 0L) now - ownAppFocusedAtElapsedMs else 0L
        val sinceEscape = now - lastLockEscapeAttemptElapsedMs
        return focusedDuration >= 220L && (lastLockEscapeAttemptElapsedMs == 0L || sinceEscape >= 320L)
    }

    fun isOwnAppActivelyInForeground(): Boolean = ownAppResumed

    fun isOwnAppFocusedInForeground(): Boolean = ownAppResumed && ownAppFocused

    fun isLauncherPackage(context: Context, packageName: String): Boolean {
        val clean = packageName.trim()
        if (clean.isBlank()) return false
        return clean in KNOWN_LAUNCHER_PACKAGES || clean in resolveLauncherPackages(context)
    }

    fun markApprovedExternalLaunch(targetPackage: String = "", graceMs: Long = 2_000L) {
        approvedExternalPackage = targetPackage.trim()
        approvedExternalUntilElapsedMs = SystemClock.elapsedRealtime() + graceMs.coerceAtLeast(300L)
    }

    fun isExternalLaunchGraceActive(packageName: String = ""): Boolean {
        val now = SystemClock.elapsedRealtime()
        if (now >= approvedExternalUntilElapsedMs) return false
        return approvedExternalPackage.isBlank() ||
            packageName.isBlank() ||
            packageName == approvedExternalPackage
    }

    fun reportLiveForegroundPackage(packageName: String) {
        val clean = packageName.trim()
        if (clean.isBlank()) return
        liveForegroundPackage = clean
        liveForegroundAtElapsedMs = SystemClock.elapsedRealtime()
    }

    fun getRecentLiveForegroundPackage(
        ownPackageName: String = "",
        maxAgeMs: Long = 2_500L
    ): String? {
        val pkg = liveForegroundPackage
        if (pkg.isBlank()) return null
        if (ownPackageName.isNotBlank() && pkg == ownPackageName && !ownAppResumed) {
            return null
        }
        val age = SystemClock.elapsedRealtime() - liveForegroundAtElapsedMs
        return if (age in 0L..maxAgeMs) pkg else null
    }

    fun temporarilyAllowExtraPackage(packageName: String, durationMillis: Long = 10 * 60_000L) {
        tempUnlockedExtraPackage = packageName
        tempUnlockedExtraUntilMillis = System.currentTimeMillis() + durationMillis
    }

    fun isExtraPackageTemporarilyAllowed(packageName: String, nowMillis: Long = System.currentTimeMillis()): Boolean {
        return tempUnlockedExtraPackage == packageName && nowMillis < tempUnlockedExtraUntilMillis
    }

    fun clearTemporaryExtraAllowance() {
        tempUnlockedExtraPackage = null
        tempUnlockedExtraUntilMillis = 0L
    }

    fun getPermissionStatus(context: Context): AppGuardPermissionStatus {
        val overlay = AndroidCompat.canDrawOverlays(context)
        val usage = hasUsageStatsPermission(context)
        val accessibility = isAccessibilityServiceEnabled(context)
        val notifications = NotificationHelper.hasNotificationPermission(context)
        val exactAlarm = AlarmScheduler(context).canScheduleExactAlarms()
        val boundLive = AppGuardAccessibilityService.activeInstanceOrNull() != null
        val batteryIgnored = isBatteryOptimizationIgnored(context)
        val lockTaskPinned = isLockTaskPinned(context)
        return AppGuardPermissionStatus(
            overlayGranted = overlay,
            usageStatsGranted = usage,
            accessibilityEnabled = accessibility,
            notificationsGranted = notifications,
            exactAlarmAllowed = exactAlarm,
            accessibilityBoundLive = boundLive,
            batteryOptimizationIgnored = batteryIgnored,
            isLockTaskPinned = lockTaskPinned,
            lastOverlayAttachError = AppGuardOverlayController.lastAttachError
        )
    }

    fun isLockTaskPinned(context: Context): Boolean {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? android.app.ActivityManager
        return AndroidCompat.isLockTaskPinned(am)
    }

    fun isBatteryOptimizationIgnored(context: Context): Boolean {
        return AndroidCompat.isIgnoringBatteryOptimizations(context)
    }

    @Suppress("DEPRECATION")
    fun hasUsageStatsPermission(context: Context): Boolean {
        return try {
            val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
            val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                appOps.unsafeCheckOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(),
                    context.packageName
                )
            } else {
                appOps.checkOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(),
                    context.packageName
                )
            }
            mode == AppOpsManager.MODE_ALLOWED
        } catch (_: Exception) {
            false
        }
    }

    fun isAccessibilityServiceEnabled(context: Context): Boolean {
        return try {
            val expectedComponent = ComponentName(context, AppGuardAccessibilityService::class.java)
            val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
            val enabledServices = am?.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
                ?: emptyList()
            if (enabledServices.any {
                    val info = it.resolveInfo?.serviceInfo
                    info != null && ComponentName(info.packageName, info.name) == expectedComponent
                }
            ) {
                return true
            }
            val setting = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ).orEmpty()
            setting.split(':').any { raw ->
                ComponentName.unflattenFromString(raw) == expectedComponent
            }
        } catch (_: Exception) {
            false
        }
    }

    fun openOverlaySettings(context: Context) {
        val intent = AndroidCompat.createOverlaySettingsIntent(context)
        runCatching { context.startActivity(intent) }
    }

    fun openUsageAccessSettings(context: Context) {
        val specific = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            data = "package:${context.packageName}".toUri()
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val fallback = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(specific) }
            .onFailure { runCatching { context.startActivity(fallback) } }
    }

    fun openAccessibilitySettings(context: Context) {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    fun openNotificationSettings(context: Context) {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        } else {
            Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                "package:${context.packageName}".toUri()
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun openExactAlarmSettings(context: Context) {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Intent(
                Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                "package:${context.packageName}".toUri()
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        } else {
            Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                "package:${context.packageName}".toUri()
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
            .onFailure {
                runCatching {
                    context.startActivity(
                        Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            "package:${context.packageName}".toUri()
                        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }
            }
    }

    fun openBatteryOptimizationSettings(context: Context) {
        val appDetails = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            "package:${context.packageName}".toUri()
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val settingsList = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(settingsList) }
                .onFailure { runCatching { context.startActivity(appDetails) } }
        } else {
            runCatching { context.startActivity(appDetails) }
        }
    }

    fun openAppPinningSettings(context: Context) {
        val intent = Intent(Settings.ACTION_SECURITY_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    fun launchEmergencyDialer(context: Context) {
        val dialerPkg = resolveActiveDialerPackages(context).firstOrNull().orEmpty()
        markApprovedExternalLaunch(targetPackage = dialerPkg, graceMs = 3_000L)
        val dialIntent = Intent(Intent.ACTION_DIAL).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(dialIntent) }
    }

    fun launchAllowedPackage(context: Context, targetPackage: String): Boolean {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(targetPackage)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        } ?: return false
        return runCatching {
            context.startActivity(launchIntent)
            true
        }.getOrDefault(false)
    }

    fun resolveLauncherPackages(context: Context): Set<String> {
        val nowElapsed = SystemClock.elapsedRealtime()
        val cached = cachedLauncherPackages
        if (cached.isNotEmpty() && nowElapsed - cachedLauncherAtElapsedMs < DIALER_CACHE_TTL_MS) {
            return cached
        }
        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolved = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.queryIntentActivities(
                    homeIntent,
                    PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong())
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.queryIntentActivities(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
            }
        }.getOrElse { emptyList() }
        val immutable = resolved.mapNotNull { it.activityInfo?.packageName?.takeIf { p -> p.isNotBlank() } }.toSet()
        cachedLauncherPackages = immutable
        cachedLauncherAtElapsedMs = nowElapsed
        return immutable
    }

    fun resolveActiveDialerPackages(context: Context): Set<String> {
        val nowElapsed = SystemClock.elapsedRealtime()
        val cached = cachedDialerPackages
        if (cached.isNotEmpty() && nowElapsed - cachedDialerAtElapsedMs < DIALER_CACHE_TTL_MS) {
            return cached
        }
        val pkgs = mutableSetOf<String>()
        runCatching {
            val telecom = context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager
            telecom?.defaultDialerPackage?.takeIf { it.isNotBlank() }?.let { pkgs.add(it) }
        }
        runCatching {
            val dialIntent = Intent(Intent.ACTION_DIAL)
            val resolved = context.packageManager.queryIntentActivities(dialIntent, PackageManager.MATCH_DEFAULT_ONLY)
            resolved.forEach { info ->
                info.activityInfo?.packageName?.takeIf { it.isNotBlank() }?.let { pkgs.add(it) }
            }
        }
        val immutable = pkgs.toSet()
        cachedDialerPackages = immutable
        cachedDialerAtElapsedMs = nowElapsed
        return immutable
    }

    fun resolveActiveImePackages(context: Context): Set<String> {
        val nowElapsed = SystemClock.elapsedRealtime()
        val cached = cachedImePackages
        if (cached.isNotEmpty() && nowElapsed - cachedImeAtElapsedMs < DIALER_CACHE_TTL_MS) {
            return cached
        }
        val pkgs = mutableSetOf<String>()
        runCatching {
            val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            imm?.enabledInputMethodList?.forEach { info ->
                info.packageName?.takeIf { it.isNotBlank() }?.let { pkgs.add(it) }
            }
        }
        runCatching {
            val defaultIme = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.DEFAULT_INPUT_METHOD
            ).orEmpty()
            val componentPkg = ComponentName.unflattenFromString(defaultIme)?.packageName
                ?: defaultIme.substringBefore('/').trim()
            if (componentPkg.isNotBlank()) pkgs.add(componentPkg)
        }
        val immutable = pkgs.toSet()
        cachedImePackages = immutable
        cachedImeAtElapsedMs = nowElapsed
        return immutable
    }

    fun queryInstalledLaunchableApps(context: Context): List<InstalledLaunchableApp> {
        val pm = context.packageManager
        val dialers = resolveActiveDialerPackages(context)
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolveList = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(launcherIntent, PackageManager.ResolveInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(launcherIntent, 0)
            }
        }.getOrElse { emptyList() }

        val excludedSettings = setOf(
            "com.android.settings",
            "com.samsung.android.settings",
            "com.miui.securitycenter",
            "com.coloros.safecenter",
            "com.oplus.safecenter",
            "com.oneplus.security",
            "com.vivo.permissionmanager",
            "com.huawei.systemmanager",
            "com.android.vending"
        )

        return resolveList
            .mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                if (pkg == context.packageName || pkg in dialers || pkg in excludedSettings) {
                    return@mapNotNull null
                }
                val label = runCatching { info.loadLabel(pm).toString() }.getOrDefault(pkg)
                InstalledLaunchableApp(packageName = pkg, label = label.ifBlank { pkg })
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    fun queryTopForegroundPackageFromUsageStats(context: Context, lookbackMillis: Long = 180_000L): String? {
        if (!hasUsageStatsPermission(context)) return null
        val ownPkg = context.packageName
        return runCatching {
            val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return null
            val now = System.currentTimeMillis()
            val events = usm.queryEvents(now - lookbackMillis, now)
            val event = UsageEvents.Event()
            var latestPkg: String? = null
            var latestTime = 0L
            var latestNonOwnPkg: String? = null
            var latestNonOwnTime = 0L
            while (events.hasNextEvent()) {
                events.getNextEvent(event)
                val isForeground = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    event.eventType == UsageEvents.Event.ACTIVITY_RESUMED
                } else {
                    @Suppress("DEPRECATION")
                    event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND
                }
                val pkg = event.packageName
                if (isForeground && !pkg.isNullOrBlank()) {
                    if (event.timeStamp >= latestTime) {
                        latestTime = event.timeStamp
                        latestPkg = pkg
                    }
                    if (pkg != ownPkg && event.timeStamp >= latestNonOwnTime) {
                        latestNonOwnTime = event.timeStamp
                        latestNonOwnPkg = pkg
                    }
                }
            }
            if (latestPkg == ownPkg && !ownAppResumed) {
                if (latestNonOwnPkg != null && latestNonOwnTime >= ownAppPausedAtWallMs - 1_500L) {
                    return@runCatching latestNonOwnPkg
                }
                // Do not falsely return ownPkg while MainActivity is paused; check daily usage excluding ownPkg
                val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, now - 3_600_000L, now)
                val nonOwnRecent = stats
                    ?.filter { !it.packageName.isNullOrBlank() && it.packageName != ownPkg }
                    ?.maxByOrNull { it.lastTimeUsed }
                return@runCatching nonOwnRecent?.packageName?.takeIf { nonOwnRecent.lastTimeUsed > now - 3_600_000L }
            }
            if (!latestPkg.isNullOrBlank()) {
                return@runCatching latestPkg
            }
            // Fallback for apps resumed before the event lookback window (e.g. via Recents)
            val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, now - 3_600_000L, now)
            val mostRecent = stats
                ?.filter { !it.packageName.isNullOrBlank() && (ownAppResumed || it.packageName != ownPkg) }
                ?.maxByOrNull { it.lastTimeUsed }
            mostRecent?.packageName?.takeIf { mostRecent.lastTimeUsed > now - 3_600_000L }
        }.getOrNull()
    }

    suspend fun evaluateActiveSnapshot(
        context: Context,
        store: LocalPreferencesStore
    ): ActiveGuardSnapshot {
        val sleepConfig = store.getSleepLockConfig()
        val sleepAnchor = store.getSleepLockAnchor()
        val kidId = store.getActiveKidId()
        val habitState = store.getKidHabitLockdownState(kidId)
        val guardConfig = store.getAppGuardConfig()
        val passcodeState = store.getRotatingPasscodeState()
        val nowWall = System.currentTimeMillis()
        val nowElapsed = SystemClock.elapsedRealtime()
        val autoTime = AlarmScheduler.isDeviceAutoTimeEnabled(context)

        val eval = evaluateSleepLockSecure(
            config = sleepConfig,
            anchor = sleepAnchor,
            nowWallMillis = nowWall,
            nowElapsedMs = nowElapsed,
            isAutoTimeEnabled = autoTime
        )
        val isSleepLocked = eval.status.isLocked
        val isHabitLocked = habitState.isLocked
        val scope = when {
            isSleepLocked -> LockScope.SLEEP_LOCK
            isHabitLocked -> LockScope.HABIT_LOCKDOWN
            guardConfig.lockedExtraPackages.isNotEmpty() -> LockScope.APP_GUARD
            else -> LockScope.NONE
        }
        val title = when {
            isSleepLocked -> "Sleep Lock Active"
            isHabitLocked -> "Habit Lockdown Active"
            else -> "App Guard Active"
        }
        val reason = when {
            isSleepLocked -> "Whole-phone Sleep Lock is active until ${eval.status.unlockTimeFormatted}."
            isHabitLocked -> habitState.lockReason.ifBlank { "Missed daily wellness check-ins." }
            else -> "Protected by parent rotating passcode."
        }
        val snapshot = ActiveGuardSnapshot(
            isSleepLocked = isSleepLocked,
            isHabitLocked = isHabitLocked,
            isAnyLockActive = isSleepLocked || isHabitLocked,
            lockScope = scope,
            lockTitle = title,
            lockReason = reason,
            sleepLockConfig = sleepConfig,
            sleepLockStatus = eval.status,
            habitLockdownState = habitState,
            appGuardConfig = guardConfig,
            passcodeState = passcodeState,
            activeDialerPackages = resolveActiveDialerPackages(context),
            activeImePackages = resolveActiveImePackages(context)
        )
        updateCachedSnapshot(snapshot)
        return snapshot
    }

    suspend fun rotateAndDeliverFromBackground(
        context: Context,
        store: LocalPreferencesStore,
        reason: PasscodeRotationReason,
        lockScope: LockScope,
        lockTitle: String,
        details: String
    ): RotatingPasscodeState {
        val current = store.getRotatingPasscodeState()
        val (rotated, newCode) = rotatePasscodeState(
            current = current,
            reason = reason,
            lockScope = lockScope,
            nowMillis = System.currentTimeMillis()
        )
        store.saveRotatingPasscodeState(rotated)

        val kidId = store.getActiveKidId()
        val childName = runCatching {
            val registry = store.familyRegistryFlow.first()
            registry.kids.firstOrNull { it.id == kidId }?.name ?: "Buddy"
        }.getOrDefault("Buddy")

        val uid = FirebaseAuth.getInstance().currentUser?.uid
        val vaultSynced = if (!uid.isNullOrBlank()) {
            runCatching {
                LifeBuddyRepository(context.applicationContext).upsertGuardianPasscodeVault(
                    recipientEmail = rotated.resolvedRecipientEmail,
                    activeCode = newCode,
                    activeCodeHash = rotated.activeCodeHash,
                    rotationSequence = rotated.rotationSequence,
                    reason = reason,
                    lockScope = lockScope,
                    emailDelivered = false
                ).isSuccess
            }.getOrDefault(false)
        } else {
            false
        }

        val emailSnapshot = buildEmailSnapshot(context.applicationContext, store)

        val emailRes = GuardianEmailSender.sendRotatingPasscodeEmail(
            context = context.applicationContext,
            recipientEmail = rotated.resolvedRecipientEmail,
            childName = childName,
            passcode = newCode,
            reason = details,
            lockTitle = lockTitle,
            rotationSequence = rotated.rotationSequence,
            snapshot = emailSnapshot
        )

        val finalized = when (emailRes) {
            is EmailSendResult.Sent -> {
                if (!uid.isNullOrBlank()) {
                    runCatching {
                        LifeBuddyRepository(context.applicationContext).upsertGuardianPasscodeVault(
                            recipientEmail = rotated.resolvedRecipientEmail,
                            activeCode = newCode,
                            activeCodeHash = rotated.activeCodeHash,
                            rotationSequence = rotated.rotationSequence,
                            reason = reason,
                            lockScope = lockScope,
                            emailDelivered = true
                        )
                    }
                }
                store.recordTamperEvent(
                    type = TamperEventType.EMAIL_PASSCODE_SENT,
                    message = "Rotated passcode #${rotated.rotationSequence} emailed via ${emailRes.viaChannel} to ${maskEmailAddress(emailRes.recipientEmail)}"
                )
                rotated.copy(
                    lastEmailSentTo = emailRes.recipientEmail,
                    lastEmailStatus = "One-time code #${rotated.rotationSequence} emailed via ${emailRes.viaChannel} to ${maskEmailAddress(emailRes.recipientEmail)}",
                    lastEmailSentMillis = System.currentTimeMillis(),
                    pendingEmailDelivery = false,
                    pendingEmailCode = "",
                    vaultCodeSynced = vaultSynced
                )
            }
            is EmailSendResult.NeedsConsent -> rotated.copy(
                lastEmailStatus = "Email setup needed — add RESEND_API_KEY in AI Studio Secrets or connect Gmail in Guardian Mode",
                pendingEmailDelivery = true,
                vaultCodeSynced = vaultSynced
            )
            is EmailSendResult.Failed -> rotated.copy(
                lastEmailStatus = emailRes.message,
                pendingEmailDelivery = true,
                vaultCodeSynced = vaultSynced
            )
        }
        store.saveRotatingPasscodeState(finalized)
        return finalized
    }

    suspend fun buildEmailSnapshot(
        context: Context,
        store: LocalPreferencesStore
    ): GuardianEmailSnapshot {
        val kidId = runCatching { store.getActiveKidId() }.getOrDefault(DEFAULT_KID_ID)
        val todayKey = LifeBuddyRepository.todayDateKey()
        val uid = runCatching { FirebaseAuth.getInstance().currentUser?.uid }.getOrNull()
            ?: LocalPreferencesStore.GUEST_UID
        val isGuest = runCatching { store.isGuestModeFlow.first() }.getOrDefault(true) ||
            uid == LocalPreferencesStore.GUEST_UID

        val logs = runCatching {
            if (!isGuest && kidId == DEFAULT_KID_ID) {
                store.cachedHabitLogsFlow(uid).first()
            } else {
                store.kidHabitLogsFlow(kidId, uid).first()
            }
        }.getOrDefault(emptyList())

        val schedules = runCatching {
            if (!isGuest && kidId == DEFAULT_KID_ID) {
                store.cachedSchedulesFlow.first()
            } else {
                store.kidSchedulesFlow(kidId, uid).first()
            }
        }.getOrDefault(emptyList())

        val routines = runCatching {
            if (!isGuest && kidId == DEFAULT_KID_ID) {
                store.cachedRoutinesFlow(uid).first()
            } else {
                store.kidRoutinesFlow(kidId, uid).first()
            }
        }.getOrDefault(emptyList())

        val streakDays = runCatching {
            store.kidStreakStateFlow(kidId).first().currentStreakDays.coerceAtLeast(0)
        }.getOrDefault(0)

        val mascot = runCatching {
            store.kidMascotConfigFlow(kidId).first()
        }.getOrNull()

        val perms = getPermissionStatus(context)
        val sleepEval = runCatching {
            val sleepCfg = store.getSleepLockConfig()
            val sleepAnchor = store.getSleepLockAnchor()
            evaluateSleepLockSecure(
                config = sleepCfg,
                anchor = sleepAnchor,
                nowWallMillis = System.currentTimeMillis(),
                nowElapsedMs = SystemClock.elapsedRealtime(),
                isAutoTimeEnabled = AlarmScheduler.isDeviceAutoTimeEnabled(context)
            )
        }.getOrNull()

        val waterCompleted = logs.firstOrNull { it.dateKey == todayKey }
            ?.waterCompletedCount?.toInt()?.coerceAtLeast(0) ?: 0
        val waterGoal = schedules.count {
            it.resolvedType() == ScheduleType.HYDRATION && it.enabled
        }.coerceAtLeast(3)
        val enabledRoutines = routines.filter { it.enabled }
        val routinesTotal = enabledRoutines.size.coerceAtLeast(1)
        val routinesCompleted = enabledRoutines.count { it.isCompletedOn(todayKey) }
        val unlockWindow = sleepEval?.status?.let { st ->
            if (st.isLocked) "${st.startTimeFormatted} - ${st.unlockTimeFormatted} (${st.durationHours}h)" else ""
        }.orEmpty()

        return GuardianEmailSnapshot(
            activeShieldsCount = perms.coreReadyCount,
            totalShieldsCount = 3,
            overlayReady = perms.overlayGranted,
            accessibilityReady = perms.accessibilityEnabled && perms.accessibilityBoundLive,
            usageAccessReady = perms.usageStatsGranted,
            waterCompleted = waterCompleted,
            waterGoal = waterGoal,
            routinesCompleted = routinesCompleted,
            routinesTotal = routinesTotal,
            streakDays = streakDays,
            mascotEmoji = mascot?.species?.emoji ?: "🌿",
            mascotName = mascot?.name?.ifBlank { "LifeBuddy" } ?: "LifeBuddy",
            unlockSummaryLabel = unlockWindow
        )
    }

    fun syncServiceState(
        context: Context,
        shouldRun: Boolean
    ) {
        val intent = Intent(context, AppGuardForegroundService::class.java)
        try {
            if (shouldRun) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            } else {
                context.stopService(intent)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Unable to sync AppGuardForegroundService ($shouldRun): ${e.message}")
        }
    }

    fun showLockOverlayImmediatelyFromApp(context: Context, blockedPkg: String = "") {
        val snapshot = getCachedSnapshotFast(maxAgeMs = 60_000L) ?: return
        if (!snapshot.isAnyLockActive) return
        if (isExternalLaunchGraceActive(blockedPkg)) return
        AppGuardOverlayController.show(
            context = context.applicationContext,
            blockedPackage = blockedPkg,
            snapshot = snapshot
        )
    }

    fun bringLockScreenToFront(context: Context, route: String = "sleep_lock") {
        val appContext = context.applicationContext
        val intent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
            putExtra(MainActivity.EXTRA_NAV_ROUTE, route)
        }
        val movedTask = runCatching {
            val am = appContext.getSystemService(Context.ACTIVITY_SERVICE) as? android.app.ActivityManager
            val appTask = am?.appTasks?.firstOrNull()
            if (appTask != null) {
                appTask.moveToFront()
                true
            } else {
                false
            }
        }.getOrDefault(false)

        val a11y = AppGuardAccessibilityService.activeInstanceOrNull()
        if (a11y != null) {
            runCatching { a11y.startActivity(intent) }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            @Suppress("DEPRECATION")
            val bgStartMode = if (Build.VERSION.SDK_INT >= 36) {
                ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOW_ALWAYS
            } else {
                ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
            }
            val creatorBundle = ActivityOptions.makeBasic().apply {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                    pendingIntentCreatorBackgroundActivityStartMode = bgStartMode
                }
            }.toBundle()
            val pi = PendingIntent.getActivity(
                appContext,
                94109,
                intent,
                AndroidCompat.updateCurrentImmutableFlags(),
                creatorBundle
            )
            @Suppress("DEPRECATION")
            val opts = ActivityOptions.makeBasic().apply {
                pendingIntentBackgroundActivityStartMode = bgStartMode
            }
            val sent = runCatching {
                pi.send(appContext, 0, null, null, null, null, opts.toBundle())
                true
            }.getOrDefault(false)
            if (sent || movedTask) return
        }
        if (movedTask) return

        runCatching { appContext.startActivity(intent) }
            .onFailure { Log.w(TAG, "bringLockScreenToFront failed: ${it.message}") }
    }
}
