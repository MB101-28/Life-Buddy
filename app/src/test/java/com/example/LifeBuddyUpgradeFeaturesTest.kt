package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import com.example.ai.DuplicateMatchType
import com.example.ai.WaterVideoFingerprintEngine
import com.example.data.ConnectivityStatus
import com.example.data.ConnectivityTier
import com.example.model.Mascot3dMaterialFinish
import com.example.viewmodel.BuddyAiViewModel
import com.example.model.Mascot3dMaterialFinish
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
    fun `connectivity tier gates heavy cloud ai to wifi unless guardian allows mobile data`() {
        val offline = ConnectivityStatus(tier = ConnectivityTier.OFFLINE, allowMobileDataForAi = true)
        assertFalse(offline.isOnline)
        assertFalse(offline.isWifiConnected)
        assertFalse(offline.isCloudAiAllowed)
        assertEquals("Offline Mode", offline.pillLabel)

        val cellularBlocked = ConnectivityStatus(tier = ConnectivityTier.CELLULAR_DATA, allowMobileDataForAi = false)
        assertTrue(cellularBlocked.isOnline)
        assertFalse(cellularBlocked.isWifiConnected)
        assertFalse(cellularBlocked.isCloudAiAllowed)
        assertEquals("Wi-Fi Needed for AI", cellularBlocked.pillLabel)

        val cellularAllowed = ConnectivityStatus(tier = ConnectivityTier.CELLULAR_DATA, allowMobileDataForAi = true)
        assertTrue(cellularAllowed.isCloudAiAllowed)
        assertEquals("Data AI On", cellularAllowed.pillLabel)

        val wifiReady = ConnectivityStatus(tier = ConnectivityTier.WIFI_CONNECTED, allowMobileDataForAi = false)
        assertTrue(wifiReady.isWifiConnected)
        assertTrue(wifiReady.isCloudAiAllowed)
        assertEquals("Wi-Fi Ready", wifiReady.pillLabel)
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
}
