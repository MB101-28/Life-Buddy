package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import com.example.ai.OfflineBuddyIntelligence
import com.example.email.GuardianEmailSnapshot
import com.example.email.GuardianEmailTemplates
import com.example.model.AgeGroup
import com.example.model.AutoDigestFrequency
import com.example.model.DailyHabitLog
import com.example.model.DailyScreenTimeState
import com.example.model.HabitLockdownConfig
import com.example.model.MascotConfig
import com.example.model.MascotMood
import com.example.model.StarRewardsState
import com.example.model.UserProfile
import com.example.model.WeeklyWellnessReport
import com.example.model.isAutoDigestDue
import com.example.model.presetForAgeGroup
import com.example.ui.AuthScreen
import com.example.ui.GuardianReportsAndRewardsTab
import com.example.ui.InteractiveWellnessChartCard
import com.example.ui.ProgressAndBuddyScreen
import com.example.ui.TodayAdventurePathCard
import com.example.ui.WellnessChartMetric
import com.example.ui.buildSevenDayChartPoints
import com.example.ui.theme.LifeBuddyTheme
import com.example.viewmodel.BuddyChatMessage
import com.example.viewmodel.MascotUpdateState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LifeBuddyUpgradesVerificationTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `age group presets scale water screen and sleep targets sensibly`() {
        val young = presetForAgeGroup(AgeGroup.AGE_6_8)
        val mid = presetForAgeGroup(AgeGroup.AGE_9_11)
        val tween = presetForAgeGroup(AgeGroup.AGE_12_13)

        assertTrue(young.sleepDurationHours > mid.sleepDurationHours)
        assertTrue(young.screenLimitMinutes < mid.screenLimitMinutes)
        assertTrue(mid.screenLimitMinutes < tween.screenLimitMinutes)
        assertTrue(young.waterCupsTarget <= mid.waterCupsTarget)
        assertTrue(tween.bedtimeHour >= mid.bedtimeHour)
    }

    @Test
    fun `auto digest due helper respects off daily and weekly cadences`() {
        val now = 10_000_000_000L
        assertFalse(isAutoDigestDue(AutoDigestFrequency.OFF, lastDigestSentMillis = 0L, nowMillis = now))

        // First send (0L) is immediately due for DAILY and WEEKLY
        assertTrue(isAutoDigestDue(AutoDigestFrequency.DAILY, lastDigestSentMillis = 0L, nowMillis = now))
        assertTrue(isAutoDigestDue(AutoDigestFrequency.WEEKLY, lastDigestSentMillis = 0L, nowMillis = now))

        // Recent send inside window is not due
        val twelveHoursAgo = now - (12 * 3_600_000L)
        assertFalse(isAutoDigestDue(AutoDigestFrequency.DAILY, lastDigestSentMillis = twelveHoursAgo, nowMillis = now))
        assertFalse(isAutoDigestDue(AutoDigestFrequency.WEEKLY, lastDigestSentMillis = twelveHoursAgo, nowMillis = now))

        // Two days ago is due for DAILY but not WEEKLY
        val twoDaysAgo = now - (48 * 3_600_000L)
        assertTrue(isAutoDigestDue(AutoDigestFrequency.DAILY, lastDigestSentMillis = twoDaysAgo, nowMillis = now))
        assertFalse(isAutoDigestDue(AutoDigestFrequency.WEEKLY, lastDigestSentMillis = twoDaysAgo, nowMillis = now))

        // Eight days ago is due for WEEKLY
        val eightDaysAgo = now - (8 * 24 * 3_600_000L)
        assertTrue(isAutoDigestDue(AutoDigestFrequency.WEEKLY, lastDigestSentMillis = eightDaysAgo, nowMillis = now))
    }

    @Test
    fun `guardian email templates build diagnostic test and wellness digest emails accurately`() {
        val snapshot = GuardianEmailSnapshot(
            activeShieldsCount = 3,
            waterCompleted = 3,
            waterGoal = 4,
            routinesCompleted = 2,
            routinesTotal = 3,
            streakDays = 5,
            mascotName = "Sprout",
            mascotEmoji = "🌿",
            overlayReady = true,
            accessibilityReady = true,
            usageAccessReady = true
        )

        val testEmail = GuardianEmailTemplates.buildDiagnosticTestEmailContent(
            childName = "Maya",
            recipientEmail = "parent@family.org",
            snapshot = snapshot
        )
        assertTrue(testEmail.subject.contains("Maya"))
        assertTrue(testEmail.textBody.contains("parent@family.org"))
        assertTrue(testEmail.textBody.contains("3/3"))
        assertTrue(testEmail.htmlBody.contains("parent@family.org"))

        val report = WeeklyWellnessReport(
            daysLogged = 6,
            totalWaterGlasses = 22,
            totalMovementBreaks = 11,
            totalRoutinesDone = 14,
            sleepNightsCompleted = 5,
            starsEarnedThisWeek = 85,
            tamperAlertCount = 0,
            consistencyPercent = 86
        )
        val digestEmail = GuardianEmailTemplates.buildWellnessDigestEmailContent(
            childName = "Maya",
            digestPeriodLabel = "Weekly",
            report = report,
            snapshot = snapshot,
            screenUsedMinutesToday = 42,
            screenLimitMinutes = 90
        )
        assertTrue(digestEmail.subject.contains("Weekly"))
        assertTrue(digestEmail.subject.contains("Maya"))
        assertTrue(digestEmail.textBody.contains("22"))
        assertTrue(digestEmail.textBody.contains("11"))
        assertTrue(digestEmail.textBody.contains("85"))
        assertTrue(digestEmail.textBody.contains("42m / 90m"))
        assertTrue(digestEmail.htmlBody.contains("WATER 7D"))
    }

    @Test
    fun `seven day chart builder computes accurate padded points across all four metrics`() {
        val logs = listOf(
            DailyHabitLog(dateKey = "2026-12-15", waterCompletedCount = 3L, movementCount = 2L, morningRoutineDone = true, bedtimeRoutineDone = true),
            DailyHabitLog(dateKey = "2026-12-17", waterCompletedCount = 4L, movementCount = 3L, morningRoutineDone = true, bedtimeRoutineDone = false)
        )

        val waterPts = buildSevenDayChartPoints(logs, WellnessChartMetric.HYDRATION, waterTarget = 4, todayKey = "2026-12-17")
        assertEquals(7, waterPts.size)
        assertTrue(waterPts.last().isToday)
        assertEquals(4f, waterPts.last().value, 0.01f)
        assertEquals(1f, waterPts.last().ratio, 0.01f)
        assertEquals("—", waterPts.first().dayLabel)

        val movePts = buildSevenDayChartPoints(logs, WellnessChartMetric.MOVEMENT, waterTarget = 4, todayKey = "2026-12-17")
        assertEquals(3f, movePts.last().value, 0.01f)

        val habitsPts = buildSevenDayChartPoints(logs, WellnessChartMetric.SLEEP_CONSISTENCY, waterTarget = 4, todayKey = "2026-12-17")
        assertEquals(2f, habitsPts.last().value, 0.01f) // morning + full water = 2

        val focusPts = buildSevenDayChartPoints(logs, WellnessChartMetric.SCREEN_BALANCE, waterTarget = 4, todayKey = "2026-12-17")
        assertTrue(focusPts.last().value >= 75f)
    }

    @Test
    fun `offline buddy intelligence replies safely with live stats context`() {
        val reply = OfflineBuddyIntelligence.replyOffline(
            userMessage = "How much water have I had?",
            childName = "Leo",
            waterCount = 3,
            movementCount = 2,
            screenUsedMinutes = 25,
            screenLimitMinutes = 90
        )
        assertTrue(reply.isNotBlank())

        val msg = BuddyChatMessage(
            id = "m1",
            fromUser = false,
            text = reply,
            sourceLabel = "🌿 Offline Coach"
        )
        assertEquals("🌿 Offline Coach", msg.sourceLabel)
    }

    @Test
    fun `auth onboarding selects age preset saves email triggers test email and continues as guest`() {
        var capturedAge: AgeGroup? = null
        var capturedEmail = ""
        var testEmailTriggered = ""
        var guestContinued = false

        composeRule.setContent {
            LifeBuddyTheme {
                AuthScreen(
                    onAuthSuccess = {},
                    onContinueAsGuest = { guestContinued = true },
                    onCompleteOnboarding = { _, _, ageGroup, parentEmail ->
                        capturedAge = ageGroup
                        capturedEmail = parentEmail
                    },
                    onSendTestEmail = { email, _, onStatus ->
                        testEmailTriggered = email
                        onStatus(true, "Test delivered!")
                    }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("onboarding_age_AGE_12_13").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("✨ Tailored plan:", substring = true).performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("onboarding_parent_email_input").performScrollTo().performTextInput("mom@example.com")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("onboarding_parent_email_test_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertEquals("mom@example.com", testEmailTriggered)
        composeRule.onNodeWithTag("onboarding_parent_email_feedback").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("continue_as_guest_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertTrue(guestContinued)
        assertEquals(AgeGroup.AGE_12_13, capturedAge)
        assertEquals("mom@example.com", capturedEmail)
    }

    @Test
    fun `interactive wellness chart switches metrics and updates inspected day detail pill`() {
        val logs = listOf(
            DailyHabitLog(dateKey = "2026-12-16", waterCompletedCount = 2L, movementCount = 1L, morningRoutineDone = true),
            DailyHabitLog(dateKey = "2026-12-17", waterCompletedCount = 4L, movementCount = 3L, morningRoutineDone = true, bedtimeRoutineDone = true)
        )

        composeRule.setContent {
            LifeBuddyTheme {
                InteractiveWellnessChartCard(
                    logs = logs,
                    screenTime = DailyScreenTimeState(usedMinutes = 35, dailyLimitMinutes = 90),
                    waterTarget = 4,
                    todayKey = "2026-12-17"
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("wellness_chart_detail_pill").assertIsDisplayed()
        composeRule.onNodeWithText("2026-12-17", substring = true).assertIsDisplayed()

        composeRule.onNodeWithTag("chart_day_chip_5").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("2026-12-16", substring = true).assertIsDisplayed()

        composeRule.onNodeWithTag("chart_metric_movement").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("1 moves", substring = true).assertIsDisplayed()
    }

    @Test
    fun `today adventure path displays four quests and invokes navigation callbacks`() {
        var clicked = ""
        composeRule.setContent {
            LifeBuddyTheme {
                TodayAdventurePathCard(
                    waterCount = 4,
                    waterTarget = 4,
                    movementCount = 1,
                    routinesDone = 1,
                    routinesTotal = 3,
                    bedtimeDone = false,
                    streakDays = 3,
                    onWaterClick = { clicked = "water" },
                    onMoveClick = { clicked = "move" },
                    onRoutinesClick = { clicked = "habits" },
                    onBedtimeClick = { clicked = "sleep" }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("today_adventure_path_card").assertIsDisplayed()
        composeRule.onNodeWithTag("adventure_step_water").performClick()
        assertEquals("water", clicked)
        composeRule.onNodeWithTag("adventure_step_move").performClick()
        assertEquals("move", clicked)
        composeRule.onNodeWithTag("adventure_step_habits").performClick()
        assertEquals("habits", clicked)
        composeRule.onNodeWithTag("adventure_step_sleep").performClick()
        assertEquals("sleep", clicked)
    }

    @Test
    fun `studio hub consolidates into four clean hubs with sub-mode navigation and chat source badge`() {
        val sampleMessages = listOf(
            BuddyChatMessage(
                id = "m1",
                fromUser = false,
                text = "Awesome job staying hydrated today!",
                sourceLabel = "☁️ Gemini Cloud"
            )
        )
        composeRule.setContent {
            LifeBuddyTheme {
                ProgressAndBuddyScreen(
                    profile = UserProfile(userId = "u1", childName = "Maya"),
                    habitLogs = emptyList(),
                    achievements = emptyList(),
                    mascot = MascotConfig(),
                    mascotMood = MascotMood.CHEERFUL,
                    mascotUpdateState = MascotUpdateState.Idle,
                    chatMessages = sampleMessages,
                    isChatSending = false,
                    chatError = null,
                    initialTab = 0,
                    onSaveMascot = {},
                    onRefreshMascotUpdate = {},
                    onSendChat = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("studio_hub_progress").assertIsDisplayed()
        composeRule.onNodeWithTag("studio_hub_mascot").assertIsDisplayed()
        composeRule.onNodeWithTag("studio_hub_creative").assertIsDisplayed()
        composeRule.onNodeWithTag("studio_hub_buddy").assertIsDisplayed()

        // Switch to Buddy hub and verify source badge is visible on chat bubble
        composeRule.onNodeWithTag("studio_hub_buddy").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("buddy_chat_source_badge").assertExists()
        composeRule.onNodeWithTag("voice_studio_tab").performScrollTo().assertIsDisplayed()

        // Switch to Mascot hub and verify sub-tabs
        composeRule.onNodeWithTag("studio_hub_mascot").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("mascot_studio_tab").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("cozy_room_tab").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("mascot_boutique_tab").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `guardian digest tab updates auto digest frequency sends digest now and sends vault test email`() {
        var selectedFreq: AutoDigestFrequency? = null
        var sentDigestCount = 0
        var testedEmail = ""

        composeRule.setContent {
            LifeBuddyTheme {
                GuardianReportsAndRewardsTab(
                    report = WeeklyWellnessReport(6, 20, 10, 12, 5, 60, 0, 86),
                    tamperEvents = emptyList(),
                    starRewardsState = StarRewardsState(),
                    habitLockdownConfig = HabitLockdownConfig(
                        guardianEmail = "dad@family.org",
                        autoDigestFrequency = AutoDigestFrequency.OFF
                    ),
                    onClearTamperEvents = {},
                    onSaveRewardItem = {},
                    onDeleteRewardItem = {},
                    onSendTestEmail = { email, cb ->
                        testedEmail = email
                        cb(true, "Test delivered!")
                    },
                    onSendDigestNow = { cb ->
                        sentDigestCount += 1
                        cb(true, "Digest delivered!")
                    },
                    onUpdateAutoDigestFrequency = { selectedFreq = it }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("digest_freq_daily").performClick()
        composeRule.waitForIdle()
        assertEquals(AutoDigestFrequency.DAILY, selectedFreq)

        composeRule.onNodeWithTag("guardian_send_digest_button").performClick()
        composeRule.waitForIdle()
        assertEquals(1, sentDigestCount)
        composeRule.onNodeWithTag("guardian_digest_feedback").assertExists()

        composeRule.onNodeWithTag("guardian_reports_lazy_column")
            .performScrollToNode(hasTestTag("guardian_passcode_vault_card"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("vault_test_email_button")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeRule.waitForIdle()
        assertEquals("dad@family.org", testedEmail)
        composeRule.onNodeWithTag("vault_test_email_feedback").performScrollTo().assertIsDisplayed()
    }
}
