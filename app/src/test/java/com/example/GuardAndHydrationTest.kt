package com.example

import com.example.email.GuardianEmailSender
import com.example.email.GuardianEmailSnapshot
import com.example.model.AppGuardConfig
import com.example.model.AppGuardPermissionStatus
import com.example.model.DEFAULT_PARENT_GUARDIAN_EMAIL
import com.example.model.DEFAULT_SLEEP_LOCK_DURATION_HOURS
import com.example.model.DailyHabitLog
import com.example.model.LockScope
import com.example.model.MAX_FAILED_PASSCODE_ATTEMPTS
import com.example.model.PasscodeRotationReason
import com.example.model.PasscodeVerifyResult
import com.example.model.RotatingPasscodeState
import com.example.model.SleepLockAnchor
import com.example.model.SleepLockConfig
import com.example.model.evaluateHydrationStreak
import com.example.model.evaluateSleepLockSecure
import com.example.model.evaluateSleepLockWindow
import com.example.model.formatChildPasscodeStatusBadge
import com.example.model.isExpandedSystemUiOverlay
import com.example.model.isOverviewOrRecentsDescriptor
import com.example.model.maskEmailAddress
import com.example.model.rotatePasscodeState
import com.example.model.sha256Hex
import com.example.model.shouldAppGuardBlockPackage
import com.example.model.shouldBlockSystemUiOverlay
import com.example.model.verifyAndRotateOnAttempt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class GuardAndHydrationTest {

    @Test
    fun `evaluateHydrationStreak tracks empty, active before today, today met, broken streak, and 7-day strip`() {
        val emptyState = evaluateHydrationStreak(
            logs = emptyList(),
            todayKey = "2026-12-05",
            dailyTargetCups = 3
        )
        assertEquals(0, emptyState.currentStreakDays)
        assertEquals(0, emptyState.longestStreakDays)
        assertFalse(emptyState.goalMetToday)
        assertEquals(7, emptyState.recentSevenDays.size)

        val activeBeforeToday = evaluateHydrationStreak(
            logs = listOf(
                DailyHabitLog(dateKey = "2026-12-03", waterCompletedCount = 3L),
                DailyHabitLog(dateKey = "2026-12-04", waterCompletedCount = 4L),
                DailyHabitLog(dateKey = "2026-12-05", waterCompletedCount = 1L)
            ),
            todayKey = "2026-12-05",
            dailyTargetCups = 3
        )
        assertEquals(2, activeBeforeToday.currentStreakDays)
        assertFalse(activeBeforeToday.goalMetToday)

        val metToday = evaluateHydrationStreak(
            logs = listOf(
                DailyHabitLog(dateKey = "2026-12-03", waterCompletedCount = 3L),
                DailyHabitLog(dateKey = "2026-12-04", waterCompletedCount = 4L),
                DailyHabitLog(dateKey = "2026-12-05", waterCompletedCount = 3L)
            ),
            todayKey = "2026-12-05",
            dailyTargetCups = 3
        )
        assertEquals(3, metToday.currentStreakDays)
        assertEquals(3, metToday.longestStreakDays)
        assertTrue(metToday.goalMetToday)
        assertTrue(metToday.recentSevenDays.last().goalMet)

        val brokenWithHistory = evaluateHydrationStreak(
            logs = listOf(
                DailyHabitLog(dateKey = "2026-11-20", waterCompletedCount = 3L),
                DailyHabitLog(dateKey = "2026-11-21", waterCompletedCount = 3L),
                DailyHabitLog(dateKey = "2026-11-22", waterCompletedCount = 3L),
                DailyHabitLog(dateKey = "2026-11-23", waterCompletedCount = 3L),
                DailyHabitLog(dateKey = "2026-12-04", waterCompletedCount = 1L),
                DailyHabitLog(dateKey = "2026-12-05", waterCompletedCount = 3L)
            ),
            todayKey = "2026-12-05",
            dailyTargetCups = 3
        )
        assertEquals(1, brokenWithHistory.currentStreakDays)
        assertEquals(4, brokenWithHistory.longestStreakDays)
    }

    @Test
    fun `rotating passcode never stays the same across sleep start, unlock, and 5 failed attempts`() {
        val initial = RotatingPasscodeState()
        assertEquals(DEFAULT_PARENT_GUARDIAN_EMAIL, initial.resolvedRecipientEmail)
        assertEquals("mu•••@gmail.com", maskEmailAddress(initial.resolvedRecipientEmail))

        val (sleepState, sleepCode) = rotatePasscodeState(
            current = initial,
            reason = PasscodeRotationReason.SLEEP_LOCK_START,
            lockScope = LockScope.SLEEP_LOCK,
            nowMillis = 1_000L
        )
        assertEquals(1, sleepState.rotationSequence)
        assertEquals(LockScope.SLEEP_LOCK, sleepState.lockScope)
        assertEquals(6, sleepCode.length)
        assertEquals(sha256Hex(sleepCode), sleepState.activeCodeHash)

        val unlockResult = verifyAndRotateOnAttempt(
            enteredCode = sleepCode,
            current = sleepState,
            reasonOnUnlock = PasscodeRotationReason.POST_UNLOCK_ROTATION,
            nextScopeOnUnlock = LockScope.NONE,
            nowMillis = 2_000L
        )
        assertTrue(unlockResult is PasscodeVerifyResult.Valid)
        val valid = unlockResult as PasscodeVerifyResult.Valid
        assertNotEquals(sleepCode, valid.newStandbyCode)
        assertNotEquals(sleepState.activeCodeHash, valid.rotatedState.activeCodeHash)
        assertEquals(2, valid.rotatedState.rotationSequence)
        assertEquals(LockScope.NONE, valid.rotatedState.lockScope)

        val reuseResult = verifyAndRotateOnAttempt(
            enteredCode = sleepCode,
            current = valid.rotatedState,
            nowMillis = 3_000L
        )
        assertTrue(reuseResult is PasscodeVerifyResult.Invalid)

        val (habitState, habitCode) = rotatePasscodeState(
            current = valid.rotatedState,
            reason = PasscodeRotationReason.HABIT_LOCKDOWN_START,
            lockScope = LockScope.HABIT_LOCKDOWN,
            nowMillis = 4_000L
        )
        assertNotEquals(valid.newStandbyCode, habitCode)
        assertEquals(3, habitState.rotationSequence)

        var state = habitState
        repeat(MAX_FAILED_PASSCODE_ATTEMPTS - 1) {
            val res = verifyAndRotateOnAttempt(
                enteredCode = "000000",
                current = state,
                nowMillis = 5_000L + it
            )
            assertTrue(res is PasscodeVerifyResult.Invalid)
            state = (res as PasscodeVerifyResult.Invalid).updatedState
        }
        val fifthAttempt = verifyAndRotateOnAttempt(
            enteredCode = "000000",
            current = state,
            nowMillis = 6_000L
        )
        assertTrue(fifthAttempt is PasscodeVerifyResult.AutoRotatedAfterFailures)
        val autoRotated = fifthAttempt as PasscodeVerifyResult.AutoRotatedAfterFailures
        assertNotEquals(habitCode, autoRotated.newCode)
        assertEquals(4, autoRotated.rotatedState.rotationSequence)

        val duringCooldown = verifyAndRotateOnAttempt(
            enteredCode = autoRotated.newCode,
            current = autoRotated.rotatedState,
            nowMillis = 10_000L
        )
        assertTrue(duringCooldown is PasscodeVerifyResult.Cooldown)
    }

    @Test
    fun `shouldAppGuardBlockPackage blocks external apps, settings, OEM security, installers while keeping emergency and parent-picked apps open`() {
        val guardConfig = AppGuardConfig(
            enabled = true,
            blockAllOtherAppsDuringSleep = true,
            blockOtherAppsDuringHabitLockdown = true,
            lockDeviceSettingsDuringLock = true,
            lockedExtraPackages = setOf("com.example.game"),
            allowlistedPackages = setOf("com.amazon.kindle")
        )
        val ownPkg = "com.example"
        val dialers = setOf("com.google.android.dialer")

        assertTrue(shouldAppGuardBlockPackage("com.google.android.youtube", ownPkg, true, false, guardConfig, dialers))
        assertTrue(shouldAppGuardBlockPackage("com.android.chrome", ownPkg, true, false, guardConfig, dialers))
        assertTrue(shouldAppGuardBlockPackage("com.android.settings", ownPkg, true, false, guardConfig, dialers))
        assertTrue(shouldAppGuardBlockPackage("com.samsung.android.settings", ownPkg, true, false, guardConfig, dialers))
        assertTrue(shouldAppGuardBlockPackage("com.miui.securitycenter", ownPkg, true, false, guardConfig, dialers))
        assertTrue(shouldAppGuardBlockPackage("com.google.android.permissioncontroller", ownPkg, true, false, guardConfig, dialers))
        assertTrue(shouldAppGuardBlockPackage("com.google.android.packageinstaller", ownPkg, true, false, guardConfig, dialers))
        assertTrue(shouldAppGuardBlockPackage("com.android.vending", ownPkg, true, false, guardConfig, dialers))

        assertFalse(shouldAppGuardBlockPackage(ownPkg, ownPkg, true, false, guardConfig, dialers))
        assertFalse(shouldAppGuardBlockPackage("com.android.systemui", ownPkg, true, false, guardConfig, dialers))
        assertFalse(shouldAppGuardBlockPackage("android", ownPkg, true, false, guardConfig, dialers))
        assertFalse(shouldAppGuardBlockPackage("com.google.android.dialer", ownPkg, true, false, guardConfig, dialers))
        assertFalse(shouldAppGuardBlockPackage("com.android.emergency", ownPkg, true, false, guardConfig, dialers))
        assertFalse(shouldAppGuardBlockPackage("com.amazon.kindle", ownPkg, true, false, guardConfig, dialers))

        assertTrue(shouldAppGuardBlockPackage("com.google.android.youtube", ownPkg, false, true, guardConfig, dialers))

        assertFalse(shouldAppGuardBlockPackage("com.google.android.youtube", ownPkg, false, false, guardConfig, dialers))
        assertTrue(shouldAppGuardBlockPackage("com.example.game", ownPkg, false, false, guardConfig, dialers))
    }

    @Test
    fun `instant 8-hour manual Sleep Lock works outside schedule and even when auto schedule is paused`() {
        assertEquals(8, DEFAULT_SLEEP_LOCK_DURATION_HOURS)
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 7, 15, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val startWall = cal.timeInMillis
        val eightHoursMs = 8L * 3_600_000L

        val manualCfg = SleepLockConfig(
            enabled = false,
            manualLockStartMillis = startWall,
            manualLockUntilMillis = startWall + eightHoursMs,
            manualLockDurationHours = 8
        )

        val windowStatus = evaluateSleepLockWindow(manualCfg, startWall + 1_000L)
        assertTrue(windowStatus.isLocked)
        assertTrue(windowStatus.isManualLockActive)
        assertEquals(8, windowStatus.durationHours)

        val secureStart = evaluateSleepLockSecure(
            config = manualCfg,
            anchor = SleepLockAnchor(),
            nowWallMillis = startWall,
            nowElapsedMs = 50_000L,
            isAutoTimeEnabled = true
        )
        assertTrue(secureStart.status.isLocked)
        assertEquals(eightHoursMs, secureStart.status.remainingMillis)

        val halfway = evaluateSleepLockSecure(
            config = manualCfg,
            anchor = secureStart.updatedAnchor,
            nowWallMillis = startWall + 4L * 3_600_000L,
            nowElapsedMs = 50_000L + 4L * 3_600_000L,
            isAutoTimeEnabled = true
        )
        assertTrue(halfway.status.isLocked)
        assertEquals(4L * 3_600_000L, halfway.status.remainingMillis)

        val completed = evaluateSleepLockSecure(
            config = manualCfg,
            anchor = halfway.updatedAnchor,
            nowWallMillis = startWall + eightHoursMs,
            nowElapsedMs = 50_000L + eightHoursMs,
            isAutoTimeEnabled = true
        )
        assertFalse(completed.status.isLocked)
        assertFalse(completed.status.isTamperLocked)
    }

    @Test
    fun `AppGuardPermissionStatus reports exact readiness and missing core shield count`() {
        val empty = AppGuardPermissionStatus()
        assertFalse(empty.isWholePhoneGuardReady)
        assertFalse(empty.isFullHardenedGuardReady)
        assertEquals(3, empty.missingCoreCount)

        val partial = AppGuardPermissionStatus(overlayGranted = true, accessibilityEnabled = true, usageStatsGranted = false)
        assertTrue(partial.isWholePhoneGuardReady)
        assertFalse(partial.isFullHardenedGuardReady)
        assertEquals(1, partial.missingCoreCount)

        val full = AppGuardPermissionStatus(
            overlayGranted = true,
            accessibilityEnabled = true,
            usageStatsGranted = true,
            notificationsGranted = true,
            exactAlarmAllowed = true
        )
        assertTrue(full.isWholePhoneGuardReady)
        assertTrue(full.isFullHardenedGuardReady)
        assertEquals(0, full.missingCoreCount)
    }

    @Test
    fun `shouldAppGuardBlockPackage blocks Home launchers during Sleep Lock and Habit Lockdown while keeping allowlisted and dialer apps open`() {
        val guardConfig = AppGuardConfig(
            enabled = true,
            blockAllOtherAppsDuringSleep = true,
            blockOtherAppsDuringHabitLockdown = true,
            lockDeviceSettingsDuringLock = true,
            allowlistedPackages = setOf("com.amazon.kindle")
        )
        val ownPkg = "com.example"
        val dialers = setOf("com.google.android.dialer")

        // Launchers are blocked during Sleep Lock
        assertTrue(shouldAppGuardBlockPackage("com.google.android.apps.nexuslauncher", ownPkg, true, false, guardConfig, dialers))
        assertTrue(shouldAppGuardBlockPackage("com.sec.android.app.launcher", ownPkg, true, false, guardConfig, dialers))
        assertTrue(shouldAppGuardBlockPackage("com.miui.home", ownPkg, true, false, guardConfig, dialers))

        // Launchers are also blocked during Habit Lockdown
        assertTrue(shouldAppGuardBlockPackage("com.google.android.apps.nexuslauncher", ownPkg, false, true, guardConfig, dialers))
        assertTrue(shouldAppGuardBlockPackage("com.sec.android.app.launcher", ownPkg, false, true, guardConfig, dialers))

        // Launchers are allowed when no lock is active
        assertFalse(shouldAppGuardBlockPackage("com.google.android.apps.nexuslauncher", ownPkg, false, false, guardConfig, dialers))

        // Allowlisted apps and dialers remain accessible
        assertFalse(shouldAppGuardBlockPackage("com.amazon.kindle", ownPkg, true, false, guardConfig, dialers))
        assertFalse(shouldAppGuardBlockPackage("com.google.android.dialer", ownPkg, true, false, guardConfig, dialers))
    }

    @Test
    fun `shouldAppGuardBlockPackage exempts active IME keyboards only when LifeBuddy or overlay is visible`() {
        val guardConfig = AppGuardConfig(
            enabled = true,
            blockAllOtherAppsDuringSleep = true,
            blockOtherAppsDuringHabitLockdown = true,
            lockDeviceSettingsDuringLock = true
        )
        val ownPkg = "com.example"
        val imePackages = setOf("com.google.android.inputmethod.latin")

        // IME is allowed when LifeBuddy or our lock overlay is visible
        assertFalse(
            shouldAppGuardBlockPackage(
                packageName = "com.google.android.inputmethod.latin",
                ownPackageName = ownPkg,
                isSleepLocked = true,
                isHabitLocked = false,
                appGuardConfig = guardConfig,
                activeImePackages = imePackages,
                isOwnUiOrOverlayVisible = true
            )
        )

        // IME is blocked if own UI / overlay is not visible
        assertTrue(
            shouldAppGuardBlockPackage(
                packageName = "com.google.android.inputmethod.latin",
                ownPackageName = ownPkg,
                isSleepLocked = true,
                isHabitLocked = false,
                appGuardConfig = guardConfig,
                activeImePackages = imePackages,
                isOwnUiOrOverlayVisible = false
            )
        )

        // Regular blocked apps stay blocked even when own UI / overlay is visible
        assertTrue(
            shouldAppGuardBlockPackage(
                packageName = "com.google.android.youtube",
                ownPackageName = ownPkg,
                isSleepLocked = true,
                isHabitLocked = false,
                appGuardConfig = guardConfig,
                activeImePackages = imePackages,
                isOwnUiOrOverlayVisible = true
            )
        )
    }

    @Test
    fun `shouldBlockSystemUiOverlay blocks unlocked notification shade, quick settings, recents, and split screen while allowing volume, calls, and keyguard`() {
        assertTrue(shouldBlockSystemUiOverlay(true, false, true, false, "Notification shade"))
        assertTrue(shouldBlockSystemUiOverlay(true, false, true, false, "Quick Settings panel"))
        assertTrue(shouldBlockSystemUiOverlay(false, true, true, false, "Recents Overview"))
        assertTrue(shouldBlockSystemUiOverlay(true, false, true, false, "Split screen divider"))

        // Safe overlays and non-locked states remain allowed
        assertFalse(shouldBlockSystemUiOverlay(true, false, true, false, "Volume dialog"))
        assertFalse(shouldBlockSystemUiOverlay(true, false, true, false, "Emergency Call"))
        assertFalse(shouldBlockSystemUiOverlay(true, false, true, true, "Notification shade"))
        assertFalse(shouldBlockSystemUiOverlay(false, false, true, false, "Notification shade"))
        assertFalse(shouldBlockSystemUiOverlay(true, false, false, false, "Notification shade"))
    }

    @Test
    fun `AppGuardPermissionStatus detects sleeping accessibility service and reports coreReadyCount`() {
        val sleeping = AppGuardPermissionStatus(
            overlayGranted = true,
            accessibilityEnabled = true,
            accessibilityBoundLive = false,
            usageStatsGranted = true
        )
        assertTrue(sleeping.needsAccessibilityRebind)
        assertFalse(sleeping.isAllShieldsLiveReady)
        assertEquals(3, sleeping.coreReadyCount)

        val live = sleeping.copy(accessibilityBoundLive = true)
        assertFalse(live.needsAccessibilityRebind)
        assertTrue(live.isAllShieldsLiveReady)
        assertEquals(3, live.coreReadyCount)

        assertTrue(isOverviewOrRecentsDescriptor("Recents Overview"))
        assertTrue(isOverviewOrRecentsDescriptor("com.google.android.apps.nexuslauncher.OverviewActivity"))
        assertTrue(isOverviewOrRecentsDescriptor("App Switcher"))
        assertFalse(isOverviewOrRecentsDescriptor("Notification shade"))
    }

    @Test
    fun `isExpandedSystemUiOverlay detects blank large SystemUI shades and Recents via screen height while ignoring small status bars and volume dialogs`() {
        val displayH = 2400

        // Blank SystemUI notification shade / quick settings (>35% height) is blocked
        assertTrue(
            isExpandedSystemUiOverlay(
                isSleepLocked = true,
                isHabitLocked = false,
                appGuardEnabled = true,
                isKeyguardLocked = false,
                windowDescriptor = "com.android.systemui",
                windowHeightPx = 1600,
                displayHeightPx = displayH
            )
        )

        // Small persistent status bar or nav bar (<35% height) is NOT treated as an expanded shade
        assertFalse(
            isExpandedSystemUiOverlay(
                isSleepLocked = true,
                isHabitLocked = false,
                appGuardEnabled = true,
                isKeyguardLocked = false,
                windowDescriptor = "com.android.systemui",
                windowHeightPx = 120,
                displayHeightPx = displayH
            )
        )

        // Tall volume slider or emergency window stays allowed
        assertFalse(
            isExpandedSystemUiOverlay(
                isSleepLocked = true,
                isHabitLocked = false,
                appGuardEnabled = true,
                isKeyguardLocked = false,
                windowDescriptor = "Volume Panel com.android.systemui",
                windowHeightPx = 1200,
                displayHeightPx = displayH
            )
        )

        // AppGuardPermissionStatus tracks real Android LockTask state accurately
        val unpinned = AppGuardPermissionStatus(isLockTaskPinned = false)
        assertFalse(unpinned.isLockTaskPinned)
        val pinned = unpinned.copy(isLockTaskPinned = true)
        assertTrue(pinned.isLockTaskPinned)
    }

    @Test
    fun `GuardianEmailSender rejects placeholders and formats passcode email subject and body`() {
        assertFalse(GuardianEmailSender.isConfiguredEmailApiKey(null))
        assertFalse(GuardianEmailSender.isConfiguredEmailApiKey(""))
        assertFalse(GuardianEmailSender.isConfiguredEmailApiKey("RESEND_API_KEY_DEFAULT_VALUE"))
        assertFalse(GuardianEmailSender.isConfiguredEmailApiKey("your_resend_key_here"))
        assertFalse(GuardianEmailSender.isConfiguredEmailApiKey("short"))
        assertTrue(GuardianEmailSender.isConfiguredEmailApiKey("re_live_1234567890abcdef"))

        assertEquals(
            "LifeBuddy Family <onboarding@resend.dev>",
            GuardianEmailSender.resolveResendFromAddress("RESEND_FROM_EMAIL_DEFAULT_VALUE")
        )
        assertEquals(
            "LifeBuddy Family <alerts@family.org>",
            GuardianEmailSender.resolveResendFromAddress("alerts@family.org")
        )

        val (subject, body) = GuardianEmailSender.buildPasscodeEmailSubjectAndBody(
            childName = "Leo",
            passcode = "482910",
            reason = "Manual 8h Sleep Lock",
            lockTitle = "8-Hour Bedtime Sleep Lock",
            rotationSequence = 3,
            timestampMillis = 1_700_000_000_000L
        )
        assertTrue(subject.contains("#3"))
        assertTrue(subject.contains("Leo"))
        assertTrue(body.contains("482910"))
    }

    @Test
    fun `formatChildPasscodeStatusBadge and canBlockOtherAppsReliably accurately distinguish ready vs pending states`() {
        val pendingNoVault = RotatingPasscodeState(
            recipientEmail = DEFAULT_PARENT_GUARDIAN_EMAIL,
            activeCodeHash = sha256Hex("123456"),
            rotationSequence = 2,
            pendingEmailDelivery = true,
            lastEmailSentMillis = 0L,
            vaultCodeSynced = false
        )
        assertFalse(pendingNoVault.isEmailDeliveredForCurrentCode)
        val badgePending = formatChildPasscodeStatusBadge(pendingNoVault)
        assertTrue(badgePending.contains("pending"))
        assertFalse(badgePending.contains("emailed to"))

        val delivered = pendingNoVault.copy(
            pendingEmailDelivery = false,
            lastEmailSentMillis = 5_000L
        )
        assertTrue(delivered.isEmailDeliveredForCurrentCode)
        assertEquals("🔑 Code #2 emailed to mu•••@gmail.com", formatChildPasscodeStatusBadge(delivered))

        assertFalse(AppGuardPermissionStatus(overlayGranted = true, accessibilityEnabled = true, accessibilityBoundLive = false).canBlockOtherAppsReliably)
        assertFalse(AppGuardPermissionStatus(overlayGranted = false, accessibilityEnabled = true, accessibilityBoundLive = true).canBlockOtherAppsReliably)
        assertTrue(AppGuardPermissionStatus(overlayGranted = true, accessibilityEnabled = true, accessibilityBoundLive = true).canBlockOtherAppsReliably)
    }

    @Test
    fun `Aurora Night HTML email includes all four guardian sections and escapes untrusted characters`() {
        val content = GuardianEmailSender.buildPasscodeEmailContent(
            childName = "Leo <script>alert(1)</script>",
            passcode = "739104",
            reason = "Bedtime & \"Sleep\" Lock",
            lockTitle = "Sleep Lock > App Guard",
            rotationSequence = 7,
            timestampMillis = 1_700_000_000_000L,
            snapshot = GuardianEmailSnapshot(
                activeShieldsCount = 3,
                totalShieldsCount = 3,
                overlayReady = true,
                accessibilityReady = true,
                usageAccessReady = true,
                waterCompleted = 4,
                waterGoal = 4,
                routinesCompleted = 6,
                routinesTotal = 6,
                streakDays = 12,
                mascotEmoji = "🦉",
                mascotName = "Luna",
                unlockSummaryLabel = "11:00 PM - 7:00 AM (8h)"
            )
        )
        assertTrue(content.htmlBody.contains("#070B1A"))
        assertTrue(content.htmlBody.contains("#111936"))
        assertTrue(content.htmlBody.contains("#F4C46B"))
        assertTrue(content.htmlBody.contains("7  3  9  1  0  4"))
        assertTrue(content.htmlBody.contains("SHIELD &amp; LOCK STATUS"))
        assertTrue(content.htmlBody.contains("How to Unlock:"))
        assertTrue(content.htmlBody.contains("WATER"))
        assertTrue(content.htmlBody.contains("4 / 4"))
        assertTrue(content.htmlBody.contains("HABITS"))
        assertTrue(content.htmlBody.contains("6 / 6"))
        assertTrue(content.htmlBody.contains("12d"))
        assertTrue(content.htmlBody.contains("QUICK TROUBLESHOOTING TIPS"))
        assertFalse(content.htmlBody.contains("<script>"))
        assertTrue(content.htmlBody.contains("&lt;script&gt;alert(1)&lt;/script&gt;"))
        assertTrue(content.htmlBody.contains("Bedtime &amp; &quot;Sleep&quot; Lock"))
    }
}

