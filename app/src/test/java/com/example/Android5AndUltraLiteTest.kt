package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.performScrollToNode
import com.example.compat.AndroidCompat
import com.example.data.BackupParseResult
import com.example.data.FamilyBackupCodec
import com.example.model.AchievementBadge
import com.example.model.CozyRoomState
import com.example.model.DailyHabitLog
import com.example.model.DailyScreenTimeState
import com.example.model.MascotBondState
import com.example.model.MascotConfig
import com.example.model.MascotMood
import com.example.model.RoomViewMode
import com.example.model.RoutineTask
import com.example.model.ScheduleItem
import com.example.model.SystemHealthSnapshot
import com.example.model.UserProfile
import com.example.performance.LiteModeOverride
import com.example.performance.PerformanceRuntime
import com.example.performance.RamPerformanceTier
import com.example.performance.computeDevicePerformanceProfile
import com.example.ui.BackupRestorePreviewDialog
import com.example.ui.ChildSettingsScreen
import com.example.ui.CozyRoomDecoratorSection
import com.example.ui.motion.MotionTier
import com.example.ui.motion.computeMotionPolicy
import com.example.ui.theme.LifeBuddyTheme
import org.junit.After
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
class Android5AndUltraLiteTest {

    @get:Rule
    val composeRule = createComposeRule()

    @After
    fun resetRuntimeOverride() {
        PerformanceRuntime.applyLiteModeOverride(LiteModeOverride.AUTO)
    }

    @Test
    fun `AndroidCompat returns safe API 21-22 defaults and gates Cloud AI to API 24 plus`() {
        assertEquals(0, AndroidCompat.immutablePendingIntentFlag(sdkInt = 21))
        assertEquals(0, AndroidCompat.immutablePendingIntentFlag(sdkInt = 22))
        assertTrue(AndroidCompat.immutablePendingIntentFlag(sdkInt = 23) != 0)

        assertFalse(AndroidCompat.supportsCloudAi(sdkInt = 21))
        assertFalse(AndroidCompat.supportsCloudAi(sdkInt = 22))
        assertFalse(AndroidCompat.supportsCloudAi(sdkInt = 23))
        assertTrue(AndroidCompat.supportsCloudAi(sdkInt = 24))
        assertTrue(AndroidCompat.supportsCloudAi(sdkInt = 36))

        assertTrue(AndroidCompat.isLegacyAndroid(sdkInt = 21))
        assertTrue(AndroidCompat.isLegacyAndroid(sdkInt = 23))
        assertFalse(AndroidCompat.isLegacyAndroid(sdkInt = 24))

        assertEquals("Android 5.0 Lollipop", AndroidCompat.androidVersionLabel(21))
        assertEquals("Android 5.1 Lollipop", AndroidCompat.androidVersionLabel(22))
        assertEquals("Android 6.0 Marshmallow", AndroidCompat.androidVersionLabel(23))
    }

    @Test
    fun `512MB RAM and Android 5 devices automatically activate ULTRA_LITE 2D and battery saver polling`() {
        val fiveTwelveMb = 512L * 1024L * 1024L
        val profile512 = computeDevicePerformanceProfile(
            isSystemLowRam = false,
            totalRamBytes = fiveTwelveMb,
            sdkInt = 24
        )
        assertEquals(RamPerformanceTier.ULTRA_LITE, profile512.tier)
        assertTrue(profile512.isUltraLite)
        assertTrue(profile512.use2dCozyMascotOnly)
        assertTrue(profile512.enableBatterySaverPolling)
        assertEquals(850L, profile512.appGuardScreenOnPollMs)
        assertEquals(3_000L, profile512.appGuardScreenOffPollMs)
        assertEquals(384, profile512.maxDecodeImageDimPx)
        assertEquals(96, profile512.maxMascotTextureDimPx)
        assertEquals(0.06, profile512.coilMemoryCachePercent, 0.001)

        val api21With4Gb = computeDevicePerformanceProfile(
            isSystemLowRam = false,
            totalRamBytes = 4L * 1024L * 1024L * 1024L,
            sdkInt = 21
        )
        assertEquals(RamPerformanceTier.ULTRA_LITE, api21With4Gb.tier)
        assertTrue(api21With4Gb.use2dCozyMascotOnly)

        val ultraMotion = computeMotionPolicy(
            reducedMotionEnabled = false,
            performanceProfile = profile512,
            systemAnimatorScale = 1f
        )
        assertEquals(MotionTier.ULTRA_LITE, ultraMotion.tier)
        assertEquals(0, ultraMotion.maxParticles)
        assertFalse(ultraMotion.enableInfiniteAmbient)
        assertTrue(ultraMotion.shouldSkipHeavyEffects)
    }

    @Test
    fun `manual LiteModeOverride switches between ULTRA_LITE and STANDARD immediately`() {
        val forcedLite = computeDevicePerformanceProfile(
            isSystemLowRam = false,
            totalRamBytes = 6L * 1024L * 1024L * 1024L,
            override = LiteModeOverride.FORCE_ULTRA_LITE,
            sdkInt = 34
        )
        assertEquals(RamPerformanceTier.ULTRA_LITE, forcedLite.tier)
        assertTrue(forcedLite.use2dCozyMascotOnly)

        val forcedFull = computeDevicePerformanceProfile(
            isSystemLowRam = true,
            totalRamBytes = 512L * 1024L * 1024L,
            override = LiteModeOverride.FORCE_STANDARD,
            sdkInt = 21
        )
        assertEquals(RamPerformanceTier.STANDARD, forcedFull.tier)
        assertFalse(forcedFull.use2dCozyMascotOnly)
    }

    @Test
    fun `FamilyBackupCodec round-trips full v2 payload and rejects malformed or empty backups`() {
        val json = FamilyBackupCodec.encode(
            profile = UserProfile(childName = "Maya", ageGroup = "AGE_9_11"),
            schedules = listOf(ScheduleItem(id = "s1", label = "Morning Water", hour = 8, minute = 30)),
            routines = listOf(RoutineTask(id = "r1", title = "Brush Teeth", emoji = "🪥")),
            achievements = listOf(AchievementBadge(id = "a1", title = "Hydration Hero", emoji = "💧")),
            habitLogs = listOf(DailyHabitLog(id = "2026-12-18", dateKey = "2026-12-18", waterCompletedCount = 5, movementCount = 2, morningRoutineDone = true)),
            screenTime = DailyScreenTimeState(dateKey = "2026-12-18", usedMinutes = 40, dailyLimitMinutes = 150),
            liteModeOverrideRaw = LiteModeOverride.FORCE_ULTRA_LITE.name,
            reducedMotionEnabled = true,
            exportedAtMillis = 1_760_000_000_000L
        )
        val parsed = FamilyBackupCodec.parseAndValidate(json)
        assertTrue(parsed is BackupParseResult.Valid)
        val preview = (parsed as BackupParseResult.Valid).preview
        assertEquals("Maya", preview.childName)
        assertEquals(2, preview.schemaVersion)
        assertEquals(1, preview.schedulesCount)
        assertEquals(1, preview.routinesCount)
        assertEquals(1, preview.achievementsCount)
        assertEquals(1, preview.habitLogsCount)
        assertTrue(preview.hasScreenTimeLimit)
        assertEquals(150, preview.payload.screenTimeLimitMinutes)
        assertEquals(LiteModeOverride.FORCE_ULTRA_LITE.name, preview.payload.liteModeOverrideRaw)
        assertEquals(true, preview.payload.reducedMotionEnabled)

        assertTrue(FamilyBackupCodec.parseAndValidate("") is BackupParseResult.Invalid)
        assertTrue(FamilyBackupCodec.parseAndValidate("{not json") is BackupParseResult.Invalid)
        assertTrue(FamilyBackupCodec.parseAndValidate("""{"foo":"bar"}""") is BackupParseResult.Invalid)
        assertTrue(FamilyBackupCodec.parseAndValidate("""{"version":99,"profile":{"childName":"X"}}""") is BackupParseResult.Invalid)
    }

    @Test
    fun `ChildSettingsScreen displays Lite Mode selector and Offline Backup controls`() {
        var selectedOverride: LiteModeOverride? = null
        val health = SystemHealthSnapshot(
            notificationsGranted = true,
            exactAlarmAllowed = true,
            batteryOptimizationIgnored = true,
            activeSchedulesCount = 2,
            nextAlarmLabel = null,
            nextAlarmTimeMillis = null,
            lastNotificationMillis = null,
            lastBootRecoveryMillis = null,
            lastRecoveryReason = null
        )

        composeRule.setContent {
            LifeBuddyTheme {
                ChildSettingsScreen(
                    profile = UserProfile(childName = "Leo"),
                    isGuestMode = true,
                    systemHealth = health,
                    liteModeOverride = LiteModeOverride.AUTO,
                    onSelectLiteModeOverride = { selectedOverride = it },
                    onBuildBackupJson = { "{}" },
                    onRestoreBackupPreview = {},
                    onUpdateProfile = {},
                    onGoogleSyncSuccess = {},
                    onOpenBedtime = {},
                    onOpenGuardianMode = {},
                    onRefreshHealth = {}
                )
            }
        }

        composeRule.onNodeWithTag("settings_lazy_column")
            .performScrollToNode(hasTestTag("settings_performance_mode_card"))
        composeRule.onNodeWithTag("settings_hardware_summary_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("lite_mode_option_force_ultra_lite").performScrollTo().performClick()
        assertEquals(LiteModeOverride.FORCE_ULTRA_LITE, selectedOverride)

        composeRule.onNodeWithTag("settings_lazy_column")
            .performScrollToNode(hasTestTag("settings_offline_backup_card"))
        composeRule.onNodeWithTag("settings_offline_backup_export_button").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_offline_backup_restore_button").assertIsDisplayed()
        assertTrue(
            composeRule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
                .fetchSemanticsNodes().isNotEmpty()
        )
    }

    @Test
    fun `CozyRoomDecoratorSection automatically locks into 2D mode when ULTRA_LITE is active`() {
        PerformanceRuntime.applyLiteModeOverride(LiteModeOverride.FORCE_ULTRA_LITE)
        composeRule.setContent {
            LifeBuddyTheme {
                CozyRoomDecoratorSection(
                    mascot = MascotConfig(),
                    mood = MascotMood.THRIVING,
                    bondState = MascotBondState(),
                    starBalance = 120,
                    roomState = CozyRoomState(viewMode = RoomViewMode.VIEW_3D),
                    catalogItems = emptyList(),
                    isOnline = false,
                    isSyncingCatalog = false,
                    onPetMascot = {},
                    onBuyOrPlaceFurniture = {},
                    onMoveFurniture = { _, _, _ -> },
                    onBringFurnitureFront = {},
                    onFlipFurniture = {},
                    onStowFurniture = {},
                    onChangeWallpaper = {},
                    onTidyRoom = {},
                    onSyncCatalog = {}
                )
            }
        }

        composeRule.onNodeWithTag("cozy_room_mode_2d").assertIsEnabled()
        composeRule.onNodeWithTag("cozy_room_mode_3d").assertIsNotEnabled()
        composeRule.onNodeWithTag("cozy_room_ultra_lite_note").assertIsDisplayed()
    }

    @Test
    fun `BackupRestorePreviewDialog shows item counts and fires confirm callback`() {
        var confirmed = false
        val json = FamilyBackupCodec.encode(
            profile = UserProfile(childName = "Zoe"),
            schedules = listOf(ScheduleItem(id = "s1", label = "Water")),
            routines = listOf(RoutineTask(id = "r1", title = "Stretch")),
            achievements = emptyList(),
            habitLogs = listOf(DailyHabitLog(id = "2026-12-18", dateKey = "2026-12-18", waterCompletedCount = 3))
        )
        val preview = (FamilyBackupCodec.parseAndValidate(json) as BackupParseResult.Valid).preview

        composeRule.setContent {
            LifeBuddyTheme {
                BackupRestorePreviewDialog(
                    preview = preview,
                    onConfirm = { confirmed = true },
                    onDismiss = {}
                )
            }
        }

        composeRule.onNodeWithText("Restore Family Backup?").assertIsDisplayed()
        composeRule.onNodeWithTag("backup_preview_confirm_button").performClick()
        assertTrue(confirmed)
    }
}
