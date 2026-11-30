package com.example.data

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.model.CheckInPhotoRecord
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PhotoPrivacyManager(private val context: Context) {

    private val photoDir: File
        get() = File(context.filesDir, "checkin_photos").apply {
            if (!exists()) mkdirs()
        }

    private val videoDir: File
        get() = File(context.filesDir, "checkin_videos").apply {
            if (!exists()) mkdirs()
        }

    fun createPrivateCaptureTarget(): Pair<File, Uri> {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val file = File(photoDir, "cup_${stamp}.jpg")
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        return file to uri
    }

    fun createPrivateVideoTarget(): Pair<File, Uri> {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val file = File(videoDir, "water_clip_${stamp}.mp4")
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        return file to uri
    }

    fun deleteTempVideo(filePath: String): Boolean {
        val target = File(filePath)
        val canonicalDir = videoDir.canonicalPath
        if (!target.canonicalPath.startsWith(canonicalDir)) return false
        return if (target.exists()) target.delete() else false
    }

    fun listLocalPhotos(approvedIds: Set<String>): List<CheckInPhotoRecord> {
        val files = photoDir.listFiles { f ->
            f.isFile && f.length() > 0L && (f.extension.equals("jpg", true) || f.extension.equals("png", true))
        } ?: return emptyList()

        return files
            .sortedByDescending { it.lastModified() }
            .map { file ->
                CheckInPhotoRecord(
                    id = file.name,
                    filePath = file.absolutePath,
                    capturedAtMillis = file.lastModified(),
                    approved = approvedIds.contains(file.name),
                    note = "Water cup check-in"
                )
            }
    }

    fun deletePhoto(filePath: String): Boolean {
        val target = File(filePath)
        val canonicalDir = photoDir.canonicalPath
        if (!target.canonicalPath.startsWith(canonicalDir)) return false
        return if (target.exists()) target.delete() else false
    }

    fun deleteAllPhotos(): Int {
        val files = photoDir.listFiles() ?: return 0
        var deleted = 0
        files.forEach { file ->
            if (file.isFile && file.delete()) deleted++
        }
        videoDir.listFiles()?.forEach { file ->
            if (file.isFile) file.delete()
        }
        return deleted
    }

    fun pruneOldPhotos(maxAgeMillis: Long = 7L * 24L * 60L * 60L * 1000L): Int {
        val cutoff = System.currentTimeMillis() - maxAgeMillis
        val files = photoDir.listFiles() ?: return 0
        var pruned = 0
        files.forEach { file ->
            if (file.isFile && file.lastModified() < cutoff && file.delete()) {
                pruned++
            }
        }
        videoDir.listFiles()?.forEach { file ->
            if (file.isFile && file.lastModified() < cutoff) file.delete()
        }
        return pruned
    }
}
