package com.example

import com.example.gl3d.GlCozyModels
import com.example.gl3d.GlMeshLibrary
import com.example.gl3d.GlPrimitive
import com.example.model.AiGenerated3dProp
import com.example.model.AiSculptedPartSpec
import com.example.model.Mascot3dMaterialFinish
import com.example.model.MascotConfig
import com.example.model.MascotMood
import com.example.performance.BitmapMemoryHelper
import com.example.performance.RamPerformanceTier
import com.example.performance.computeDevicePerformanceProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream

class LowRamOptimizationTest {

    @Test
    fun `1GB device activates LITE_1GB tier automatically`() {
        val oneGbBytes = 1024L * 1024L * 1024L
        val profile = computeDevicePerformanceProfile(isSystemLowRam = false, totalRamBytes = oneGbBytes)

        assertEquals(RamPerformanceTier.LITE_1GB, profile.tier)
        assertTrue(profile.isLowRam)
        assertFalse(profile.useHighDetail3d)
        assertEquals(33L, profile.glTargetFrameMs)
        assertTrue(profile.preferRgb565)
        assertEquals(256, profile.maxStoryboardCellPx)
        assertEquals(512, profile.maxDecodeImageDimPx)
        assertEquals(640, profile.maxStorybookPageDimPx)
        assertEquals(128, profile.maxMascotTextureDimPx)
        assertEquals(0.10, profile.coilMemoryCachePercent, 0.001)
    }

    @Test
    fun `system lowRam flag overrides high totalRamBytes to LITE_1GB`() {
        val profile = computeDevicePerformanceProfile(
            isSystemLowRam = true,
            totalRamBytes = 3L * 1024L * 1024L * 1024L
        )
        assertEquals(RamPerformanceTier.LITE_1GB, profile.tier)
        assertFalse(profile.useHighDetail3d)
    }

    @Test
    fun `4GB device stays in STANDARD tier with full 60fps and HD settings`() {
        val fourGbBytes = 4L * 1024L * 1024L * 1024L
        val profile = computeDevicePerformanceProfile(isSystemLowRam = false, totalRamBytes = fourGbBytes)

        assertEquals(RamPerformanceTier.STANDARD, profile.tier)
        assertFalse(profile.isLowRam)
        assertTrue(profile.useHighDetail3d)
        assertEquals(16L, profile.glTargetFrameMs)
        assertFalse(profile.preferRgb565)
        assertEquals(384, profile.maxStoryboardCellPx)
        assertEquals(768, profile.maxDecodeImageDimPx)
        assertEquals(0.20, profile.coilMemoryCachePercent, 0.001)
    }

    @Test
    fun `computeInSampleSize aggressively downsamples 12MP camera photos for 512px target`() {
        val sample = BitmapMemoryHelper.computeInSampleSize(
            rawWidth = 4000,
            rawHeight = 3000,
            maxDimPx = 512
        )
        assertTrue("Expected sampleSize >= 4 for 4000px->512px, was $sample", sample >= 4)
        assertTrue("Sample size should be power of two, was $sample", (sample and (sample - 1)) == 0)

        val noSampleNeeded = BitmapMemoryHelper.computeInSampleSize(
            rawWidth = 480,
            rawHeight = 360,
            maxDimPx = 512
        )
        assertEquals(1, noSampleNeeded)
    }

    @Test
    fun `readStreamBounded succeeds within limit and returns null when exceeded`() {
        val payload = ByteArray(1024) { (it % 251).toByte() }
        val within = BitmapMemoryHelper.readStreamBounded(ByteArrayInputStream(payload), maxBytes = 2048)
        assertNotNull(within)
        assertEquals(1024, within!!.size)

        val exceeded = BitmapMemoryHelper.readStreamBounded(ByteArrayInputStream(payload), maxBytes = 512)
        assertNull(exceeded)
    }

    @Test
    fun `sha256HexFromStream streams chunked bytes accurately`() {
        val sampleBytes = "lifebuddy-low-ram-stream-check".toByteArray()
        val digestHex = BitmapMemoryHelper.sha256HexFromStream(ByteArrayInputStream(sampleBytes))
        assertEquals(64, digestHex.length)
        assertEquals(
            BitmapMemoryHelper.sha256HexFromStream(ByteArrayInputStream(sampleBytes)),
            digestHex
        )
    }

    @Test
    fun `adaptive lite 3D cuts primitive vertex counts and mascot part count while keeping AI props`() {
        for (primitive in GlPrimitive.entries) {
            val (hdVerts, hdInds) = GlMeshLibrary.buildUnitMeshArrays(primitive, highDetail = true)
            val (liteVerts, liteInds) = GlMeshLibrary.buildUnitMeshArrays(primitive, highDetail = false)
            assertTrue(
                "Expected Lite vertices < HD vertices for $primitive (${liteVerts.size} vs ${hdVerts.size})",
                liteVerts.size < hdVerts.size
            )
            assertTrue(
                "Expected Lite indices < HD indices for $primitive (${liteInds.size} vs ${hdInds.size})",
                liteInds.size < hdInds.size
            )
        }

        val prop = AiGenerated3dProp(
            id = "prop_lantern",
            prompt = "Cozy lantern",
            title = "Cozy Lantern",
            finish = Mascot3dMaterialFinish.PLUSH_FUR,
            parts = listOf(
                AiSculptedPartSpec(
                    primitive = "SPHERE",
                    tx = 0f,
                    ty = 0.2f,
                    tz = 0f,
                    sx = 0.4f,
                    sy = 0.4f,
                    sz = 0.4f,
                    colorHex = 0xFFFFE082
                )
            )
        )
        val hdParts = GlCozyModels.buildMascotHdParts(
            config = MascotConfig(),
            mood = MascotMood.THRIVING,
            petBounce01 = 0f,
            timeSec = 1.2f,
            aiProp = prop,
            ultraDetailed = true
        )
        val liteParts = GlCozyModels.buildMascotHdParts(
            config = MascotConfig(),
            mood = MascotMood.THRIVING,
            petBounce01 = 0f,
            timeSec = 1.2f,
            aiProp = prop,
            ultraDetailed = false
        )
        assertTrue(
            "Expected Lite mascot parts (${liteParts.size}) < HD mascot parts (${hdParts.size})",
            liteParts.size < hdParts.size
        )
        assertTrue(
            "Lite mode must still keep AI 3D props",
            liteParts.any { it.argb == 0xFFFFE082L }
        )
    }
}
