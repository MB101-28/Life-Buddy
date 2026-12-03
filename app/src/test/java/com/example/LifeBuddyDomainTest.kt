package com.example

import com.example.ai.CupFrameSample
import com.example.ai.DuplicateMatchType
import com.example.ai.HomeNextStepPriority
import com.example.ai.OfflineBuddyIntelligence
import com.example.ai.WaterClipFingerprint
import com.example.ai.WaterVideoFingerprintEngine
import com.example.background.AlarmScheduler
import com.example.data.ConnectivityTier
import com.example.data.LocalPreferencesStore
import com.example.gl3d.GlCozyModels
import com.example.gl3d.GlMath
import com.example.gl3d.GlMesh
import com.example.gl3d.GlMeshLibrary
import com.example.gl3d.GlPrimitive
import com.example.model.ACTIVITY_RESET_REQUIRED_SECONDS
import com.example.model.AiGenerated3dProp
import com.example.model.AiSculptedPartSpec
import com.example.model.AgeGroup
import com.example.model.BEDTIME_WARNING_MINUTES_BEFORE
import com.example.model.BuddyRewardItem
import com.example.model.CozyRoomState
import com.example.model.DEFAULT_STARTER_RUG_ID
import com.example.model.DailyHabitLog
import com.example.model.DailyScreenTimeState
import com.example.model.HABIT_CLOCK_TAMPER_COOLDOWN_MS
import com.example.model.HabitIntegrityState
import com.example.model.HabitLockdownConfig
import com.example.model.HabitLockdownState
import com.example.model.MAX_DAILY_QUICK_CLAIMS_PER_HABIT
import com.example.model.MAX_DAILY_SCREEN_TIME_MINUTES
import com.example.model.Mascot3dMaterialFinish
import com.example.model.Mascot3dQualityTier
import com.example.model.MascotAccessory
import com.example.model.MascotBondState
import com.example.model.MascotConfig
import com.example.model.resolveMascot3dQualityTier
import com.example.model.MascotExpression
import com.example.model.MascotHabitat
import com.example.model.MascotInventory
import com.example.model.MascotMood
import com.example.model.MascotOutfit
import com.example.model.MascotPalette
import com.example.model.MascotPetPal
import com.example.model.MascotRoomDecor
import com.example.model.MascotRoomEffect
import com.example.model.MascotSpecies
import com.example.model.MascotTreat
import com.example.model.MuscleGroup
import com.example.model.QUICK_WATER_COOLDOWN_MS
import com.example.model.QuickHabitKind
import com.example.model.RoomFurnitureCategory
import com.example.model.RoomFurnitureItem
import com.example.model.ScheduleItem
import com.example.model.ScheduleType
import com.example.model.ScreenResetActivity
import com.example.model.SleepAmbientTrack
import com.example.model.SleepLockAnchor
import com.example.model.SleepLockConfig
import com.example.model.SleepTimerOption
import com.example.model.StarRewardsState
import com.example.model.StoryVoiceCadence
import com.example.model.StreakState
import com.example.model.TamperEvent
import com.example.model.TamperEventType
import com.example.model.WidgetCornerStyle
import com.example.model.WidgetSnapshotData
import com.example.model.WidgetStyleConfig
import com.example.model.WidgetThemePreset
import com.example.model.applyMascotPet
import com.example.model.applyMascotTreat
import com.example.model.applyStarEarn
import com.example.model.applyStarRedeem
import com.example.model.beginnerMuscleCatalog
import com.example.model.bringPlacedFurnitureToFront
import com.example.model.buildWeeklyStickerDays
import com.example.model.evaluateHabitClockIntegrity
import com.example.model.evaluateQuickHabitClaim
import com.example.model.formatShortCooldown
import com.example.model.remainingQuickCooldownMillis
import com.example.model.builtInBedtimeStories
import com.example.model.buyOrPlaceRoomFurniture
import com.example.model.calculateSleepWindow
import com.example.model.claimDailyQuestReward
import com.example.model.computeNextBedtimeWarningMillis
import com.example.model.computeNextSleepLockStartMillis
import com.example.model.computeWeeklyWellnessReport
import com.example.model.evaluateBedtimeWarningWindow
import com.example.model.evaluateDailyStreakRollover
import com.example.model.evaluateMissedCheckInLockdown
import com.example.model.evaluateSleepLockSecure
import com.example.model.evaluateSleepLockWindow
import com.example.model.formatCountdownHms
import com.example.model.formatMinutesAsHoursAndMinutes
import com.example.model.generateDailyQuests
import com.example.model.isValidEmailFormat
import com.example.model.mergeCozyRoomCatalog
import com.example.model.movePlacedRoomFurniture
import com.example.model.offlineStarterRoomCatalog
import com.example.model.onlineCloudRoomCatalogDefaults
import com.example.model.personalizeStoryText
import com.example.model.purchaseAndEquipAccessory
import com.example.model.purchaseAndEquipHabitat
import com.example.model.purchaseAndEquipOutfit
import com.example.model.purchaseAndEquipPetPal
import com.example.model.purchaseAndEquipRoomDecor
import com.example.model.purchaseAndEquipRoomEffect
import com.example.model.purchaseFreezeShield
import com.example.model.recordStreakGoalMet
import com.example.model.refreshDailyTreatTokensIfNeeded
import com.example.model.stowPlacedFurniture
import com.example.model.syncDailyQuestsProgress
import com.example.model.togglePlacedFurnitureFlip
import com.example.model.verifyLockdownPasscode
import com.example.viewmodel.BuddyAiViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class LifeBuddyDomainTest {

    @Test
    fun `calculateSleepWindow warns when 11 PM to 6 AM is only 7 hours`() {
        val info = calculateSleepWindow(
            bedtimeMinutes = 23 * 60,
            wakeMinutes = 6 * 60,
            ageGroup = AgeGroup.AGE_9_11
        )
        assertEquals(7.0f, info.durationHours, 0.01f)
        assertFalse(info.isSufficient)
        assertTrue(info.advisoryMessage.contains("Heads up"))
    }

    @Test
    fun `calculateSleepWindow marks 9 PM to 6_30 AM as sufficient`() {
        val info = calculateSleepWindow(
            bedtimeMinutes = 21 * 60,
            wakeMinutes = 6 * 60 + 30,
            ageGroup = AgeGroup.AGE_9_11
        )
        assertEquals(9.5f, info.durationHours, 0.01f)
        assertTrue(info.isSufficient)
        assertTrue(info.advisoryMessage.contains("Great!"))
    }

    @Test
    fun `computeNextTriggerMillis picks same day if future else next enabled weekday`() {
        val nowCal = Calendar.getInstance().apply {
            set(2026, Calendar.MAY, 4, 8, 30, 0) // Monday 8:30 AM
            set(Calendar.MILLISECOND, 0)
        }
        val water10am = ScheduleItem(
            id = "water_10",
            type = ScheduleType.HYDRATION.name,
            hour = 10L,
            minute = 0L,
            weekdays = listOf(1L, 2L, 3L, 4L, 5L, 6L, 7L),
            enabled = true
        )
        val triggerSameDay = AlarmScheduler.computeNextTriggerMillis(water10am, nowCal.timeInMillis)
        assertNotNull(triggerSameDay)
        val resultCal = Calendar.getInstance().apply { timeInMillis = triggerSameDay!! }
        assertEquals(Calendar.MAY, resultCal.get(Calendar.MONTH))
        assertEquals(4, resultCal.get(Calendar.DAY_OF_MONTH))
        assertEquals(10, resultCal.get(Calendar.HOUR_OF_DAY))

        val laterCal = Calendar.getInstance().apply {
            set(2026, Calendar.MAY, 4, 11, 0, 0) // Monday 11:00 AM
            set(Calendar.MILLISECOND, 0)
        }
        val triggerNextDay = AlarmScheduler.computeNextTriggerMillis(water10am, laterCal.timeInMillis)
        assertNotNull(triggerNextDay)
        val nextDayCal = Calendar.getInstance().apply { timeInMillis = triggerNextDay!! }
        assertEquals(5, nextDayCal.get(Calendar.DAY_OF_MONTH))
    }

    @Test
    fun `disabled schedule returns null trigger`() {
        val paused = ScheduleItem(id = "p", enabled = false)
        assertNull(AlarmScheduler.computeNextTriggerMillis(paused))
    }

    @Test
    fun `guardian pin hashing is deterministic and distinct`() {
        val h1 = LocalPreferencesStore.hashPin("1234")
        val h2 = LocalPreferencesStore.hashPin("1234")
        val h3 = LocalPreferencesStore.hashPin("4321")
        assertEquals(h1, h2)
        assertNotEquals(h1, h3)
    }

    @Test
    fun `beginner muscle catalog covers abdomen back arms legs and full body safely`() {
        MuscleGroup.entries.forEach { group ->
            val items = beginnerMuscleCatalog.filter { it.muscleGroup == group }
            assertTrue("Expected exercises for ${group.name}", items.size >= 3)
            items.forEach { ex ->
                assertTrue(ex.name.isNotBlank())
                assertTrue(ex.howTo.isNotBlank())
                assertTrue(ex.beginnerTip.isNotBlank())
                val combined = "${ex.name} ${ex.howTo} ${ex.beginnerTip}".lowercase()
                assertFalse(combined.contains("calorie"))
                assertFalse(combined.contains("diet"))
                assertFalse(combined.contains("weight loss"))
            }
        }
    }

    @Test
    fun `tree buddy passcode accepts earned water code or guardian pin and rejects invalid input`() {
        val guardianHash = LocalPreferencesStore.hashPin("1234")
        assertTrue(LocalPreferencesStore.isPasscodeAccepted("7391", "7391", guardianHash))
        assertTrue(LocalPreferencesStore.isPasscodeAccepted(" 1234 ", "7391", guardianHash))
        assertFalse(LocalPreferencesStore.isPasscodeAccepted("9999", "7391", guardianHash))
        assertFalse(LocalPreferencesStore.isPasscodeAccepted("739", "7391", guardianHash))
        assertFalse(LocalPreferencesStore.isPasscodeAccepted("abcd", null, guardianHash))
        assertFalse(LocalPreferencesStore.isPasscodeAccepted("7391", null, guardianHash))
    }

    @Test
    fun `water video verification requires both full glass start and empty glass finish`() {
        val passed = BuddyAiViewModel.evaluateWaterVerification(
            startedFull = true,
            finishedEmpty = true,
            modelVerifiedFlag = true,
            rawFeedback = "Great sip! 💧"
        )
        assertTrue(passed.verifiedFullGlass)

        val halfCup = BuddyAiViewModel.evaluateWaterVerification(
            startedFull = false,
            finishedEmpty = true,
            modelVerifiedFlag = true,
            rawFeedback = ""
        )
        assertFalse(halfCup.verifiedFullGlass)
        assertTrue(halfCup.feedback.isNotBlank())

        val unfinished = BuddyAiViewModel.evaluateWaterVerification(
            startedFull = true,
            finishedEmpty = false,
            modelVerifiedFlag = true,
            rawFeedback = "Almost finished!"
        )
        assertFalse(unfinished.verifiedFullGlass)
    }

    @Test
    fun `screen time limit never exceeds 5 hours and formats clearly`() {
        assertEquals(300, MAX_DAILY_SCREEN_TIME_MINUTES)
        assertEquals(600, ACTIVITY_RESET_REQUIRED_SECONDS)
        assertEquals(300, LocalPreferencesStore.clampScreenTimeLimit(450))
        assertEquals(30, LocalPreferencesStore.clampScreenTimeLimit(5))
        assertEquals(180, LocalPreferencesStore.clampScreenTimeLimit(180))

        val underLimit = DailyScreenTimeState(
            dateKey = "2026-11-29",
            usedMinutes = 90,
            dailyLimitMinutes = 400
        )
        assertEquals(300, underLimit.clampedLimitMinutes)
        assertEquals(210, underLimit.remainingMinutes)
        assertFalse(underLimit.isLimitReached)
        assertEquals("1h 30m", formatMinutesAsHoursAndMinutes(90))
        assertEquals("5h 00m", formatMinutesAsHoursAndMinutes(300))

        val atLimit = DailyScreenTimeState(
            dateKey = "2026-11-29",
            usedMinutes = 300,
            dailyLimitMinutes = 300
        )
        assertTrue(atLimit.isLimitReached)
        assertEquals(0, atLimit.remainingMinutes)
    }

    @Test
    fun `activity video verification requires activity detected and matching chosen activity`() {
        val ok = BuddyAiViewModel.evaluateActivityVerification(
            activityDetected = true,
            matchesActivity = true,
            modelVerifiedFlag = true,
            rawFeedback = "Awesome stretching!"
        )
        assertTrue(ok.verifiedActivity)

        val mismatch = BuddyAiViewModel.evaluateActivityVerification(
            activityDetected = true,
            matchesActivity = false,
            modelVerifiedFlag = true,
            rawFeedback = ""
        )
        assertFalse(mismatch.verifiedActivity)
        assertTrue(mismatch.feedback.isNotBlank())
    }

    @Test
    fun `mascot customization enums fall back safely and support guest defaults`() {
        assertEquals(MascotSpecies.SPROUT_TREE, MascotSpecies.fromRaw("UNKNOWN"))
        assertEquals(MascotPalette.FOREST_MINT, MascotPalette.fromRaw(null))
        assertEquals(MascotExpression.HAPPY_GRIN, MascotExpression.fromRaw("BAD"))
        assertEquals(MascotAccessory.LEAF_CROWN, MascotAccessory.fromRaw("BAD"))
        assertEquals(MascotHabitat.SUNNY_MEADOW, MascotHabitat.fromRaw("BAD"))

        val defaultMascot = MascotConfig()
        assertTrue(defaultMascot.name.isNotBlank())
        assertTrue(defaultMascot.latestUpdate.isNotBlank())

        val guestProfile = LocalPreferencesStore.defaultProfile(LocalPreferencesStore.GUEST_UID, "Buddy")
        assertEquals(LocalPreferencesStore.GUEST_UID, guestProfile.userId)
        assertTrue(LocalPreferencesStore.defaultSchedules(LocalPreferencesStore.GUEST_UID).isNotEmpty())
        assertTrue(LocalPreferencesStore.defaultRoutines(LocalPreferencesStore.GUEST_UID).isNotEmpty())
    }

    @Test
    fun `offline cup vision verifies full-to-empty lit cup motion and rejects dark or static clips`() {
        val goodFrames = listOf(
            CupFrameSample(
                meanLuma = 140f,
                stdLuma = 30f,
                upperCenterLuma = 165f,
                lowerCenterLuma = 115f,
                centerBlueTint = 0.24f,
                frameGrid = IntArray(64) { 100 }
            ),
            CupFrameSample(
                meanLuma = 145f,
                stdLuma = 32f,
                upperCenterLuma = 152f,
                lowerCenterLuma = 134f,
                centerBlueTint = 0.20f,
                frameGrid = IntArray(64) { 112 }
            ),
            CupFrameSample(
                meanLuma = 148f,
                stdLuma = 29f,
                upperCenterLuma = 146f,
                lowerCenterLuma = 144f,
                centerBlueTint = 0.16f,
                frameGrid = IntArray(64) { 126 }
            )
        )
        val passed = OfflineBuddyIntelligence.evaluateCupFrameMetrics(goodFrames, durationMs = 4_200L)
        assertTrue(passed.verifiedFullGlass)
        assertTrue(passed.startedWithFullGlass)
        assertTrue(passed.finishedUntilEmpty)

        val darkFrames = listOf(
            CupFrameSample(8f, 2f, 8f, 8f, 0f, IntArray(64) { 8 }),
            CupFrameSample(9f, 2f, 9f, 9f, 0f, IntArray(64) { 9 })
        )
        val darkResult = OfflineBuddyIntelligence.evaluateCupFrameMetrics(darkFrames, durationMs = 3_000L)
        assertFalse(darkResult.verifiedFullGlass)

        val tooShort = OfflineBuddyIntelligence.evaluateCupFrameMetrics(goodFrames, durationMs = 500L)
        assertFalse(tooShort.verifiedFullGlass)

        val staticFrames = listOf(goodFrames.first(), goodFrames.first(), goodFrames.first())
        val staticResult = OfflineBuddyIntelligence.evaluateCupFrameMetrics(staticFrames, durationMs = 3_000L)
        assertFalse(staticResult.verifiedFullGlass)
    }

    @Test
    fun `offline activity vision and basic intelligence work cleanly without internet`() {
        val activeFrames = listOf(
            CupFrameSample(130f, 28f, 130f, 130f, 0.1f, IntArray(64) { 90 }),
            CupFrameSample(134f, 29f, 134f, 134f, 0.1f, IntArray(64) { 105 }),
            CupFrameSample(128f, 27f, 128f, 128f, 0.1f, IntArray(64) { 120 })
        )
        val actOk = OfflineBuddyIntelligence.evaluateActivityFrameMetrics(
            samples = activeFrames,
            durationMs = 5_000L,
            activity = ScreenResetActivity.STRETCHING
        )
        assertTrue(actOk.verifiedActivity)

        val waterChat = OfflineBuddyIntelligence.replyOffline(
            userMessage = "Should I drink water from my cup?",
            childName = "Maya",
            waterCount = 2,
            movementCount = 1,
            screenUsedMinutes = 60,
            screenLimitMinutes = 240
        )
        assertTrue(waterChat.contains("Maya"))
        assertTrue(waterChat.contains("2 water break"))

        val muscleTip = OfflineBuddyIntelligence.muscleCoachTipOffline(
            muscleGroup = MuscleGroup.ABDOMEN,
            question = "How long should I hold it?",
            childName = "Maya"
        )
        assertTrue(muscleTip.contains("Maya"))
        assertTrue(muscleTip.contains("Abdomen"))

        val mascotMsg = OfflineBuddyIntelligence.mascotUpdateOffline(
            mascot = MascotConfig(name = "Pip"),
            childName = "Maya",
            waterCount = 3,
            routinesDone = 2,
            routinesTotal = 4,
            screenUsedMinutes = 45,
            screenLimitMinutes = 300
        )
        assertTrue(mascotMsg.contains("Pip"))
        assertTrue(mascotMsg.contains("Maya"))
    }

    @Test
    fun `water video fingerprint catches exact files, re-encoded similar frames, and trimmed clips while allowing fresh clips`() {
        val leftBrightLuma = IntArray(72) { idx ->
            val x = idx % 9
            val y = idx / 9
            (220 - x * 18 - y * 4).coerceIn(0, 255)
        }
        val rightBrightLuma = IntArray(72) { idx ->
            val x = idx % 9
            val y = idx / 9
            (40 + x * 20 + y * 5).coerceIn(0, 255)
        }
        val alternatingLuma = IntArray(72) { idx ->
            if ((idx % 9) % 2 == 0) 200 else 60
        }
        val checkerboardLuma = IntArray(72) { idx ->
            if (((idx % 9) + (idx / 9)) % 2 == 0) 210 else 45
        }

        val h1 = WaterVideoFingerprintEngine.longToHex(WaterVideoFingerprintEngine.computeDHashFrom9x8Luma(leftBrightLuma))
        val h2 = WaterVideoFingerprintEngine.longToHex(WaterVideoFingerprintEngine.computeDHashFrom9x8Luma(rightBrightLuma))
        val h3 = WaterVideoFingerprintEngine.longToHex(WaterVideoFingerprintEngine.computeDHashFrom9x8Luma(alternatingLuma))
        val h4 = WaterVideoFingerprintEngine.longToHex(WaterVideoFingerprintEngine.computeDHashFrom9x8Luma(checkerboardLuma))

        val original = WaterClipFingerprint(
            sha256 = WaterVideoFingerprintEngine.sha256Hex("clip-one".toByteArray()),
            frameHashes = listOf(h1, h1, h2, h2, h3, h3),
            durationMs = 6_000L,
            recordedAtMillis = 1_700_000_000_000L
        )

        // 1. Exact file match
        val exact = WaterVideoFingerprintEngine.findDuplicateClip(original, listOf(original))
        assertTrue(exact.isDuplicate)
        assertEquals(DuplicateMatchType.EXACT_FILE, exact.matchType)

        // 2. Re-encoded copy (new SHA-256, identical/nearly identical frame dHashes)
        val reencoded = original.copy(sha256 = WaterVideoFingerprintEngine.sha256Hex("clip-one-reencoded".toByteArray()))
        val visual = WaterVideoFingerprintEngine.findDuplicateClip(reencoded, listOf(original))
        assertTrue(visual.isDuplicate)
        assertEquals(DuplicateMatchType.VISUAL_SIMILARITY, visual.matchType)
        assertTrue(visual.similarityScore >= 0.9f)

        // 3. Slightly trimmed copy (shifted frame sequence)
        val trimmed = WaterClipFingerprint(
            sha256 = WaterVideoFingerprintEngine.sha256Hex("clip-one-trimmed".toByteArray()),
            frameHashes = listOf(h1, h2, h2, h3, h3, h4),
            durationMs = 5_000L
        )
        val shifted = WaterVideoFingerprintEngine.findDuplicateClip(trimmed, listOf(original))
        assertTrue(shifted.isDuplicate)
        assertEquals(DuplicateMatchType.VISUAL_SIMILARITY, shifted.matchType)

        // 4. Completely fresh new clip (different SHA-256 and reversed visual structure)
        val freshClip = WaterClipFingerprint(
            sha256 = WaterVideoFingerprintEngine.sha256Hex("brand-new-glass".toByteArray()),
            frameHashes = listOf(h2, h4, h1, h4, h2, h1),
            durationMs = 6_500L
        )
        val freshResult = WaterVideoFingerprintEngine.findDuplicateClip(freshClip, listOf(original))
        assertFalse(freshResult.isDuplicate)
        assertEquals(DuplicateMatchType.NONE, freshResult.matchType)

        // 5. Fingerprint JSON vault round-trip & friendly messages
        val encoded = LocalPreferencesStore.encodeWaterClipFingerprintsJson(listOf(original))
        val decoded = LocalPreferencesStore.decodeWaterClipFingerprintsJson(encoded)
        assertEquals(1, decoded.size)
        assertEquals(original.sha256, decoded.first().sha256)
        assertEquals(original.frameHashes, decoded.first().frameHashes)

        assertTrue(BuddyAiViewModel.friendlyDuplicateMessage(DuplicateMatchType.EXACT_FILE).contains("💧"))
        assertTrue(BuddyAiViewModel.friendlyDuplicateMessage(DuplicateMatchType.VISUAL_SIMILARITY).contains("🥤"))
    }

    @Test
    fun `four-panel storyboard indices and AI mascot prompt helpers behave deterministically`() {
        assertEquals(emptyList<Int>(), WaterVideoFingerprintEngine.pickFourPanelIndices(0))
        assertEquals(listOf(0, 1, 2), WaterVideoFingerprintEngine.pickFourPanelIndices(3))
        assertEquals(listOf(0, 2, 4, 5), WaterVideoFingerprintEngine.pickFourPanelIndices(6))

        val mascot = MascotConfig(
            name = "Bramble",
            species = MascotSpecies.DEWDROP_FOX,
            accessory = MascotAccessory.WIZARD_HAT,
            habitat = MascotHabitat.STARRY_CAMP,
            customImagePath = "/data/user/0/custom_mascot_1.png",
            useCustomImage = true
        )
        assertEquals("/data/user/0/custom_mascot_1.png", mascot.customImagePath)
        assertTrue(mascot.useCustomImage)

        val photoPrompt = BuddyAiViewModel.buildMascotGenerationPrompt(
            mascot = mascot,
            stylePrompt = "Watercolor Storybook",
            hasReferencePhoto = true
        )
        assertTrue(photoPrompt.contains("Bramble"))
        assertTrue(photoPrompt.contains("Watercolor Storybook"))
        assertTrue(photoPrompt.contains("inspiration photo"))

        val textOnlyPrompt = BuddyAiViewModel.buildMascotGenerationPrompt(
            mascot = mascot,
            stylePrompt = "",
            hasReferencePhoto = false
        )
        assertTrue(textOnlyPrompt.contains("Cozy 3D storybook buddy"))
        assertFalse(textOnlyPrompt.contains("attached inspiration photo"))
    }

    @Test
    fun `offline cup photo metrics and home next step priority behave reliably`() {
        val clearCupPhoto = CupFrameSample(
            meanLuma = 148f,
            stdLuma = 26f,
            upperCenterLuma = 162f,
            lowerCenterLuma = 128f,
            centerBlueTint = 0.22f,
            frameGrid = IntArray(64) { 120 }
        )
        val okPhoto = OfflineBuddyIntelligence.evaluateCupPhotoMetrics(clearCupPhoto)
        assertTrue(okPhoto.verifiedFullGlass)

        val darkPhoto = CupFrameSample(10f, 3f, 10f, 10f, 0f, IntArray(64) { 10 })
        assertFalse(OfflineBuddyIntelligence.evaluateCupPhotoMetrics(darkPhoto).verifiedFullGlass)

        assertEquals(
            HomeNextStepPriority.TREE_BUDDY_WATER,
            OfflineBuddyIntelligence.pickHomeNextStepPriority(
                treeBuddyPending = true,
                isScreenLimitReached = true,
                waterCount = 0,
                routinesDone = 0,
                routinesTotal = 3,
                hourOfDay = 21
            )
        )
        assertEquals(
            HomeNextStepPriority.SCREEN_LIMIT_RESET,
            OfflineBuddyIntelligence.pickHomeNextStepPriority(
                treeBuddyPending = false,
                isScreenLimitReached = true,
                waterCount = 0,
                routinesDone = 0,
                routinesTotal = 3,
                hourOfDay = 15
            )
        )
        assertEquals(
            HomeNextStepPriority.BEDTIME_WINDDOWN,
            OfflineBuddyIntelligence.pickHomeNextStepPriority(
                treeBuddyPending = false,
                isScreenLimitReached = false,
                waterCount = 2,
                routinesDone = 1,
                routinesTotal = 3,
                hourOfDay = 21
            )
        )
        assertEquals(
            HomeNextStepPriority.MORNING_ROUTINES,
            OfflineBuddyIntelligence.pickHomeNextStepPriority(
                treeBuddyPending = false,
                isScreenLimitReached = false,
                waterCount = 1,
                routinesDone = 1,
                routinesTotal = 3,
                hourOfDay = 9
            )
        )
    }

    @Test
    fun `sleep lock activates at 11 PM spans midnight and auto-unlocks after 9 hours`() {
        val defaultConfig = SleepLockConfig() // 23:00 for 9h -> 08:00
        assertEquals("11:00 PM", defaultConfig.formattedStartTime())
        assertEquals("8:00 AM", defaultConfig.formattedUnlockTime())
        assertEquals("09:00:00", formatCountdownHms(9L * 3_600_000L))
        assertEquals("00:05:09", formatCountdownHms(309_000L))

        fun timeAt(day: Int, hour: Int, minute: Int): Long = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, day, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        // 10:59 PM -> Not locked yet
        val beforeLock = evaluateSleepLockWindow(defaultConfig, timeAt(10, 22, 59))
        assertFalse(beforeLock.isLocked)

        // 11:00 PM -> Locked with 9h remaining
        val lockStart = evaluateSleepLockWindow(defaultConfig, timeAt(10, 23, 0))
        assertTrue(lockStart.isLocked)
        assertEquals(9L * 3_600_000L, lockStart.remainingMillis)

        // 2:30 AM next morning -> Still locked with 5h30m remaining
        val overnight = evaluateSleepLockWindow(defaultConfig, timeAt(11, 2, 30))
        assertTrue(overnight.isLocked)
        assertEquals((5L * 60L + 30L) * 60_000L, overnight.remainingMillis)

        // 8:00 AM -> Auto-unlocked after 9 hours!
        val autoUnlock = evaluateSleepLockWindow(defaultConfig, timeAt(11, 8, 0))
        assertFalse(autoUnlock.isLocked)
        assertEquals(0L, autoUnlock.remainingMillis)
    }

    @Test
    fun `sleep lock parent PIN override unlocks tonight only and resumes next night at 11 PM`() {
        fun timeAt(day: Int, hour: Int, minute: Int): Long = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, day, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val activeNight = evaluateSleepLockWindow(SleepLockConfig(), timeAt(10, 23, 15))
        assertTrue(activeNight.isLocked)

        // Parent unlocks early -> override until activeWindowEndMillis (8:00 AM Nov 11)
        val overriddenConfig = SleepLockConfig(overrideUntilMillis = activeNight.activeWindowEndMillis)
        val atMidnight = evaluateSleepLockWindow(overriddenConfig, timeAt(11, 0, 30))
        assertFalse(atMidnight.isLocked)
        assertTrue(atMidnight.isOverriddenTonight)

        // Next night at 11:00 PM Nov 11 -> Locks again automatically!
        val nextNight = evaluateSleepLockWindow(overriddenConfig, timeAt(11, 23, 0))
        assertTrue(nextNight.isLocked)
        assertFalse(nextNight.isOverriddenTonight)

        // Disabled config never locks and produces null trigger
        val disabled = SleepLockConfig(enabled = false)
        assertFalse(evaluateSleepLockWindow(disabled, timeAt(10, 23, 30)).isLocked)
        assertNull(computeNextSleepLockStartMillis(disabled, timeAt(10, 20, 0)))

        // Custom parent schedule (10:30 PM for 10h -> 8:30 AM)
        val custom = SleepLockConfig(enabled = true, startHour = 22, startMinute = 30, durationHours = 10)
        assertEquals("10:30 PM", custom.formattedStartTime())
        assertEquals("8:30 AM", custom.formattedUnlockTime())
        assertTrue(evaluateSleepLockWindow(custom, timeAt(10, 22, 45)).isLocked)
        assertFalse(evaluateSleepLockWindow(custom, timeAt(11, 8, 30)).isLocked)
    }

    @Test
    fun `sleep lock resists forward backward and reboot phone clock cheating`() {
        fun timeAt(day: Int, hour: Int, minute: Int): Long = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, day, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val config = SleepLockConfig() // 11 PM for 9 hours

        // 1. Lock activates normally at 11:00 PM (elapsedRealtime = 100s)
        val atLockStart = evaluateSleepLockSecure(
            config = config,
            anchor = SleepLockAnchor(),
            nowWallMillis = timeAt(10, 23, 0),
            nowElapsedMs = 100_000L,
            isAutoTimeEnabled = true
        )
        assertTrue(atLockStart.status.isLocked)
        assertFalse(atLockStart.status.isTamperLocked)
        assertEquals(9L * 3_600_000L, atLockStart.status.remainingMillis)

        // 2. Child waits 5 real minutes and manually sets phone clock ahead to 9:30 AM next day!
        val afterCheatForward = evaluateSleepLockSecure(
            config = config,
            anchor = atLockStart.updatedAnchor,
            nowWallMillis = timeAt(11, 9, 30),
            nowElapsedMs = 100_000L + 5 * 60_000L,
            isAutoTimeEnabled = false
        )
        assertTrue(afterCheatForward.status.isLocked)
        assertTrue(afterCheatForward.status.isTamperLocked)
        // Monotonic countdown MUST still show 8h 55m remaining (not 00:00:00!)
        assertEquals((8L * 60L + 55L) * 60_000L, afterCheatForward.status.remainingMillis)

        // 3. Before 11 PM (at 10:50 PM), child disables auto-time and rolls clock back to 2:00 PM
        val normalDay = evaluateSleepLockSecure(
            config = config,
            anchor = SleepLockAnchor(),
            nowWallMillis = timeAt(10, 22, 50),
            nowElapsedMs = 500_000L,
            isAutoTimeEnabled = true
        )
        assertFalse(normalDay.status.isLocked)

        val rolledBack = evaluateSleepLockSecure(
            config = config,
            anchor = normalDay.updatedAnchor,
            nowWallMillis = timeAt(10, 14, 0),
            nowElapsedMs = 510_000L,
            isAutoTimeEnabled = false
        )
        assertTrue(rolledBack.status.isLocked)
        assertTrue(rolledBack.status.isTamperLocked)

        // 4. Child reboots while locked with Automatic Date & Time disabled
        val rebootManual = evaluateSleepLockSecure(
            config = config,
            anchor = atLockStart.updatedAnchor,
            nowWallMillis = timeAt(11, 9, 0),
            nowElapsedMs = 15_000L, // elapsedRealtime reset on reboot
            isAutoTimeEnabled = false
        )
        assertTrue(rebootManual.status.isLocked)
        assertTrue(rebootManual.status.isTamperLocked)

        // 5. Genuine 9 hours pass without tampering -> unlocks cleanly!
        val genuineMorning = evaluateSleepLockSecure(
            config = config,
            anchor = atLockStart.updatedAnchor,
            nowWallMillis = timeAt(11, 8, 0),
            nowElapsedMs = 100_000L + 9L * 3_600_000L,
            isAutoTimeEnabled = true
        )
        assertFalse(genuineMorning.status.isLocked)
        assertFalse(genuineMorning.status.isTamperLocked)
    }

    @Test
    fun `30-minute bedtime warning triggers dynamically before sleep lock and respects overrides`() {
        assertEquals(30, BEDTIME_WARNING_MINUTES_BEFORE)
        fun timeAt(day: Int, hour: Int, minute: Int): Long = Calendar.getInstance().apply {
            set(2026, Calendar.NOVEMBER, day, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val defaultConfig = SleepLockConfig() // 11:00 PM lock -> warning 10:30 PM..11:00 PM

        // 10:25 PM -> Not in warning window yet
        assertFalse(evaluateBedtimeWarningWindow(defaultConfig, timeAt(10, 22, 25)).isActive)

        // 10:35 PM -> Warning active with 25 minutes remaining!
        val activeWarn = evaluateBedtimeWarningWindow(defaultConfig, timeAt(10, 22, 35))
        assertTrue(activeWarn.isActive)
        assertEquals(25, activeWarn.minutesRemaining)
        assertEquals("11:00 PM", activeWarn.lockStartFormatted)

        // 11:00 PM -> Already in Sleep Lock, warning window ends
        assertFalse(evaluateBedtimeWarningWindow(defaultConfig, timeAt(10, 23, 0)).isActive)

        // Next warning schedule moves dynamically with custom start time (10:15 PM -> 9:45 PM)
        val customConfig = SleepLockConfig(enabled = true, startHour = 22, startMinute = 15)
        val nextWarn = computeNextBedtimeWarningMillis(customConfig, timeAt(10, 20, 0))
        assertNotNull(nextWarn)
        val warnCal = Calendar.getInstance().apply { timeInMillis = nextWarn!! }
        assertEquals(21, warnCal.get(Calendar.HOUR_OF_DAY))
        assertEquals(45, warnCal.get(Calendar.MINUTE))

        // Disabled config produces inactive warning and null next trigger
        val disabled = SleepLockConfig(enabled = false)
        assertFalse(evaluateBedtimeWarningWindow(disabled, timeAt(10, 22, 40)).isActive)
        assertNull(computeNextBedtimeWarningMillis(disabled, timeAt(10, 20, 0)))
    }

    @Test
    fun `buddy star rewards earn redeem and parent weekly report work accurately`() {
        val initial = StarRewardsState()
        val afterWater = applyStarEarn(initial, "Water Check-In", "💧", 10, nowMillis = 1_000_000L)
        val afterReset = applyStarEarn(afterWater, "Screen Break Reset", "🏃", 20, nowMillis = 1_001_000L)
        assertEquals(30, afterReset.starBalance)
        assertEquals(30, afterReset.totalStarsEarned)
        assertEquals(2, afterReset.history.size)

        val affordable = BuddyRewardItem(id = "r1", title = "Story Pick", emoji = "📖", costStars = 30)
        val tooExpensive = BuddyRewardItem(id = "r2", title = "Park Trip", emoji = "🧺", costStars = 100)
        val disabled = BuddyRewardItem(id = "r3", title = "Paused", emoji = "⏸️", costStars = 10, enabled = false)

        val (unchanged1, okExpensive) = applyStarRedeem(afterReset, tooExpensive, nowMillis = 1_002_000L)
        assertFalse(okExpensive)
        assertEquals(30, unchanged1.starBalance)

        val (unchanged2, okDisabled) = applyStarRedeem(afterReset, disabled, nowMillis = 1_002_000L)
        assertFalse(okDisabled)
        assertEquals(30, unchanged2.starBalance)

        val (afterRedeem, okRedeem) = applyStarRedeem(afterReset, affordable, nowMillis = 1_003_000L)
        assertTrue(okRedeem)
        assertEquals(0, afterRedeem.starBalance)
        assertEquals(30, afterRedeem.totalStarsEarned)
        assertTrue(afterRedeem.history.first().deltaStars == -30)

        val now = 2_000_000_000L
        val report = computeWeeklyWellnessReport(
            logs = listOf(
                DailyHabitLog(dateKey = "2026-11-30", waterCompletedCount = 4, movementCount = 2, morningRoutineDone = true, bedtimeRoutineDone = true),
                DailyHabitLog(dateKey = "2026-11-29", waterCompletedCount = 3, movementCount = 1, morningRoutineDone = false, bedtimeRoutineDone = true)
            ),
            routinesCompletedToday = 2,
            starHistory = applyStarEarn(StarRewardsState(), "Water", "💧", 25, nowMillis = now - 60_000L).history,
            tamperEvents = listOf(
                TamperEvent("t1", TamperEventType.CLOCK_JUMP, "Clock jumped", now - 120_000L),
                TamperEvent("t_old", TamperEventType.DUPLICATE_VIDEO, "Old alert", now - 10L * 86_400_000L)
            ),
            nowMillis = now
        )
        assertEquals(2, report.daysLogged)
        assertEquals(7, report.totalWaterGlasses)
        assertEquals(3, report.totalMovementBreaks)
        assertEquals(5, report.totalRoutinesDone)
        assertEquals(2, report.sleepNightsCompleted)
        assertEquals(25, report.starsEarnedThisWeek)
        assertEquals(1, report.tamperAlertCount)
    }

    @Test
    fun `sleep audio catalog and home widget presets fall back safely`() {
        assertEquals(SleepAmbientTrack.SOFT_RAIN, SleepAmbientTrack.fromRaw("UNKNOWN"))
        assertTrue(SleepTimerOption.MIN_30.minutes == 30)
        assertTrue(builtInBedtimeStories.size >= 4)
        builtInBedtimeStories.forEach { story ->
            assertTrue(story.title.isNotBlank())
            assertTrue(story.paragraphs.size >= 3)
        }

        assertEquals(WidgetThemePreset.FOREST_GLADE, WidgetThemePreset.fromRaw("BAD"))
        assertEquals(WidgetCornerStyle.PILL, WidgetCornerStyle.fromRaw("BAD"))
        val defaults = WidgetStyleConfig()
        assertTrue(defaults.showWater && defaults.showStars && defaults.showSleepStatus && defaults.showNextAlarm)
    }

    @Test
    fun `streaks protect missed days with freeze shields and grant 7-day milestone shield`() {
        val initial = StreakState(
            currentStreakDays = 4,
            longestStreakDays = 4,
            lastCompletedDateKey = "2026-11-28",
            lastEvaluatedDateKey = "2026-11-29",
            freezeShieldCount = 1
        )
        // Child missed 2026-11-29, rolled over on 2026-11-30 -> Freeze shield consumes & keeps streak!
        val protected = evaluateDailyStreakRollover(
            state = initial,
            logs = emptyList(),
            todayKey = "2026-11-30",
            yesterdayKey = "2026-11-29"
        )
        assertEquals(4, protected.currentStreakDays)
        assertEquals(0, protected.freezeShieldCount)
        assertEquals("2026-11-29", protected.autoProtectedDateKey)

        // Miss another day with 0 shields -> streak resets gently to 0
        val broken = evaluateDailyStreakRollover(
            state = protected,
            logs = emptyList(),
            todayKey = "2026-12-02",
            yesterdayKey = "2026-12-01"
        )
        assertEquals(0, broken.currentStreakDays)

        // Reaching 7-day milestone grants a free bonus shield
        val daySix = StreakState(currentStreakDays = 6, longestStreakDays = 6, freezeShieldCount = 0)
        val daySeven = recordStreakGoalMet(daySix, "2026-12-09")
        assertEquals(7, daySeven.currentStreakDays)
        assertEquals(1, daySeven.freezeShieldCount)

        // Purchasing a shield costs 40 stars
        val rich = applyStarEarn(StarRewardsState(), "Bonus", "⭐", 50)
        val (afterShieldRewards, afterShieldStreak, bought) = purchaseFreezeShield(rich, broken)
        assertTrue(bought)
        assertEquals(10, afterShieldRewards.starBalance)
        assertEquals(1, afterShieldStreak.freezeShieldCount)
    }

    @Test
    fun `mascot boutique unlocks accessories cozy room decor and habitats with stars`() {
        val rewards = applyStarEarn(StarRewardsState(), "Quest", "🎯", 100)
        val inv = MascotInventory()
        val mascot = MascotConfig()

        val (resAcc, okAcc) = purchaseAndEquipAccessory(MascotAccessory.COOL_SHADES, mascot, inv, rewards)
        assertTrue(okAcc)
        assertEquals(MascotAccessory.COOL_SHADES, resAcc.first.accessory)
        assertTrue(resAcc.second.ownsAccessory(MascotAccessory.COOL_SHADES))
        assertEquals(70, resAcc.third.starBalance)

        val (resDecor, okDecor) = purchaseAndEquipRoomDecor(MascotRoomDecor.FAIRY_LIGHTS, resAcc.first, resAcc.second, resAcc.third)
        assertTrue(okDecor)
        assertEquals(MascotRoomDecor.FAIRY_LIGHTS, resDecor.first.roomDecor)
        assertTrue(resDecor.second.ownsDecor(MascotRoomDecor.FAIRY_LIGHTS))
        assertEquals(50, resDecor.third.starBalance)

        val (resHab, okHab) = purchaseAndEquipHabitat(MascotHabitat.BLOSSOM_GARDEN, resDecor.first, resDecor.second, resDecor.third)
        assertTrue(okHab)
        assertEquals(MascotHabitat.BLOSSOM_GARDEN, resHab.first.habitat)
        assertEquals(5, resHab.third.starBalance)

        // Too expensive after spending down to 5 stars
        val (_, failHat) = purchaseAndEquipAccessory(MascotAccessory.WIZARD_HAT, resHab.first, resHab.second, resHab.third)
        assertFalse(failHat)
    }

    @Test
    fun `daily quests sync live progress and award stars only once when claimed`() {
        val quests = generateDailyQuests("kid_primary", "2026-12-01")
        assertEquals(3, quests.size)

        val synced = syncDailyQuestsProgress(
            quests = quests,
            todayLog = DailyHabitLog(dateKey = "2026-12-01", waterCompletedCount = 3, movementCount = 1),
            routinesDoneToday = 2,
            screenResetsToday = 0
        )
        assertTrue(synced.all { it.canClaim })

        val firstQuest = synced.first()
        val (afterClaim, rewards1, ok1) = claimDailyQuestReward(synced, firstQuest.id, StarRewardsState())
        assertTrue(ok1)
        assertEquals(firstQuest.rewardStars, rewards1.starBalance)

        // Double-claim is blocked
        val (_, rewards2, ok2) = claimDailyQuestReward(afterClaim, firstQuest.id, rewards1)
        assertFalse(ok2)
        assertEquals(firstQuest.rewardStars, rewards2.starBalance)
    }

    @Test
    fun `habit lockdown triggers after threshold misses and verifies 6-digit email passcode`() {
        assertTrue(isValidEmailFormat("parent@example.com"))
        assertFalse(isValidEmailFormat("not-an-email"))

        val config = HabitLockdownConfig(
            enabled = true,
            missedThreshold = 2,
            guardianEmail = "parent@example.com"
        )
        // First miss -> warning only, not locked
        val (miss1, code1) = evaluateMissedCheckInLockdown(
            config = config,
            current = HabitLockdownState(dateKey = "2026-12-01"),
            todayKey = "2026-12-01",
            reason = "Skipped afternoon water"
        )
        assertFalse(miss1.isLocked)
        assertNull(code1)
        assertEquals(1, miss1.missedCountToday)

        // Second miss -> triggers Habit Lockdown and hashes 6-digit passcode
        val (miss2, code2) = evaluateMissedCheckInLockdown(
            config = config,
            current = miss1,
            todayKey = "2026-12-01",
            reason = "Skipped second water check-in",
            generatedCode = "482910"
        )
        assertTrue(miss2.isLocked)
        assertEquals("482910", code2)
        assertEquals(2, miss2.missedCountToday)

        assertTrue(verifyLockdownPasscode("482910", miss2))
        assertFalse(verifyLockdownPasscode("000000", miss2))
        assertFalse(verifyLockdownPasscode("48291", miss2))

        // Disabled config tracks miss count without locking
        val (missDisabled, codeDisabled) = evaluateMissedCheckInLockdown(
            config = config.copy(enabled = false),
            current = HabitLockdownState(dateKey = "2026-12-01", missedCountToday = 1),
            todayKey = "2026-12-01",
            reason = "Skipped"
        )
        assertFalse(missDisabled.isLocked)
        assertNull(codeDisabled)
    }

    @Test
    fun `mascot outfits pet pals and room effects unlock equip free on re-equip and reject low stars`() {
        assertEquals(MascotOutfit.NONE, MascotOutfit.fromRaw("UNKNOWN"))
        assertEquals(MascotPetPal.NONE, MascotPetPal.fromRaw("UNKNOWN"))
        assertEquals(MascotRoomEffect.NONE, MascotRoomEffect.fromRaw("UNKNOWN"))

        val defaultInv = MascotInventory()
        assertTrue(defaultInv.ownsOutfit(MascotOutfit.NONE))
        assertFalse(defaultInv.ownsOutfit(MascotOutfit.COZY_HOODIE))
        assertTrue(defaultInv.ownsPetPal(MascotPetPal.NONE))
        assertFalse(defaultInv.ownsPetPal(MascotPetPal.BABY_DUCKLING))
        assertTrue(defaultInv.ownsRoomEffect(MascotRoomEffect.NONE))
        assertFalse(defaultInv.ownsRoomEffect(MascotRoomEffect.FLOATING_SPARKLES))

        // Start with 90 stars: Cozy Hoodie (25) + Baby Duckling (25) + Floating Sparkles (20) = 70 -> 20 left
        val startRewards = applyStarEarn(StarRewardsState(), "Quests", "⭐", 90)
        val startMascot = MascotConfig()

        val (afterOutfit, okOutfit) = purchaseAndEquipOutfit(
            MascotOutfit.COZY_HOODIE,
            startMascot,
            defaultInv,
            startRewards
        )
        assertTrue(okOutfit)
        assertEquals(MascotOutfit.COZY_HOODIE, afterOutfit.first.outfit)
        assertTrue(afterOutfit.second.ownsOutfit(MascotOutfit.COZY_HOODIE))
        assertEquals(65, afterOutfit.third.starBalance)

        // Switching away and back to an owned outfit costs 0 stars
        val (unequippedOutfit, okUnequip) = purchaseAndEquipOutfit(
            MascotOutfit.NONE,
            afterOutfit.first,
            afterOutfit.second,
            afterOutfit.third
        )
        assertTrue(okUnequip)
        assertEquals(65, unequippedOutfit.third.starBalance)
        val (reEquippedOutfit, okReEquip) = purchaseAndEquipOutfit(
            MascotOutfit.COZY_HOODIE,
            unequippedOutfit.first,
            unequippedOutfit.second,
            unequippedOutfit.third
        )
        assertTrue(okReEquip)
        assertEquals(MascotOutfit.COZY_HOODIE, reEquippedOutfit.first.outfit)
        assertEquals(65, reEquippedOutfit.third.starBalance)

        val (afterPet, okPet) = purchaseAndEquipPetPal(
            MascotPetPal.BABY_DUCKLING,
            reEquippedOutfit.first,
            reEquippedOutfit.second,
            reEquippedOutfit.third
        )
        assertTrue(okPet)
        assertEquals(MascotPetPal.BABY_DUCKLING, afterPet.first.petPal)
        assertTrue(afterPet.second.ownsPetPal(MascotPetPal.BABY_DUCKLING))
        assertEquals(40, afterPet.third.starBalance)

        val (afterEffect, okEffect) = purchaseAndEquipRoomEffect(
            MascotRoomEffect.FLOATING_SPARKLES,
            afterPet.first,
            afterPet.second,
            afterPet.third
        )
        assertTrue(okEffect)
        assertEquals(MascotRoomEffect.FLOATING_SPARKLES, afterEffect.first.roomEffect)
        assertTrue(afterEffect.second.ownsRoomEffect(MascotRoomEffect.FLOATING_SPARKLES))
        assertEquals(20, afterEffect.third.starBalance)

        // Hero Cape costs 35 stars; with 20 remaining it must be rejected cleanly
        val (failedCape, okCape) = purchaseAndEquipOutfit(
            MascotOutfit.HERO_CAPE,
            afterEffect.first,
            afterEffect.second,
            afterEffect.third
        )
        assertFalse(okCape)
        assertEquals(MascotOutfit.COZY_HOODIE, failedCape.first.outfit)
        assertEquals(20, failedCape.third.starBalance)
    }

    @Test
    fun `cozy widget presets and snapshot fields default cleanly`() {
        assertEquals(WidgetThemePreset.PEACH_MALLOW, WidgetThemePreset.fromRaw("PEACH_MALLOW"))
        assertEquals(WidgetThemePreset.PASTEL_BERRY, WidgetThemePreset.fromRaw("PASTEL_BERRY"))
        assertEquals(WidgetThemePreset.WARM_TEAHOUSE, WidgetThemePreset.fromRaw("WARM_TEAHOUSE"))
        assertFalse(WidgetThemePreset.PEACH_MALLOW.isDarkBackground)
        assertFalse(WidgetThemePreset.PASTEL_BERRY.isDarkBackground)
        assertFalse(WidgetThemePreset.WARM_TEAHOUSE.isDarkBackground)

        val style = WidgetStyleConfig()
        assertEquals(WidgetThemePreset.PEACH_MALLOW, style.preset)
        assertTrue(style.cozyStickerEmoji.isNotBlank())
        assertTrue(style.showPetCompanion)

        val snapshot = WidgetSnapshotData(
            childName = "Mia",
            mascotName = "Sprout",
            mascotEmoji = "🌱",
            petPalEmoji = "🐥",
            petPalTitle = "Baby Duckling",
            streakDays = 5
        )
        assertEquals("Mia", snapshot.childName)
        assertEquals("🐥", snapshot.petPalEmoji)
        assertEquals(5, snapshot.streakDays)
    }

    @Test
    fun `mascot petting treat pantry and bond level ups reward stars accurately`() {
        val today = "2026-12-01"
        val tomorrow = "2026-12-02"
        val startBond = MascotBondState(lastTokenRefreshDateKey = today)
        assertEquals(1, startBond.bondLevel)
        assertEquals(2, startBond.freeTreatTokensRemaining)

        // Petting grants +2 Bond XP and includes pet pal name when equipped
        val (afterPet, petStars) = applyMascotPet(
            state = startBond,
            mascotName = "Sprout",
            childName = "Mia",
            petPal = MascotPetPal.BABY_DUCKLING,
            todayKey = today
        )
        assertEquals(2, afterPet.bondXp)
        assertEquals(1, afterPet.totalPets)
        assertEquals(0, petStars)
        assertTrue(afterPet.lastReactionText.contains("Sprout"))

        // Feeding 2 treats uses free tokens (0 stars spent) and reaches Level 2 (>= 15 XP -> +10 bonus stars)
        val rewards = applyStarEarn(StarRewardsState(), "Quests", "⭐", 4)
        val (feed1Res, ok1) = applyMascotTreat(
            treat = MascotTreat.COZY_COCOA, // +8 XP (total 10)
            state = afterPet,
            rewards = rewards,
            mascotName = "Sprout",
            childName = "Mia",
            todayKey = today
        )
        assertTrue(ok1)
        assertEquals(1, feed1Res.first.freeTreatTokensRemaining)
        assertEquals(4, feed1Res.second.starBalance)
        assertEquals(0, feed1Res.third)

        val (feed2Res, ok2) = applyMascotTreat(
            treat = MascotTreat.COZY_COCOA, // +8 XP (total 18 -> Level 2!)
            state = feed1Res.first,
            rewards = feed1Res.second,
            mascotName = "Sprout",
            childName = "Mia",
            todayKey = today
        )
        assertTrue(ok2)
        assertEquals(0, feed2Res.first.freeTreatTokensRemaining)
        assertEquals(2, feed2Res.first.bondLevel)
        assertEquals(10, feed2Res.third)
        assertEquals(4, feed2Res.second.starBalance)

        // With 0 free tokens and only 4 stars, Dewdrop Berry (cost 5) must be rejected
        val (_, ok3) = applyMascotTreat(
            treat = MascotTreat.DEWDROP_BERRY,
            state = feed2Res.first,
            rewards = feed2Res.second,
            mascotName = "Sprout",
            childName = "Mia",
            todayKey = today
        )
        assertFalse(ok3)

        // Next day refreshes the 2 daily free treat tokens
        val nextDayBond = refreshDailyTreatTokensIfNeeded(feed2Res.first, tomorrow)
        assertEquals(2, nextDayBond.freeTreatTokensRemaining)
        assertEquals(tomorrow, nextDayBond.lastTokenRefreshDateKey)
    }

    @Test
    fun `weekly sticker calendar and personalized bedtime story theater behave accurately`() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 1, 18, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val logs = listOf(
            DailyHabitLog(
                dateKey = "2026-12-01",
                waterCompletedCount = 3,
                movementCount = 2,
                morningRoutineDone = true,
                bedtimeRoutineDone = true
            ),
            DailyHabitLog(
                dateKey = "2026-11-30",
                waterCompletedCount = 2,
                movementCount = 0,
                morningRoutineDone = true,
                bedtimeRoutineDone = false
            )
        )
        val stickerDays = buildWeeklyStickerDays(logs = logs, todayMillis = cal.timeInMillis)
        assertEquals(7, stickerDays.size)
        val todayStickers = stickerDays.last()
        assertTrue(todayStickers.isToday)
        assertTrue(todayStickers.isFullCozyDay)
        assertEquals(4, todayStickers.cozyScore)
        assertTrue("🌟" in todayStickers.stickers)

        val yesterdayStickers = stickerDays[5]
        assertFalse(yesterdayStickers.isFullCozyDay)
        assertEquals(2, yesterdayStickers.cozyScore)
        assertEquals(listOf("💧", "☀️"), yesterdayStickers.stickers)

        assertEquals(8, builtInBedtimeStories.size)
        val personalizedTitle = personalizeStoryText("{child}'s Starlight Treehouse with {mascot}", "Leo", "Bramble")
        assertEquals("Leo's Starlight Treehouse with Bramble", personalizedTitle)
        assertEquals(StoryVoiceCadence.SLEEPY_SLOW, StoryVoiceCadence.fromRaw("BAD"))
        assertTrue(StoryVoiceCadence.SLEEPY_SLOW.speechRate < StoryVoiceCadence.WARM_STORYTELLER.speechRate)
    }

    @Test
    fun `rub petting awards 3 bond xp vs 2 for tap bounce and cozy room furniture placement works offline and online`() {
        val today = "2026-12-01"
        val startBond = MascotBondState(bondXp = 12, lastTokenRefreshDateKey = today)

        // Quick tap bounce = +2 XP (14 XP, still Level 1)
        val (afterTap, tapStars) = applyMascotPet(
            state = startBond,
            mascotName = "Sprout",
            childName = "Mia",
            todayKey = today,
            isRubGesture = false
        )
        assertEquals(14, afterTap.bondXp)
        assertEquals(1, afterTap.bondLevel)
        assertEquals(0, tapStars)

        // Rub/drag petting = +3 XP (15 XP -> Level 2, +10 bonus stars!)
        val (afterRub, rubStars) = applyMascotPet(
            state = startBond,
            mascotName = "Sprout",
            childName = "Mia",
            todayKey = today,
            isRubGesture = true
        )
        assertEquals(15, afterRub.bondXp)
        assertEquals(2, afterRub.bondLevel)
        assertEquals(10, rubStars)

        // Offline catalog starts with 8 offline starter items when un-cached, and retains owned cloud items offline
        val offlineOnly = mergeCozyRoomCatalog(
            isOnline = false,
            cachedOnlineItems = emptyList(),
            ownedItemIds = setOf(DEFAULT_STARTER_RUG_ID)
        )
        assertEquals(offlineStarterRoomCatalog.size, offlineOnly.size)
        assertTrue(offlineOnly.all { it.isOfflineStarter })

        val onlineMerged = mergeCozyRoomCatalog(
            isOnline = true,
            cachedOnlineItems = onlineCloudRoomCatalogDefaults,
            ownedItemIds = setOf(DEFAULT_STARTER_RUG_ID)
        )
        assertEquals(offlineStarterRoomCatalog.size + onlineCloudRoomCatalogDefaults.size, onlineMerged.size)

        val offlineWithOwnedCloud = mergeCozyRoomCatalog(
            isOnline = false,
            cachedOnlineItems = emptyList(),
            ownedItemIds = setOf(DEFAULT_STARTER_RUG_ID, "cloud_starry_canopy")
        )
        assertTrue(offlineWithOwnedCloud.any { it.id == "cloud_starry_canopy" })

        // Buying & placing furniture deducts Buddy Stars once, clamps free drag coordinates, flips, layers, and stows
        val beanbag = offlineStarterRoomCatalog.first { it.id == "starter_beanbag" }
        val startRewards = applyStarEarn(StarRewardsState(), "Water", "💧", 20)
        val initialRoom = CozyRoomState()

        val (boughtPair, okBuy) = buyOrPlaceRoomFurniture(beanbag, initialRoom, startRewards, nowMillis = 5000L)
        assertTrue(okBuy)
        assertEquals(5, boughtPair.second.starBalance)
        assertTrue(boughtPair.first.owns("starter_beanbag"))
        assertTrue(boughtPair.first.isPlaced("starter_beanbag"))

        val placedId = boughtPair.first.placedItems.first { it.itemId == "starter_beanbag" }.instanceId
        val moved = movePlacedRoomFurniture(boughtPair.first, placedId, xFraction = 1.5f, yFraction = -0.2f)
        val movedItem = moved.placedItems.first { it.instanceId == placedId }
        assertEquals(0.92f, movedItem.xFraction, 0.001f)
        assertEquals(0.14f, movedItem.yFraction, 0.001f)

        val flipped = togglePlacedFurnitureFlip(moved, placedId)
        assertTrue(flipped.placedItems.first { it.instanceId == placedId }.flipped)

        val front = bringPlacedFurnitureToFront(flipped, placedId)
        assertTrue(front.placedItems.first { it.instanceId == placedId }.zOrder >= 2)

        val stowed = stowPlacedFurniture(front, placedId)
        assertFalse(stowed.isPlaced("starter_beanbag"))
        assertTrue(stowed.owns("starter_beanbag"))

        // Re-placing an owned item costs 0 stars
        val (replacedPair, okReplace) = buyOrPlaceRoomFurniture(beanbag, stowed, boughtPair.second, nowMillis = 6000L)
        assertTrue(okReplace)
        assertEquals(5, replacedPair.second.starBalance)
        assertTrue(replacedPair.first.isPlaced("starter_beanbag"))
    }

    @Test
    fun `balanced anti-cheat enforces quick habit cooldown daily cap clock jump pause and day rollover`() {
        val today = "2026-12-02"
        val tomorrow = "2026-12-03"
        val baseWall = 1_764_640_000_000L
        val baseElapsed = 100_000L

        // 1. First quick water claim succeeds
        val firstClaim = evaluateQuickHabitClaim(
            state = HabitIntegrityState(),
            kind = QuickHabitKind.WATER,
            nowWallMillis = baseWall,
            nowElapsedMs = baseElapsed,
            isAutoTimeEnabled = true,
            todayKey = today
        )
        assertTrue(firstClaim.allowed)
        assertEquals(1, firstClaim.updatedState.quickWaterTodayCount)

        // 2. Immediate second claim 10 seconds later is blocked by 20-minute cooldown
        val blockedCooldown = evaluateQuickHabitClaim(
            state = firstClaim.updatedState,
            kind = QuickHabitKind.WATER,
            nowWallMillis = baseWall + 10_000L,
            nowElapsedMs = baseElapsed + 10_000L,
            isAutoTimeEnabled = true,
            todayKey = today
        )
        assertFalse(blockedCooldown.allowed)
        assertFalse(blockedCooldown.dailyCapReached)
        assertFalse(blockedCooldown.clockTamperDetected)
        assertTrue(blockedCooldown.cooldownRemainingMillis > 19L * 60_000L)
        assertEquals(
            blockedCooldown.cooldownRemainingMillis,
            remainingQuickCooldownMillis(blockedCooldown.updatedState, QuickHabitKind.WATER, baseElapsed + 10_000L, today)
        )
        assertEquals("20m", formatShortCooldown(QUICK_WATER_COOLDOWN_MS))
        assertEquals("45s", formatShortCooldown(45_000L))

        // 3. Sudden 2-hour wall clock jump forward while elapsed only moved 30s triggers 10-min tamper lock
        val tamperJump = evaluateHabitClockIntegrity(
            state = blockedCooldown.updatedState,
            nowWallMillis = baseWall + 2L * 3_600_000L,
            nowElapsedMs = baseElapsed + 30_000L,
            isAutoTimeEnabled = true,
            todayKey = today
        )
        assertTrue(tamperJump.tamperDetectedNow)
        assertTrue(tamperJump.isPaused)
        assertEquals(HABIT_CLOCK_TAMPER_COOLDOWN_MS, tamperJump.remainingPauseMillis)

        // Movement is also paused while tamper lock is active
        val moveWhilePaused = evaluateQuickHabitClaim(
            state = tamperJump.updatedState,
            kind = QuickHabitKind.MOVEMENT,
            nowWallMillis = baseWall + 2L * 3_600_000L + 5_000L,
            nowElapsedMs = baseElapsed + 35_000L,
            isAutoTimeEnabled = true,
            todayKey = today
        )
        assertFalse(moveWhilePaused.allowed)
        assertTrue(moveWhilePaused.cooldownRemainingMillis > 0L)

        // 4. Daily cap of 8 claims/day is enforced even after cooldown expires
        var cappedState = HabitIntegrityState(lastDateKey = today, lastWallMillis = baseWall, lastElapsedMs = baseElapsed)
        var tWall = baseWall
        var tElapsed = baseElapsed
        for (i in 1..MAX_DAILY_QUICK_CLAIMS_PER_HABIT) {
            tWall += QUICK_WATER_COOLDOWN_MS + 1_000L
            tElapsed += QUICK_WATER_COOLDOWN_MS + 1_000L
            val res = evaluateQuickHabitClaim(
                state = cappedState,
                kind = QuickHabitKind.WATER,
                nowWallMillis = tWall,
                nowElapsedMs = tElapsed,
                isAutoTimeEnabled = true,
                todayKey = today
            )
            assertTrue("Expected claim $i to succeed", res.allowed)
            cappedState = res.updatedState
        }
        val ninthClaim = evaluateQuickHabitClaim(
            state = cappedState,
            kind = QuickHabitKind.WATER,
            nowWallMillis = tWall + QUICK_WATER_COOLDOWN_MS + 1_000L,
            nowElapsedMs = tElapsed + QUICK_WATER_COOLDOWN_MS + 1_000L,
            isAutoTimeEnabled = true,
            todayKey = today
        )
        assertFalse(ninthClaim.allowed)
        assertTrue(ninthClaim.dailyCapReached)

        // 5. Rolling to tomorrow resets the daily quick count
        val tomorrowClaim = evaluateQuickHabitClaim(
            state = ninthClaim.updatedState,
            kind = QuickHabitKind.WATER,
            nowWallMillis = tWall + 2L * QUICK_WATER_COOLDOWN_MS,
            nowElapsedMs = tElapsed + 2L * QUICK_WATER_COOLDOWN_MS,
            isAutoTimeEnabled = true,
            todayKey = tomorrow
        )
        assertTrue(tomorrowClaim.allowed)
        assertEquals(1, tomorrowClaim.updatedState.quickWaterTodayCount)
    }

    @Test
    fun `native opengl 3d math raycast mesh primitives and all mascot models generate valid geometry`() {
        // Coordinate round-trip
        val (wx, wz) = GlMath.fractionToWorldXZ(0.65f, 0.42f)
        val (xf, yf) = GlMath.worldXZToFraction(wx, wz)
        assertEquals(0.65f, xf, 0.001f)
        assertEquals(0.42f, yf, 0.001f)

        // Build VP matrix and verify floor raycast hits center & misses sky
        val proj = FloatArray(16)
        val view = FloatArray(16)
        val vp = FloatArray(16)
        val invVp = FloatArray(16)
        GlMath.perspectiveM(proj, 45f, 1.2f, 0.1f, 30f)
        GlMath.lookAtM(view, 4.5f, 4.0f, 4.5f, 0f, 0.6f, 0f, 0f, 1f, 0f)
        GlMath.multiplyMM(vp, proj, view)
        assertTrue(GlMath.invertM(invVp, vp))

        val centerHit = GlMath.raycastFloorFraction(0f, -0.25f, invVp)
        assertNotNull(centerHit)
        assertTrue(centerHit!!.first in 0.08f..0.92f)
        assertTrue(centerHit.second in 0.14f..0.88f)

        // All 6 procedural primitives produce valid 6-float vertex strides & indices
        for (primitive in GlPrimitive.entries) {
            val (verts, inds) = GlMeshLibrary.buildUnitMeshArrays(primitive)
            assertTrue(verts.isNotEmpty())
            assertTrue(verts.size % GlMesh.FLOATS_PER_VERTEX == 0)
            assertTrue(inds.isNotEmpty())
            val maxVertIdx = verts.size / GlMesh.FLOATS_PER_VERTEX - 1
            assertTrue(inds.all { it.toInt() in 0..maxVertIdx })
        }

        // Every MascotSpecies + every Palette + Outfit/Accessory/PetPal renders cleanly in 3D
        for (species in MascotSpecies.entries) {
            val cfg = MascotConfig(
                species = species,
                palette = MascotPalette.entries[species.ordinal % MascotPalette.entries.size],
                outfit = MascotOutfit.COZY_HOODIE,
                accessory = MascotAccessory.LEAF_CROWN,
                petPal = MascotPetPal.BABY_DUCKLING
            )
            val parts = GlCozyModels.buildMascotParts(cfg, MascotMood.THRIVING, petBounce01 = 0.5f, timeSec = 1.2f)
            assertTrue("Expected 3D parts for $species", parts.size >= 10)
        }

        // Cozy Room shell & furniture parts build cleanly
        assertTrue(GlCozyModels.buildRoomShellParts("STARRY_LILAC").size >= 8)
        assertTrue(GlCozyModels.buildFurnitureParts("cloud_cozy_fireplace", flipped = false, timeSec = 2f).size >= 4)
        assertTrue(GlCozyModels.buildFurnitureParts("starter_cozy_rug", flipped = true, timeSec = 0f).size >= 2)
    }

    @Test
    fun `ultra-hd 3d auto-switches by wifi vs offline and generates higher-poly uv geometry and sculpted mascots`() {
        // 1. Quality auto-switch strictly enables Ultra-HD on Wi-Fi and Low-Poly offline/cellular
        assertEquals(Mascot3dQualityTier.ULTRA_HD_CLOUD, resolveMascot3dQualityTier(ConnectivityTier.WIFI_CONNECTED))
        assertEquals(Mascot3dQualityTier.LOW_POLY_OFFLINE, resolveMascot3dQualityTier(ConnectivityTier.CELLULAR_DATA))
        assertEquals(Mascot3dQualityTier.LOW_POLY_OFFLINE, resolveMascot3dQualityTier(ConnectivityTier.OFFLINE))

        // 2. All 7 primitives (including CAPSULE) have 8-float UV stride and higher polygon density in Ultra-HD
        assertEquals(8, GlMesh.FLOATS_PER_VERTEX)
        for (primitive in GlPrimitive.entries) {
            val (lowVerts, lowInds) = GlMeshLibrary.buildUnitMeshArrays(primitive, highDetail = false)
            val (hdVerts, hdInds) = GlMeshLibrary.buildUnitMeshArrays(primitive, highDetail = true)
            assertTrue(lowVerts.size % GlMesh.FLOATS_PER_VERTEX == 0)
            assertTrue(hdVerts.size % GlMesh.FLOATS_PER_VERTEX == 0)
            assertTrue("Expected higher HD triangle count for $primitive", hdInds.size > lowInds.size)
            val maxHdIdx = hdVerts.size / GlMesh.FLOATS_PER_VERTEX - 1
            assertTrue(hdInds.all { it.toInt() in 0..maxHdIdx })
        }

        // 3. Every species builds Ultra-HD sculpted parts, animated blink, particles, and optional AI composite prop
        val sampleProp = AiGenerated3dProp(
            id = "prop_test",
            prompt = "Glow Mushroom",
            title = "Glow Mushroom",
            finish = Mascot3dMaterialFinish.STARRY_CRYSTAL,
            parts = listOf(
                AiSculptedPartSpec("CYLINDER", 0f, 0.2f, 0f, 0.25f, 0.4f, 0.25f, colorHex = 0xFFFFF1E0L),
                AiSculptedPartSpec("SPHERE", 0f, 0.5f, 0f, 0.55f, 0.35f, 0.55f, colorHex = 0xFFFF7A90L, emissive = 0.4f)
            ),
            texturePath = "/tmp/fake_tex.png"
        )
        for (species in MascotSpecies.entries) {
            val cfg = MascotConfig(
                species = species,
                outfit = MascotOutfit.HERO_CAPE,
                accessory = MascotAccessory.WIZARD_HAT,
                petPal = MascotPetPal.GLOW_FIREFLY,
                roomEffect = MascotRoomEffect.FLOATING_SPARKLES
            )
            val openEyeParts = GlCozyModels.buildMascotHdParts(
                config = cfg,
                mood = MascotMood.THRIVING,
                petBounce01 = 0f,
                timeSec = 1.0f,
                finish = Mascot3dMaterialFinish.STARRY_CRYSTAL,
                aiProp = sampleProp
            )
            val blinkParts = GlCozyModels.buildMascotHdParts(
                config = cfg,
                mood = MascotMood.CHEERFUL,
                petBounce01 = 0f,
                timeSec = 3.35f,
                finish = Mascot3dMaterialFinish.PLUSH_FUR,
                aiProp = null
            )
            assertTrue("Expected rich Ultra-HD parts for $species", openEyeParts.size >= 30)
            assertTrue(openEyeParts.any { it.useTexture })
            assertTrue(blinkParts.size >= 28)
        }
        val pedestal = GlCozyModels.buildMascotHdPedestalParts(
            finish = Mascot3dMaterialFinish.WARM_WOOD,
            hasTexture = true,
            habitat = MascotHabitat.STARRY_CAMP,
            timeSec = 0.5f
        )
        assertTrue(pedestal.size >= 4)
        assertTrue(pedestal.any { it.useTexture })
    }
}


