package com.example.audio

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import android.util.Log
import java.io.File

private const val TAG = "VoiceRecorderHelper"
private const val MAX_RECORDING_MS = 45_000

/**
 * Lightweight AAC (.m4a) voice recorder that writes into app cacheDir
 * and supports deterministic cleanup after Gemini audio transcription.
 */
class VoiceRecorderHelper(private val context: Context) {

    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null
    var isRecording: Boolean = false
        private set

    fun startRecording(onMaxDurationReached: (() -> Unit)? = null): Boolean {
        if (isRecording) return true
        return try {
            val file = File(context.cacheDir, "voice_tx_${System.currentTimeMillis()}.m4a")
            val mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mediaRecorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioChannels(1)
                setAudioSamplingRate(16_000)
                setAudioEncodingBitRate(32_000)
                setMaxDuration(MAX_RECORDING_MS)
                setOutputFile(file.absolutePath)
                setOnInfoListener { _, what, _ ->
                    if (what == MediaRecorder.MEDIA_RECORDER_INFO_MAX_DURATION_REACHED) {
                        onMaxDurationReached?.invoke()
                    }
                }
                prepare()
                start()
            }
            recorder = mediaRecorder
            outputFile = file
            isRecording = true
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start voice recording", e)
            cancelAndDelete()
            false
        }
    }

    fun stopAndReturnFile(): File? {
        if (!isRecording) return null
        val file = outputFile
        val currentRecorder = recorder
        recorder = null
        outputFile = null
        isRecording = false
        return try {
            currentRecorder?.stop()
            currentRecorder?.release()
            file?.takeIf { it.exists() && it.length() > 0L }
        } catch (e: Exception) {
            Log.w(TAG, "Voice recording stopped early or empty", e)
            runCatching { currentRecorder?.release() }
            runCatching { file?.delete() }
            null
        }
    }

    fun cancelAndDelete() {
        val currentRecorder = recorder
        val file = outputFile
        recorder = null
        outputFile = null
        isRecording = false
        runCatching { currentRecorder?.stop() }
        runCatching { currentRecorder?.release() }
        runCatching { file?.delete() }
    }
}
