package com.example.audio

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.util.Log
import java.io.File

private const val TAG = "VoiceRecorderHelper"
private const val MAX_RECORDING_MS = 45_000

/**
 * Lightweight AAC (.m4a) voice recorder supporting both ephemeral cache recordings
 * (for speech transcription) and persistent personal voice clips stored in filesDir.
 */
class VoiceRecorderHelper(private val context: Context) {

    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var deleteOnCancel: Boolean = true
    var isRecording: Boolean = false
        private set

    fun startRecording(onMaxDurationReached: (() -> Unit)? = null): Boolean {
        val file = File(context.cacheDir, "voice_tx_${System.currentTimeMillis()}.m4a")
        return startRecordingInternal(file, removeOnCancel = true, onMaxDurationReached = onMaxDurationReached)
    }

    fun startRecordingToFile(
        targetFile: File,
        onMaxDurationReached: (() -> Unit)? = null
    ): Boolean {
        return startRecordingInternal(targetFile, removeOnCancel = true, onMaxDurationReached = onMaxDurationReached)
    }

    private fun startRecordingInternal(
        file: File,
        removeOnCancel: Boolean,
        onMaxDurationReached: (() -> Unit)?
    ): Boolean {
        if (isRecording) return true
        return try {
            file.parentFile?.mkdirs()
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
                setAudioEncodingBitRate(48_000)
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
            deleteOnCancel = removeOnCancel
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
        val shouldDelete = deleteOnCancel
        recorder = null
        outputFile = null
        isRecording = false
        runCatching { currentRecorder?.stop() }
        runCatching { currentRecorder?.release() }
        if (shouldDelete) {
            runCatching { file?.delete() }
        }
    }
}

class VoiceClipPlayer {
    private var mediaPlayer: MediaPlayer? = null

    fun playFile(
        filePath: String,
        onCompletion: (() -> Unit)? = null,
        onError: (() -> Unit)? = null
    ): Boolean {
        stop()
        val file = File(filePath)
        if (!file.exists() || file.length() <= 0L) {
            onError?.invoke()
            return false
        }
        return try {
            val player = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                setOnCompletionListener {
                    stop()
                    onCompletion?.invoke()
                }
                setOnErrorListener { _, _, _ ->
                    stop()
                    onError?.invoke()
                    true
                }
                prepare()
                start()
            }
            mediaPlayer = player
            true
        } catch (e: Exception) {
            Log.w(TAG, "Unable to play recorded voice clip", e)
            stop()
            onError?.invoke()
            false
        }
    }

    fun stop() {
        val current = mediaPlayer
        mediaPlayer = null
        if (current != null) {
            runCatching {
                if (current.isPlaying) current.stop()
            }
            runCatching { current.release() }
        }
    }
}
