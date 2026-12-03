package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import com.example.ai.DuplicateMatchType
import com.example.ai.WaterVideoFingerprintEngine
import com.example.data.ConnectivityStatus
import com.example.data.ConnectivityTier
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
}
