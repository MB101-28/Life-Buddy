package com.example

import com.example.ai.CupFrameSample
import com.example.ai.DuplicateMatchType
import com.example.ai.HomeNextStepPriority
import com.example.ai.OfflineBuddyIntelligence
import com.example.ai.WaterClipFingerprint
import com.example.ai.WaterVideoFingerprintEngine
import com.example.background.AlarmScheduler
import com.example.data.LocalPreferencesStore
import com.example.model.ACTIVITY_RESET_REQUIRED_SECONDS
import com.example.model.AgeGroup
import com.example.model.DailyScreenTimeState
import com.example.model.MAX_DAILY_SCREEN_TIME_MINUTES
import com.example.model.MascotAccessory
import com.example.model.MascotConfig
import com.example.model.MascotExpression
import com.example.model.MascotHabitat
import com.example.model.MascotPalette
import com.example.model.MascotSpecies
import com.example.model.MuscleGroup
import com.example.model.ScheduleItem
import com.example.model.ScheduleType
import com.example.model.ScreenResetActivity
import com.example.model.SleepLockAnchor
import com.example.model.SleepLockConfig
import com.example.model.beginnerMuscleCatalog
import com.example.model.calculateSleepWindow
import com.example.model.computeNextSleepLockStartMillis
import com.example.model.evaluateSleepLockSecure
import com.example.model.evaluateSleepLockWindow
import com.example.model.formatCountdownHms
import com.example.model.formatMinutesAsHoursAndMinutes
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
}


