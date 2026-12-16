package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.model.BedtimeStory
import com.example.model.BuddyVoicePersona
import com.example.model.CustomVoiceSlot
import com.example.model.SleepAmbientTrack
import com.example.model.SleepTimerOption
import com.example.model.StoryVoiceCadence
import com.example.model.VoicePreferencesState
import com.example.model.builtInBedtimeStories
import com.example.model.personalizeStoryText
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

data class SleepAudioPlaybackState(
    val selectedTrack: SleepAmbientTrack = SleepAmbientTrack.SOFT_RAIN,
    val isAmbientPlaying: Boolean = false,
    val selectedStory: BedtimeStory = builtInBedtimeStories.first(),
    val isStoryPlaying: Boolean = false,
    val currentParagraphIndex: Int = 0,
    val storyCadence: StoryVoiceCadence = StoryVoiceCadence.SLEEPY_SLOW,
    val childName: String = "Buddy",
    val mascotName: String = "Sprout",
    val timerOption: SleepTimerOption = SleepTimerOption.MIN_30,
    val timerRemainingSeconds: Int = 0,
    val ttsReady: Boolean = false,
    val selectedVoicePersona: BuddyVoicePersona = BuddyVoicePersona.SUNNY_STORYTELLER,
    val statusNote: String = "100% offline calming audio ready ✨"
) {
    val isAnythingPlaying: Boolean get() = isAmbientPlaying || isStoryPlaying

    fun resolvedStoryTitle(): String = personalizeStoryText(selectedStory.title, childName, mascotName)

    fun resolvedParagraph(index: Int): String {
        val raw = selectedStory.paragraphs.getOrNull(index) ?: selectedStory.paragraphs.firstOrNull().orEmpty()
        return personalizeStoryText(raw, childName, mascotName)
    }
}

class SleepAudioEngine(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _state = MutableStateFlow(SleepAudioPlaybackState())
    val state: StateFlow<SleepAudioPlaybackState> = _state.asStateFlow()

    private var ambientJob: Job? = null
    private var timerJob: Job? = null

    private var tts: TextToSpeech? = null
    private var ttsInitialized = false
    private var pendingStoryPlay = false
    private var pendingCheerText: String? = null
    private var pendingCheerPersona: BuddyVoicePersona? = null
    private var onStoryCompletedListener: (() -> Unit)? = null
    private var voicePrefs: VoicePreferencesState = VoicePreferencesState()
    private val customClipPlayer = VoiceClipPlayer()

    fun setOnStoryCompletedListener(listener: () -> Unit) {
        onStoryCompletedListener = listener
    }

    fun updateVoicePreferences(prefs: VoicePreferencesState) {
        voicePrefs = prefs
        if (_state.value.selectedVoicePersona != prefs.selectedPersona) {
            _state.value = _state.value.copy(selectedVoicePersona = prefs.selectedPersona)
        }
    }

    fun setStoryPersonalization(childName: String, mascotName: String) {
        val cleanChild = childName.trim().ifBlank { "Buddy" }
        val cleanMascot = mascotName.trim().ifBlank { "Sprout" }
        if (_state.value.childName != cleanChild || _state.value.mascotName != cleanMascot) {
            _state.value = _state.value.copy(childName = cleanChild, mascotName = cleanMascot)
        }
    }

    fun selectStoryCadence(cadence: StoryVoiceCadence) {
        _state.value = _state.value.copy(
            storyCadence = cadence,
            statusNote = "${cadence.emoji} Voice tone: ${cadence.label}"
        )
        if (_state.value.isStoryPlaying && ttsInitialized) {
            speakStoryParagraph(_state.value.currentParagraphIndex)
        }
    }

    fun speakBuddyCheer(rawMessage: String, quietHoursActive: Boolean = false) {
        if (quietHoursActive || _state.value.isStoryPlaying) return
        val cleanSpeech = sanitizeForSpeech(rawMessage)
        if (cleanSpeech.isBlank()) return
        if (ttsInitialized && tts != null) {
            speakCheerInternal(cleanSpeech, voicePrefs.selectedPersona)
        } else {
            pendingCheerText = cleanSpeech
            pendingCheerPersona = voicePrefs.selectedPersona
            initTtsIfNeeded()
        }
    }

    fun speakReminderWithOptionalCustomVoice(
        slot: CustomVoiceSlot,
        fallbackText: String,
        quietHoursActive: Boolean = false
    ) {
        if (quietHoursActive || _state.value.isStoryPlaying) return
        val clip = voicePrefs.clipFor(slot)
        if (voicePrefs.preferCustomRecordings && clip != null && File(clip.filePath).exists()) {
            val played = customClipPlayer.playFile(
                filePath = clip.filePath,
                onError = { speakBuddyCheer(fallbackText, quietHoursActive = false) }
            )
            if (played) return
        }
        speakBuddyCheer(fallbackText, quietHoursActive = false)
    }

    fun previewVoicePersona(persona: BuddyVoicePersona, childName: String, mascotName: String) {
        val sample = sanitizeForSpeech(
            "Hi $childName! I'm $mascotName using the ${persona.title} voice. Let's stay hydrated and shine bright!"
        )
        if (ttsInitialized && tts != null) {
            speakCheerInternal(sample, persona)
        } else {
            pendingCheerText = sample
            pendingCheerPersona = persona
            initTtsIfNeeded()
        }
    }

    fun playCustomVoiceClip(filePath: String, onFinished: (() -> Unit)? = null): Boolean {
        return customClipPlayer.playFile(
            filePath = filePath,
            onCompletion = onFinished,
            onError = onFinished
        )
    }

    fun stopCustomVoicePreview() {
        customClipPlayer.stop()
    }

    fun selectAmbientTrack(track: SleepAmbientTrack) {
        val wasPlaying = _state.value.isAmbientPlaying
        _state.value = _state.value.copy(
            selectedTrack = track,
            statusNote = "${track.emoji} ${track.title} selected"
        )
        if (wasPlaying) {
            startAmbient()
        }
    }

    fun toggleAmbient() {
        if (_state.value.isAmbientPlaying) {
            stopAmbient()
        } else {
            startAmbient()
        }
    }

    fun startAmbient() {
        ambientJob?.cancel()
        val track = _state.value.selectedTrack
        ensureTimerStartedIfIdle()
        _state.value = _state.value.copy(
            isAmbientPlaying = true,
            statusNote = "Playing ${track.emoji} ${track.title} offline"
        )

        ambientJob = scope.launch {
            val sampleRate = 22050
            val chunkSamples = 2048
            val minBufBytes = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(chunkSamples * 2 * 2)

            var audioTrack: AudioTrack? = null
            try {
                audioTrack = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBufBytes)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
                audioTrack.play()

                val pcm = ShortArray(chunkSamples)
                var lp = 0f
                var lp2 = 0f
                var sampleCounter = 0L
                val rng = Random(System.currentTimeMillis())

                while (isActive && _state.value.isAmbientPlaying) {
                    val activeTrack = _state.value.selectedTrack
                    val timerSec = _state.value.timerRemainingSeconds
                    val fadeOutFactor = if (timerSec in 1..8) (timerSec / 8f) else 1f
                    val fadeInFactor = (sampleCounter.toFloat() / (sampleRate * 1.4f)).coerceIn(0f, 1f)
                    val storyDuck = if (_state.value.isStoryPlaying) 0.42f else 1f
                    val gain = 0.24f * fadeInFactor * fadeOutFactor * storyDuck

                    for (i in 0 until chunkSamples) {
                        val t = sampleCounter.toDouble() / sampleRate.toDouble()
                        val white = rng.nextFloat() * 2f - 1f
                        val sample = when (activeTrack) {
                            SleepAmbientTrack.SOFT_RAIN -> {
                                lp = lp * 0.90f + white * 0.10f
                                val sparkle = if (rng.nextInt(900) == 0) (rng.nextFloat() - 0.5f) * 0.45f else 0f
                                lp * 1.4f + sparkle
                            }
                            SleepAmbientTrack.OCEAN_WAVES -> {
                                lp = lp * 0.96f + white * 0.04f
                                val wave = (0.38f + 0.62f * ((sin(2.0 * PI * 0.11 * t) + 1.0) * 0.5).toFloat())
                                lp * 2.2f * wave
                            }
                            SleepAmbientTrack.FOREST_NIGHT -> {
                                lp = lp * 0.95f + white * 0.05f
                                val gate = ((sin(2.0 * PI * 0.28 * t) + 1.0) * 0.5).toFloat()
                                val cricket = if (gate > 0.78f) {
                                    (sin(2.0 * PI * 4250.0 * t) * 0.035 * ((sin(2.0 * PI * 18.0 * t) + 1.0) * 0.5)).toFloat()
                                } else {
                                    0f
                                }
                                lp * 1.3f + cricket
                            }
                            SleepAmbientTrack.WARM_FAN -> {
                                lp = lp * 0.94f + white * 0.06f
                                lp2 = lp2 * 0.92f + lp * 0.08f
                                lp2 * 2.5f
                            }
                        }
                        val scaled = (sample * gain * Short.MAX_VALUE).toInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        pcm[i] = scaled.toShort()
                        sampleCounter++
                    }
                    audioTrack.write(pcm, 0, chunkSamples)
                }
            } catch (e: Exception) {
                Log.w(TAG, "Ambient audio synthesis stopped cleanly", e)
            } finally {
                runCatching {
                    audioTrack?.pause()
                    audioTrack?.flush()
                    audioTrack?.release()
                }
            }
        }
    }

    fun stopAmbient() {
        ambientJob?.cancel()
        ambientJob = null
        _state.value = _state.value.copy(
            isAmbientPlaying = false,
            statusNote = if (_state.value.isStoryPlaying) "Story narration playing 📖" else "Sleep audio paused"
        )
        stopTimerIfIdle()
    }

    fun selectStory(story: BedtimeStory) {
        val wasPlaying = _state.value.isStoryPlaying
        _state.value = _state.value.copy(
            selectedStory = story,
            currentParagraphIndex = 0,
            statusNote = "${story.emoji} ${story.title} ready"
        )
        if (wasPlaying) {
            startStory()
        }
    }

    fun toggleStory() {
        if (_state.value.isStoryPlaying) {
            stopStory()
        } else {
            startStory()
        }
    }

    fun startStory() {
        ensureTimerStartedIfIdle()
        val resolvedTitle = _state.value.resolvedStoryTitle()
        _state.value = _state.value.copy(
            isStoryPlaying = true,
            currentParagraphIndex = 0,
            statusNote = "Narrating ${_state.value.selectedStory.emoji} $resolvedTitle..."
        )
        val introClip = voicePrefs.clipFor(CustomVoiceSlot.STORY_INTRO)
        if (voicePrefs.preferCustomRecordings && introClip != null && File(introClip.filePath).exists()) {
            val startedIntro = customClipPlayer.playFile(
                filePath = introClip.filePath,
                onCompletion = {
                    if (_state.value.isStoryPlaying) {
                        if (ttsInitialized && tts != null) {
                            speakStoryParagraph(0)
                        } else {
                            pendingStoryPlay = true
                            initTtsIfNeeded()
                        }
                    }
                },
                onError = {
                    if (_state.value.isStoryPlaying) {
                        if (ttsInitialized && tts != null) {
                            speakStoryParagraph(0)
                        } else {
                            pendingStoryPlay = true
                            initTtsIfNeeded()
                        }
                    }
                }
            )
            if (startedIntro) return
        }
        if (ttsInitialized && tts != null) {
            speakStoryParagraph(0)
        } else {
            pendingStoryPlay = true
            initTtsIfNeeded()
        }
    }

    fun jumpToStoryParagraph(index: Int) {
        val safeIdx = index.coerceIn(0, (_state.value.selectedStory.paragraphs.size - 1).coerceAtLeast(0))
        _state.value = _state.value.copy(currentParagraphIndex = safeIdx)
        if (_state.value.isStoryPlaying && ttsInitialized) {
            speakStoryParagraph(safeIdx)
        }
    }

    fun stopStory() {
        pendingStoryPlay = false
        customClipPlayer.stop()
        runCatching { tts?.stop() }
        _state.value = _state.value.copy(
            isStoryPlaying = false,
            statusNote = if (_state.value.isAmbientPlaying) {
                "Playing ${_state.value.selectedTrack.emoji} ${_state.value.selectedTrack.title}"
            } else {
                "Story paused"
            }
        )
        stopTimerIfIdle()
    }

    fun selectTimerOption(option: SleepTimerOption) {
        _state.value = _state.value.copy(
            timerOption = option,
            timerRemainingSeconds = if (_state.value.isAnythingPlaying) option.minutes * 60 else 0
        )
        if (_state.value.isAnythingPlaying) {
            restartTimer(option.minutes * 60)
        }
    }

    fun stopAll() {
        ambientJob?.cancel()
        ambientJob = null
        timerJob?.cancel()
        timerJob = null
        pendingStoryPlay = false
        customClipPlayer.stop()
        runCatching { tts?.stop() }
        _state.value = _state.value.copy(
            isAmbientPlaying = false,
            isStoryPlaying = false,
            timerRemainingSeconds = 0,
            statusNote = "Sleep audio stopped"
        )
    }

    fun release() {
        stopAll()
        customClipPlayer.stop()
        runCatching { tts?.shutdown() }
        tts = null
        ttsInitialized = false
        scope.cancel()
    }

    private fun initTtsIfNeeded() {
        if (tts != null) return
        try {
            tts = TextToSpeech(appContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    runCatching {
                        tts?.language = Locale.getDefault()
                        tts?.setSpeechRate(0.84f)
                        tts?.setPitch(0.94f)
                        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                            override fun onStart(utteranceId: String?) = Unit
                            override fun onDone(utteranceId: String?) {
                                val parts = utteranceId?.removePrefix("story_p_")?.toIntOrNull() ?: return
                                if (!_state.value.isStoryPlaying) return
                                val nextIndex = parts + 1
                                val total = _state.value.selectedStory.paragraphs.size
                                if (nextIndex < total) {
                                    scope.launch(Dispatchers.Main) {
                                        if (_state.value.isStoryPlaying) {
                                            _state.value = _state.value.copy(currentParagraphIndex = nextIndex)
                                            delay(650L)
                                            if (_state.value.isStoryPlaying) {
                                                speakStoryParagraph(nextIndex)
                                            }
                                        }
                                    }
                                } else {
                                    scope.launch(Dispatchers.Main) {
                                        _state.value = _state.value.copy(
                                            isStoryPlaying = false,
                                            currentParagraphIndex = 0,
                                            statusNote = "Story finished — sweet dreams 🌙✨"
                                        )
                                        onStoryCompletedListener?.invoke()
                                        stopTimerIfIdle()
                                    }
                                }
                            }

                            @Deprecated("Deprecated in Java")
                            override fun onError(utteranceId: String?) {
                                _state.value = _state.value.copy(
                                    isStoryPlaying = false,
                                    statusNote = "Offline voice narrator unavailable on this device"
                                )
                            }
                        })
                    }
                    ttsInitialized = true
                    _state.value = _state.value.copy(ttsReady = true)
                    val pendingCheer = pendingCheerText
                    if (pendingStoryPlay) {
                        pendingStoryPlay = false
                        speakStoryParagraph(_state.value.currentParagraphIndex)
                    } else if (!pendingCheer.isNullOrBlank()) {
                        val persona = pendingCheerPersona ?: voicePrefs.selectedPersona
                        pendingCheerText = null
                        pendingCheerPersona = null
                        speakCheerInternal(pendingCheer, persona)
                    }
                } else {
                    _state.value = _state.value.copy(
                        isStoryPlaying = false,
                        ttsReady = false,
                        statusNote = "Device speech engine unavailable — enjoy soft ambient audio! 🌧️"
                    )
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to init TTS", e)
            _state.value = _state.value.copy(isStoryPlaying = false, ttsReady = false)
        }
    }

    private fun speakStoryParagraph(index: Int) {
        val story = _state.value.selectedStory
        if (index !in story.paragraphs.indices) return
        val paragraph = _state.value.resolvedParagraph(index)
        val cadence = _state.value.storyCadence
        val persona = voicePrefs.selectedPersona
        val params = Bundle()
        runCatching {
            val blendedRate = ((cadence.speechRate + persona.ttsRate) * 0.5f).coerceIn(0.70f, 1.25f)
            val blendedPitch = ((cadence.pitch + persona.ttsPitch) * 0.5f).coerceIn(0.75f, 1.30f)
            tts?.setSpeechRate(blendedRate)
            tts?.setPitch(blendedPitch)
            tts?.speak(paragraph, TextToSpeech.QUEUE_FLUSH, params, "story_p_$index")
        }
    }

    private fun speakCheerInternal(cleanSpeech: String, persona: BuddyVoicePersona) {
        val params = Bundle()
        runCatching {
            tts?.setSpeechRate(persona.ttsRate.coerceIn(0.75f, 1.25f))
            tts?.setPitch(persona.ttsPitch.coerceIn(0.75f, 1.30f))
            tts?.speak(cleanSpeech, TextToSpeech.QUEUE_FLUSH, params, "buddy_cheer_${System.currentTimeMillis()}")
        }
    }

    private fun sanitizeForSpeech(raw: String): String {
        return raw.replace(Regex("[^\\p{L}\\p{N}\\p{P}\\p{Z}]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun ensureTimerStartedIfIdle() {
        val cur = _state.value
        val seconds = if (cur.timerRemainingSeconds > 0) cur.timerRemainingSeconds else cur.timerOption.minutes * 60
        _state.value = cur.copy(timerRemainingSeconds = seconds)
        if (timerJob?.isActive != true) {
            restartTimer(seconds)
        }
    }

    private fun restartTimer(startSeconds: Int) {
        timerJob?.cancel()
        _state.value = _state.value.copy(timerRemainingSeconds = startSeconds)
        timerJob = scope.launch {
            while (isActive && _state.value.timerRemainingSeconds > 0 && _state.value.isAnythingPlaying) {
                delay(1_000L)
                val next = (_state.value.timerRemainingSeconds - 1).coerceAtLeast(0)
                _state.value = _state.value.copy(timerRemainingSeconds = next)
                if (next == 0) {
                    stopAll()
                    break
                }
            }
        }
    }

    private fun stopTimerIfIdle() {
        if (!_state.value.isAnythingPlaying) {
            timerJob?.cancel()
            timerJob = null
            _state.value = _state.value.copy(timerRemainingSeconds = 0)
        }
    }

    companion object {
        private const val TAG = "SleepAudioEngine"
    }
}
