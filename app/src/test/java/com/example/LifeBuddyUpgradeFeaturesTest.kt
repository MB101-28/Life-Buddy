package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import com.example.ai.DuplicateMatchType
import com.example.ai.WaterVideoFingerprintEngine
import com.example.data.ConnectivityStatus
import com.example.data.ConnectivityTier
import com.example.data.FamilyDataCodecs
import com.example.gl3d.GlCozyModels
import com.example.gl3d.GlPrimitive
import com.example.model.BuddyVoicePersona
import com.example.model.CustomVoiceClip
import com.example.model.CustomVoiceSlot
import com.example.model.DailyHabitLog
import com.example.model.DailyScreenTimeState
import com.example.model.Mascot3dMaterialFinish
import com.example.model.MascotConfig
import com.example.model.MascotMood
import com.example.model.MascotSpecies
import com.example.model.STRICT_DAILY_HEALTH_THRESHOLD
import com.example.model.StreakState
import com.example.model.VoicePreferencesState
import com.example.model.evaluateDailyHealthAssessment
import com.example.model.evaluateStrictDailyStreakRollover
import com.example.viewmodel.BuddyAiViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LifeBuddyUpgradeFeaturesTest {

    @Test
    fun `connectivity tier enables cloud ai whenever online without wifi gating chrome`() {
        val offline = ConnectivityStatus(tier = ConnectivityTier.OFFLINE, allowMobileDataForAi = true)
        assertFalse(offline.isOnline)
        assertFalse(offline.isWifiConnected)
        assertFalse(offline.isCloudAiAllowed)
        assertEquals("Offline Mode", offline.pillLabel)

        val cellular = ConnectivityStatus(tier = ConnectivityTier.CELLULAR_DATA, allowMobileDataForAi = false)
        assertTrue(cellular.isOnline)
        assertFalse(cellular.isWifiConnected)
        assertTrue(cellular.isCloudAiAllowed)
        assertEquals("Online", cellular.pillLabel)

        val wifi = ConnectivityStatus(tier = ConnectivityTier.WIFI_CONNECTED, allowMobileDataForAi = false)
        assertTrue(wifi.isWifiConnected)
        assertTrue(wifi.isCloudAiAllowed)
        assertEquals("Online", wifi.pillLabel)
    }

    @Test
    fun `duplicate photo fingerprinting detects identical and visually similar cup photos while allowing fresh cups`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val cupA = File(context.cacheDir, "test_cup_a.png")
        val cupASlightlyResaved = File(context.cacheDir, "test_cup_a_copy.png")
        val cupDifferent = File(context.cacheDir, "test_cup_diff.png")

        try {
            val pixelsA = IntArray(128 * 128)
            for (y in 0 until 128) {
                for (x in 0 until 128) {
                    val base = (40 + x * 1.5f).toInt().coerceIn(0, 255)
                    pixelsA[y * 128 + x] = if (x in 18..64 && y in 24..114) {
                        Color.rgb(20, 80 + y, 190)
                    } else {
                        Color.rgb(base, 255 - base / 2, 230)
                    }
                }
            }
            val bmpA = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888)
            bmpA.setPixels(pixelsA, 0, 128, 0, 0, 128, 128)
            cupA.outputStream().use { bmpA.compress(Bitmap.CompressFormat.PNG, 100, it) }
            // Re-encode slightly compressed JPEG so SHA-256 differs, testing perceptual dHash
            cupASlightlyResaved.outputStream().use { bmpA.compress(Bitmap.CompressFormat.JPEG, 75, it) }
            bmpA.recycle()

            val pixelsDiff = IntArray(128 * 128)
            for (y in 0 until 128) {
                for (x in 0 until 128) {
                    val base = (240 - x * 1.6f).toInt().coerceIn(0, 255)
                    pixelsDiff[y * 128 + x] = if (x in 68..118 && y in 18..116) {
                        Color.rgb(250, 240 - y / 2, 120)
                    } else {
                        Color.rgb(base, base / 3, 90)
                    }
                }
            }
            val bmpDiff = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888)
            bmpDiff.setPixels(pixelsDiff, 0, 128, 0, 0, 128, 128)
            cupDifferent.outputStream().use { bmpDiff.compress(Bitmap.CompressFormat.PNG, 100, it) }
            bmpDiff.recycle()

            val fpA = WaterVideoFingerprintEngine.computePhotoFingerprint(cupA.absolutePath)
            val fpCopy = WaterVideoFingerprintEngine.computePhotoFingerprint(cupASlightlyResaved.absolutePath)
            val fpDiff = WaterVideoFingerprintEngine.computePhotoFingerprint(cupDifferent.absolutePath)

            assertNotNull(fpA)
            assertNotNull(fpCopy)
            assertNotNull(fpDiff)

            // Exact same SHA-256 match
            val exactDup = WaterVideoFingerprintEngine.findDuplicatePhoto(fpA!!, listOf(fpA))
            assertTrue(exactDup.isDuplicate)
            assertEquals(DuplicateMatchType.EXACT_FILE, exactDup.matchType)

            // Re-saved JPEG visual duplicate match
            val visualDup = WaterVideoFingerprintEngine.findDuplicatePhoto(fpCopy!!, listOf(fpA))
            assertTrue(visualDup.isDuplicate)

            // Distinct scene passes duplicate check
            val distinctRes = WaterVideoFingerprintEngine.findDuplicatePhoto(fpDiff!!, listOf(fpA))
            assertFalse(distinctRes.isDuplicate)
            assertEquals(DuplicateMatchType.NONE, distinctRes.matchType)
        } finally {
            cupA.delete()
            cupASlightlyResaved.delete()
            cupDifferent.delete()
        }
    }

    @Test
    fun `ai 3d prop json parser handles valid recipes clamps outliers and safely recovers from bad input`() {
        assertEquals(0xFFFF9838L, BuddyAiViewModel.parseHexColorSafe("#FF9838"))
        assertEquals(0xFF12AB34L, BuddyAiViewModel.parseHexColorSafe("0x12AB34"))
        assertEquals(0xFFFFCA8AL, BuddyAiViewModel.parseHexColorSafe("not-hex"))

        val validJson = """
            {
              "title": "  Mini Star Rocket  ",
              "parts": [
                {
                  "primitive": "CAPSULE",
                  "tx": 0.0,
                  "ty": 0.55,
                  "tz": 0.0,
                  "sx": 0.35,
                  "sy": 0.72,
                  "sz": 0.35,
                  "colorHex": "#FFFFFF",
                  "emissive": 0.1
                },
                {
                  "primitive": "CONE",
                  "tx": 0.0,
                  "ty": 3.8,
                  "tz": -5.0,
                  "sx": 5.0,
                  "sy": 0.01,
                  "sz": 0.4,
                  "colorHex": "#FF5252",
                  "emissive": 2.5
                }
              ]
            }
        """.trimIndent()

        val parsed = BuddyAiViewModel.parseAi3dPropJson(
            jsonText = validJson,
            prompt = "Mini Rocket",
            finish = Mascot3dMaterialFinish.GLOSSY_CLAY,
            nowMillis = 999L
        )
        assertEquals("Mini Star Rocket", parsed.title)
        assertEquals(Mascot3dMaterialFinish.GLOSSY_CLAY, parsed.finish)
        assertEquals(2, parsed.parts.size)
        assertEquals("CAPSULE", parsed.parts[0].primitive)
        // Clamped outliers
        assertEquals(1.65f, parsed.parts[1].ty, 0.001f)
        assertEquals(-0.85f, parsed.parts[1].tz, 0.001f)
        assertEquals(1.35f, parsed.parts[1].sx, 0.001f)
        assertEquals(0.06f, parsed.parts[1].sy, 0.001f)
        assertEquals(0.9f, parsed.parts[1].emissive, 0.001f)

        // Empty parts array yields safe cohesive fallback
        val fallback = BuddyAiViewModel.parseAi3dPropJson(
            jsonText = """{"title": "", "parts": []}""",
            prompt = "Mystery Toy",
            finish = Mascot3dMaterialFinish.PLUSH_FUR,
            nowMillis = 1000L
        )
        assertEquals("Mystery Toy", fallback.title)
        assertTrue(fallback.parts.size >= 2)
    }

    @Test
    fun `daily health score and strict streak rollover enforce 55-point accountability and freeze shield fallback`() {
        val today = "2026-12-03"
        val yesterday = "2026-12-02"

        val lowScore = evaluateDailyHealthAssessment(
            todayLog = DailyHabitLog(dateKey = today, waterCompletedCount = 1L, movementCount = 0L),
            waterTarget = 4,
            routinesDone = 0,
            routinesTotal = 3,
            screenState = DailyScreenTimeState(dateKey = today, usedMinutes = 25, dailyLimitMinutes = 90),
            mascotName = "Sprout"
        )
        assertTrue(lowScore.totalScore < STRICT_DAILY_HEALTH_THRESHOLD)
        assertFalse(lowScore.isStreakSafeToday)
        assertTrue(lowScore.pointsNeededForStreak > 0)
        assertEquals(4, lowScore.pillars.size)

        val thrivingScore = evaluateDailyHealthAssessment(
            todayLog = DailyHabitLog(
                dateKey = today,
                waterCompletedCount = 4L,
                movementCount = 2L,
                morningRoutineDone = true,
                bedtimeRoutineDone = true,
                sleepChecklistIds = listOf("brush", "book")
            ),
            waterTarget = 4,
            routinesDone = 3,
            routinesTotal = 3,
            screenState = DailyScreenTimeState(dateKey = today, usedMinutes = 30, dailyLimitMinutes = 90),
            mascotName = "Sprout"
        )
        assertEquals(100, thrivingScore.totalScore)
        assertTrue(thrivingScore.isStreakSafeToday)
        assertEquals(0, thrivingScore.pointsNeededForStreak)

        // Yesterday under threshold consumes 1 shield if available
        val activeStreakWithShield = StreakState(currentStreakDays = 6, freezeShieldCount = 2)
        val shielded = evaluateStrictDailyStreakRollover(
            state = activeStreakWithShield,
            logs = listOf(DailyHabitLog(dateKey = yesterday, waterCompletedCount = 0L)),
            todayKey = today,
            yesterdayKey = yesterday,
            yesterdayHealthScore = 20
        )
        assertEquals(6, shielded.currentStreakDays)
        assertEquals(1, shielded.freezeShieldCount)
        assertEquals(yesterday, shielded.autoProtectedDateKey)

        // Yesterday under threshold with 0 shields resets strict streak to 0
        val unshieldedReset = evaluateStrictDailyStreakRollover(
            state = StreakState(currentStreakDays = 4, freezeShieldCount = 0),
            logs = emptyList(),
            todayKey = today,
            yesterdayKey = yesterday,
            yesterdayHealthScore = 30
        )
        assertEquals(0, unshieldedReset.currentStreakDays)

        // Yesterday meeting >= 55 threshold preserves streak without spending shield
        val safeStreak = evaluateStrictDailyStreakRollover(
            state = StreakState(currentStreakDays = 9, freezeShieldCount = 1),
            logs = listOf(DailyHabitLog(dateKey = yesterday, waterCompletedCount = 3L, movementCount = 2L)),
            todayKey = today,
            yesterdayKey = yesterday,
            yesterdayHealthScore = 72
        )
        assertEquals(9, safeStreak.currentStreakDays)
        assertEquals(1, safeStreak.freezeShieldCount)
    }

    @Test
    fun `voice persona and custom recording slots encode and decode reliably`() {
        assertEquals(BuddyVoicePersona.CALM_MOONLIGHT, BuddyVoicePersona.fromId("calm_moonlight"))
        assertEquals(BuddyVoicePersona.SUNNY_STORYTELLER, BuddyVoicePersona.fromId("unknown_voice"))
        assertEquals(CustomVoiceSlot.STORY_INTRO, CustomVoiceSlot.fromId("story_intro"))
        assertTrue(CustomVoiceSlot.WATER_REMINDER.fileNameForKid("kid 1").endsWith(".m4a"))

        val original = VoicePreferencesState(
            selectedPersona = BuddyVoicePersona.WISE_OAK,
            preferCustomRecordings = true,
            customClips = mapOf(
                CustomVoiceSlot.WATER_REMINDER to CustomVoiceClip(
                    slot = CustomVoiceSlot.WATER_REMINDER,
                    filePath = "/tmp/water.m4a",
                    recordedAtMillis = 444555L
                ),
                CustomVoiceSlot.STORY_INTRO to CustomVoiceClip(
                    slot = CustomVoiceSlot.STORY_INTRO,
                    filePath = "/tmp/story.m4a",
                    recordedAtMillis = 444999L
                )
            )
        )
        val json = FamilyDataCodecs.encodeVoicePrefsJson(original)
        val decoded = FamilyDataCodecs.decodeVoicePrefsJson(json)
        assertNotNull(decoded)
        assertEquals(BuddyVoicePersona.WISE_OAK, decoded!!.selectedPersona)
        assertTrue(decoded.preferCustomRecordings)
        assertEquals(2, decoded.customClips.size)
        assertEquals("/tmp/water.m4a", decoded.clipFor(CustomVoiceSlot.WATER_REMINDER)?.filePath)
    }

    @Test
    fun `upgraded gl 3d models build articulated low poly hd and furniture parts for every mascot`() {
        MascotSpecies.entries.forEach { species ->
            val cfg = MascotConfig(species = species, name = "Buddy")
            val lowParts = GlCozyModels.buildMascotParts(cfg, MascotMood.THRIVING, petBounce01 = 0.4f, timeSec = 1.2f)
            val hdParts = GlCozyModels.buildMascotHdParts(cfg, MascotMood.THRIVING, petBounce01 = 0.4f, timeSec = 1.2f)
            assertTrue("Expected capsule limbs for $species", lowParts.any { it.primitive == GlPrimitive.CAPSULE })
            assertTrue("Expected ultra-HD geometry for $species", hdParts.size > lowParts.size)
        }
        val roomShell = GlCozyModels.buildRoomShellParts("MINT_BREEZE")
        assertTrue(roomShell.size >= 15)
        assertTrue(GlCozyModels.buildFurnitureParts("starter_cozy_rug", flipped = false, timeSec = 1f).size >= 6)
        assertTrue(GlCozyModels.buildFurnitureParts("cloud_music_gramophone", flipped = true, timeSec = 1f).size >= 6)
    }
}
