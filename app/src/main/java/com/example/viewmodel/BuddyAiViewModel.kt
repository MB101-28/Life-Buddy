package com.example.viewmodel

import android.Manifest
import android.annotation.SuppressLint
import android.app.Application
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.DuplicateMatchType
import com.example.ai.FastVideoCheckBundle
import com.example.ai.OfflineBuddyIntelligence
import com.example.ai.WaterVideoFingerprintEngine
import com.example.data.LocalPreferencesStore
import com.example.data.NetworkMonitor
import com.example.model.MAX_DAILY_SCREEN_TIME_MINUTES
import com.example.model.MascotConfig
import com.example.model.MuscleGroup
import com.example.model.ScreenResetActivity
import com.example.model.formatMinutesAsHoursAndMinutes
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.LiveSession
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.liveGenerationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

data class BuddyChatMessage(
    val id: String,
    val fromUser: Boolean,
    val text: String,
    val isStreaming: Boolean = false
)

sealed interface LiveVoiceState {
    data object Idle : LiveVoiceState
    data object Connecting : LiveVoiceState
    data class Active(
        val userTranscript: String = "",
        val buddyTranscript: String = "",
        val isOfflineMode: Boolean = false
    ) : LiveVoiceState
    data class Error(val message: String) : LiveVoiceState
}

sealed interface MascotImageGenState {
    data object Idle : MascotImageGenState
    data object Generating : MascotImageGenState
    data class Success(val imagePath: String) : MascotImageGenState
    data class Error(val message: String) : MascotImageGenState
}

sealed interface BuddyTipState {
    data object Idle : BuddyTipState
    data object Loading : BuddyTipState
    data class Success(val tip: String, val usedOfflineAi: Boolean = false) : BuddyTipState
    data class Error(val message: String) : BuddyTipState
}

sealed interface WaterVideoVerificationState {
    data object Idle : WaterVideoVerificationState
    data object Analyzing : WaterVideoVerificationState
    data class Verified(
        val startedFull: Boolean,
        val finishedEmpty: Boolean,
        val feedback: String,
        val earnedPasscode: String,
        val usedOfflineVision: Boolean = false
    ) : WaterVideoVerificationState
    data class NeedsRetry(
        val startedFull: Boolean,
        val finishedEmpty: Boolean,
        val feedback: String,
        val usedOfflineVision: Boolean = false
    ) : WaterVideoVerificationState
    data class DuplicateClip(
        val matchType: DuplicateMatchType,
        val message: String
    ) : WaterVideoVerificationState
    data class Error(val message: String) : WaterVideoVerificationState
}

sealed interface MuscleCoachState {
    data object Idle : MuscleCoachState
    data class Loading(val muscleGroup: MuscleGroup) : MuscleCoachState
    data class Success(
        val muscleGroup: MuscleGroup,
        val answer: String,
        val usedOfflineAi: Boolean = false
    ) : MuscleCoachState
    data class Error(val message: String) : MuscleCoachState
}

sealed interface ActivityVideoVerificationState {
    data object Idle : ActivityVideoVerificationState
    data object Analyzing : ActivityVideoVerificationState
    data class Verified(
        val activity: ScreenResetActivity,
        val feedback: String,
        val usedOfflineVision: Boolean = false
    ) : ActivityVideoVerificationState
    data class NeedsRetry(
        val activity: ScreenResetActivity,
        val feedback: String,
        val usedOfflineVision: Boolean = false
    ) : ActivityVideoVerificationState
    data class Error(val message: String) : ActivityVideoVerificationState
}

sealed interface MascotUpdateState {
    data object Idle : MascotUpdateState
    data object Loading : MascotUpdateState
    data class Success(val message: String, val usedOfflineAi: Boolean = false) : MascotUpdateState
    data class Error(val message: String) : MascotUpdateState
}

class BuddyAiViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val networkMonitor = NetworkMonitor(appContext)
    private val localStore = LocalPreferencesStore(appContext)

    val isOnline: StateFlow<Boolean> = networkMonitor.isOnlineFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), networkMonitor.isOnlineNow())

    private var cachedWaterCount: Int = 0
    private var cachedMovementCount: Int = 0
    private var cachedScreenUsedMinutes: Int = 0
    private var cachedScreenLimitMinutes: Int = MAX_DAILY_SCREEN_TIME_MINUTES

    @OptIn(PublicPreviewAPI::class)
    private var activeLiveSession: LiveSession? = null
    private var liveVoiceJob: Job? = null
    private var offlineSpeechRecognizer: SpeechRecognizer? = null
    private var offlineTts: TextToSpeech? = null
    private var offlineTtsReady: Boolean = false
    private var isOfflineVoiceLoopActive: Boolean = false
    private var activeVoiceChildName: String = "Buddy"

    fun updateLiveStats(
        waterCount: Int,
        movementCount: Int,
        screenUsedMinutes: Int,
        screenLimitMinutes: Int
    ) {
        cachedWaterCount = waterCount
        cachedMovementCount = movementCount
        cachedScreenUsedMinutes = screenUsedMinutes
        cachedScreenLimitMinutes = screenLimitMinutes
    }

    private val model by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            systemInstruction = content {
                text(
                    "You are LifeBuddy, a cheerful, gentle, kid-safe wellness buddy for children ages 6 to 12. " +
                        "Use warm, encouraging, easy-to-read language and friendly emojis. " +
                        "Focus on hydration, fun stretches, beginner posture-safe workouts, outdoor play, calming bedtime habits, and positive routines. " +
                        "Never mention calories, weight, dieting, or body image. Never shame missed habits. " +
                        "Never give medical diagnoses or ask for personal information. Keep answers concise (2-4 short sentences or a playful list)."
                )
            }
        )
    }

    @OptIn(PublicPreviewAPI::class)
    private val liveVoiceModel by lazy {
        Firebase.ai.liveModel(
            modelName = "gemini-3.8-live",
            generationConfig = liveGenerationConfig {
                responseModality = ResponseModality.AUDIO
                speechConfig = SpeechConfig(voice = Voice("AOEDE"))
            },
            systemInstruction = content {
                text(
                    "You are LifeBuddy, a cheerful, gentle, kid-safe voice wellness buddy for children ages 6 to 12. " +
                        "Speak warmly in short, natural 1-2 sentence replies about hydration, fun stretches, outdoor play, and calming bedtime habits. " +
                        "Never mention calories, weight, dieting, or body image. Never give medical advice or ask for personal info."
                )
            }
        )
    }

    private val mascotImageModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
            }
        )
    }

    private val waterVerificationSchema = Schema.obj(
        properties = mapOf(
            "startedWithFullGlass" to Schema.boolean(
                description = "True if panels 1 START and 2 MID show a full or nearly full glass, cup, or bottle of drinking water."
            ),
            "finishedUntilEmpty" to Schema.boolean(
                description = "True if panels 3 DRINK and 4 END show the child drinking from the glass/bottle until empty or clearly finished."
            ),
            "verifiedFullGlass" to Schema.boolean(
                description = "True only when BOTH startedWithFullGlass and finishedUntilEmpty are clearly observed across the 4-panel sequence."
            ),
            "encouragingFeedback" to Schema.string(
                description = "A warm, kid-friendly 1 to 2 sentence explanation with emojis telling the child what was observed or how to adjust and try again."
            )
        )
    )

    private val waterVerifierModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = waterVerificationSchema
            },
            systemInstruction = content {
                text(
                    "You inspect a chronological 4-panel storyboard image ('1 START', '2 MID', '3 DRINK', '4 END') from a short LifeBuddy hydration check-in clip. " +
                        "Check carefully: (1) Do early panels (1 START / 2 MID) show a clearly full glass, cup, or bottle of water? " +
                        "(2) Do later panels (3 DRINK / 4 END) show drinking until the water is finished or the cup is empty at the end? " +
                        "Only set verifiedFullGlass=true if both are true. Always reply with kind, encouraging, kid-safe feedback and friendly emojis."
                )
            }
        )
    }

    private val activityVerificationSchema = Schema.obj(
        properties = mapOf(
            "activityDetected" to Schema.boolean(
                description = "True if the 4-panel sequence shows a person actively engaged in a healthy off-screen physical, reading, drawing, chore, or outdoor activity."
            ),
            "matchesChosenActivity" to Schema.boolean(
                description = "True if the panels reasonably match the chosen healthy activity or active movement."
            ),
            "verifiedActivity" to Schema.boolean(
                description = "True only when activityDetected and matchesChosenActivity are both true."
            ),
            "encouragingFeedback" to Schema.string(
                description = "Warm 1-2 sentence kid-friendly feedback with emojis explaining what was observed."
            )
        )
    )

    private val activityVerifierModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = activityVerificationSchema
            },
            systemInstruction = content {
                text(
                    "You inspect a chronological 4-panel storyboard image ('1 START', '2 MID', '3 ACTIVE', '4 END') from LifeBuddy's 10-minute screen-time break clip. " +
                        "Check warmly whether a person is doing the chosen healthy activity (stretching, exercising, reading, chores, drawing, or outdoor play) " +
                        "and not just staring passively at a blank screen. Always encourage the child kindly with emojis."
                )
            }
        )
    }

    private val chatSession by lazy {
        model.startChat(
            history = listOf(
                content("user") { text("Hi LifeBuddy!") },
                content("model") {
                    text("Hi there! 🌿💧 I'm LifeBuddy! Ask me for a fun stretch idea, beginner tummy or back moves, or a cheerful tip today!")
                }
            )
        )
    }

    private val _messages = MutableStateFlow(
        listOf(
            BuddyChatMessage(
                id = "welcome",
                fromUser = false,
                text = "Hi there! 🌿💧 I'm LifeBuddy! Ask me for a fun stretch idea, beginner muscle tips, or tap Live Voice 🎙️ to talk anytime!"
            )
        )
    )
    val messages: StateFlow<List<BuddyChatMessage>> = _messages.asStateFlow()

    private val _isSending = MutableStateFlow(false)
    val isSending: StateFlow<Boolean> = _isSending.asStateFlow()

    private val _chatError = MutableStateFlow<String?>(null)
    val chatError: StateFlow<String?> = _chatError.asStateFlow()

    private val _liveVoiceState = MutableStateFlow<LiveVoiceState>(LiveVoiceState.Idle)
    val liveVoiceState: StateFlow<LiveVoiceState> = _liveVoiceState.asStateFlow()

    private val _mascotImageGenState = MutableStateFlow<MascotImageGenState>(MascotImageGenState.Idle)
    val mascotImageGenState: StateFlow<MascotImageGenState> = _mascotImageGenState.asStateFlow()

    private val _tipState = MutableStateFlow<BuddyTipState>(BuddyTipState.Idle)
    val tipState: StateFlow<BuddyTipState> = _tipState.asStateFlow()

    private val _waterVerificationState =
        MutableStateFlow<WaterVideoVerificationState>(WaterVideoVerificationState.Idle)
    val waterVerificationState: StateFlow<WaterVideoVerificationState> =
        _waterVerificationState.asStateFlow()

    private val _activityVerificationState =
        MutableStateFlow<ActivityVideoVerificationState>(ActivityVideoVerificationState.Idle)
    val activityVerificationState: StateFlow<ActivityVideoVerificationState> =
        _activityVerificationState.asStateFlow()

    private val _mascotUpdateState = MutableStateFlow<MascotUpdateState>(MascotUpdateState.Idle)
    val mascotUpdateState: StateFlow<MascotUpdateState> = _mascotUpdateState.asStateFlow()

    private val _muscleCoachState = MutableStateFlow<MuscleCoachState>(MuscleCoachState.Idle)
    val muscleCoachState: StateFlow<MuscleCoachState> = _muscleCoachState.asStateFlow()

    fun resetWaterVerificationState() {
        _waterVerificationState.value = WaterVideoVerificationState.Idle
    }

    fun resetActivityVerificationState() {
        _activityVerificationState.value = ActivityVideoVerificationState.Idle
    }

    fun dismissLiveVoiceError() {
        if (_liveVoiceState.value is LiveVoiceState.Error) {
            _liveVoiceState.value = LiveVoiceState.Idle
        }
    }

    fun resetMascotImageGenState() {
        _mascotImageGenState.value = MascotImageGenState.Idle
    }

    @OptIn(PublicPreviewAPI::class)
    @SuppressLint("MissingPermission")
    fun startLiveVoiceChat(childName: String) {
        if (_liveVoiceState.value is LiveVoiceState.Connecting ||
            _liveVoiceState.value is LiveVoiceState.Active
        ) {
            return
        }
        val micGranted = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!micGranted) {
            _liveVoiceState.value = LiveVoiceState.Error(
                "Microphone permission is needed to talk live with LifeBuddy! 🎙️"
            )
            return
        }
        if (!networkMonitor.isOnlineNow()) {
            startOfflineVoiceBuddy(childName)
            return
        }

        liveVoiceJob?.cancel()
        _liveVoiceState.value = LiveVoiceState.Connecting
        liveVoiceJob = viewModelScope.launch {
            try {
                val session = withTimeout(20_000L) {
                    liveVoiceModel.connect()
                }
                activeLiveSession = session
                _liveVoiceState.value = LiveVoiceState.Active(
                    userTranscript = "Listening to ${childName.ifBlank { "you" }}... 🎙️",
                    buddyTranscript = "Say hi to LifeBuddy! ✨",
                    isOfflineMode = false
                )
                session.startAudioConversation(
                    transcriptHandler = { userInput, modelOutput ->
                        val cur = _liveVoiceState.value as? LiveVoiceState.Active ?: LiveVoiceState.Active()
                        _liveVoiceState.value = cur.copy(
                            userTranscript = userInput?.text?.takeIf { it.isNotBlank() } ?: cur.userTranscript,
                            buddyTranscript = modelOutput?.text?.takeIf { it.isNotBlank() } ?: cur.buddyTranscript,
                            isOfflineMode = false
                        )
                    },
                    enableInterruptions = true
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Online live voice failed, trying offline voice buddy", e)
                closeActiveLiveSession()
                if (e is TimeoutCancellationException || OfflineBuddyIntelligence.isNetworkException(e)) {
                    startOfflineVoiceBuddy(childName)
                } else {
                    _liveVoiceState.value = LiveVoiceState.Error(
                        e.localizedMessage ?: "Live voice chat couldn't start right now."
                    )
                }
            }
        }
    }

    private fun startOfflineVoiceBuddy(childName: String) {
        val cleanName = childName.ifBlank { "Buddy" }
        activeVoiceChildName = cleanName
        isOfflineVoiceLoopActive = true
        _liveVoiceState.value = LiveVoiceState.Connecting

        viewModelScope.launch(Dispatchers.Main) {
            if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
                isOfflineVoiceLoopActive = false
                _liveVoiceState.value = LiveVoiceState.Error(
                    "On-device voice recognition isn't installed on this device, but Offline Chat & Read Aloud 🔊 still work!"
                )
                return@launch
            }
            initOfflineTtsIfNeeded {
                val greeting = "Hi $cleanName! Offline Voice Buddy is ready. Ask me about water, stretches, or sleep!"
                _liveVoiceState.value = LiveVoiceState.Active(
                    userTranscript = "Listening offline... 🎙️",
                    buddyTranscript = greeting,
                    isOfflineMode = true
                )
                speakOfflineText(greeting, utteranceId = "offline_voice_welcome") {
                    if (isOfflineVoiceLoopActive) {
                        listenWithOfflineRecognizer()
                    }
                }
            }
        }
    }

    private fun initOfflineTtsIfNeeded(onReady: () -> Unit) {
        val existing = offlineTts
        if (existing != null && offlineTtsReady) {
            onReady()
            return
        }
        offlineTts?.shutdown()
        offlineTtsReady = false
        var initializedTts: TextToSpeech? = null
        initializedTts = TextToSpeech(appContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                initializedTts?.language = java.util.Locale.getDefault()
                initializedTts?.setPitch(1.06f)
                initializedTts?.setSpeechRate(0.98f)
                offlineTtsReady = true
            }
            onReady()
        }
        offlineTts = initializedTts
    }

    private fun speakOfflineText(
        rawText: String,
        utteranceId: String,
        onFinished: () -> Unit = {}
    ) {
        val cleanSpeech = rawText.replace("**", "").trim()
        val tts = offlineTts
        if (tts == null || !offlineTtsReady || cleanSpeech.isBlank()) {
            onFinished()
            return
        }
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String?) {}
            override fun onDone(id: String?) {
                if (id == utteranceId) {
                    viewModelScope.launch(Dispatchers.Main) { onFinished() }
                }
            }
            @Deprecated("Deprecated in Java")
            override fun onError(id: String?) {
                if (id == utteranceId) {
                    viewModelScope.launch(Dispatchers.Main) { onFinished() }
                }
            }
        })
        tts.speak(cleanSpeech, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
    }

    fun speakMessageOffline(text: String) {
        viewModelScope.launch(Dispatchers.Main) {
            initOfflineTtsIfNeeded {
                speakOfflineText(text, utteranceId = "chat_read_${System.currentTimeMillis()}")
            }
        }
    }

    private fun listenWithOfflineRecognizer() {
        if (!isOfflineVoiceLoopActive) return
        runCatching { offlineSpeechRecognizer?.destroy() }
        val recognizer = SpeechRecognizer.createSpeechRecognizer(appContext)
        offlineSpeechRecognizer = recognizer

        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                val cur = _liveVoiceState.value as? LiveVoiceState.Active ?: return
                _liveVoiceState.value = cur.copy(
                    userTranscript = "Listening to $activeVoiceChildName... 🎙️",
                    isOfflineMode = true
                )
            }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!partial.isNullOrBlank()) {
                    val cur = _liveVoiceState.value as? LiveVoiceState.Active ?: LiveVoiceState.Active(isOfflineMode = true)
                    _liveVoiceState.value = cur.copy(userTranscript = partial, isOfflineMode = true)
                }
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}
            override fun onResults(results: Bundle?) {
                val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                    .orEmpty()
                if (spoken.isBlank()) {
                    if (isOfflineVoiceLoopActive) listenWithOfflineRecognizer()
                    return
                }
                val reply = OfflineBuddyIntelligence.replyOffline(
                    userMessage = spoken,
                    childName = activeVoiceChildName,
                    waterCount = cachedWaterCount,
                    movementCount = cachedMovementCount,
                    screenUsedMinutes = cachedScreenUsedMinutes,
                    screenLimitMinutes = cachedScreenLimitMinutes
                )
                val ts = System.currentTimeMillis()
                _messages.value = _messages.value +
                    BuddyChatMessage(id = "vu_$ts", fromUser = true, text = spoken) +
                    BuddyChatMessage(id = "vb_${ts + 1}", fromUser = false, text = reply)
                _liveVoiceState.value = LiveVoiceState.Active(
                    userTranscript = spoken,
                    buddyTranscript = reply,
                    isOfflineMode = true
                )
                speakOfflineText(reply, utteranceId = "reply_$ts") {
                    if (isOfflineVoiceLoopActive) {
                        listenWithOfflineRecognizer()
                    }
                }
            }
            override fun onError(error: Int) {
                if (!isOfflineVoiceLoopActive) return
                when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH,
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> {
                        val cur = _liveVoiceState.value as? LiveVoiceState.Active
                        if (cur != null) {
                            _liveVoiceState.value = cur.copy(
                                userTranscript = "Speak anytime—listening offline... 🎙️",
                                isOfflineMode = true
                            )
                        }
                        listenWithOfflineRecognizer()
                    }
                    else -> {
                        isOfflineVoiceLoopActive = false
                        _liveVoiceState.value = LiveVoiceState.Error(
                            "Offline voice mic paused (code $error). Tap Voice 🎙️ to try again or use text chat!"
                        )
                    }
                }
            }
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, java.util.Locale.getDefault().toLanguageTag())
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
        }
        recognizer.startListening(intent)
    }

    @OptIn(PublicPreviewAPI::class)
    fun stopLiveVoiceChat() {
        liveVoiceJob?.cancel()
        liveVoiceJob = null
        isOfflineVoiceLoopActive = false
        viewModelScope.launch(Dispatchers.Main) {
            runCatching {
                offlineSpeechRecognizer?.stopListening()
                offlineSpeechRecognizer?.destroy()
            }
            offlineSpeechRecognizer = null
            runCatching { offlineTts?.stop() }
        }
        val session = activeLiveSession
        activeLiveSession = null
        if (session != null) {
            viewModelScope.launch {
                runCatching { session.stopAudioConversation() }
                runCatching { session.close() }
            }
        }
        if (_liveVoiceState.value !is LiveVoiceState.Error) {
            _liveVoiceState.value = LiveVoiceState.Idle
        }
    }

    @OptIn(PublicPreviewAPI::class)
    private fun closeActiveLiveSession() {
        val session = activeLiveSession
        activeLiveSession = null
        if (session != null) {
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                runCatching { session.stopAudioConversation() }
                runCatching { session.close() }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        liveVoiceJob?.cancel()
        isOfflineVoiceLoopActive = false
        runCatching { offlineSpeechRecognizer?.destroy() }
        offlineSpeechRecognizer = null
        runCatching { offlineTts?.stop(); offlineTts?.shutdown() }
        offlineTts = null
        closeActiveLiveSession()
    }

    fun generateMascotFromImage(
        sourceImageUri: Uri?,
        stylePrompt: String,
        mascot: MascotConfig,
        onImageSaved: (String) -> Unit
    ) {
        if (_mascotImageGenState.value is MascotImageGenState.Generating) return
        val cleanStyle = stylePrompt.trim()
        if (sourceImageUri == null && cleanStyle.isBlank()) {
            _mascotImageGenState.value = MascotImageGenState.Error(
                "Pick an inspiration photo or type a fun mascot style prompt first! 🎨✨"
            )
            return
        }

        _mascotImageGenState.value = MascotImageGenState.Generating
        viewModelScope.launch {
            var inputBitmap: Bitmap? = null
            var generatedBitmap: Bitmap? = null
            try {
                if (sourceImageUri != null) {
                    inputBitmap = withContext(Dispatchers.IO) {
                        decodeAndScaleUriBitmap(sourceImageUri, maxDim = 768)
                    }
                    if (inputBitmap == null) {
                        _mascotImageGenState.value = MascotImageGenState.Error(
                            "Could not read the selected photo. Please try picking a different image! 🖼️"
                        )
                        return@launch
                    }
                }

                val fullPrompt = buildMascotGenerationPrompt(
                    mascot = mascot,
                    stylePrompt = cleanStyle,
                    hasReferencePhoto = inputBitmap != null
                )

                val response = withTimeout(60_000L) {
                    mascotImageModel.generateContent(
                        content {
                            if (inputBitmap != null) {
                                image(inputBitmap)
                            }
                            text(fullPrompt)
                        }
                    )
                }

                generatedBitmap = response.candidates
                    .firstOrNull()
                    ?.content
                    ?.parts
                    ?.filterIsInstance<ImagePart>()
                    ?.firstOrNull()
                    ?.image

                if (generatedBitmap == null) {
                    _mascotImageGenState.value = MascotImageGenState.Error(
                        "No mascot image was returned by Gemini Nano Banana 2.1. Please try another prompt! 🎨"
                    )
                    return@launch
                }

                val savedPath = withContext(Dispatchers.IO) {
                    saveCustomMascotBitmap(generatedBitmap)
                }
                _mascotImageGenState.value = MascotImageGenState.Success(savedPath)
                onImageSaved(savedPath)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Mascot image generation timed out", e)
                _mascotImageGenState.value = MascotImageGenState.Error(
                    "Mascot artwork generation timed out after 60 seconds. Please try again! ⏳"
                )
            } catch (e: QuotaExceededException) {
                Log.e(TAG, "Mascot image quota exceeded", e)
                _mascotImageGenState.value = MascotImageGenState.Error(
                    "Image generation rate limit reached. Please try again in a moment!"
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Mascot image generation failed", e)
                _mascotImageGenState.value = MascotImageGenState.Error(
                    e.localizedMessage ?: "Couldn't generate AI mascot artwork right now."
                )
            } finally {
                runCatching {
                    if (inputBitmap != null && !inputBitmap.isRecycled) inputBitmap.recycle()
                }
                runCatching {
                    if (generatedBitmap != null && !generatedBitmap.isRecycled) generatedBitmap.recycle()
                }
            }
        }
    }

    private fun decodeAndScaleUriBitmap(uri: Uri, maxDim: Int): Bitmap? {
        return try {
            val raw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val source = ImageDecoder.createSource(appContext.contentResolver, uri)
                ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    decoder.isMutableRequired = true
                }
            } else {
                appContext.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream)
                }
            } ?: return null

            val scaled = scaleBitmapToMaxDim(raw, maxDim)
            if (scaled !== raw && !raw.isRecycled) {
                raw.recycle()
            }
            scaled
        } catch (e: Exception) {
            Log.e(TAG, "Failed to decode picked mascot image", e)
            null
        }
    }

    private fun saveCustomMascotBitmap(bitmap: Bitmap): String {
        val dir = File(appContext.filesDir, "mascots").apply { mkdirs() }
        dir.listFiles()?.forEach { oldFile ->
            if (oldFile.name.startsWith("custom_mascot_")) {
                oldFile.delete()
            }
        }
        val outFile = File(dir, "custom_mascot_${System.currentTimeMillis()}.png")
        FileOutputStream(outFile).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, fos)
        }
        return outFile.absolutePath
    }

    fun verifyWaterDrinkingVideo(
        videoBytes: ByteArray,
        mimeType: String,
        childName: String,
        onVerifiedPasscodeIssue: suspend () -> String
    ) {
        if (_waterVerificationState.value is WaterVideoVerificationState.Analyzing) return
        if (videoBytes.isEmpty()) {
            _waterVerificationState.value = WaterVideoVerificationState.Error(
                "Could not read the recorded video clip. Please try recording again."
            )
            return
        }
        if (videoBytes.size > MAX_VIDEO_BYTES) {
            _waterVerificationState.value = WaterVideoVerificationState.Error(
                "That video clip is larger than 18 MB. Try recording a shorter 5–12 second clip showing your glass."
            )
            return
        }

        _waterVerificationState.value = WaterVideoVerificationState.Analyzing
        viewModelScope.launch {
            val bundle = withContext(Dispatchers.Default) {
                WaterVideoFingerprintEngine.extractFastCheckBundle(
                    context = appContext,
                    videoBytes = videoBytes,
                    buildStoryboard = true,
                    panelLabels = listOf("1 START", "2 MID", "3 DRINK", "4 END")
                )
            }
            val clipHistory = localStore.getWaterClipFingerprints()
            val duplicateMatch = WaterVideoFingerprintEngine.findDuplicateClip(
                candidate = bundle.fingerprint,
                history = clipHistory
            )
            if (duplicateMatch.isDuplicate) {
                runCatching { bundle.storyboardBitmap?.recycle() }
                _waterVerificationState.value = WaterVideoVerificationState.DuplicateClip(
                    matchType = duplicateMatch.matchType,
                    message = friendlyDuplicateMessage(duplicateMatch.matchType)
                )
                return@launch
            }

            if (!networkMonitor.isOnlineNow()) {
                runCatching { bundle.storyboardBitmap?.recycle() }
                runOfflineCupFromBundle(bundle, onVerifiedPasscodeIssue)
                return@launch
            }

            try {
                val storyboard = bundle.storyboardBitmap
                val prompt = "Child's first name is $childName. Inspect this 4-panel hydration clip ('1 START', '2 MID', '3 DRINK', '4 END') " +
                    "from start to finish: Verify whether it begins with a full glass of water and the person drinks until the water is finished and the cup is empty."
                val response = withTimeout(30_000L) {
                    waterVerifierModel.generateContent(
                        content {
                            if (storyboard != null) {
                                image(storyboard)
                            } else {
                                inlineData(videoBytes, mimeType)
                            }
                            text(prompt)
                        }
                    )
                }
                val jsonText = response.text ?: throw IllegalStateException("Empty verification response.")
                val parsed = parseWaterVerificationJson(jsonText)

                if (parsed.verifiedFullGlass) {
                    localStore.saveVerifiedWaterClipFingerprint(bundle.fingerprint)
                    val code = onVerifiedPasscodeIssue()
                    _waterVerificationState.value = WaterVideoVerificationState.Verified(
                        startedFull = parsed.startedWithFullGlass,
                        finishedEmpty = parsed.finishedUntilEmpty,
                        feedback = parsed.feedback,
                        earnedPasscode = code,
                        usedOfflineVision = false
                    )
                } else {
                    _waterVerificationState.value = WaterVideoVerificationState.NeedsRetry(
                        startedFull = parsed.startedWithFullGlass,
                        finishedEmpty = parsed.finishedUntilEmpty,
                        feedback = parsed.feedback,
                        usedOfflineVision = false
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (e is TimeoutCancellationException || OfflineBuddyIntelligence.isNetworkException(e)) {
                    Log.w(TAG, "Cloud cup verification unavailable, using single-pass On-Device Offline Vision", e)
                    runOfflineCupFromBundle(bundle, onVerifiedPasscodeIssue)
                } else {
                    Log.e(TAG, "Water video verification failed", e)
                    _waterVerificationState.value = WaterVideoVerificationState.Error(
                        e.localizedMessage ?: "Unable to verify video right now."
                    )
                }
            } finally {
                runCatching {
                    bundle.storyboardBitmap?.let { if (!it.isRecycled) it.recycle() }
                }
            }
        }
    }

    private suspend fun runOfflineCupFromBundle(
        bundle: FastVideoCheckBundle,
        onVerifiedPasscodeIssue: suspend () -> String
    ) {
        val result = OfflineBuddyIntelligence.evaluateCupFrameMetrics(
            samples = bundle.offlineSamples,
            durationMs = bundle.durationMs
        )
        if (result.verifiedFullGlass) {
            localStore.saveVerifiedWaterClipFingerprint(bundle.fingerprint)
            val code = onVerifiedPasscodeIssue()
            _waterVerificationState.value = WaterVideoVerificationState.Verified(
                startedFull = result.startedWithFullGlass,
                finishedEmpty = result.finishedUntilEmpty,
                feedback = result.feedback,
                earnedPasscode = code,
                usedOfflineVision = true
            )
        } else {
            _waterVerificationState.value = WaterVideoVerificationState.NeedsRetry(
                startedFull = result.startedWithFullGlass,
                finishedEmpty = result.finishedUntilEmpty,
                feedback = result.feedback,
                usedOfflineVision = true
            )
        }
    }

    fun verifyWaterCupPhotoOffline(
        filePath: String,
        onVerifiedPasscodeIssue: suspend () -> String
    ) {
        if (_waterVerificationState.value is WaterVideoVerificationState.Analyzing) return
        _waterVerificationState.value = WaterVideoVerificationState.Analyzing
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                val bmp = BitmapFactory.decodeFile(filePath)
                if (bmp == null) {
                    null
                } else {
                    try {
                        OfflineBuddyIntelligence.evaluateCupPhotoBitmap(bmp)
                    } finally {
                        if (!bmp.isRecycled) bmp.recycle()
                    }
                }
            }
            if (result == null) {
                _waterVerificationState.value = WaterVideoVerificationState.Error(
                    "Could not read the cup photo. Please snap another quick picture! 📷"
                )
                return@launch
            }
            if (result.verifiedFullGlass) {
                val code = onVerifiedPasscodeIssue()
                _waterVerificationState.value = WaterVideoVerificationState.Verified(
                    startedFull = true,
                    finishedEmpty = true,
                    feedback = result.feedback,
                    earnedPasscode = code,
                    usedOfflineVision = true
                )
            } else {
                _waterVerificationState.value = WaterVideoVerificationState.NeedsRetry(
                    startedFull = false,
                    finishedEmpty = false,
                    feedback = result.feedback,
                    usedOfflineVision = true
                )
            }
        }
    }

    fun verifyActivityVideo(
        videoBytes: ByteArray,
        mimeType: String,
        activity: ScreenResetActivity,
        childName: String
    ) {
        if (_activityVerificationState.value is ActivityVideoVerificationState.Analyzing) return
        if (videoBytes.isEmpty()) {
            _activityVerificationState.value = ActivityVideoVerificationState.Error(
                "Could not read the activity video clip. Please try recording again."
            )
            return
        }
        if (videoBytes.size > MAX_VIDEO_BYTES) {
            _activityVerificationState.value = ActivityVideoVerificationState.Error(
                "Clip is larger than 18 MB. Record a quick 5–15 second check-in clip for your 10-minute activity!"
            )
            return
        }

        _activityVerificationState.value = ActivityVideoVerificationState.Analyzing
        viewModelScope.launch {
            val bundle = withContext(Dispatchers.Default) {
                WaterVideoFingerprintEngine.extractFastCheckBundle(
                    context = appContext,
                    videoBytes = videoBytes,
                    buildStoryboard = true,
                    panelLabels = listOf("1 START", "2 MID", "3 ACTIVE", "4 END")
                )
            }
            if (!networkMonitor.isOnlineNow()) {
                runCatching { bundle.storyboardBitmap?.recycle() }
                runOfflineActivityFromBundle(bundle, activity)
                return@launch
            }
            try {
                val storyboard = bundle.storyboardBitmap
                val prompt = "Child's first name is $childName. Chosen healthy activity: ${activity.title} (${activity.promptHint}). " +
                    "Inspect this 4-panel storyboard ('1 START', '2 MID', '3 ACTIVE', '4 END') and verify whether it shows them genuinely doing this activity during their 10-minute break."
                val response = withTimeout(30_000L) {
                    activityVerifierModel.generateContent(
                        content {
                            if (storyboard != null) {
                                image(storyboard)
                            } else {
                                inlineData(videoBytes, mimeType)
                            }
                            text(prompt)
                        }
                    )
                }
                val jsonText = response.text ?: throw IllegalStateException("Empty activity check response.")
                val json = JSONObject(jsonText)
                val parsed = evaluateActivityVerification(
                    activityDetected = json.optBoolean("activityDetected", false),
                    matchesActivity = json.optBoolean("matchesChosenActivity", false),
                    modelVerifiedFlag = json.optBoolean("verifiedActivity", false),
                    rawFeedback = json.optString("encouragingFeedback")
                )
                if (parsed.verifiedActivity) {
                    _activityVerificationState.value = ActivityVideoVerificationState.Verified(
                        activity = activity,
                        feedback = parsed.feedback,
                        usedOfflineVision = false
                    )
                } else {
                    _activityVerificationState.value = ActivityVideoVerificationState.NeedsRetry(
                        activity = activity,
                        feedback = parsed.feedback,
                        usedOfflineVision = false
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (e is TimeoutCancellationException || OfflineBuddyIntelligence.isNetworkException(e)) {
                    Log.w(TAG, "Cloud activity check unavailable, using single-pass On-Device Offline Vision", e)
                    runOfflineActivityFromBundle(bundle, activity)
                } else {
                    Log.e(TAG, "Activity verification failed", e)
                    _activityVerificationState.value = ActivityVideoVerificationState.Error(
                        e.localizedMessage ?: "Unable to check activity video right now."
                    )
                }
            } finally {
                runCatching {
                    bundle.storyboardBitmap?.let { if (!it.isRecycled) it.recycle() }
                }
            }
        }
    }

    private fun runOfflineActivityFromBundle(
        bundle: FastVideoCheckBundle,
        activity: ScreenResetActivity
    ) {
        val result = OfflineBuddyIntelligence.evaluateActivityFrameMetrics(
            samples = bundle.offlineSamples,
            durationMs = bundle.durationMs,
            activity = activity
        )
        if (result.verifiedActivity) {
            _activityVerificationState.value = ActivityVideoVerificationState.Verified(
                activity = activity,
                feedback = result.feedback,
                usedOfflineVision = true
            )
        } else {
            _activityVerificationState.value = ActivityVideoVerificationState.NeedsRetry(
                activity = activity,
                feedback = result.feedback,
                usedOfflineVision = true
            )
        }
    }

    fun generateMascotUpdate(
        mascot: MascotConfig,
        childName: String,
        waterCount: Int,
        routinesDone: Int,
        routinesTotal: Int,
        screenUsedMinutes: Int,
        screenLimitMinutes: Int,
        onPersistMessage: (String) -> Unit
    ) {
        if (_mascotUpdateState.value is MascotUpdateState.Loading) return
        _mascotUpdateState.value = MascotUpdateState.Loading
        viewModelScope.launch {
            if (!networkMonitor.isOnlineNow()) {
                val offlineMsg = OfflineBuddyIntelligence.mascotUpdateOffline(
                    mascot = mascot,
                    childName = childName,
                    waterCount = waterCount,
                    routinesDone = routinesDone,
                    routinesTotal = routinesTotal,
                    screenUsedMinutes = screenUsedMinutes,
                    screenLimitMinutes = screenLimitMinutes
                )
                _mascotUpdateState.value = MascotUpdateState.Success(offlineMsg, usedOfflineAi = true)
                onPersistMessage(offlineMsg)
                return@launch
            }
            try {
                val usedLabel = formatMinutesAsHoursAndMinutes(screenUsedMinutes)
                val limitLabel = formatMinutesAsHoursAndMinutes(screenLimitMinutes)
                val prompt = "Speak in character as ${mascot.name}, a cute ${mascot.species.title} living in a ${mascot.habitat.title}. " +
                    "Write a 1–2 sentence cheerful status update with 2 emojis directly to $childName. " +
                    "Today's progress: $waterCount water break(s), $routinesDone of $routinesTotal routines finished, " +
                    "and $usedLabel used out of $limitLabel daily screen time. " +
                    "Mention one uplifting update about their hydration or screen balance!"
                val response = withTimeout(45_000L) {
                    model.generateContent(prompt)
                }
                val text = response.text?.trim()
                if (!text.isNullOrBlank()) {
                    _mascotUpdateState.value = MascotUpdateState.Success(text, usedOfflineAi = false)
                    onPersistMessage(text)
                } else {
                    val offlineMsg = OfflineBuddyIntelligence.mascotUpdateOffline(
                        mascot, childName, waterCount, routinesDone, routinesTotal, screenUsedMinutes, screenLimitMinutes
                    )
                    _mascotUpdateState.value = MascotUpdateState.Success(offlineMsg, usedOfflineAi = true)
                    onPersistMessage(offlineMsg)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (e is TimeoutCancellationException || OfflineBuddyIntelligence.isNetworkException(e)) {
                    val offlineMsg = OfflineBuddyIntelligence.mascotUpdateOffline(
                        mascot, childName, waterCount, routinesDone, routinesTotal, screenUsedMinutes, screenLimitMinutes
                    )
                    _mascotUpdateState.value = MascotUpdateState.Success(offlineMsg, usedOfflineAi = true)
                    onPersistMessage(offlineMsg)
                } else {
                    Log.e(TAG, "Mascot update failed", e)
                    _mascotUpdateState.value = MascotUpdateState.Error(
                        e.localizedMessage ?: "Could not refresh mascot update right now."
                    )
                }
            }
        }
    }

    fun askMuscleCoach(muscleGroup: MuscleGroup, question: String, childName: String) {
        val cleanQuestion = question.trim()
        if (cleanQuestion.isBlank() || _muscleCoachState.value is MuscleCoachState.Loading) return
        _muscleCoachState.value = MuscleCoachState.Loading(muscleGroup)

        viewModelScope.launch {
            if (!networkMonitor.isOnlineNow()) {
                val offlineAnswer = OfflineBuddyIntelligence.muscleCoachTipOffline(muscleGroup, cleanQuestion, childName)
                _muscleCoachState.value = MuscleCoachState.Success(muscleGroup, offlineAnswer, usedOfflineAi = true)
                return@launch
            }
            try {
                val prompt = "Give a beginner-friendly, kid-safe movement tip for ${muscleGroup.title} " +
                    "for $childName (ages 6-12). Question: \"$cleanQuestion\". " +
                    "Include 2-3 clear posture/form steps, a breathing cue, and friendly emojis. No weights, no soreness pushing, and zero calorie/weight talk."
                val response = withTimeout(45_000L) {
                    model.generateContent(prompt)
                }
                val answer = response.text?.trim()
                if (!answer.isNullOrBlank()) {
                    _muscleCoachState.value = MuscleCoachState.Success(muscleGroup, answer, usedOfflineAi = false)
                } else {
                    val offlineAnswer = OfflineBuddyIntelligence.muscleCoachTipOffline(muscleGroup, cleanQuestion, childName)
                    _muscleCoachState.value = MuscleCoachState.Success(muscleGroup, offlineAnswer, usedOfflineAi = true)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (e is TimeoutCancellationException || OfflineBuddyIntelligence.isNetworkException(e)) {
                    val offlineAnswer = OfflineBuddyIntelligence.muscleCoachTipOffline(muscleGroup, cleanQuestion, childName)
                    _muscleCoachState.value = MuscleCoachState.Success(muscleGroup, offlineAnswer, usedOfflineAi = true)
                } else {
                    Log.e(TAG, "Muscle coach request failed", e)
                    _muscleCoachState.value = MuscleCoachState.Error(
                        e.localizedMessage ?: "Couldn't reach Gemini Muscle Coach right now."
                    )
                }
            }
        }
    }

    fun sendMessage(userText: String, childName: String = "Buddy") {
        val trimmed = userText.trim()
        if (trimmed.isBlank() || _isSending.value) return

        val userMsg = BuddyChatMessage(
            id = "u_${System.currentTimeMillis()}",
            fromUser = true,
            text = trimmed
        )
        val replyId = "m_${System.currentTimeMillis() + 1}"
        _messages.value = _messages.value + userMsg + BuddyChatMessage(
            id = replyId,
            fromUser = false,
            text = "",
            isStreaming = true
        )
        _isSending.value = true
        _chatError.value = null

        viewModelScope.launch {
            if (!networkMonitor.isOnlineNow()) {
                val offlineReply = OfflineBuddyIntelligence.replyOffline(
                    userMessage = trimmed,
                    childName = childName,
                    waterCount = cachedWaterCount,
                    movementCount = cachedMovementCount,
                    screenUsedMinutes = cachedScreenUsedMinutes,
                    screenLimitMinutes = cachedScreenLimitMinutes
                )
                updateMessage(replyId, offlineReply, streaming = false)
                _isSending.value = false
                return@launch
            }

            val acc = StringBuilder()
            try {
                val prompt = "Child's first name is $childName. Respond kindly to: $trimmed"
                withTimeout(60_000L) {
                    chatSession.sendMessageStream(prompt).collect { chunk ->
                        val chunkText = chunk.text.orEmpty()
                        if (chunkText.isNotEmpty()) {
                            acc.append(chunkText)
                            updateMessage(replyId, acc.toString(), streaming = true)
                        }
                    }
                }
                val finalText = acc.toString().trim()
                if (finalText.isNotBlank()) {
                    updateMessage(replyId, finalText, streaming = false)
                } else {
                    val offlineReply = OfflineBuddyIntelligence.replyOffline(
                        trimmed, childName, cachedWaterCount, cachedMovementCount,
                        cachedScreenUsedMinutes, cachedScreenLimitMinutes
                    )
                    updateMessage(replyId, offlineReply, streaming = false)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (e is TimeoutCancellationException || OfflineBuddyIntelligence.isNetworkException(e)) {
                    val offlineReply = OfflineBuddyIntelligence.replyOffline(
                        trimmed, childName, cachedWaterCount, cachedMovementCount,
                        cachedScreenUsedMinutes, cachedScreenLimitMinutes
                    )
                    updateMessage(replyId, offlineReply, streaming = false)
                } else {
                    Log.e(TAG, "Gemini chat failed", e)
                    removeMessage(replyId)
                    _chatError.value = e.localizedMessage ?: "Couldn't reach LifeBuddy AI right now."
                }
            } finally {
                _isSending.value = false
            }
        }
    }

    fun generateRoutineTip(childName: String, waterCount: Int, movementCount: Int) {
        if (_tipState.value is BuddyTipState.Loading) return
        _tipState.value = BuddyTipState.Loading
        viewModelScope.launch {
            if (!networkMonitor.isOnlineNow()) {
                val offlineTip = OfflineBuddyIntelligence.routineTipOffline(childName, waterCount, movementCount)
                _tipState.value = BuddyTipState.Success(offlineTip, usedOfflineAi = true)
                return@launch
            }
            try {
                val prompt = "Give one short, upbeat, 2-sentence wellness tip with 2 emojis for $childName " +
                    "who has done $waterCount water check-ins and $movementCount movement breaks today."
                val response = withTimeout(45_000L) {
                    model.generateContent(prompt)
                }
                val text = response.text?.trim()
                if (!text.isNullOrBlank()) {
                    _tipState.value = BuddyTipState.Success(text, usedOfflineAi = false)
                } else {
                    val offlineTip = OfflineBuddyIntelligence.routineTipOffline(childName, waterCount, movementCount)
                    _tipState.value = BuddyTipState.Success(offlineTip, usedOfflineAi = true)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (e is TimeoutCancellationException || OfflineBuddyIntelligence.isNetworkException(e)) {
                    val offlineTip = OfflineBuddyIntelligence.routineTipOffline(childName, waterCount, movementCount)
                    _tipState.value = BuddyTipState.Success(offlineTip, usedOfflineAi = true)
                } else {
                    Log.e(TAG, "Gemini tip failed", e)
                    _tipState.value = BuddyTipState.Error(e.localizedMessage ?: "Unable to load tip.")
                }
            }
        }
    }

    private fun updateMessage(id: String, text: String, streaming: Boolean) {
        _messages.value = _messages.value.map { msg ->
            if (msg.id == id) msg.copy(text = text, isStreaming = streaming) else msg
        }
    }

    private fun removeMessage(id: String) {
        _messages.value = _messages.value.filterNot { it.id == id }
    }

    data class ParsedWaterVerification(
        val startedWithFullGlass: Boolean,
        val finishedUntilEmpty: Boolean,
        val verifiedFullGlass: Boolean,
        val feedback: String
    )

    data class ParsedActivityVerification(
        val activityDetected: Boolean,
        val matchesChosenActivity: Boolean,
        val verifiedActivity: Boolean,
        val feedback: String
    )

    companion object {
        private const val TAG = "BuddyAiViewModel"
        private const val MAX_VIDEO_BYTES = 18 * 1024 * 1024

        fun scaleBitmapToMaxDim(bitmap: Bitmap, maxDim: Int = 768): Bitmap {
            val w = bitmap.width
            val h = bitmap.height
            if (w <= maxDim && h <= maxDim) return bitmap
            val scale = maxDim.toFloat() / maxOf(w, h).toFloat()
            val newW = (w * scale).toInt().coerceAtLeast(1)
            val newH = (h * scale).toInt().coerceAtLeast(1)
            return Bitmap.createScaledBitmap(bitmap, newW, newH, true)
        }

        fun buildMascotGenerationPrompt(
            mascot: MascotConfig,
            stylePrompt: String,
            hasReferencePhoto: Boolean
        ): String {
            val userStyle = stylePrompt.trim().ifBlank { "Cozy 3D storybook buddy" }
            val photoClause = if (hasReferencePhoto) {
                "Transform the subject/character from the attached inspiration photo into an adorable, expressive virtual wellness mascot portrait. "
            } else {
                "Illustrate an adorable, original virtual wellness mascot portrait. "
            }
            return "$photoClause" +
                "Character name: ${mascot.name}, inspired by a ${mascot.species.title} with ${mascot.accessory.title.lowercase()} " +
                "in a ${mascot.habitat.title.lowercase()} setting, color mood ${mascot.palette.title.lowercase()}. " +
                "Art style: $userStyle. Kid-friendly, warm, cheerful, centered square portrait, clean background, zero text or watermarks."
        }

        fun evaluateWaterVerification(
            startedFull: Boolean,
            finishedEmpty: Boolean,
            modelVerifiedFlag: Boolean,
            rawFeedback: String
        ): ParsedWaterVerification {
            val verified = modelVerifiedFlag && startedFull && finishedEmpty
            val feedback = rawFeedback.trim().ifBlank {
                if (verified) "Awesome job finishing a full glass of water! 💧🌳"
                else "Let's show a full glass at the start and drink until it is empty! 💧"
            }
            return ParsedWaterVerification(
                startedWithFullGlass = startedFull,
                finishedUntilEmpty = finishedEmpty,
                verifiedFullGlass = verified,
                feedback = feedback
            )
        }

        fun evaluateActivityVerification(
            activityDetected: Boolean,
            matchesActivity: Boolean,
            modelVerifiedFlag: Boolean,
            rawFeedback: String
        ): ParsedActivityVerification {
            val verified = modelVerifiedFlag && activityDetected && matchesActivity
            val feedback = rawFeedback.trim().ifBlank {
                if (verified) "Amazing energy! Your 10-minute activity clip looks awesome! 🎉🌟"
                else "Show yourself clearly doing the chosen healthy activity for a few seconds and try again! 🏃✨"
            }
            return ParsedActivityVerification(
                activityDetected = activityDetected,
                matchesChosenActivity = matchesActivity,
                verifiedActivity = verified,
                feedback = feedback
            )
        }

        fun parseWaterVerificationJson(jsonText: String): ParsedWaterVerification {
            val json = JSONObject(jsonText)
            return evaluateWaterVerification(
                startedFull = json.optBoolean("startedWithFullGlass", false),
                finishedEmpty = json.optBoolean("finishedUntilEmpty", false),
                modelVerifiedFlag = json.optBoolean("verifiedFullGlass", false),
                rawFeedback = json.optString("encouragingFeedback")
            )
        }

        fun friendlyDuplicateMessage(matchType: DuplicateMatchType): String {
            return when (matchType) {
                DuplicateMatchType.EXACT_FILE ->
                    "Hold on, buddy! That exact water clip was already counted before! 💧🌱 Pour a fresh full glass and record a brand-new sip right now!"
                DuplicateMatchType.VISUAL_SIMILARITY ->
                    "Whoa, good eyes! That video looks just like a water clip we already celebrated! 🥤✨ Record a fresh live cup of water to earn your passcode!"
                DuplicateMatchType.NONE ->
                    "Grab a fresh full glass of water and record a new live clip! 💧"
            }
        }
    }
}
