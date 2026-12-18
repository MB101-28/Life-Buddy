package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import com.example.email.GuardianEmailSender
import com.example.email.GuardianEmailSnapshot
import com.example.guard.ActiveGuardSnapshot
import com.example.guard.AppGuardManager
import com.example.model.AppGuardConfig
import com.example.model.AppGuardPermissionStatus
import com.example.model.DailyScreenTimeState
import com.example.model.HabitLockdownState
import com.example.model.HydrationStreakDay
import com.example.model.HydrationStreakState
import com.example.model.LockScope
import com.example.model.RotatingPasscodeState
import com.example.model.SleepLockConfig
import com.example.model.SleepLockStatus
import com.example.model.SystemHealthSnapshot
import com.example.model.UserProfile
import com.example.model.sha256Hex
import com.example.ui.AuthScreen
import com.example.ui.BedtimeScreen
import com.example.ui.ChildSettingsScreen
import com.example.ui.GuardianDashboardScreen
import com.example.ui.HydrationStreakCard
import com.example.ui.SleepLockScreen
import com.example.ui.theme.LifeBuddyTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GuardAndHydrationComposeTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `hydration streak card renders streak count, expands 7 day strip, and triggers water checkin`() {
        var checkInClicked = false
        val sampleState = HydrationStreakState(
            currentStreakDays = 4,
            longestStreakDays = 6,
            todayCompletedCups = 2,
            todayTargetCups = 3,
            goalMetToday = false,
            recentSevenDays = listOf(
                HydrationStreakDay("2026-11-29", "Su", 3, 3, true),
                HydrationStreakDay("2026-11-30", "Mo", 3, 3, true),
                HydrationStreakDay("2026-12-01", "Tu", 2, 3, false),
                HydrationStreakDay("2026-12-02", "We", 3, 3, true),
                HydrationStreakDay("2026-12-03", "Th", 3, 3, true),
                HydrationStreakDay("2026-12-04", "Fr", 3, 3, true),
                HydrationStreakDay("2026-12-05", "Sa", 2, 3, false)
            )
        )

        composeRule.setContent {
            LifeBuddyTheme {
                HydrationStreakCard(
                    streak = sampleState,
                    onStartWaterCheckIn = { checkInClicked = true }
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hydration_streak_card").assertIsDisplayed()
        composeRule.onNodeWithTag("hydration_streak_count_text").assertIsDisplayed()
        composeRule.onNodeWithTag("hydration_streak_expand_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hydration_streak_7day_strip").assertIsDisplayed()
        composeRule.onNodeWithTag("hydration_streak_checkin_button").performClick()
        assertTrue(checkInClicked)
    }

    @Test
    fun `AppGuardManager clears live foreground own package immediately on pause and tracks approved external launch`() {
        val ownPkg = "com.example"

        AppGuardManager.setOwnAppForegroundState(ownPkg, resumed = true, focused = true)
        assertTrue(AppGuardManager.isOwnAppActivelyInForeground())
        assertTrue(AppGuardManager.isOwnAppFocusedInForeground())
        assertEquals(ownPkg, AppGuardManager.getRecentLiveForegroundPackage(ownPkg))

        // Losing window focus keeps resumed true until pause, but focused becomes false
        AppGuardManager.setOwnAppForegroundState(ownPkg, resumed = true, focused = false)
        assertTrue(AppGuardManager.isOwnAppActivelyInForeground())
        assertFalse(AppGuardManager.isOwnAppFocusedInForeground())

        // Pausing immediately clears ownPkg so watchdog has zero blind spot
        AppGuardManager.setOwnAppForegroundState(ownPkg, resumed = false, focused = false)
        assertFalse(AppGuardManager.isOwnAppActivelyInForeground())
        assertFalse(AppGuardManager.isOwnAppFocusedInForeground())
        assertNull(AppGuardManager.getRecentLiveForegroundPackage(ownPkg))

        // Reporting a blocked package after pause is immediately visible
        AppGuardManager.reportLiveForegroundPackage("com.google.android.youtube")
        assertEquals("com.google.android.youtube", AppGuardManager.getRecentLiveForegroundPackage(ownPkg))

        // Approved external launch grace targets the allowed package cleanly
        AppGuardManager.markApprovedExternalLaunch("com.amazon.kindle", graceMs = 2_000L)
        assertTrue(AppGuardManager.isExternalLaunchGraceActive("com.amazon.kindle"))
        assertFalse(AppGuardManager.isExternalLaunchGraceActive("com.google.android.youtube"))
    }

    @Test
    fun `AppGuardManager fast snapshot cache serves fresh state and clears on invalidate`() {
        val now = System.currentTimeMillis()
        val snap = ActiveGuardSnapshot(
            isSleepLocked = true,
            isHabitLocked = false,
            isAnyLockActive = true,
            lockScope = LockScope.SLEEP_LOCK,
            lockTitle = "Sleep Lock Active",
            lockReason = "Active now",
            sleepLockConfig = SleepLockConfig(
                enabled = false,
                manualLockStartMillis = now - 60_000L,
                manualLockUntilMillis = now + 8L * 3_600_000L,
                manualLockDurationHours = 8
            ),
            sleepLockStatus = SleepLockStatus(
                isLocked = true,
                isOverriddenTonight = false,
                activeWindowStartMillis = now - 60_000L,
                activeWindowEndMillis = now + 8L * 3_600_000L,
                remainingMillis = 8L * 3_600_000L,
                startTimeFormatted = "11:00 PM",
                unlockTimeFormatted = "7:00 AM",
                durationHours = 8,
                isManualLockActive = true
            ),
            habitLockdownState = HabitLockdownState(),
            appGuardConfig = AppGuardConfig(),
            passcodeState = RotatingPasscodeState(),
            activeDialerPackages = setOf("com.google.android.dialer")
        )

        AppGuardManager.updateCachedSnapshot(snap)
        val cached = AppGuardManager.getCachedSnapshotFast()
        assertNotNull(cached)
        assertTrue(cached!!.isSleepLocked)
        assertTrue(cached.isAnyLockActive)

        AppGuardManager.invalidateCachedSnapshot()
        assertNull(AppGuardManager.getCachedSnapshotFast())
    }

    @Test
    fun `BedtimeScreen displays shield status bar and triggers Lock Phone Now confirmation`() {
        var lockNowTriggered = false

        composeRule.setContent {
            LifeBuddyTheme {
                BedtimeScreen(
                    profile = UserProfile(userId = "u1", childName = "Maya"),
                    schedules = emptyList(),
                    habitLogs = emptyList(),
                    sleepLockConfig = SleepLockConfig(),
                    appGuardPermissions = AppGuardPermissionStatus(
                        overlayGranted = true,
                        accessibilityEnabled = true,
                        accessibilityBoundLive = true,
                        usageStatsGranted = true,
                        batteryOptimizationIgnored = true
                    ),
                    onStartSleepLockNow = { lockNowTriggered = true },
                    onToggleSleepItem = { _, _ -> },
                    onOpenGuardianMode = {},
                    onBack = {}
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("bedtime_shield_status_bar").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("bedtime_lock_now_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("bedtime_lock_now_confirm").performClick()
        composeRule.waitForIdle()
        assertTrue(lockNowTriggered)
    }

    @Test
    fun `SleepLockScreen renders starry night sky, shield bar, countdown, and switches calm tabs cleanly`() {
        composeRule.setContent {
            LifeBuddyTheme {
                SleepLockScreen(
                    childName = "Maya",
                    status = SleepLockStatus(
                        isLocked = true,
                        isOverriddenTonight = false,
                        activeWindowStartMillis = System.currentTimeMillis() - 15L * 60_000L,
                        activeWindowEndMillis = System.currentTimeMillis() + 7L * 3_600_000L + 45L * 60_000L,
                        remainingMillis = 7L * 3_600_000L + 45L * 60_000L,
                        startTimeFormatted = "11:00 PM",
                        unlockTimeFormatted = "7:00 AM",
                        durationHours = 8
                    ),
                    morningAlarms = emptyList(),
                    appGuardPermissions = AppGuardPermissionStatus(
                        overlayGranted = true,
                        accessibilityEnabled = true,
                        accessibilityBoundLive = true,
                        usageStatsGranted = true
                    )
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("sleep_lock_starry_sky").assertIsDisplayed()
        composeRule.onNodeWithTag("sleep_lock_shield_status_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("sleep_lock_countdown_text").assertIsDisplayed()
        composeRule.onNodeWithTag("sleep_lock_breathing_toggle").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithText("🎵 Sounds & Stories").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("sleep_audio_player_card").assertIsDisplayed()
    }

    @Test
    fun `BedtimeScreen switches between routine checklist and sleep sounds inside consolidated card`() {
        composeRule.setContent {
            LifeBuddyTheme {
                BedtimeScreen(
                    profile = UserProfile(userId = "u1", childName = "Maya"),
                    schedules = emptyList(),
                    habitLogs = emptyList(),
                    sleepLockConfig = SleepLockConfig(),
                    appGuardPermissions = AppGuardPermissionStatus(),
                    onToggleSleepItem = { _, _ -> },
                    onOpenGuardianMode = {},
                    onBack = {}
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithText("Cozy Wind-Down Steps").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("🎵 Sounds & Stories").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("sleep_audio_player_card").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `SleepLockScreen distinguishes unpinned vs pinned fallback status accurately`() {
        composeRule.setContent {
            LifeBuddyTheme {
                SleepLockScreen(
                    childName = "Maya",
                    status = SleepLockStatus(
                        isLocked = true,
                        isOverriddenTonight = false,
                        activeWindowStartMillis = System.currentTimeMillis() - 60_000L,
                        activeWindowEndMillis = System.currentTimeMillis() + 8L * 3_600_000L,
                        remainingMillis = 8L * 3_600_000L,
                        startTimeFormatted = "11:00 PM",
                        unlockTimeFormatted = "7:00 AM",
                        durationHours = 8
                    ),
                    morningAlarms = emptyList(),
                    appGuardPermissions = AppGuardPermissionStatus(
                        overlayGranted = false,
                        accessibilityEnabled = false,
                        usageStatsGranted = false,
                        isLockTaskPinned = false
                    )
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("sleep_lock_permission_alert_card").assertIsDisplayed()
        composeRule.onNodeWithText("⚠️ 0/3 Shields Ready • Enable All 3 to Lock").assertIsDisplayed()
    }

    @Test
    fun `BedtimeScreen requires all 3 shields before locking and lets parents edit passcode email`() {
        var lockNowTriggered = false
        var overlayOpened = false
        var savedEmail = ""

        composeRule.setContent {
            LifeBuddyTheme {
                BedtimeScreen(
                    profile = UserProfile(userId = "u1", childName = "Maya"),
                    schedules = emptyList(),
                    habitLogs = emptyList(),
                    sleepLockConfig = SleepLockConfig(),
                    appGuardPermissions = AppGuardPermissionStatus(
                        overlayGranted = false,
                        accessibilityEnabled = false,
                        accessibilityBoundLive = false,
                        usageStatsGranted = false
                    ),
                    onSaveParentEmail = { email, _ -> savedEmail = email },
                    onStartSleepLockNow = { lockNowTriggered = true },
                    onOpenOverlaySettings = { overlayOpened = true },
                    onToggleSleepItem = { _, _ -> },
                    onOpenGuardianMode = {},
                    onBack = {}
                )
            }
        }

        composeRule.waitForIdle()
        // Parent passcode email card works in Bedtime screen before locking
        composeRule.onNodeWithTag("bedtime_parent_email_input")
            .performScrollTo()
            .performTextReplacement("parent.night@example.com")
        composeRule.onNodeWithTag("bedtime_parent_email_save_button")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        assertEquals("parent.night@example.com", savedEmail)

        composeRule.onNodeWithTag("bedtime_lock_now_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Guided Shield Setup Wizard opens with NO unshielded in-app-only bypass
        composeRule.onNodeWithTag("bedtime_shield_wizard_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("wizard_activate_full_lock_button").assertIsNotEnabled()
        composeRule.onNodeWithTag("wizard_in_app_only_fallback_button").assertDoesNotExist()
        assertFalse(lockNowTriggered)

        // Enabling Overlay opens settings while keeping wizard open for auto-refresh on resume
        composeRule.onNodeWithTag("wizard_enable_overlay_button").performClick()
        composeRule.waitForIdle()
        assertTrue(overlayOpened)
        composeRule.onNodeWithTag("bedtime_shield_wizard_dialog").assertIsDisplayed()
    }

    @Test
    fun `AuthScreen, ChildSettingsScreen, and GuardianDashboardScreen expose parent email setup and strict 3-shield gate`() {
        var onboardingSavedEmail = ""
        composeRule.setContent {
            LifeBuddyTheme {
                AuthScreen(
                    onAuthSuccess = {},
                    onContinueAsGuest = {},
                    initialParentEmail = "",
                    onSaveParentEmail = { onboardingSavedEmail = it }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("onboarding_parent_email_input")
            .performScrollTo()
            .performTextReplacement("family.mom@example.com")
        composeRule.onNodeWithTag("onboarding_parent_email_save_button")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        assertEquals("family.mom@example.com", onboardingSavedEmail)
    }

    @Test
    fun `ChildSettingsScreen allows saving parent passcode email`() {
        var settingsSavedEmail = ""
        val sampleHealth = SystemHealthSnapshot(
            notificationsGranted = true,
            exactAlarmAllowed = true,
            batteryOptimizationIgnored = true,
            activeSchedulesCount = 2,
            nextAlarmLabel = "Morning Wake-Up",
            nextAlarmTimeMillis = null,
            lastNotificationMillis = null,
            lastBootRecoveryMillis = null,
            lastRecoveryReason = null
        )

        composeRule.setContent {
            LifeBuddyTheme {
                ChildSettingsScreen(
                    profile = UserProfile(userId = "u1", childName = "Maya"),
                    isGuestMode = true,
                    systemHealth = sampleHealth,
                    parentEmail = "",
                    onSaveParentEmail = { email, _ -> settingsSavedEmail = email },
                    onUpdateProfile = {},
                    onGoogleSyncSuccess = {},
                    onOpenBedtime = {},
                    onOpenGuardianMode = {},
                    onRefreshHealth = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_lazy_column")
            .performScrollToNode(hasTestTag("settings_parent_email_save_button"))
        composeRule.onNodeWithTag("settings_parent_email_input")
            .performTextReplacement("dad.inbox@example.com")
        composeRule.onNodeWithTag("settings_parent_email_save_button")
            .performClick()
        composeRule.waitForIdle()
        assertEquals("dad.inbox@example.com", settingsSavedEmail)
    }

    @Test
    fun `GuardianDashboardScreen gates 8h Sleep Lock when any shield is inactive`() {
        var guardianStartedLock = false
        val sampleHealth = SystemHealthSnapshot(
            notificationsGranted = true,
            exactAlarmAllowed = true,
            batteryOptimizationIgnored = true,
            activeSchedulesCount = 2,
            nextAlarmLabel = "Morning Wake-Up",
            nextAlarmTimeMillis = null,
            lastNotificationMillis = null,
            lastBootRecoveryMillis = null,
            lastRecoveryReason = null
        )

        composeRule.setContent {
            LifeBuddyTheme {
                GuardianDashboardScreen(
                    profile = UserProfile(userId = "u1", childName = "Maya"),
                    isGuestMode = true,
                    schedules = emptyList(),
                    routines = emptyList(),
                    achievements = emptyList(),
                    localPhotos = emptyList(),
                    systemHealth = sampleHealth,
                    screenTime = DailyScreenTimeState(),
                    appGuardPermissions = AppGuardPermissionStatus(
                        overlayGranted = true,
                        accessibilityEnabled = true,
                        accessibilityBoundLive = false,
                        usageStatsGranted = true
                    ),
                    onLivePreviewProfile = {},
                    onSaveProfile = {},
                    onUpdateScreenTimeLimit = {},
                    onStartManualSleepLockNow = { guardianStartedLock = true },
                    onSaveSchedule = {},
                    onDeleteSchedule = {},
                    onSaveRoutine = {},
                    onDeleteRoutine = {},
                    onSaveAchievement = {},
                    onDeleteAchievement = {},
                    onApprovePhoto = {},
                    onDeletePhoto = {},
                    onDeleteAllPhotos = {},
                    onUpdatePin = {},
                    onRefreshHealth = {},
                    onBuildBackupJson = { "{}" },
                    onImportBackupJson = {},
                    onResetCategory = {},
                    onDeleteAllData = {},
                    onSignOut = {},
                    onBack = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("start_8h_sleep_lock_now_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("guardian_shield_gate_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("guardian_shield_gate_confirm_button").assertIsNotEnabled()
        assertFalse(guardianStartedLock)
    }

    @Test
    fun `SleepLockScreen shows honest pending status badge when passcode email has not delivered`() {
        composeRule.setContent {
            LifeBuddyTheme {
                SleepLockScreen(
                    childName = "Maya",
                    status = SleepLockStatus(
                        isLocked = true,
                        isOverriddenTonight = false,
                        activeWindowStartMillis = System.currentTimeMillis() - 60_000L,
                        activeWindowEndMillis = System.currentTimeMillis() + 8L * 3_600_000L,
                        remainingMillis = 8L * 3_600_000L,
                        startTimeFormatted = "11:00 PM",
                        unlockTimeFormatted = "7:00 AM",
                        durationHours = 8
                    ),
                    morningAlarms = emptyList(),
                    rotatingPasscodeState = RotatingPasscodeState(
                        activeCodeHash = sha256Hex("654321"),
                        rotationSequence = 4,
                        pendingEmailDelivery = true,
                        lastEmailSentMillis = 0L,
                        vaultCodeSynced = false
                    ),
                    appGuardPermissions = AppGuardPermissionStatus(
                        overlayGranted = true,
                        accessibilityEnabled = true,
                        accessibilityBoundLive = true,
                        usageStatsGranted = true
                    )
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("sleep_lock_email_status_text").assertIsDisplayed()
        composeRule.onNodeWithText("⏳ Code #4 delivery pending (mu•••@gmail.com) — finish email setup in Guardian Mode")
            .assertIsDisplayed()
    }

    @Test
    fun `GuardianEmailSender builds valid Aurora Night Resend JSON payloads, multipart Gmail MIME, and parses API errors`() {
        val snapshot = GuardianEmailSnapshot(
            activeShieldsCount = 2,
            totalShieldsCount = 3,
            overlayReady = true,
            accessibilityReady = true,
            usageAccessReady = false,
            waterCompleted = 3,
            waterGoal = 4,
            routinesCompleted = 5,
            routinesTotal = 6,
            streakDays = 9,
            mascotEmoji = "🦊",
            mascotName = "Kiko",
            unlockSummaryLabel = "11:00 PM - 7:00 AM (8h)"
        )
        val content = GuardianEmailSender.buildPasscodeEmailContent(
            childName = "Maya",
            passcode = "482910",
            reason = "Manual 8h Sleep Lock",
            lockTitle = "8-Hour Bedtime Sleep Lock",
            rotationSequence = 5,
            snapshot = snapshot
        )
        val payloadJson = GuardianEmailSender.buildResendPayloadJson(
            fromAddress = "LifeBuddy Family <onboarding@resend.dev>",
            recipientEmail = "munezeroboncoeur4@gmail.com",
            subject = content.subject,
            textBody = content.textBody,
            htmlBody = content.htmlBody
        )
        val parsed = org.json.JSONObject(payloadJson)
        assertEquals("munezeroboncoeur4@gmail.com", parsed.getJSONArray("to").getString(0))
        assertTrue(parsed.getString("text").contains("482910"))
        assertTrue(parsed.getString("html").contains("<!DOCTYPE html>"))
        assertTrue(parsed.getString("html").contains("4  8  2  9  1  0"))
        assertTrue(parsed.getString("html").contains("3 / 4"))
        assertTrue(parsed.getString("html").contains("5 / 6"))
        assertTrue(parsed.getString("html").contains("9d"))
        assertTrue(parsed.getString("html").contains("2/3 Core Shields Active"))

        val mime = GuardianEmailSender.buildGmailMimeMessage(
            recipientEmail = "munezeroboncoeur4@gmail.com\r\nBcc: evil@example.com",
            subject = "🌙 Passcode\nInjected",
            textBody = content.textBody,
            htmlBody = content.htmlBody
        )
        assertFalse(mime.contains("To: munezeroboncoeur4@gmail.com\r\nBcc:"))
        assertTrue(mime.contains("multipart/alternative"))
        assertTrue(mime.contains("Content-Type: text/plain; charset=\"UTF-8\""))
        assertTrue(mime.contains("Content-Type: text/html; charset=\"UTF-8\""))
        assertTrue(mime.contains("#F4C46B"))

        assertEquals(
            "Invalid API key",
            GuardianEmailSender.extractApiErrorMessage("""{"statusCode":401,"message":"Invalid API key"}""")
        )
    }
}
