package com.example.performance

import android.content.Context
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.InputStream
import java.security.MessageDigest

object BitmapMemoryHelper {

    fun computeInSampleSize(
        rawWidth: Int,
        rawHeight: Int,
        maxDimPx: Int
    ): Int {
        val safeMax = maxDimPx.coerceAtLeast(32)
        val longest = maxOf(rawWidth, rawHeight).coerceAtLeast(1)
        var sample = 1
        while ((longest / sample) > safeMax * 2) {
            sample *= 2
        }
        if ((longest / sample) > safeMax && (longest / (sample * 2)) >= (safeMax * 3) / 4) {
            sample *= 2
        }
        return sample.coerceAtLeast(1)
    }

    fun scaleDownToMaxDim(
        bitmap: Bitmap,
        maxDimPx: Int
    ): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        val longest = maxOf(w, h)
        if (longest <= maxDimPx || maxDimPx <= 0) return bitmap
        val ratio = maxDimPx.toFloat() / longest.toFloat()
        val targetW = (w * ratio).toInt().coerceAtLeast(1)
        val targetH = (h * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }

    fun decodeSampledBitmapFromFile(
        filePath: String,
        maxDimPx: Int,
        preferRgb565: Boolean
    ): Bitmap? {
        val file = File(filePath)
        if (!file.exists() || !file.isFile || file.length() <= 0L) return null
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            val sample = computeInSampleSize(bounds.outWidth, bounds.outHeight, maxDimPx)
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = if (preferRgb565) Bitmap.Config.RGB_565 else Bitmap.Config.ARGB_8888
                inDither = preferRgb565
            }
            val decoded = BitmapFactory.decodeFile(file.absolutePath, opts) ?: return null
            val scaled = scaleDownToMaxDim(decoded, maxDimPx)
            if (scaled !== decoded && !decoded.isRecycled) {
                decoded.recycle()
            }
            scaled
        }.getOrNull()
    }

    fun decodeSampledBitmapFromResource(
        resources: Resources,
        resId: Int,
        maxDimPx: Int,
        preferRgb565: Boolean
    ): Bitmap? {
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeResource(resources, resId, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            val sample = computeInSampleSize(bounds.outWidth, bounds.outHeight, maxDimPx)
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = if (preferRgb565) Bitmap.Config.RGB_565 else Bitmap.Config.ARGB_8888
                inDither = preferRgb565
            }
            val decoded = BitmapFactory.decodeResource(resources, resId, opts) ?: return null
            val scaled = scaleDownToMaxDim(decoded, maxDimPx)
            if (scaled !== decoded && !decoded.isRecycled) {
                decoded.recycle()
            }
            scaled
        }.getOrNull()
    }

    fun decodeSampledBitmapFromUri(
        context: Context,
        uri: Uri,
        maxDimPx: Int,
        preferRgb565: Boolean
    ): Bitmap? {
        return runCatching {
            val raw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val source = ImageDecoder.createSource(context.contentResolver, uri)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val sample = computeInSampleSize(info.size.width, info.size.height, maxDimPx)
                    if (sample > 1) {
                        decoder.setTargetSampleSize(sample)
                    }
                }
            } else {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, bounds)
                }
                val sample = if (bounds.outWidth > 0 && bounds.outHeight > 0) {
                    computeInSampleSize(bounds.outWidth, bounds.outHeight, maxDimPx)
                } else {
                    2
                }
                val opts = BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = if (preferRgb565) Bitmap.Config.RGB_565 else Bitmap.Config.ARGB_8888
                    inDither = preferRgb565
                }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, opts)
                }
            } ?: return null

            val scaled = scaleDownToMaxDim(raw, maxDimPx)
            if (scaled !== raw && !raw.isRecycled) {
                raw.recycle()
            }
            scaled
        }.getOrNull()
    }

    fun sha256HexFromFile(file: File): String {
        if (!file.exists() || !file.isFile) return ""
        return runCatching {
            FileInputStream(file).use { input -> sha256HexFromStream(input) }
        }.getOrDefault("")
    }

    fun sha256HexFromUri(context: Context, uri: Uri): String {
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                sha256HexFromStream(input)
            }.orEmpty()
        }.getOrDefault("")
    }

    fun sha256HexFromStream(input: InputStream): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(32 * 1024)
        while (true) {
            val read = input.read(buffer)
            if (read <= 0) break
            digest.update(buffer, 0, read)
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    fun readStreamBounded(input: InputStream, maxBytes: Int): ByteArray? {
        if (maxBytes <= 0) return ByteArray(0)
        val out = ByteArrayOutputStream(minOf(maxBytes, 64 * 1024))
        val buffer = ByteArray(16 * 1024)
        var total = 0
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            total += read
            if (total > maxBytes) {
                return null
            }
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }
}
