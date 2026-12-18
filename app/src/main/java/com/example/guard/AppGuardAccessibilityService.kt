package com.example.guard

import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.content.Context
import android.graphics.Rect
import android.os.Build
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityWindowInfo
import com.example.data.LocalPreferencesStore
import com.example.model.isExpandedSystemUiOverlay
import com.example.model.isOverviewOrRecentsDescriptor
import com.example.model.shouldAppGuardBlockPackage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.lang.ref.WeakReference

class AppGuardAccessibilityService : AccessibilityService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var lastHandledPkg: String = ""

    @Volatile
    private var lastHandledAtMillis: Long = 0L

    @Volatile
    private var lastContentCheckAtMs: Long = 0L

    @Volatile
    private var lastHomeDispatchElapsedMs: Long = 0L

    @Volatile
    private var lastShadeDismissElapsedMs: Long = 0L

    @Volatile
    private var lastActivityLaunchMillis: Long = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        activeServiceRef = WeakReference(this)
        serviceScope.launch {
            val store = LocalPreferencesStore(applicationContext)
            val snapshot = AppGuardManager.evaluateActiveSnapshot(applicationContext, store)
            val shouldRun = snapshot.isAnyLockActive ||
                (snapshot.appGuardConfig.enabled && snapshot.appGuardConfig.lockedExtraPackages.isNotEmpty())
            if (shouldRun) {
                AppGuardManager.syncServiceState(applicationContext, shouldRun = true)
            }
        }
    }

    data class VisibleWindowInspection(
        val topInteractivePackage: String?,
        val firstBlockedMultiWindowPackage: String?,
        val blockedSystemUiDescriptor: String?
    )

    fun inspectVisibleWindows(
        ownPackageName: String,
        snapshot: ActiveGuardSnapshot?,
        isKeyguardLocked: Boolean
    ): VisibleWindowInspection {
        val imePackages = snapshot?.activeImePackages ?: AppGuardManager.resolveActiveImePackages(applicationContext)
        val windowList = runCatching { windows }.getOrNull().orEmpty()
        val displayHeightPx = resources.displayMetrics.heightPixels
        var topPkg: String? = null
        var firstBlockedPkg: String? = null
        var blockedSysUiDesc: String? = null
        val ownOrOverlayVisible = AppGuardOverlayController.isShowing() || AppGuardManager.isOwnAppFocusedInForeground()

        if (windowList.isNotEmpty()) {
            val sorted = windowList.sortedByDescending { it.layer }
            for (w in sorted) {
                val rootNode = runCatching { w.root }.getOrNull()
                val rootPkg = runCatching { rootNode?.packageName?.toString()?.trim() }.getOrNull().orEmpty()
                val titleStr = runCatching { w.title?.toString()?.trim() }.getOrNull().orEmpty()
                val boundsRect = Rect()
                runCatching { w.getBoundsInScreen(boundsRect) }
                val windowHeightPx = boundsRect.height().coerceAtLeast(0)
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                    @Suppress("DEPRECATION")
                    runCatching { rootNode?.recycle() }
                }

                if (rootPkg in imePackages) continue

                if (rootPkg == "com.android.systemui" || w.type == AccessibilityWindowInfo.TYPE_SYSTEM) {
                    val descriptor = "$titleStr $rootPkg".trim()
                    if (snapshot != null && blockedSysUiDesc == null && isExpandedSystemUiOverlay(
                            isSleepLocked = snapshot.isSleepLocked,
                            isHabitLocked = snapshot.isHabitLocked,
                            appGuardEnabled = snapshot.appGuardConfig.enabled,
                            isKeyguardLocked = isKeyguardLocked,
                            windowDescriptor = descriptor,
                            windowHeightPx = windowHeightPx,
                            displayHeightPx = displayHeightPx
                        )
                    ) {
                        blockedSysUiDesc = descriptor.ifBlank { "com.android.systemui" }
                    }
                    if (w.type == AccessibilityWindowInfo.TYPE_SYSTEM &&
                        (rootPkg.isBlank() || rootPkg == "com.android.systemui" || rootPkg == ownPackageName)
                    ) {
                        continue
                    }
                }

                if (w.type == AccessibilityWindowInfo.TYPE_ACCESSIBILITY_OVERLAY && rootPkg == ownPackageName) {
                    continue
                }

                val candidate = rootPkg.takeIf { it.isNotBlank() } ?: continue
                if (topPkg == null && (candidate != ownPackageName || AppGuardManager.isOwnAppActivelyInForeground())) {
                    topPkg = candidate
                }

                // Multi-window / split-screen / floating-popup check: scan ALL visible windows, don't stop at ownPackageName!
                if (snapshot != null && firstBlockedPkg == null && candidate != ownPackageName) {
                    val isBlocked = shouldAppGuardBlockPackage(
                        packageName = candidate,
                        ownPackageName = ownPackageName,
                        isSleepLocked = snapshot.isSleepLocked,
                        isHabitLocked = snapshot.isHabitLocked,
                        appGuardConfig = snapshot.appGuardConfig,
                        activeDialerPackages = snapshot.activeDialerPackages,
                        activeImePackages = imePackages,
                        isOwnUiOrOverlayVisible = ownOrOverlayVisible
                    )
                    if (isBlocked) {
                        firstBlockedPkg = candidate
                    }
                }
            }
        }

        if (topPkg == null) {
            val activeRootPkg = runCatching { rootInActiveWindow?.packageName?.toString()?.trim() }.getOrNull()
            topPkg = activeRootPkg?.takeIf {
                it.isNotBlank() &&
                    it != "com.android.systemui" &&
                    it !in imePackages &&
                    (it != ownPackageName || AppGuardManager.isOwnAppActivelyInForeground())
            }
        }

        return VisibleWindowInspection(
            topInteractivePackage = topPkg,
            firstBlockedMultiWindowPackage = firstBlockedPkg,
            blockedSystemUiDescriptor = blockedSysUiDesc
        )
    }

    fun getTopInteractiveAppPackage(
        ownPackageName: String,
        imePackages: Set<String>
    ): String? {
        val km = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        val isKeyguard = km?.isKeyguardLocked ?: false
        val inspection = inspectVisibleWindows(
            ownPackageName = ownPackageName,
            snapshot = AppGuardManager.getCachedSnapshotFast(),
            isKeyguardLocked = isKeyguard
        )
        return inspection.firstBlockedMultiWindowPackage ?: inspection.topInteractivePackage
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val type = event.eventType
        val nowWall = System.currentTimeMillis()
        if (type == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED) {
            val fast = AppGuardManager.getCachedSnapshotFast()
            if (fast == null || !fast.isAnyLockActive) return
            val evPkg = event.packageName?.toString()?.trim().orEmpty()
            val shouldInspectContent = evPkg == "com.android.systemui" ||
                (!AppGuardOverlayController.isShowing() && !AppGuardManager.isOwnAppFocusedInForeground())
            if (!shouldInspectContent || (nowWall - lastContentCheckAtMs) < 120L) return
            lastContentCheckAtMs = nowWall
        } else if (type != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
            type != AccessibilityEvent.TYPE_WINDOWS_CHANGED
        ) {
            return
        }

        val km = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        val isKeyguardLocked = km?.isKeyguardLocked ?: false
        val cachedSnapshot = AppGuardManager.getCachedSnapshotFast()
        val imePackages = cachedSnapshot?.activeImePackages ?: AppGuardManager.resolveActiveImePackages(applicationContext)
        val eventPkg = event.packageName?.toString()?.trim().orEmpty()
        val eventClass = event.className?.toString()?.trim().orEmpty()
        val eventText = runCatching { event.text.joinToString(" ") }.getOrDefault("")
        val inspection = inspectVisibleWindows(packageName, cachedSnapshot, isKeyguardLocked)
        val topWindowPkg = inspection.firstBlockedMultiWindowPackage ?: inspection.topInteractivePackage

        if (eventPkg in imePackages && (AppGuardOverlayController.isShowing() || AppGuardManager.isOwnAppFocusedInForeground())) {
            return
        }

        // Handle unlocked SystemUI Notification Shade / Quick Settings / Launcher Overview / Recents immediately
        if (cachedSnapshot != null && cachedSnapshot.isAnyLockActive) {
            val lowerSysDesc = "$eventClass $eventText".lowercase()
            val safeSysDialog = "volume" in lowerSysDesc ||
                "call" in lowerSysDesc ||
                "emergency" in lowerSysDesc ||
                "power" in lowerSysDesc
            val allowlistedVisible = topWindowPkg in cachedSnapshot.activeDialerPackages ||
                topWindowPkg in cachedSnapshot.appGuardConfig.allowlistedPackages
            val overviewFromLauncher = !isKeyguardLocked &&
                !allowlistedVisible &&
                !AppGuardManager.isExternalLaunchGraceActive() &&
                (isOverviewOrRecentsDescriptor(lowerSysDesc) ||
                    (AppGuardManager.isLauncherPackage(applicationContext, eventPkg) &&
                        ("launcher" in lowerSysDesc || "recents" in lowerSysDesc || "overview" in lowerSysDesc)))
            val systemUiStoleFocus = eventPkg == "com.android.systemui" &&
                !isKeyguardLocked &&
                !safeSysDialog &&
                !allowlistedVisible &&
                !AppGuardManager.isOwnAppFocusedInForeground() &&
                !AppGuardManager.isExternalLaunchGraceActive() &&
                (topWindowPkg == null || topWindowPkg == packageName)
            val hasBlockedSysUi = inspection.blockedSystemUiDescriptor != null ||
                systemUiStoleFocus ||
                overviewFromLauncher ||
                (eventPkg == "com.android.systemui" && isExpandedSystemUiOverlay(
                    isSleepLocked = cachedSnapshot.isSleepLocked,
                    isHabitLocked = cachedSnapshot.isHabitLocked,
                    appGuardEnabled = cachedSnapshot.appGuardConfig.enabled,
                    isKeyguardLocked = isKeyguardLocked,
                    windowDescriptor = "$eventClass $eventText".trim()
                ))
            if (hasBlockedSysUi) {
                enforceSystemUiDismissal(
                    snapshot = cachedSnapshot,
                    isOverviewOrRecents = overviewFromLauncher || isOverviewOrRecentsDescriptor(
                        "${inspection.blockedSystemUiDescriptor.orEmpty()} $eventClass $eventText"
                    )
                )
                return
            }
        }

        if (eventPkg == packageName && inspection.firstBlockedMultiWindowPackage == null) {
            if (AppGuardManager.isOwnAppFocusedInForeground() &&
                (topWindowPkg == null || topWindowPkg == packageName)
            ) {
                AppGuardOverlayController.dismissOnlyIfOwnAppFocused(applicationContext)
                return
            }
            if (topWindowPkg.isNullOrBlank() || topWindowPkg == packageName) return
        }

        val candidatePkg = when {
            inspection.firstBlockedMultiWindowPackage != null -> inspection.firstBlockedMultiWindowPackage
            eventPkg == packageName -> topWindowPkg.orEmpty()
            eventPkg.isBlank() || eventPkg == "com.android.systemui" -> topWindowPkg ?: eventPkg
            type == AccessibilityEvent.TYPE_WINDOWS_CHANGED && !topWindowPkg.isNullOrBlank() -> topWindowPkg
            else -> eventPkg
        }
        if (candidatePkg.isBlank()) return
        if (candidatePkg == packageName) {
            if (AppGuardManager.isOwnAppFocusedInForeground()) {
                AppGuardOverlayController.dismissOnlyIfOwnAppFocused(applicationContext)
            }
            return
        }

        if (candidatePkg !in imePackages && candidatePkg != "com.android.systemui") {
            AppGuardManager.reportLiveForegroundPackage(candidatePkg)
        }

        val overlayVisible = AppGuardOverlayController.isShowing()
        if (overlayVisible && candidatePkg == lastHandledPkg && (nowWall - lastHandledAtMillis) < 200L) {
            return
        }
        lastHandledPkg = candidatePkg
        lastHandledAtMillis = nowWall

        // Synchronous <1ms fast-path enforcement using in-memory cached snapshot
        if (cachedSnapshot != null) {
            enforceForCandidate(candidatePkg, cachedSnapshot)
            return
        }

        // Cold-start fallback if cached snapshot wasn't populated yet
        serviceScope.launch {
            val store = LocalPreferencesStore(applicationContext)
            val snapshot = AppGuardManager.evaluateActiveSnapshot(applicationContext, store)
            enforceForCandidate(candidatePkg, snapshot)
        }
    }

    private fun enforceSystemUiDismissal(
        snapshot: ActiveGuardSnapshot,
        isOverviewOrRecents: Boolean = false
    ) {
        AppGuardManager.recordLockEscapeAttempt()
        AppGuardOverlayController.show(
            context = applicationContext,
            blockedPackage = if (isOverviewOrRecents) "com.android.launcher.recents" else "com.android.systemui",
            snapshot = snapshot
        )
        val nowElapsed = SystemClock.elapsedRealtime()
        if (nowElapsed - lastShadeDismissElapsedMs >= 350L) {
            lastShadeDismissElapsedMs = nowElapsed
            if (isOverviewOrRecents) {
                runCatching { performGlobalAction(GLOBAL_ACTION_BACK) }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                runCatching { performGlobalAction(GLOBAL_ACTION_DISMISS_NOTIFICATION_SHADE) }
            } else {
                runCatching { performGlobalAction(GLOBAL_ACTION_BACK) }
            }
        }
        val nowLaunch = System.currentTimeMillis()
        if (!AppGuardManager.isOwnAppFocusedInForeground() && nowLaunch - lastActivityLaunchMillis >= 650L) {
            lastActivityLaunchMillis = nowLaunch
            AppGuardManager.bringLockScreenToFront(
                context = applicationContext,
                route = if (snapshot.isSleepLocked) "sleep_lock" else "habit_lockdown"
            )
        }
    }

    private fun enforceForCandidate(candidatePkg: String, snapshot: ActiveGuardSnapshot) {
        val shouldKeepService = snapshot.isAnyLockActive ||
            (snapshot.appGuardConfig.enabled && snapshot.appGuardConfig.lockedExtraPackages.isNotEmpty())
        if (shouldKeepService) {
            AppGuardManager.syncServiceState(applicationContext, shouldRun = true)
        }

        val tempAllowed = !snapshot.isAnyLockActive &&
            AppGuardManager.isExtraPackageTemporarilyAllowed(candidatePkg)
        val externalGrace = AppGuardManager.isExternalLaunchGraceActive(candidatePkg) &&
            (candidatePkg in snapshot.activeDialerPackages || candidatePkg in snapshot.appGuardConfig.allowlistedPackages)

        val ownOrOverlayVisible = AppGuardOverlayController.isShowing() || AppGuardManager.isOwnAppFocusedInForeground()
        val blocked = !tempAllowed && !externalGrace && shouldAppGuardBlockPackage(
            packageName = candidatePkg,
            ownPackageName = packageName,
            isSleepLocked = snapshot.isSleepLocked,
            isHabitLocked = snapshot.isHabitLocked,
            appGuardConfig = snapshot.appGuardConfig,
            activeDialerPackages = snapshot.activeDialerPackages,
            activeImePackages = snapshot.activeImePackages,
            isOwnUiOrOverlayVisible = ownOrOverlayVisible
        )

        if (blocked) {
            AppGuardManager.recordLockEscapeAttempt()
            AppGuardOverlayController.show(
                context = applicationContext,
                blockedPackage = candidatePkg,
                snapshot = snapshot
            )
            val nowLaunch = System.currentTimeMillis()
            if (nowLaunch - lastActivityLaunchMillis >= 650L) {
                lastActivityLaunchMillis = nowLaunch
                AppGuardManager.bringLockScreenToFront(
                    context = applicationContext,
                    route = if (snapshot.isSleepLocked) "sleep_lock" else "habit_lockdown"
                )
            }
        } else if (candidatePkg in snapshot.activeDialerPackages ||
            candidatePkg in snapshot.appGuardConfig.allowlistedPackages ||
            tempAllowed
        ) {
            if (AppGuardOverlayController.isShowing()) {
                AppGuardOverlayController.dismiss(applicationContext)
            }
        }
    }

    override fun onInterrupt() {
        // No audio/visual interruption cleanup required
    }

    override fun onUnbind(intent: android.content.Intent?): Boolean {
        if (activeServiceRef?.get() === this) {
            activeServiceRef = null
        }
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        super.onDestroy()
        if (activeServiceRef?.get() === this) {
            activeServiceRef = null
        }
        serviceScope.cancel()
    }

    companion object {
        @Volatile
        private var activeServiceRef: WeakReference<AppGuardAccessibilityService>? = null

        @Volatile
        var lastHomeActionElapsedMs: Long = 0L
            private set

        fun activeInstanceOrNull(): AppGuardAccessibilityService? = activeServiceRef?.get()
    }
}
