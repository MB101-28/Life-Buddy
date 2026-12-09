package com.example.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.media.MediaMetadataRetriever
import android.net.Uri
import com.example.performance.BitmapMemoryHelper
import com.example.performance.PerformanceRuntime
import java.io.File
import java.security.MessageDigest
import kotlin.math.roundToInt

data class WaterClipFingerprint(
    val sha256: String,
    val frameHashes: List<String>,
    val durationMs: Long,
    val recordedAtMillis: Long = System.currentTimeMillis()
)

enum class DuplicateMatchType {
    NONE,
    EXACT_FILE,
    VISUAL_SIMILARITY
}

data class DuplicateClipMatchResult(
    val isDuplicate: Boolean,
    val matchType: DuplicateMatchType,
    val similarityScore: Float
)

data class FastVideoCheckBundle(
    val fingerprint: WaterClipFingerprint,
    val storyboardBitmap: Bitmap?,
    val offlineSamples: List<CupFrameSample>,
    val durationMs: Long
)

object WaterVideoFingerprintEngine {

    private val SAMPLE_FRACTIONS = listOf(0.08f, 0.25f, 0.45f, 0.65f, 0.82f, 0.94f)
    private const val MAX_ALIGNED_HAMMING_DISTANCE = 10.5f
    private const val MAX_SHIFTED_HAMMING_DISTANCE = 8.5f

    fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun computeDHashFrom9x8Luma(luma9x8: IntArray): Long {
        require(luma9x8.size >= 72) { "Expected at least 72 luma values for 9x8 dHash" }
        var hash = 0L
        for (y in 0 until 8) {
            val rowOffset = y * 9
            for (x in 0 until 8) {
                if (luma9x8[rowOffset + x] > luma9x8[rowOffset + x + 1]) {
                    val bitIndex = y * 8 + x
                    hash = hash or (1L shl bitIndex)
                }
            }
        }
        return hash
    }

    fun longToHex(value: Long): String = value.toULong().toString(16).padStart(16, '0')

    fun hexToLong(hex: String): Long? = hex.trim().toULongOrNull(16)?.toLong()

    fun hammingDistance(a: Long, b: Long): Int = java.lang.Long.bitCount(a xor b)

    fun extractFingerprint(context: Context, videoBytes: ByteArray): WaterClipFingerprint {
        val bundle = extractFastCheckBundle(context, videoBytes, buildStoryboard = false)
        return bundle.fingerprint
    }

    fun pickFourPanelIndices(totalFrames: Int): List<Int> {
        if (totalFrames <= 0) return emptyList()
        if (totalFrames <= 4) return (0 until totalFrames).toList()
        return listOf(
            0,
            totalFrames / 3,
            (totalFrames * 2) / 3,
            totalFrames - 1
        )
    }

    fun extractFastCheckBundle(
        context: Context,
        videoBytes: ByteArray,
        buildStoryboard: Boolean = true,
        panelLabels: List<String> = listOf("1 START", "2 MID", "3 DRINK", "4 END")
    ): FastVideoCheckBundle {
        val sha256 = sha256Hex(videoBytes)
        if (videoBytes.isEmpty()) {
            return emptyBundle(sha256)
        }

        val tempFile = File(context.cacheDir, "fp_water_${System.currentTimeMillis()}.mp4")
        return try {
            tempFile.writeBytes(videoBytes)
            extractBundleFromRetriever(
                sha256 = sha256,
                buildStoryboard = buildStoryboard,
                panelLabels = panelLabels
            ) { retriever ->
                retriever.setDataSource(tempFile.absolutePath)
            }
        } catch (_: Exception) {
            emptyBundle(sha256)
        } finally {
            runCatching { tempFile.delete() }
        }
    }

    fun extractFastCheckBundleFromFile(
        context: Context,
        filePath: String,
        deleteAfterExtract: Boolean = false,
        buildStoryboard: Boolean = true,
        panelLabels: List<String> = listOf("1 START", "2 MID", "3 DRINK", "4 END")
    ): FastVideoCheckBundle {
        val file = File(filePath)
        if (!file.exists() || !file.isFile || file.length() <= 0L) {
            if (deleteAfterExtract) runCatching { file.delete() }
            return emptyBundle("")
        }
        val sha256 = BitmapMemoryHelper.sha256HexFromFile(file)
        return try {
            extractBundleFromRetriever(
                sha256 = sha256,
                buildStoryboard = buildStoryboard,
                panelLabels = panelLabels
            ) { retriever ->
                retriever.setDataSource(file.absolutePath)
            }
        } catch (_: Exception) {
            emptyBundle(sha256)
        } finally {
            if (deleteAfterExtract) {
                runCatching { file.delete() }
            }
        }
    }

    fun extractFastCheckBundleFromUri(
        context: Context,
        uri: Uri,
        buildStoryboard: Boolean = true,
        panelLabels: List<String> = listOf("1 START", "2 MID", "3 DRINK", "4 END")
    ): FastVideoCheckBundle {
        val sha256 = BitmapMemoryHelper.sha256HexFromUri(context, uri)
        return try {
            extractBundleFromRetriever(
                sha256 = sha256,
                buildStoryboard = buildStoryboard,
                panelLabels = panelLabels
            ) { retriever ->
                retriever.setDataSource(context, uri)
            }
        } catch (_: Exception) {
            emptyBundle(sha256)
        }
    }

    private fun emptyBundle(sha256: String): FastVideoCheckBundle {
        return FastVideoCheckBundle(
            fingerprint = WaterClipFingerprint(
                sha256 = sha256,
                frameHashes = emptyList(),
                durationMs = 0L
            ),
            storyboardBitmap = null,
            offlineSamples = emptyList(),
            durationMs = 0L
        )
    }

    private fun extractBundleFromRetriever(
        sha256: String,
        buildStoryboard: Boolean,
        panelLabels: List<String>,
        configureSource: (MediaMetadataRetriever) -> Unit
    ): FastVideoCheckBundle {
        val profile = PerformanceRuntime.currentProfile
        val cellPx = profile.maxStoryboardCellPx
        val retriever = MediaMetadataRetriever()
        val panelFrames = mutableListOf<Bitmap>()
        return try {
            configureSource(retriever)
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
            if (durationMs <= 0L) {
                return emptyBundle(sha256)
            }

            val hashes = mutableListOf<String>()
            val offlineSamples = mutableListOf<CupFrameSample>()
            for ((index, frac) in SAMPLE_FRACTIONS.withIndex()) {
                val timeUs = (durationMs * 1000L * frac).toLong().coerceAtLeast(0L)
                val rawBitmap = retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    ?: retriever.getFrameAtTime(timeUs)
                if (rawBitmap != null) {
                    val scaledHash = Bitmap.createScaledBitmap(rawBitmap, 9, 8, true)
                    hashes.add(longToHex(computeDHashFrom9x8Luma(extract9x8Luma(scaledHash))))
                    if (scaledHash !== rawBitmap) scaledHash.recycle()

                    val scaledSample = Bitmap.createScaledBitmap(rawBitmap, 48, 48, true)
                    offlineSamples.add(OfflineBuddyIntelligence.sampleBitmap(scaledSample))
                    if (scaledSample !== rawBitmap) scaledSample.recycle()

                    if (buildStoryboard && index in setOf(0, 2, 3, 5)) {
                        val panel = Bitmap.createScaledBitmap(rawBitmap, cellPx, cellPx, true)
                        panelFrames.add(panel)
                        if (panel !== rawBitmap) rawBitmap.recycle()
                    } else {
                        rawBitmap.recycle()
                    }
                }
            }

            val storyboard = if (buildStoryboard && panelFrames.size >= 2) {
                buildStoryboardGrid(
                    panels = panelFrames,
                    labels = panelLabels,
                    cellPx = cellPx,
                    preferRgb565 = profile.preferRgb565
                )
            } else {
                null
            }

            FastVideoCheckBundle(
                fingerprint = WaterClipFingerprint(
                    sha256 = sha256,
                    frameHashes = hashes,
                    durationMs = durationMs
                ),
                storyboardBitmap = storyboard,
                offlineSamples = offlineSamples,
                durationMs = durationMs
            )
        } catch (_: Exception) {
            emptyBundle(sha256)
        } finally {
            panelFrames.forEach { runCatching { if (!it.isRecycled) it.recycle() } }
            runCatching { retriever.release() }
        }
    }

    private fun buildStoryboardGrid(
        panels: List<Bitmap>,
        labels: List<String> = listOf("1 START", "2 MID", "3 DRINK", "4 END"),
        cellPx: Int = 384,
        preferRgb565: Boolean = false
    ): Bitmap {
        val selectedIndices = pickFourPanelIndices(panels.size)
        val cell = cellPx.coerceIn(192, 512)
        val uiScale = cell.toFloat() / 384f
        val config = if (preferRgb565) Bitmap.Config.RGB_565 else Bitmap.Config.ARGB_8888
        val grid = Bitmap.createBitmap(cell * 2, cell * 2, config)
        val canvas = Canvas(grid)
        canvas.drawColor(Color.rgb(245, 249, 247))

        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(195, 16, 42, 36)
            style = Paint.Style.FILL
        }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 24f * uiScale
            isFakeBoldText = true
        }
        val defaultLabels = listOf("1 START", "2 MID", "3 ACTION", "4 END")
        val slots = listOf(
            Rect(0, 0, cell, cell),
            Rect(cell, 0, cell * 2, cell),
            Rect(0, cell, cell, cell * 2),
            Rect(cell, cell, cell * 2, cell * 2)
        )

        selectedIndices.take(4).forEachIndexed { slotIdx, frameIdx ->
            val bmp = panels[frameIdx]
            val dst = slots[slotIdx]
            canvas.drawBitmap(bmp, null, dst, null)
            val badgeRect = RectF(
                dst.left + 12f * uiScale,
                dst.top + 12f * uiScale,
                dst.left + 156f * uiScale,
                dst.top + 50f * uiScale
            )
            canvas.drawRoundRect(badgeRect, 14f * uiScale, 14f * uiScale, pillPaint)
            val labelText = labels.getOrElse(slotIdx) { defaultLabels[slotIdx] }
            canvas.drawText(labelText, dst.left + 22f * uiScale, dst.top + 39f * uiScale, textPaint)
        }
        return grid
    }

    private fun extract9x8Luma(bitmap: Bitmap): IntArray {
        val luma = IntArray(72)
        for (y in 0 until 8) {
            for (x in 0 until 9) {
                val pixel = bitmap.getPixel(x, y)
                val r = Color.red(pixel)
                val g = Color.green(pixel)
                val b = Color.blue(pixel)
                luma[y * 9 + x] = (0.299 * r + 0.587 * g + 0.114 * b).roundToInt()
            }
        }
        return luma
    }

    fun findDuplicateClip(
        candidate: WaterClipFingerprint,
        history: List<WaterClipFingerprint>
    ): DuplicateClipMatchResult {
        if (history.isEmpty()) {
            return DuplicateClipMatchResult(
                isDuplicate = false,
                matchType = DuplicateMatchType.NONE,
                similarityScore = 0f
            )
        }

        if (candidate.sha256.isNotBlank() &&
            history.any { it.sha256.equals(candidate.sha256, ignoreCase = true) }
        ) {
            return DuplicateClipMatchResult(
                isDuplicate = true,
                matchType = DuplicateMatchType.EXACT_FILE,
                similarityScore = 1.0f
            )
        }

        val candidateHashes = candidate.frameHashes.mapNotNull(::hexToLong)
        if (candidateHashes.size < 3 || candidateHashes.all { it == 0L }) {
            return DuplicateClipMatchResult(
                isDuplicate = false,
                matchType = DuplicateMatchType.NONE,
                similarityScore = 0f
            )
        }

        var bestSimilarity = 0f

        for (entry in history) {
            val entryHashes = entry.frameHashes.mapNotNull(::hexToLong)
            if (entryHashes.size < 3 || entryHashes.all { it == 0L }) continue

            val durationRatio = if (candidate.durationMs > 0L && entry.durationMs > 0L) {
                minOf(candidate.durationMs, entry.durationMs).toFloat() /
                    maxOf(candidate.durationMs, entry.durationMs).toFloat()
            } else {
                1f
            }

            val alignedCount = minOf(candidateHashes.size, entryHashes.size)
            var alignedSum = 0
            for (i in 0 until alignedCount) {
                alignedSum += hammingDistance(candidateHashes[i], entryHashes[i])
            }
            val avgAlignedDist = alignedSum.toFloat() / alignedCount.toFloat()
            val alignedSimilarity = (1f - avgAlignedDist / 64f).coerceIn(0f, 1f)
            if (alignedSimilarity > bestSimilarity) {
                bestSimilarity = alignedSimilarity
            }
            if (avgAlignedDist <= MAX_ALIGNED_HAMMING_DISTANCE && durationRatio >= 0.45f) {
                return DuplicateClipMatchResult(
                    isDuplicate = true,
                    matchType = DuplicateMatchType.VISUAL_SIMILARITY,
                    similarityScore = alignedSimilarity
                )
            }

            val minOverlap = if (minOf(candidateHashes.size, entryHashes.size) <= 4) 3 else 4
            for (offset in -2..2) {
                if (offset == 0) continue
                var sum = 0
                var count = 0
                for (i in candidateHashes.indices) {
                    val j = i + offset
                    if (j in entryHashes.indices) {
                        sum += hammingDistance(candidateHashes[i], entryHashes[j])
                        count++
                    }
                }
                if (count >= minOverlap) {
                    val avgShiftDist = sum.toFloat() / count.toFloat()
                    val shiftSimilarity = (1f - avgShiftDist / 64f).coerceIn(0f, 1f)
                    if (shiftSimilarity > bestSimilarity) {
                        bestSimilarity = shiftSimilarity
                    }
                    if (avgShiftDist <= MAX_SHIFTED_HAMMING_DISTANCE && durationRatio >= 0.35f) {
                        return DuplicateClipMatchResult(
                            isDuplicate = true,
                            matchType = DuplicateMatchType.VISUAL_SIMILARITY,
                            similarityScore = shiftSimilarity
                        )
                    }
                }
            }
        }

        return DuplicateClipMatchResult(
            isDuplicate = false,
            matchType = DuplicateMatchType.NONE,
            similarityScore = bestSimilarity
        )
    }

    fun computePhotoFingerprint(filePath: String): WaterClipFingerprint? {
        val file = File(filePath)
        if (!file.exists() || !file.isFile || file.length() <= 0L) return null
        val sha256 = BitmapMemoryHelper.sha256HexFromFile(file)
        if (sha256.isBlank()) return null

        val profile = PerformanceRuntime.currentProfile
        val decoded = BitmapMemoryHelper.decodeSampledBitmapFromFile(
            filePath = filePath,
            maxDimPx = 256,
            preferRgb565 = profile.preferRgb565
        ) ?: return WaterClipFingerprint(
            sha256 = sha256,
            frameHashes = emptyList(),
            durationMs = 0L
        )
        var scaledHash: Bitmap? = null
        return try {
            scaledHash = Bitmap.createScaledBitmap(decoded, 9, 8, true)
            val dHashHex = longToHex(computeDHashFrom9x8Luma(extract9x8Luma(scaledHash)))
            WaterClipFingerprint(
                sha256 = sha256,
                frameHashes = listOf(dHashHex),
                durationMs = 0L
            )
        } finally {
            runCatching {
                if (scaledHash != null && scaledHash !== decoded && !scaledHash.isRecycled) {
                    scaledHash.recycle()
                }
            }
            runCatching { if (!decoded.isRecycled) decoded.recycle() }
        }
    }

    fun findDuplicatePhoto(
        candidate: WaterClipFingerprint,
        history: List<WaterClipFingerprint>
    ): DuplicateClipMatchResult {
        if (history.isEmpty()) {
            return DuplicateClipMatchResult(false, DuplicateMatchType.NONE, 0f)
        }
        if (candidate.sha256.isNotBlank() &&
            history.any { it.sha256.equals(candidate.sha256, ignoreCase = true) }
        ) {
            return DuplicateClipMatchResult(true, DuplicateMatchType.EXACT_FILE, 1.0f)
        }
        val candHash = candidate.frameHashes.firstOrNull()?.let(::hexToLong)
            ?: return DuplicateClipMatchResult(false, DuplicateMatchType.NONE, 0f)
        if (candHash == 0L) return DuplicateClipMatchResult(false, DuplicateMatchType.NONE, 0f)

        var bestSim = 0f
        for (entry in history) {
            val entryHash = entry.frameHashes.firstOrNull()?.let(::hexToLong) ?: continue
            if (entryHash == 0L) continue
            val dist = hammingDistance(candHash, entryHash)
            val sim = (1f - dist / 64f).coerceIn(0f, 1f)
            if (sim > bestSim) bestSim = sim
            if (dist <= 7) {
                return DuplicateClipMatchResult(true, DuplicateMatchType.VISUAL_SIMILARITY, sim)
            }
        }
        return DuplicateClipMatchResult(false, DuplicateMatchType.NONE, bestSim)
    }

    fun encodeHistory(fingerprints: List<WaterClipFingerprint>): String {
        return fingerprints
            .filter { it.sha256.isNotBlank() }
            .joinToString(separator = "\n") { fp ->
                val cleanSha = fp.sha256.replace("|", "").replace("\n", "")
                val cleanHashes = fp.frameHashes.joinToString(",") { it.replace("|", "").replace(",", "") }
                "$cleanSha|${fp.durationMs}|${fp.recordedAtMillis}|$cleanHashes"
            }
    }

    fun decodeHistory(raw: String?): List<WaterClipFingerprint> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .mapNotNull { line ->
                val parts = line.split("|")
                if (parts.size < 4) return@mapNotNull null
                val sha = parts[0].trim()
                if (sha.isBlank()) return@mapNotNull null
                val durationMs = parts[1].toLongOrNull() ?: 0L
                val recordedAt = parts[2].toLongOrNull() ?: 0L
                val hashes = parts[3]
                    .split(",")
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                WaterClipFingerprint(
                    sha256 = sha,
                    frameHashes = hashes,
                    durationMs = durationMs,
                    recordedAtMillis = recordedAt
                )
            }
            .toList()
    }
}
