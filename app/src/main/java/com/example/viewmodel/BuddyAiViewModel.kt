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
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.DuplicateMatchType
import com.example.ai.FastVideoCheckBundle
import com.example.ai.OfflineBuddyIntelligence
import com.example.ai.WaterVideoFingerprintEngine
import com.example.compat.AndroidCompat
import com.example.data.ConnectivityStatus
import com.example.data.ConnectivityTier
import com.example.data.LocalPreferencesStore
import com.example.data.NetworkMonitor
import com.example.data.StorybookStorageAndPdf
import com.example.performance.BitmapMemoryHelper
import com.example.performance.PerformanceRuntime
import com.example.model.AiGenerated3dProp
import com.example.model.AiSculptedPartSpec
import com.example.model.BuddyVoicePersona
import com.example.model.GeneratedStorybook
import com.example.model.MAX_DAILY_SCREEN_TIME_MINUTES
import com.example.model.Mascot3dMaterialFinish
import com.example.model.MascotConfig
import com.example.model.MuscleGroup
import com.example.model.ScreenResetActivity
import com.example.model.StorybookArtStyle
import com.example.model.StorybookPage
import com.example.model.StorybookPageStatus
import com.example.model.formatMinutesAsHoursAndMinutes
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerateContentResponse
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.LiveSession
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.liveGenerationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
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

data class GroundingSource(
    val title: String,
    val url: String
)

data class BuddyChatMessage(
    val id: String,
    val fromUser: Boolean,
    val text: String,
    val isStreaming: Boolean = false,
    val sources: List<GroundingSource> = emptyList(),
    val searchEntryHtml: String? = null,
    val sourceLabel: String = ""
)

enum class AudioTranscribeTarget {
    CHAT,
    STORY_IDEA,
    HOMEWORK,
    SCULPT_3D
}

sealed interface AiSculptUiState {
    data object Idle : AiSculptUiState
    data class Generating(val stepLabel: String) : AiSculptUiState
    data class Success(val prop: AiGenerated3dProp) : AiSculptUiState
    data class Error(val message: String) : AiSculptUiState
}

sealed interface AudioTranscribeUiState {
    data object Idle : AudioTranscribeUiState
    data class Transcribing(val target: AudioTranscribeTarget) : AudioTranscribeUiState
    data class Success(
        val target: AudioTranscribeTarget,
        val transcript: String,
        val nonce: Long = System.currentTimeMillis()
    ) : AudioTranscribeUiState
    data class Error(
        val target: AudioTranscribeTarget,
        val message: String
    ) : AudioTranscribeUiState
}

sealed interface ArtworkStudioUiState {
    data object Idle : ArtworkStudioUiState
    data object Generating : ArtworkStudioUiState
    data class Success(
        val imagePath: String,
        val prompt: String
    ) : ArtworkStudioUiState
    data class Error(val message: String) : ArtworkStudioUiState
}

enum class DocTaskPreset(
    val label: String,
    val emoji: String,
    val instruction: String
) {
    EXPLAIN_SIMPLY(
        "Explain Simply",
        "✨",
        "Explain what this document or homework asks in warm, super simple kid-friendly language (ages 6-12) using clear bullet points and gentle emojis."
    ),
    MINI_QUIZ(
        "3-Question Quiz",
        "🎯",
        "Create a fun 3-question mini practice quiz based on this document or homework for ages 6-12, with a helpful Answer Key at the bottom."
    ),
    KEY_TAKEAWAYS(
        "Key Takeaways",
        "📝",
        "Summarize the 4-5 key ideas from this homework or document in crisp, easy-to-read bullet points."
    )
}

sealed interface DocHelperUiState {
    data object Idle : DocHelperUiState
    data object Loading : DocHelperUiState
    data class Streaming(val text: String) : DocHelperUiState
    data class Success(
        val text: String,
        val fileName: String,
        val sources: List<GroundingSource> = emptyList(),
        val searchEntryHtml: String? = null
    ) : DocHelperUiState
    data class Error(val message: String) : DocHelperUiState
}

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
    data class Streaming(val tip: String) : BuddyTipState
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
    data class Streaming(val muscleGroup: MuscleGroup, val answer: String) : MuscleCoachState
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
    data class DuplicateClip(
        val matchType: DuplicateMatchType,
        val message: String
    ) : ActivityVideoVerificationState
    data class Error(val message: String) : ActivityVideoVerificationState
}

sealed interface MascotUpdateState {
    data object Idle : MascotUpdateState
    data object Loading : MascotUpdateState
    data class Streaming(val message: String) : MascotUpdateState
    data class Success(val message: String, val usedOfflineAi: Boolean = false) : MascotUpdateState
    data class Error(val message: String) : MascotUpdateState
}

sealed interface StorybookGenState {
    data object Idle : StorybookGenState
    data class WritingScript(val pageCount: Int, val idea: String) : StorybookGenState
    data class Illustrating(
        val book: GeneratedStorybook,
        val activePageNumber: Int,
        val totalPages: Int
    ) : StorybookGenState
    data class Completed(val book: GeneratedStorybook) : StorybookGenState
    data class Error(val message: String) : StorybookGenState
}

class BuddyAiViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val networkMonitor = NetworkMonitor(appContext)
    private val localStore = LocalPreferencesStore(appContext)

    val isOnline: StateFlow<Boolean> = networkMonitor.isOnlineFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), networkMonitor.isOnlineNow())

    val connectivityStatus: StateFlow<ConnectivityStatus> = networkMonitor
        .connectivityStatusFlow(localStore.allowMobileDataForAiFlow)
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000L),
            ConnectivityStatus(
                tier = networkMonitor.currentConnectivityTier(),
                allowMobileDataForAi = false
            )
        )

    protected fun isCloudAiAllowed(): Boolean =
        AndroidCompat.supportsCloudAi() && connectivityStatus.value.isCloudAiAllowed

    protected fun cloudAiBlockedMessage(featureName: String): String =
        if (!AndroidCompat.supportsCloudAi()) {
            "$featureName needs Android 7.0+ for cloud AI. On this device, LifeBuddy runs in fast Offline Coach mode! 🌿"
        } else {
            "An active internet connection is needed right now for $featureName. Please check your connection and try again."
        }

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

    private var tipJob: Job? = null
    private var mascotUpdateJob: Job? = null
    private var muscleCoachJob: Job? = null
    private var storybookJob: Job? = null
    private var docHelperJob: Job? = null
    private var artworkJob: Job? = null
    private var audioTxJob: Job? = null
    private var sculpt3dJob: Job? = null

    private val _selectedVoicePersona = MutableStateFlow(BuddyVoicePersona.SUNNY_STORYTELLER)
    val selectedVoicePersona: StateFlow<BuddyVoicePersona> = _selectedVoicePersona.asStateFlow()

    fun setSelectedVoicePersona(persona: BuddyVoicePersona) {
        _selectedVoicePersona.value = persona
    }

    private fun createBuddyChatModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                maxOutputTokens = 512
                temperature = 0.7f
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content {
                text(
                    "You are LifeBuddy, a cheerful, gentle, kid-safe wellness buddy for children ages 6 to 12. " +
                        "Respond fast in warm, encouraging, easy-to-read language and friendly emojis. " +
                        "Focus on hydration, fun stretches, beginner posture-safe workouts, outdoor play, calming bedtime habits, and positive routines. " +
                        "Never mention calories, weight, dieting, or body image. Never shame missed habits. " +
                        "Never give medical diagnoses or ask for personal information. Keep answers concise (2-4 short sentences or a playful list)."
                )
            }
        )

    private val primaryBuddyModel by lazy {
        createBuddyChatModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackBuddyModel by lazy {
        createBuddyChatModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val audioTranscriptorModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                maxOutputTokens = 320
                temperature = 0.2f
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            }
        )
    }

    private fun createKidSafeAssistantModel(
        modelName: String,
        level: ThinkingLevel,
        enableGoogleSearch: Boolean
    ): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                maxOutputTokens = 2048
                temperature = 0.45f
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            tools = if (enableGoogleSearch) listOf(Tool.googleSearch()) else null,
            systemInstruction = content {
                text(
                    "You are LifeBuddy, a cheerful, gentle, kid-safe learning & wellness helper for children ages 6 to 12. " +
                        "Use clear, simple language, short friendly paragraphs or bullet points, and encouraging emojis. " +
                        "Never include unsafe adult content, weight/dieting talk, or medical diagnoses."
                )
            }
        )

    private val primaryDocModel by lazy {
        createKidSafeAssistantModel("gemini-4-hydrogen", ThinkingLevel.LOW, enableGoogleSearch = false)
    }

    private val fallbackDocModel by lazy {
        createKidSafeAssistantModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, enableGoogleSearch = false)
    }

    private val primarySearchModel by lazy {
        createKidSafeAssistantModel("gemini-4-hydrogen", ThinkingLevel.LOW, enableGoogleSearch = true)
    }

    private val fallbackSearchModel by lazy {
        createKidSafeAssistantModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, enableGoogleSearch = true)
    }

    private val ai3dSculptSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Short friendly 2-4 word name for the 3D prop, e.g. Glow Mushroom"),
            "parts" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "primitive" to Schema.enumeration(
                            values = listOf("SPHERE", "BOX", "CYLINDER", "CONE", "TORUS", "CAPSULE", "DISC"),
                            description = "3D primitive shape"
                        ),
                        "tx" to Schema.double(description = "Local X offset in [-0.75, 0.75]"),
                        "ty" to Schema.double(description = "Local Y offset in [0.05, 1.45]"),
                        "tz" to Schema.double(description = "Local Z offset in [-0.75, 0.75]"),
                        "sx" to Schema.double(description = "X scale in [0.08, 1.1]"),
                        "sy" to Schema.double(description = "Y scale in [0.08, 1.1]"),
                        "sz" to Schema.double(description = "Z scale in [0.08, 1.1]"),
                        "rx" to Schema.double(description = "X rotation degrees in [-90, 90]", nullable = false),
                        "ry" to Schema.double(description = "Y rotation degrees in [-180, 180]", nullable = false),
                        "rz" to Schema.double(description = "Z rotation degrees in [-90, 90]", nullable = false),
                        "colorHex" to Schema.string(description = "6-digit hex RGB color like #FF9838"),
                        "emissive" to Schema.double(description = "Glow intensity in [0.0, 0.9]", nullable = false)
                    ),
                    optionalProperties = listOf("rx", "ry", "rz", "emissive")
                ),
                description = "4 to 12 geometric primitives stacked cohesively around (0,0,0) resting on y=0"
            )
        )
    )

    private fun create3dSculptModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = ai3dSculptSchema
                maxOutputTokens = 4096
                temperature = 0.7f
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content {
                text(
                    "You are a stylized 3D toy sculptor for a kid-safe wellness app. " +
                        "Compose charming, recognizable composite 3D props out of 4 to 12 OpenGL primitives " +
                        "(SPHERE, BOX, CYLINDER, CONE, TORUS, CAPSULE, DISC). " +
                        "Anchor the bottom part cleanly near ty=0.10..0.35 and build upwards up to ty=1.45."
                )
            }
        )

    private val primary3dSculptModel by lazy {
        create3dSculptModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallback3dSculptModel by lazy {
        create3dSculptModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val storybookOutlineSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "A cheerful, cozy storybook title for ages 6-11."),
            "pages" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "pageNumber" to Schema.integer(description = "1-based page number"),
                        "narrationText" to Schema.string(description = "2 to 3 warm, engaging kid-friendly story sentences for this page."),
                        "illustrationPrompt" to Schema.string(description = "Vivid visual scene description for this page's picture-book illustration, zero text or words in the scene.")
                    )
                ),
                description = "Exact list of sequential storybook pages matching the requested page count."
            )
        )
    )

    private val storybookOutlineModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = storybookOutlineSchema
                maxOutputTokens = 8192
                temperature = 0.85f
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            },
            systemInstruction = content {
                text(
                    "You are a magical children's picture-book author for ages 6 to 11. " +
                        "Write wholesome, imaginative, cozy stories starring the child and their cute mascot. " +
                        "Never include scary monsters, violence, dieting, or anything unsafe for kids. " +
                        "Always produce the exact number of pages requested with clear, expressive scene descriptions."
                )
            }
        )
    }

    @OptIn(PublicPreviewAPI::class)
    private fun createLiveVoiceModel(persona: BuddyVoicePersona) =
        Firebase.ai.liveModel(
            modelName = "gemini-3.8-live",
            generationConfig = liveGenerationConfig {
                responseModality = ResponseModality.AUDIO
                speechConfig = SpeechConfig(voice = Voice(persona.geminiLiveVoiceName))
            },
            systemInstruction = content {
                text(
                    "You are LifeBuddy (${persona.title}), a cheerful, gentle, kid-safe voice wellness buddy for children ages 6 to 12. " +
                        "Speak warmly in short, natural 1-2 sentence replies about hydration, fun stretches, outdoor play, and calming bedtime habits. " +
                        "Never mention calories, weight, dieting, or body image. Never give medical advice or ask for personal info."
                )
            }
        )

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
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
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
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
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

    private val _messages = MutableStateFlow(
        listOf(
            BuddyChatMessage(
                id = "welcome",
                fromUser = false,
                text = "Hi there! 🌿💧 I'm LifeBuddy! Ask me for a fun stretch idea, beginner muscle tips, or tap Live Voice 🎙️ to talk anytime!",
                sourceLabel = "🌿 LifeBuddy"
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

    private val _storybookGenState = MutableStateFlow<StorybookGenState>(StorybookGenState.Idle)
    val storybookGenState: StateFlow<StorybookGenState> = _storybookGenState.asStateFlow()

    private val _audioTranscribeState = MutableStateFlow<AudioTranscribeUiState>(AudioTranscribeUiState.Idle)
    val audioTranscribeState: StateFlow<AudioTranscribeUiState> = _audioTranscribeState.asStateFlow()

    private val _artworkStudioState = MutableStateFlow<ArtworkStudioUiState>(ArtworkStudioUiState.Idle)
    val artworkStudioState: StateFlow<ArtworkStudioUiState> = _artworkStudioState.asStateFlow()

    private val _docHelperState = MutableStateFlow<DocHelperUiState>(DocHelperUiState.Idle)
    val docHelperState: StateFlow<DocHelperUiState> = _docHelperState.asStateFlow()

    private val _aiSculptState = MutableStateFlow<AiSculptUiState>(AiSculptUiState.Idle)
    val aiSculptState: StateFlow<AiSculptUiState> = _aiSculptState.asStateFlow()

    private val _activeAi3dProp = MutableStateFlow<AiGenerated3dProp?>(null)
    val activeAi3dProp: StateFlow<AiGenerated3dProp?> = _activeAi3dProp.asStateFlow()

    private val _selected3dFinish = MutableStateFlow(Mascot3dMaterialFinish.PLUSH_FUR)
    val selected3dFinish: StateFlow<Mascot3dMaterialFinish> = _selected3dFinish.asStateFlow()

    fun setSelected3dFinish(finish: Mascot3dMaterialFinish) {
        _selected3dFinish.value = finish
    }

    fun clearActiveAi3dProp() {
        sculpt3dJob?.cancel()
        sculpt3dJob = null
        _activeAi3dProp.value = null
        _aiSculptState.value = AiSculptUiState.Idle
    }

    fun resetAiSculptState() {
        _aiSculptState.value = AiSculptUiState.Idle
    }

    fun resetAudioTranscribeState() {
        _audioTranscribeState.value = AudioTranscribeUiState.Idle
    }

    fun resetArtworkStudioState() {
        _artworkStudioState.value = ArtworkStudioUiState.Idle
    }

    fun resetDocHelperState() {
        docHelperJob?.cancel()
        docHelperJob = null
        _docHelperState.value = DocHelperUiState.Idle
    }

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

    fun resetStorybookGenState() {
        _storybookGenState.value = StorybookGenState.Idle
    }

    fun cancelStorybookGeneration() {
        storybookJob?.cancel()
        storybookJob = null
        val cur = _storybookGenState.value
        if (cur is StorybookGenState.Illustrating) {
            _storybookGenState.value = StorybookGenState.Completed(cur.book)
        } else {
            _storybookGenState.value = StorybookGenState.Idle
        }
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
        if (!isCloudAiAllowed()) {
            startOfflineVoiceBuddy(childName)
            return
        }

        liveVoiceJob?.cancel()
        _liveVoiceState.value = LiveVoiceState.Connecting
        val activePersona = _selectedVoicePersona.value
        liveVoiceJob = viewModelScope.launch {
            try {
                val session = withTimeout(20_000L) {
                    createLiveVoiceModel(activePersona).connect()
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
                val persona = _selectedVoicePersona.value
                initializedTts?.language = java.util.Locale.getDefault()
                initializedTts?.setPitch(persona.ttsPitch)
                initializedTts?.setSpeechRate(persona.ttsRate)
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
        val persona = _selectedVoicePersona.value
        tts.setPitch(persona.ttsPitch)
        tts.setSpeechRate(persona.ttsRate)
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

        if (!isCloudAiAllowed()) {
            _mascotImageGenState.value = MascotImageGenState.Error(
                cloudAiBlockedMessage("AI Mascot Artwork")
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
        val cappedDim = minOf(maxDim, PerformanceRuntime.currentProfile.maxDecodeImageDimPx)
        return try {
            BitmapMemoryHelper.decodeSampledBitmapFromUri(
                context = appContext,
                uri = uri,
                maxDimPx = cappedDim,
                preferRgb565 = false
            )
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
        val maxBytes = PerformanceRuntime.currentProfile.maxVideoUploadBytes
        if (videoBytes.size > maxBytes) {
            val maxMb = maxBytes / (1024 * 1024)
            _waterVerificationState.value = WaterVideoVerificationState.Error(
                "That video clip is larger than ${maxMb} MB. Try recording a shorter 5–12 second clip showing your glass."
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
            verifyWaterFromBundle(
                bundle = bundle,
                childName = childName,
                fallbackInlineBytes = if (bundle.storyboardBitmap == null && videoBytes.size <= MAX_INLINE_VIDEO_FALLBACK_BYTES) videoBytes else null,
                mimeType = mimeType,
                onVerifiedPasscodeIssue = onVerifiedPasscodeIssue
            )
        }
    }

    fun verifyWaterDrinkingVideoFromFile(
        filePath: String,
        mimeType: String = "video/mp4",
        childName: String,
        onVerifiedPasscodeIssue: suspend () -> String
    ) {
        if (_waterVerificationState.value is WaterVideoVerificationState.Analyzing) return
        val file = File(filePath)
        if (!file.exists() || file.length() <= 0L) {
            runCatching { file.delete() }
            _waterVerificationState.value = WaterVideoVerificationState.Error(
                "Could not read the recorded video clip. Please try recording again."
            )
            return
        }
        val maxBytes = PerformanceRuntime.currentProfile.maxVideoUploadBytes
        if (file.length() > maxBytes.toLong()) {
            runCatching { file.delete() }
            val maxMb = maxBytes / (1024 * 1024)
            _waterVerificationState.value = WaterVideoVerificationState.Error(
                "That video clip is larger than ${maxMb} MB. Try recording a shorter 5–12 second clip showing your glass."
            )
            return
        }

        _waterVerificationState.value = WaterVideoVerificationState.Analyzing
        viewModelScope.launch {
            var fallbackBytes: ByteArray? = null
            val bundle = withContext(Dispatchers.IO) {
                try {
                    val extracted = WaterVideoFingerprintEngine.extractFastCheckBundleFromFile(
                        context = appContext,
                        filePath = filePath,
                        deleteAfterExtract = false,
                        buildStoryboard = true,
                        panelLabels = listOf("1 START", "2 MID", "3 DRINK", "4 END")
                    )
                    if (extracted.storyboardBitmap == null && file.length() <= MAX_INLINE_VIDEO_FALLBACK_BYTES.toLong()) {
                        fallbackBytes = file.inputStream().use {
                            BitmapMemoryHelper.readStreamBounded(it, MAX_INLINE_VIDEO_FALLBACK_BYTES)
                        }
                    }
                    extracted
                } finally {
                    runCatching { file.delete() }
                }
            }
            verifyWaterFromBundle(
                bundle = bundle,
                childName = childName,
                fallbackInlineBytes = fallbackBytes,
                mimeType = mimeType,
                onVerifiedPasscodeIssue = onVerifiedPasscodeIssue
            )
        }
    }

    private suspend fun verifyWaterFromBundle(
        bundle: FastVideoCheckBundle,
        childName: String,
        fallbackInlineBytes: ByteArray?,
        mimeType: String,
        onVerifiedPasscodeIssue: suspend () -> String
    ) {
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
            return
        }

        if (!isCloudAiAllowed() || (bundle.storyboardBitmap == null && fallbackInlineBytes == null)) {
            runCatching { bundle.storyboardBitmap?.recycle() }
            runOfflineCupFromBundle(bundle, onVerifiedPasscodeIssue)
            return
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
                        } else if (fallbackInlineBytes != null) {
                            inlineData(fallbackInlineBytes, mimeType)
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
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Cloud cup verification timed out, using single-pass On-Device Offline Vision", e)
            runOfflineCupFromBundle(bundle, onVerifiedPasscodeIssue)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (OfflineBuddyIntelligence.isNetworkException(e)) {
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
            val photoFp = withContext(Dispatchers.IO) {
                WaterVideoFingerprintEngine.computePhotoFingerprint(filePath)
            }
            if (photoFp != null) {
                val photoHistory = localStore.getWaterPhotoFingerprints()
                val dupPhoto = WaterVideoFingerprintEngine.findDuplicatePhoto(photoFp, photoHistory)
                if (dupPhoto.isDuplicate) {
                    _waterVerificationState.value = WaterVideoVerificationState.DuplicateClip(
                        matchType = dupPhoto.matchType,
                        message = friendlyDuplicatePhotoMessage(dupPhoto.matchType)
                    )
                    return@launch
                }
            }

            val result = withContext(Dispatchers.IO) {
                val perf = PerformanceRuntime.currentProfile
                val bmp = BitmapMemoryHelper.decodeSampledBitmapFromFile(
                    filePath = filePath,
                    maxDimPx = perf.maxDecodeImageDimPx,
                    preferRgb565 = perf.preferRgb565
                )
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
                if (photoFp != null) {
                    localStore.saveVerifiedWaterPhotoFingerprint(photoFp)
                }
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
        val maxBytes = PerformanceRuntime.currentProfile.maxVideoUploadBytes
        if (videoBytes.size > maxBytes) {
            val maxMb = maxBytes / (1024 * 1024)
            _activityVerificationState.value = ActivityVideoVerificationState.Error(
                "Clip is larger than ${maxMb} MB. Record a quick 5–15 second check-in clip for your 10-minute activity!"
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
            verifyActivityFromBundle(
                bundle = bundle,
                activity = activity,
                childName = childName,
                fallbackInlineBytes = if (bundle.storyboardBitmap == null && videoBytes.size <= MAX_INLINE_VIDEO_FALLBACK_BYTES) videoBytes else null,
                mimeType = mimeType
            )
        }
    }

    fun verifyActivityVideoFromFile(
        filePath: String,
        mimeType: String = "video/mp4",
        activity: ScreenResetActivity,
        childName: String
    ) {
        if (_activityVerificationState.value is ActivityVideoVerificationState.Analyzing) return
        val file = File(filePath)
        if (!file.exists() || file.length() <= 0L) {
            runCatching { file.delete() }
            _activityVerificationState.value = ActivityVideoVerificationState.Error(
                "Could not read the activity video clip. Please try recording again."
            )
            return
        }
        val maxBytes = PerformanceRuntime.currentProfile.maxVideoUploadBytes
        if (file.length() > maxBytes.toLong()) {
            runCatching { file.delete() }
            val maxMb = maxBytes / (1024 * 1024)
            _activityVerificationState.value = ActivityVideoVerificationState.Error(
                "Clip is larger than ${maxMb} MB. Record a quick 5–15 second check-in clip for your 10-minute activity!"
            )
            return
        }

        _activityVerificationState.value = ActivityVideoVerificationState.Analyzing
        viewModelScope.launch {
            var fallbackBytes: ByteArray? = null
            val bundle = withContext(Dispatchers.IO) {
                try {
                    val extracted = WaterVideoFingerprintEngine.extractFastCheckBundleFromFile(
                        context = appContext,
                        filePath = filePath,
                        deleteAfterExtract = false,
                        buildStoryboard = true,
                        panelLabels = listOf("1 START", "2 MID", "3 ACTIVE", "4 END")
                    )
                    if (extracted.storyboardBitmap == null && file.length() <= MAX_INLINE_VIDEO_FALLBACK_BYTES.toLong()) {
                        fallbackBytes = file.inputStream().use {
                            BitmapMemoryHelper.readStreamBounded(it, MAX_INLINE_VIDEO_FALLBACK_BYTES)
                        }
                    }
                    extracted
                } finally {
                    runCatching { file.delete() }
                }
            }
            verifyActivityFromBundle(
                bundle = bundle,
                activity = activity,
                childName = childName,
                fallbackInlineBytes = fallbackBytes,
                mimeType = mimeType
            )
        }
    }

    fun verifyActivityVideoFromUri(
        videoUri: Uri,
        mimeType: String = "video/mp4",
        activity: ScreenResetActivity,
        childName: String
    ) {
        if (_activityVerificationState.value is ActivityVideoVerificationState.Analyzing) return
        val maxBytes = PerformanceRuntime.currentProfile.maxVideoUploadBytes
        val uriSize = runCatching {
            appContext.contentResolver.openAssetFileDescriptor(videoUri, "r")?.use { it.length } ?: -1L
        }.getOrDefault(-1L)
        if (uriSize > maxBytes.toLong()) {
            val maxMb = maxBytes / (1024 * 1024)
            _activityVerificationState.value = ActivityVideoVerificationState.Error(
                "Clip is larger than ${maxMb} MB. Pick a short 5–15 second check-in clip for your 10-minute activity!"
            )
            return
        }

        _activityVerificationState.value = ActivityVideoVerificationState.Analyzing
        viewModelScope.launch {
            var fallbackBytes: ByteArray? = null
            val bundle = withContext(Dispatchers.IO) {
                val extracted = WaterVideoFingerprintEngine.extractFastCheckBundleFromUri(
                    context = appContext,
                    uri = videoUri,
                    buildStoryboard = true,
                    panelLabels = listOf("1 START", "2 MID", "3 ACTIVE", "4 END")
                )
                if (extracted.storyboardBitmap == null) {
                    fallbackBytes = appContext.contentResolver.openInputStream(videoUri)?.use {
                        BitmapMemoryHelper.readStreamBounded(it, MAX_INLINE_VIDEO_FALLBACK_BYTES)
                    }
                }
                extracted
            }
            verifyActivityFromBundle(
                bundle = bundle,
                activity = activity,
                childName = childName,
                fallbackInlineBytes = fallbackBytes,
                mimeType = mimeType
            )
        }
    }

    private suspend fun verifyActivityFromBundle(
        bundle: FastVideoCheckBundle,
        activity: ScreenResetActivity,
        childName: String,
        fallbackInlineBytes: ByteArray?,
        mimeType: String
    ) {
        val activityHistory = localStore.getActivityClipFingerprints()
        val duplicateMatch = WaterVideoFingerprintEngine.findDuplicateClip(
            candidate = bundle.fingerprint,
            history = activityHistory
        )
        if (duplicateMatch.isDuplicate) {
            runCatching { bundle.storyboardBitmap?.recycle() }
            _activityVerificationState.value = ActivityVideoVerificationState.DuplicateClip(
                matchType = duplicateMatch.matchType,
                message = friendlyDuplicateActivityMessage(duplicateMatch.matchType)
            )
            return
        }

        if (!isCloudAiAllowed() || (bundle.storyboardBitmap == null && fallbackInlineBytes == null)) {
            runCatching { bundle.storyboardBitmap?.recycle() }
            runOfflineActivityFromBundle(bundle, activity)
            return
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
                        } else if (fallbackInlineBytes != null) {
                            inlineData(fallbackInlineBytes, mimeType)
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
                localStore.saveVerifiedActivityClipFingerprint(bundle.fingerprint)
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
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Cloud activity check timed out, using single-pass On-Device Offline Vision", e)
            runOfflineActivityFromBundle(bundle, activity)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (OfflineBuddyIntelligence.isNetworkException(e)) {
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

    private suspend fun runOfflineActivityFromBundle(
        bundle: FastVideoCheckBundle,
        activity: ScreenResetActivity
    ) {
        val result = OfflineBuddyIntelligence.evaluateActivityFrameMetrics(
            samples = bundle.offlineSamples,
            durationMs = bundle.durationMs,
            activity = activity
        )
        if (result.verifiedActivity) {
            localStore.saveVerifiedActivityClipFingerprint(bundle.fingerprint)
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
        mascotUpdateJob?.cancel()
        _mascotUpdateState.value = MascotUpdateState.Loading
        mascotUpdateJob = viewModelScope.launch {
            if (!isCloudAiAllowed()) {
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
                    "Write 1–2 cheerful sentences with 2 emojis directly to $childName. " +
                    "Today's progress: $waterCount water break(s), $routinesDone of $routinesTotal routines, " +
                    "and $usedLabel of $limitLabel screen time. Celebrate hydration or balance!"
                val text = runWithFallback(primaryBuddyModel, fallbackBuddyModel) { activeModel ->
                    val acc = StringBuilder()
                    activeModel.generateContentStream(prompt).collect { chunk ->
                        val piece = chunk.text.orEmpty()
                        if (piece.isNotEmpty()) {
                            acc.append(piece)
                            _mascotUpdateState.value = MascotUpdateState.Streaming(acc.toString())
                        }
                    }
                    acc.toString().trim()
                }
                if (text.isNotBlank()) {
                    _mascotUpdateState.value = MascotUpdateState.Success(text, usedOfflineAi = false)
                    onPersistMessage(text)
                } else {
                    val offlineMsg = OfflineBuddyIntelligence.mascotUpdateOffline(
                        mascot, childName, waterCount, routinesDone, routinesTotal, screenUsedMinutes, screenLimitMinutes
                    )
                    _mascotUpdateState.value = MascotUpdateState.Success(offlineMsg, usedOfflineAi = true)
                    onPersistMessage(offlineMsg)
                }
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                val offlineMsg = OfflineBuddyIntelligence.mascotUpdateOffline(
                    mascot, childName, waterCount, routinesDone, routinesTotal, screenUsedMinutes, screenLimitMinutes
                )
                _mascotUpdateState.value = MascotUpdateState.Success(offlineMsg, usedOfflineAi = true)
                onPersistMessage(offlineMsg)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (OfflineBuddyIntelligence.isNetworkException(e)) {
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
        if (cleanQuestion.isBlank()) return
        muscleCoachJob?.cancel()
        _muscleCoachState.value = MuscleCoachState.Loading(muscleGroup)

        muscleCoachJob = viewModelScope.launch {
            if (!isCloudAiAllowed()) {
                val offlineAnswer = OfflineBuddyIntelligence.muscleCoachTipOffline(muscleGroup, cleanQuestion, childName)
                _muscleCoachState.value = MuscleCoachState.Success(muscleGroup, offlineAnswer, usedOfflineAi = true)
                return@launch
            }
            try {
                val prompt = "Give a beginner-friendly, kid-safe movement tip for ${muscleGroup.title} " +
                    "for $childName (ages 6-12). Question: \"$cleanQuestion\". " +
                    "Include 2-3 clear posture steps, a breathing cue, and friendly emojis. No weights or calorie/weight talk."
                val answer = runWithFallback(primaryBuddyModel, fallbackBuddyModel) { activeModel ->
                    val acc = StringBuilder()
                    activeModel.generateContentStream(prompt).collect { chunk ->
                        val piece = chunk.text.orEmpty()
                        if (piece.isNotEmpty()) {
                            acc.append(piece)
                            _muscleCoachState.value = MuscleCoachState.Streaming(muscleGroup, acc.toString())
                        }
                    }
                    acc.toString().trim()
                }
                if (answer.isNotBlank()) {
                    _muscleCoachState.value = MuscleCoachState.Success(muscleGroup, answer, usedOfflineAi = false)
                } else {
                    val offlineAnswer = OfflineBuddyIntelligence.muscleCoachTipOffline(muscleGroup, cleanQuestion, childName)
                    _muscleCoachState.value = MuscleCoachState.Success(muscleGroup, offlineAnswer, usedOfflineAi = true)
                }
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                val offlineAnswer = OfflineBuddyIntelligence.muscleCoachTipOffline(muscleGroup, cleanQuestion, childName)
                _muscleCoachState.value = MuscleCoachState.Success(muscleGroup, offlineAnswer, usedOfflineAi = true)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (OfflineBuddyIntelligence.isNetworkException(e)) {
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

    fun sendMessage(
        userText: String,
        childName: String = "Buddy",
        useGoogleSearch: Boolean = false
    ) {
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
            if (!isCloudAiAllowed()) {
                if (useGoogleSearch) {
                    updateMessage(
                        id = replyId,
                        text = cloudAiBlockedMessage("Live Fact Search 🌐") + " Turn off Live Facts for fast offline Wellness Chat!",
                        streaming = false,
                        sourceLabel = "🌿 Offline Coach"
                    )
                } else {
                    val offlineReply = OfflineBuddyIntelligence.replyOffline(
                        userMessage = trimmed,
                        childName = childName,
                        waterCount = cachedWaterCount,
                        movementCount = cachedMovementCount,
                        screenUsedMinutes = cachedScreenUsedMinutes,
                        screenLimitMinutes = cachedScreenLimitMinutes
                    )
                    updateMessage(
                        id = replyId,
                        text = offlineReply,
                        streaming = false,
                        sourceLabel = "🌿 Offline Coach"
                    )
                }
                _isSending.value = false
                return@launch
            }

            try {
                if (useGoogleSearch) {
                    val prompt = "Child's first name is $childName (ages 6-12). Use Google Search to verify live facts, then reply concisely in 2-4 cheerful, kid-friendly sentences with emojis to: $trimmed"
                    val result = runWithFallback(primarySearchModel, fallbackSearchModel) { activeModel ->
                        val acc = StringBuilder()
                        var latestSources: List<GroundingSource> = emptyList()
                        var latestSearchHtml: String? = null
                        activeModel.generateContentStream(prompt).collect { chunk ->
                            val chunkText = chunk.text.orEmpty()
                            if (chunkText.isNotEmpty()) {
                                acc.append(chunkText)
                                updateMessage(replyId, acc.toString(), streaming = true)
                            }
                            val (chunkSources, chunkHtml) = extractGroundingInfo(chunk)
                            if (chunkSources.isNotEmpty()) latestSources = chunkSources
                            if (!chunkHtml.isNullOrBlank()) latestSearchHtml = chunkHtml
                        }
                        Triple(acc.toString().trim(), latestSources, latestSearchHtml)
                    }
                    val (finalText, sources, searchHtml) = result
                    if (finalText.isNotBlank()) {
                        updateMessage(
                            id = replyId,
                            text = finalText,
                            streaming = false,
                            sources = sources,
                            searchEntryHtml = searchHtml,
                            sourceLabel = "🌐 Live Search"
                        )
                    } else {
                        removeMessage(replyId)
                        _chatError.value = "Live search returned an empty reply. Please try again!"
                    }
                } else {
                    val priorHistory = buildList {
                        add(content("user") { text("Hi LifeBuddy!") })
                        add(content("model") {
                            text("Hi there! 🌿💧 I'm LifeBuddy! Ask me for a fun stretch idea, beginner tummy or back moves, or a cheerful tip today!")
                        })
                        _messages.value
                            .filter { it.id != "welcome" && it.id != replyId && it.id != userMsg.id && it.text.isNotBlank() && !it.isStreaming }
                            .takeLast(10)
                            .forEach { past ->
                                add(content(if (past.fromUser) "user" else "model") { text(past.text) })
                            }
                    }
                    val statsContext = "Child's first name is $childName. Today's progress: $cachedWaterCount water check-ins, " +
                        "$cachedMovementCount movement breaks, ${cachedScreenUsedMinutes}/${cachedScreenLimitMinutes}m screen time."
                    val prompt = "$statsContext Reply concisely in 2-3 cheerful sentences to: $trimmed"
                    val finalText = runWithFallback(primaryBuddyModel, fallbackBuddyModel) { activeModel ->
                        val acc = StringBuilder()
                        val session = activeModel.startChat(history = priorHistory)
                        session.sendMessageStream(prompt).collect { chunk ->
                            val chunkText = chunk.text.orEmpty()
                            if (chunkText.isNotEmpty()) {
                                acc.append(chunkText)
                                updateMessage(replyId, acc.toString(), streaming = true)
                            }
                        }
                        acc.toString().trim()
                    }
                    if (finalText.isNotBlank()) {
                        updateMessage(
                            id = replyId,
                            text = finalText,
                            streaming = false,
                            sourceLabel = "☁️ Gemini Cloud"
                        )
                    } else {
                        val offlineReply = OfflineBuddyIntelligence.replyOffline(
                            trimmed, childName, cachedWaterCount, cachedMovementCount,
                            cachedScreenUsedMinutes, cachedScreenLimitMinutes
                        )
                        updateMessage(
                            id = replyId,
                            text = offlineReply,
                            streaming = false,
                            sourceLabel = "🌿 Offline Coach"
                        )
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Chat timed out", e)
                if (useGoogleSearch) {
                    removeMessage(replyId)
                    _chatError.value = "Live fact search timed out. Try asking again!"
                } else {
                    val offlineReply = OfflineBuddyIntelligence.replyOffline(
                        trimmed, childName, cachedWaterCount, cachedMovementCount,
                        cachedScreenUsedMinutes, cachedScreenLimitMinutes
                    )
                    updateMessage(
                        id = replyId,
                        text = offlineReply,
                        streaming = false,
                        sourceLabel = "🌿 Offline Coach"
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!useGoogleSearch && (OfflineBuddyIntelligence.isNetworkException(e) || isTransientAiFailure(e))) {
                    val offlineReply = OfflineBuddyIntelligence.replyOffline(
                        trimmed, childName, cachedWaterCount, cachedMovementCount,
                        cachedScreenUsedMinutes, cachedScreenLimitMinutes
                    )
                    updateMessage(
                        id = replyId,
                        text = offlineReply,
                        streaming = false,
                        sourceLabel = "🌿 Offline Coach"
                    )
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
        tipJob?.cancel()
        _tipState.value = BuddyTipState.Loading
        tipJob = viewModelScope.launch {
            if (!isCloudAiAllowed()) {
                val offlineTip = OfflineBuddyIntelligence.routineTipOffline(childName, waterCount, movementCount)
                _tipState.value = BuddyTipState.Success(offlineTip, usedOfflineAi = true)
                return@launch
            }
            try {
                val prompt = "Give one short, upbeat, 2-sentence wellness tip with 2 emojis for $childName " +
                    "who has done $waterCount water check-ins and $movementCount movement breaks today."
                val text = runWithFallback(primaryBuddyModel, fallbackBuddyModel) { activeModel ->
                    val acc = StringBuilder()
                    activeModel.generateContentStream(prompt).collect { chunk ->
                        val piece = chunk.text.orEmpty()
                        if (piece.isNotEmpty()) {
                            acc.append(piece)
                            _tipState.value = BuddyTipState.Streaming(acc.toString())
                        }
                    }
                    acc.toString().trim()
                }
                if (text.isNotBlank()) {
                    _tipState.value = BuddyTipState.Success(text, usedOfflineAi = false)
                } else {
                    val offlineTip = OfflineBuddyIntelligence.routineTipOffline(childName, waterCount, movementCount)
                    _tipState.value = BuddyTipState.Success(offlineTip, usedOfflineAi = true)
                }
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                val offlineTip = OfflineBuddyIntelligence.routineTipOffline(childName, waterCount, movementCount)
                _tipState.value = BuddyTipState.Success(offlineTip, usedOfflineAi = true)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (OfflineBuddyIntelligence.isNetworkException(e) || isTransientAiFailure(e)) {
                    val offlineTip = OfflineBuddyIntelligence.routineTipOffline(childName, waterCount, movementCount)
                    _tipState.value = BuddyTipState.Success(offlineTip, usedOfflineAi = true)
                } else {
                    Log.e(TAG, "Gemini tip failed", e)
                    _tipState.value = BuddyTipState.Error(e.localizedMessage ?: "Unable to load tip.")
                }
            }
        }
    }

    fun createIllustratedStorybook(
        ideaPrompt: String,
        pageCount: Int,
        artStyle: StorybookArtStyle,
        childName: String,
        mascot: MascotConfig,
        onPersistBook: (GeneratedStorybook) -> Unit
    ) {
        val cleanIdea = ideaPrompt.trim()
        if (cleanIdea.isBlank()) {
            _storybookGenState.value = StorybookGenState.Error("Type a fun story idea or tap a starter chip first! 📖✨")
            return
        }
        if (!isCloudAiAllowed()) {
            _storybookGenState.value = StorybookGenState.Error(
                cloudAiBlockedMessage("AI Storybook Creator") + " Saved books below still work 100% offline! 📖✨"
            )
            return
        }
        val clampedPages = pageCount.coerceIn(10, 30)
        storybookJob?.cancel()
        _storybookGenState.value = StorybookGenState.WritingScript(clampedPages, cleanIdea)

        storybookJob = viewModelScope.launch {
            try {
                val safeChild = childName.trim().ifBlank { "Buddy" }
                val firstBatchTarget = if (clampedPages > 20) (clampedPages + 1) / 2 else clampedPages
                val outlinePrompt = "Write an illustrated children's storybook of $clampedPages pages total for $safeChild (age 6-11) " +
                    "starring their friendly ${mascot.species.title} mascot named ${mascot.name}. " +
                    "Story idea: \"$cleanIdea\". " +
                    "Requirements: Return a sweet title and sequential pages starting from page 1 through $firstBatchTarget " +
                    "(or all $clampedPages if concise). Each page needs 2 warm, imaginative story sentences and a vivid visual scene prompt featuring $safeChild and ${mascot.name} with zero text inside the illustration."

                val response = withTimeout(75_000L) {
                    storybookOutlineModel.generateContent(outlinePrompt)
                }
                val jsonText = response.text ?: throw IllegalStateException("Storybook script returned empty text.")
                var parsedRaw = parseStorybookRawPages(jsonText)
                val bookTitle = parsedRaw.first

                if (parsedRaw.second.size < clampedPages) {
                    val remainingNeeded = clampedPages - parsedRaw.second.size
                    val nextPageNum = parsedRaw.second.size + 1
                    val lastSnippet = parsedRaw.second.lastOrNull()?.narrationText.orEmpty()
                    val continuationPrompt = "Continue the children's storybook titled \"$bookTitle\" starring $safeChild and ${mascot.name} " +
                        "based on \"$cleanIdea\". Last page ended with: \"$lastSnippet\". " +
                        "Write the remaining $remainingNeeded sequential pages numbered $nextPageNum through $clampedPages so the story finishes happily! " +
                        "Each page needs 2 warm story sentences and a vivid illustration prompt with zero text."
                    val contResp = withTimeout(75_000L) {
                        storybookOutlineModel.generateContent(continuationPrompt)
                    }
                    val contJson = contResp.text.orEmpty()
                    if (contJson.isNotBlank()) {
                        val contPages = parseStorybookRawPages(contJson).second
                        parsedRaw = bookTitle to (parsedRaw.second + contPages)
                    }
                }

                var book = finalizeParsedStorybook(
                    title = bookTitle,
                    rawPages = parsedRaw.second,
                    ideaPrompt = cleanIdea,
                    targetPages = clampedPages,
                    artStyle = artStyle,
                    childName = safeChild,
                    mascotName = mascot.name
                )
                onPersistBook(book)

                book = illustrateBookPagesLoop(book = book, mascot = mascot, onlyMissingOrFailed = true, onPersistBook = onPersistBook)
                _storybookGenState.value = StorybookGenState.Completed(book)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Storybook script timed out", e)
                _storybookGenState.value = StorybookGenState.Error(
                    "Storybook writing took a bit too long. Please try again!"
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Storybook creation failed", e)
                _storybookGenState.value = StorybookGenState.Error(
                    e.localizedMessage ?: "Couldn't generate storybook right now."
                )
            }
        }
    }

    fun finishRemainingStorybookPages(
        book: GeneratedStorybook,
        mascot: MascotConfig,
        onPersistBook: (GeneratedStorybook) -> Unit
    ) {
        if (!isCloudAiAllowed()) {
            _storybookGenState.value = StorybookGenState.Error(
                cloudAiBlockedMessage("Storybook Painting") + " Saved pages still work offline! 🎨"
            )
            return
        }
        storybookJob?.cancel()
        storybookJob = viewModelScope.launch {
            try {
                val updated = illustrateBookPagesLoop(
                    book = book,
                    mascot = mascot,
                    onlyMissingOrFailed = true,
                    onPersistBook = onPersistBook
                )
                _storybookGenState.value = StorybookGenState.Completed(updated)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Finish remaining storybook pages failed", e)
                _storybookGenState.value = StorybookGenState.Error(
                    e.localizedMessage ?: "Could not finish remaining illustrations."
                )
            }
        }
    }

    fun retryStorybookPage(
        book: GeneratedStorybook,
        pageNumber: Int,
        mascot: MascotConfig,
        onPersistBook: (GeneratedStorybook) -> Unit
    ) {
        if (!isCloudAiAllowed()) {
            _storybookGenState.value = StorybookGenState.Error(cloudAiBlockedMessage("Page Painting"))
            return
        }
        storybookJob?.cancel()
        storybookJob = viewModelScope.launch {
            try {
                val updated = illustrateSinglePage(book, pageNumber, mascot, onPersistBook)
                _storybookGenState.value = StorybookGenState.Completed(updated)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Retry storybook page failed", e)
                _storybookGenState.value = StorybookGenState.Error(
                    e.localizedMessage ?: "Could not illustrate page $pageNumber."
                )
            }
        }
    }

    private suspend fun illustrateBookPagesLoop(
        book: GeneratedStorybook,
        mascot: MascotConfig,
        onlyMissingOrFailed: Boolean,
        onPersistBook: (GeneratedStorybook) -> Unit
    ): GeneratedStorybook {
        var workingBook = book
        val pagesToPaint = workingBook.pages.filter { page ->
            !onlyMissingOrFailed || page.status != StorybookPageStatus.READY || page.localImagePath.isBlank()
        }
        for (page in pagesToPaint) {
            workingBook = illustrateSinglePage(workingBook, page.pageNumber, mascot, onPersistBook)
        }
        return workingBook
    }

    private suspend fun illustrateSinglePage(
        book: GeneratedStorybook,
        pageNumber: Int,
        mascot: MascotConfig,
        onPersistBook: (GeneratedStorybook) -> Unit
    ): GeneratedStorybook {
        val target = book.pages.firstOrNull { it.pageNumber == pageNumber } ?: return book
        val generatingBook = book.copy(
            pages = book.pages.map { p ->
                if (p.pageNumber == pageNumber) p.copy(status = StorybookPageStatus.GENERATING, errorNote = "") else p
            }
        )
        _storybookGenState.value = StorybookGenState.Illustrating(
            book = generatingBook,
            activePageNumber = pageNumber,
            totalPages = generatingBook.pages.size
        )

        var generatedBitmap: Bitmap? = null
        return try {
            val prompt = buildStorybookPageImagePrompt(book = generatingBook, page = target, mascot = mascot)
            val response = withTimeout(60_000L) {
                mascotImageModel.generateContent(prompt)
            }
            generatedBitmap = response.candidates
                .firstOrNull()
                ?.content
                ?.parts
                ?.filterIsInstance<ImagePart>()
                ?.firstOrNull()
                ?.image

            val readyBook = if (generatedBitmap != null) {
                val savedPath = withContext(Dispatchers.IO) {
                    StorybookStorageAndPdf.savePageBitmap(appContext, generatingBook.id, pageNumber, generatedBitmap)
                }
                generatingBook.copy(
                    pages = generatingBook.pages.map { p ->
                        if (p.pageNumber == pageNumber) {
                            p.copy(localImagePath = savedPath, status = StorybookPageStatus.READY, errorNote = "")
                        } else p
                    }
                )
            } else {
                generatingBook.copy(
                    pages = generatingBook.pages.map { p ->
                        if (p.pageNumber == pageNumber) {
                            p.copy(status = StorybookPageStatus.FAILED, errorNote = "No image returned for page $pageNumber.")
                        } else p
                    }
                )
            }
            onPersistBook(readyBook)
            readyBook
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Storybook page $pageNumber timed out", e)
            val failedBook = generatingBook.copy(
                pages = generatingBook.pages.map { p ->
                    if (p.pageNumber == pageNumber) {
                        p.copy(status = StorybookPageStatus.FAILED, errorNote = "Timed out after 60s. Tap Retry!")
                    } else p
                }
            )
            onPersistBook(failedBook)
            failedBook
        } catch (e: QuotaExceededException) {
            Log.e(TAG, "Storybook page $pageNumber quota exceeded", e)
            val failedBook = generatingBook.copy(
                pages = generatingBook.pages.map { p ->
                    if (p.pageNumber == pageNumber) {
                        p.copy(status = StorybookPageStatus.FAILED, errorNote = "Image rate limit reached. Try again soon!")
                    } else p
                }
            )
            onPersistBook(failedBook)
            failedBook
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Storybook page $pageNumber generation error", e)
            val failedBook = generatingBook.copy(
                pages = generatingBook.pages.map { p ->
                    if (p.pageNumber == pageNumber) {
                        p.copy(
                            status = StorybookPageStatus.FAILED,
                            errorNote = e.localizedMessage ?: "Couldn't paint page $pageNumber."
                        )
                    } else p
                }
            )
            onPersistBook(failedBook)
            failedBook
        } finally {
            runCatching {
                if (generatedBitmap != null && !generatedBitmap.isRecycled) generatedBitmap.recycle()
            }
        }
    }

    fun transcribeRecordedAudio(
        filePath: String,
        target: AudioTranscribeTarget
    ) {
        val file = File(filePath)
        if (!file.exists() || file.length() <= 0L) {
            runCatching { file.delete() }
            _audioTranscribeState.value = AudioTranscribeUiState.Error(
                target,
                "No voice audio captured. Hold or tap the mic button cleanly and speak! 🎙️"
            )
            return
        }
        if (!isCloudAiAllowed()) {
            runCatching { file.delete() }
            _audioTranscribeState.value = AudioTranscribeUiState.Error(
                target,
                cloudAiBlockedMessage("Voice Transcription")
            )
            return
        }
        audioTxJob?.cancel()
        _audioTranscribeState.value = AudioTranscribeUiState.Transcribing(target)
        audioTxJob = viewModelScope.launch {
            try {
                val maxDocBytes = PerformanceRuntime.currentProfile.maxDocUploadBytes
                if (file.length() > maxDocBytes.toLong()) {
                    _audioTranscribeState.value = AudioTranscribeUiState.Error(
                        target,
                        "Voice clip was too long. Please keep recordings under 45 seconds! 🎙️"
                    )
                    return@launch
                }
                val audioBytes = withContext(Dispatchers.IO) {
                    file.inputStream().use { BitmapMemoryHelper.readStreamBounded(it, maxDocBytes) }
                }
                if (audioBytes == null || audioBytes.isEmpty()) {
                    _audioTranscribeState.value = AudioTranscribeUiState.Error(
                        target,
                        "Voice clip was too long or empty. Please keep recordings under 45 seconds! 🎙️"
                    )
                    return@launch
                }
                val response = withTimeout(25_000L) {
                    audioTranscriptorModel.generateContent(
                        content {
                            inlineData(audioBytes, "audio/mp4")
                            text("Transcribe the spoken audio cleanly into plain text without commentary or quotes.")
                        }
                    )
                }
                val transcript = response.text.orEmpty().trim()
                if (transcript.isNotBlank()) {
                    _audioTranscribeState.value = AudioTranscribeUiState.Success(target, transcript)
                } else {
                    _audioTranscribeState.value = AudioTranscribeUiState.Error(
                        target,
                        "Couldn't hear any words clearly—please try speaking closer to the mic! 🎙️"
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Audio transcription timed out", e)
                _audioTranscribeState.value = AudioTranscribeUiState.Error(
                    target,
                    "Voice transcription timed out. Please try again!"
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Audio transcription failed", e)
                _audioTranscribeState.value = AudioTranscribeUiState.Error(
                    target,
                    e.localizedMessage ?: "Couldn't transcribe audio right now."
                )
            } finally {
                runCatching { file.delete() }
            }
        }
    }

    fun generateOrEditArtwork(
        sourceImageUri: Uri?,
        prompt: String,
        isEditMode: Boolean
    ) {
        if (_artworkStudioState.value is ArtworkStudioUiState.Generating) return
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isBlank()) {
            _artworkStudioState.value = ArtworkStudioUiState.Error(
                "Describe the artwork or edit you'd like to paint first! 🎨✨"
            )
            return
        }
        if (isEditMode && sourceImageUri == null) {
            _artworkStudioState.value = ArtworkStudioUiState.Error(
                "Pick a photo to edit, or switch to Create New mode! 🖼️"
            )
            return
        }
        if (!isCloudAiAllowed()) {
            _artworkStudioState.value = ArtworkStudioUiState.Error(
                cloudAiBlockedMessage("Custom AI Artwork Studio 🎨")
            )
            return
        }

        artworkJob?.cancel()
        _artworkStudioState.value = ArtworkStudioUiState.Generating
        artworkJob = viewModelScope.launch {
            var inputBitmap: Bitmap? = null
            var generatedBitmap: Bitmap? = null
            try {
                if (sourceImageUri != null) {
                    inputBitmap = withContext(Dispatchers.IO) {
                        decodeAndScaleUriBitmap(sourceImageUri, maxDim = 768)
                    }
                    if (inputBitmap == null) {
                        _artworkStudioState.value = ArtworkStudioUiState.Error(
                            "Couldn't load the selected picture. Please pick another image! 🖼️"
                        )
                        return@launch
                    }
                }
                val finalPrompt = if (inputBitmap != null) {
                    "Kid-friendly, warm, cheerful creative illustration edit. Transform or edit the attached image according to this instruction: $cleanPrompt. Zero text or watermarks unless requested."
                } else {
                    "Kid-friendly, joyful, richly detailed picture-book illustration: $cleanPrompt. Warm vibrant lighting, wholesome style, zero watermarks."
                }
                val response = withTimeout(60_000L) {
                    mascotImageModel.generateContent(
                        content {
                            if (inputBitmap != null) image(inputBitmap)
                            text(finalPrompt)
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
                    _artworkStudioState.value = ArtworkStudioUiState.Error(
                        "No image was returned by Gemini Nano Banana 2.1. Try tweaking your prompt! 🎨"
                    )
                    return@launch
                }

                val savedPath = withContext(Dispatchers.IO) {
                    saveStudioArtworkBitmap(generatedBitmap)
                }
                _artworkStudioState.value = ArtworkStudioUiState.Success(savedPath, cleanPrompt)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Artwork generation timed out", e)
                _artworkStudioState.value = ArtworkStudioUiState.Error(
                    "Artwork generation timed out after 60 seconds. Please try again! ⏳"
                )
            } catch (e: QuotaExceededException) {
                Log.e(TAG, "Artwork quota exceeded", e)
                _artworkStudioState.value = ArtworkStudioUiState.Error(
                    "Image generation rate limit reached. Try again in a moment!"
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Artwork generation failed", e)
                _artworkStudioState.value = ArtworkStudioUiState.Error(
                    e.localizedMessage ?: "Couldn't generate artwork right now."
                )
            } finally {
                runCatching { inputBitmap?.let { if (!it.isRecycled) it.recycle() } }
                runCatching { generatedBitmap?.let { if (!it.isRecycled) it.recycle() } }
            }
        }
    }

    private fun saveStudioArtworkBitmap(bitmap: Bitmap): String {
        val dir = File(appContext.filesDir, "artwork").apply { mkdirs() }
        // Keep up to the 6 newest studio artworks so app storage stays lightweight
        dir.listFiles()
            ?.sortedByDescending { it.lastModified() }
            ?.drop(5)
            ?.forEach { runCatching { it.delete() } }
        val outFile = File(dir, "art_${System.currentTimeMillis()}.png")
        FileOutputStream(outFile).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, fos)
        }
        return outFile.absolutePath
    }

    fun shareArtworkFile(imagePath: String) {
        val file = File(imagePath)
        if (!file.exists()) return
        runCatching {
            val uri = FileProvider.getUriForFile(
                appContext,
                "${appContext.packageName}.fileprovider",
                file
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Share LifeBuddy Artwork 🎨").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            appContext.startActivity(chooser)
        }.onFailure {
            Log.e(TAG, "Failed to share artwork", it)
        }
    }

    fun analyzeHomeworkDocument(
        documentUri: Uri?,
        mimeType: String,
        fileName: String,
        instructionPrompt: String,
        childName: String,
        useLiveSearch: Boolean
    ) {
        val cleanPrompt = instructionPrompt.trim()
        if (documentUri == null && cleanPrompt.isBlank()) {
            _docHelperState.value = DocHelperUiState.Error(
                "Pick a PDF, text note, or homework photo—or type a learning question first! 📄✨"
            )
            return
        }
        if (!isCloudAiAllowed()) {
            _docHelperState.value = DocHelperUiState.Error(
                cloudAiBlockedMessage("Homework & Doc Helper 📄")
            )
            return
        }

        docHelperJob?.cancel()
        _docHelperState.value = DocHelperUiState.Loading
        docHelperJob = viewModelScope.launch {
            var docImageBitmap: Bitmap? = null
            try {
                var rawBytes: ByteArray? = null
                var plainTextExcerpt: String? = null
                val lowerMime = mimeType.lowercase()

                if (documentUri != null) {
                    if (lowerMime.startsWith("image/")) {
                        docImageBitmap = withContext(Dispatchers.IO) {
                            decodeAndScaleUriBitmap(documentUri, maxDim = 1024)
                        }
                        if (docImageBitmap == null) {
                            _docHelperState.value = DocHelperUiState.Error(
                                "Couldn't read that homework image. Please try another photo! 🖼️"
                            )
                            return@launch
                        }
                    } else {
                        val maxDocBytes = PerformanceRuntime.currentProfile.maxDocUploadBytes
                        var tooLarge = false
                        rawBytes = withContext(Dispatchers.IO) {
                            appContext.contentResolver.openInputStream(documentUri)?.use { stream ->
                                val bounded = BitmapMemoryHelper.readStreamBounded(stream, maxDocBytes)
                                if (bounded == null) {
                                    tooLarge = true
                                }
                                bounded
                            }
                        }
                        if (tooLarge) {
                            val maxMb = maxDocBytes / (1024 * 1024)
                            _docHelperState.value = DocHelperUiState.Error(
                                "\"$fileName\" is larger than ${maxMb} MB. Please choose a smaller PDF or document!"
                            )
                            return@launch
                        }
                        if (rawBytes == null || rawBytes.isEmpty()) {
                            _docHelperState.value = DocHelperUiState.Error(
                                "Couldn't read \"$fileName\". Please try picking the file again!"
                            )
                            return@launch
                        }
                        if (lowerMime.startsWith("text/")) {
                            plainTextExcerpt = rawBytes.toString(Charsets.UTF_8).take(24_000)
                        }
                    }
                }

                val safeChild = childName.trim().ifBlank { "Buddy" }
                val effectivePrompt = buildString {
                    append("Student name: $safeChild (ages 6-12). ")
                    if (useLiveSearch) {
                        append("Use Google Search grounding to check up-to-date facts if helpful. ")
                    }
                    if (!plainTextExcerpt.isNullOrBlank()) {
                        append("Document title: $fileName\nDocument text:\n$plainTextExcerpt\n\n")
                    } else if (documentUri != null) {
                        append("Document attached: $fileName. ")
                    }
                    append(cleanPrompt.ifBlank { DocTaskPreset.EXPLAIN_SIMPLY.instruction })
                }

                val primary = if (useLiveSearch) primarySearchModel else primaryDocModel
                val fallback = if (useLiveSearch) fallbackSearchModel else fallbackDocModel

                val (finalText, sources, searchHtml) = runWithFallback(primary, fallback) { activeModel ->
                    val acc = StringBuilder()
                    var latestSources: List<GroundingSource> = emptyList()
                    var latestSearchHtml: String? = null
                    val requestContent = content {
                        if (docImageBitmap != null) {
                            image(docImageBitmap)
                        } else if (rawBytes != null && plainTextExcerpt == null) {
                            inlineData(rawBytes, mimeType.ifBlank { "application/pdf" })
                        }
                        text(effectivePrompt)
                    }
                    activeModel.generateContentStream(requestContent).collect { chunk ->
                        val delta = chunk.text.orEmpty()
                        if (delta.isNotEmpty()) {
                            acc.append(delta)
                            _docHelperState.value = DocHelperUiState.Streaming(acc.toString())
                        }
                        if (useLiveSearch) {
                            val (s, h) = extractGroundingInfo(chunk)
                            if (s.isNotEmpty()) latestSources = s
                            if (!h.isNullOrBlank()) latestSearchHtml = h
                        }
                    }
                    Triple(acc.toString().trim(), latestSources, latestSearchHtml)
                }

                if (finalText.isNotBlank()) {
                    _docHelperState.value = DocHelperUiState.Success(
                        text = finalText,
                        fileName = fileName.ifBlank { "Question" },
                        sources = sources,
                        searchEntryHtml = searchHtml
                    )
                } else {
                    _docHelperState.value = DocHelperUiState.Error(
                        "LifeBuddy couldn't read clear notes from that prompt—try a clearer photo or question!"
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Document helper timed out", e)
                _docHelperState.value = DocHelperUiState.Error(
                    "Document helper timed out. Please try a shorter file or try again."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Document helper failed", e)
                _docHelperState.value = DocHelperUiState.Error(
                    e.localizedMessage ?: "Couldn't analyze that document right now."
                )
            } finally {
                runCatching { docImageBitmap?.let { if (!it.isRecycled) it.recycle() } }
            }
        }
    }

    fun sculptAi3dPropAndTexture(
        prompt: String,
        finish: Mascot3dMaterialFinish,
        includeTexture: Boolean = true
    ) {
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isBlank()) {
            _aiSculptState.value = AiSculptUiState.Error(
                "Describe a cozy 3D prop first (like Glow Mushroom or Mini Rocket)! ✨"
            )
            return
        }
        if (!isOnline.value) {
            _aiSculptState.value = AiSculptUiState.Error(
                "An active internet connection is needed to sculpt custom AI 3D props. Built-in 3D mascots and rooms still work anytime."
            )
            return
        }

        sculpt3dJob?.cancel()
        _aiSculptState.value = AiSculptUiState.Generating("Sculpting high-detail 3D geometry...")
        sculpt3dJob = viewModelScope.launch {
            try {
                val sculptInstruction = buildString {
                    append("Create a cute, kid-friendly 3D sculpture for: \"$cleanPrompt\". ")
                    append("Style finish: ${finish.title} (${finish.promptHint}). ")
                    append("Return 5 to 12 cohesive primitives in JSON so it looks unmistakably like $cleanPrompt.")
                }
                val jsonText = runWithFallback(primary3dSculptModel, fallback3dSculptModel) { activeModel ->
                    val acc = StringBuilder()
                    activeModel.generateContentStream(sculptInstruction).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            acc.append(delta)
                        }
                    }
                    acc.toString()
                }
                if (jsonText.isBlank()) {
                    _aiSculptState.value = AiSculptUiState.Error("3D sculptor returned empty data. Please try again!")
                    return@launch
                }

                var sculptedProp = parseAi3dPropJson(
                    jsonText = jsonText,
                    prompt = cleanPrompt,
                    finish = finish
                )

                if (includeTexture) {
                    _aiSculptState.value = AiSculptUiState.Generating("Painting seamless Ultra-HD texture... 🎨")
                    val texPath = generateAndSave3dTexture(cleanPrompt, finish)
                    if (!texPath.isNullOrBlank()) {
                        sculptedProp = sculptedProp.copy(texturePath = texPath)
                    }
                }

                _activeAi3dProp.value = sculptedProp
                _aiSculptState.value = AiSculptUiState.Success(sculptedProp)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "3D sculpt timed out", e)
                _aiSculptState.value = AiSculptUiState.Error("3D sculptor timed out. Please try again!")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "3D sculpt failed", e)
                _aiSculptState.value = AiSculptUiState.Error(
                    e.localizedMessage ?: "Couldn't sculpt 3D prop right now."
                )
            }
        }
    }

    private suspend fun generateAndSave3dTexture(
        prompt: String,
        finish: Mascot3dMaterialFinish
    ): String? {
        var rawBitmap: Bitmap? = null
        var scaledBitmap: Bitmap? = null
        return try {
            val texPrompt = "Seamless tileable square surface texture pattern for a kid-safe 3D toy pedestal & sculpture inspired by '$prompt', " +
                "in ${finish.promptHint} material style. Soft pastel cozy lighting, uniform pattern edge-to-edge, zero text, zero letters, no frames."
            val response = withTimeout(30_000L) {
                mascotImageModel.generateContent(texPrompt)
            }
            rawBitmap = response.candidates
                .firstOrNull()
                ?.content
                ?.parts
                ?.filterIsInstance<ImagePart>()
                ?.firstOrNull()
                ?.image ?: return null

            val localRaw = rawBitmap
            withContext(Dispatchers.IO) {
                val texDir = File(appContext.filesDir, "textures_3d").apply { mkdirs() }
                texDir.listFiles()
                    ?.sortedByDescending { it.lastModified() }
                    ?.drop(3)
                    ?.forEach { runCatching { it.delete() } }

                val texDim = PerformanceRuntime.currentProfile.maxMascotTextureDimPx
                val scaled = Bitmap.createScaledBitmap(localRaw, texDim, texDim, true)
                scaledBitmap = scaled
                val outFile = File(texDir, "tex3d_${System.currentTimeMillis()}.png")
                FileOutputStream(outFile).use { fos ->
                    scaled.compress(Bitmap.CompressFormat.PNG, 92, fos)
                }
                outFile.absolutePath
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "3D texture painting failed; keeping sculpted geometry without texture", e)
            null
        } finally {
            val scaledRef = scaledBitmap
            runCatching {
                if (scaledRef != null && scaledRef !== rawBitmap && !scaledRef.isRecycled) {
                    scaledRef.recycle()
                }
            }
            runCatching { rawBitmap?.let { if (!it.isRecycled) it.recycle() } }
        }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; failing over to Flash-Lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient failure; failing over to Flash-Lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private fun extractGroundingInfo(response: GenerateContentResponse): Pair<List<GroundingSource>, String?> {
        val metadata = response.candidates.firstOrNull()?.groundingMetadata ?: return emptyList<GroundingSource>() to null
        val sources = metadata.groundingChunks
            .mapNotNull { chunk ->
                val web = chunk.web ?: return@mapNotNull null
                val url = web.uri?.trim().orEmpty()
                if (!url.startsWith("http")) return@mapNotNull null
                val title = web.title?.trim().orEmpty().ifBlank { url }
                GroundingSource(title = title, url = url)
            }
            .distinctBy { it.url }
            .take(5)
        val renderedEntry = metadata.searchEntryPoint?.renderedContent?.takeIf { it.isNotBlank() }
        return sources to renderedEntry
    }

    private fun updateMessage(
        id: String,
        text: String,
        streaming: Boolean,
        sources: List<GroundingSource> = emptyList(),
        searchEntryHtml: String? = null,
        sourceLabel: String? = null
    ) {
        _messages.value = _messages.value.map { msg ->
            if (msg.id == id) {
                msg.copy(
                    text = text,
                    isStreaming = streaming,
                    sources = if (sources.isNotEmpty()) sources else msg.sources,
                    searchEntryHtml = searchEntryHtml ?: msg.searchEntryHtml,
                    sourceLabel = sourceLabel ?: msg.sourceLabel
                )
            } else msg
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
        private const val MAX_INLINE_VIDEO_FALLBACK_BYTES = 4 * 1024 * 1024
        private const val PRIMARY_TIMEOUT_MS = 25_000L
        private const val FALLBACK_TIMEOUT_MS = 35_000L
        private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
        private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
        private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
            "unavailable",
            "overloaded",
            "high demand",
            "resource exhausted",
            "resource_exhausted",
            "quota",
            "rate limit",
            "too many requests",
            "deadline exceeded"
        )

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

        fun friendlyDuplicatePhotoMessage(matchType: DuplicateMatchType): String {
            return when (matchType) {
                DuplicateMatchType.EXACT_FILE ->
                    "Oops! That exact cup picture was already verified earlier 📸💧 Snap a fresh photo of your glass today!"
                DuplicateMatchType.VISUAL_SIMILARITY ->
                    "Whoa, that cup picture looks almost identical to one we already counted 📸✨ Pour fresh water and take a new angle!"
                DuplicateMatchType.NONE ->
                    "Snap a fresh live photo of your cup of water! 📸💧"
            }
        }

        fun friendlyDuplicateActivityMessage(matchType: DuplicateMatchType): String {
            return when (matchType) {
                DuplicateMatchType.EXACT_FILE ->
                    "Hold on, buddy! That exact activity clip was already used for a screen reset 🎬🌱 Record a fresh 5–15 second move break right now!"
                DuplicateMatchType.VISUAL_SIMILARITY ->
                    "Nice try! That clip looks just like an activity video we already celebrated 🏃✨ Record a new live activity to earn your reset!"
                DuplicateMatchType.NONE ->
                    "Record a fresh short clip of your healthy break activity! 🎬"
            }
        }

        fun buildStorybookPageImagePrompt(
            book: GeneratedStorybook,
            page: StorybookPage,
            mascot: MascotConfig
        ): String {
            return "Children's picture-book illustration, ${book.artStyle.promptHint}. " +
                "Main characters: ${book.childName} (a cheerful kid) and ${mascot.name} (an adorable ${mascot.species.title} with ${mascot.accessory.title.lowercase()}). " +
                "Scene for page ${page.pageNumber} of ${book.pages.size}: ${page.illustrationPrompt}. " +
                "Cozy, joyful, kid-safe composition, warm expressive lighting, zero text, zero letters, zero watermarks."
        }

        fun parseStorybookRawPages(jsonText: String): Pair<String, List<StorybookPage>> {
            val obj = JSONObject(jsonText)
            val title = obj.optString("title", "Cozy Adventure").trim().ifBlank { "Cozy Adventure" }
            val arr = obj.optJSONArray("pages")
            val parsedPages = buildList {
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val p = arr.getJSONObject(i)
                        val text = p.optString("narrationText", "").trim()
                        val imgPrompt = p.optString("illustrationPrompt", "").trim()
                        if (text.isNotBlank()) {
                            add(
                                StorybookPage(
                                    pageNumber = size + 1,
                                    narrationText = text,
                                    illustrationPrompt = imgPrompt,
                                    status = StorybookPageStatus.PENDING
                                )
                            )
                        }
                    }
                }
            }
            return title to parsedPages
        }

        fun finalizeParsedStorybook(
            title: String,
            rawPages: List<StorybookPage>,
            ideaPrompt: String,
            targetPages: Int,
            artStyle: StorybookArtStyle,
            childName: String,
            mascotName: String,
            nowMillis: Long = System.currentTimeMillis()
        ): GeneratedStorybook {
            val safeTarget = targetPages.coerceIn(10, 30)
            val trimmed = rawPages.take(safeTarget).mapIndexed { index, page ->
                page.copy(
                    pageNumber = index + 1,
                    illustrationPrompt = page.illustrationPrompt.ifBlank {
                        "$childName and $mascotName on page ${index + 1}: ${page.narrationText}"
                    }
                )
            }.toMutableList()
            while (trimmed.size < safeTarget) {
                val num = trimmed.size + 1
                trimmed.add(
                    StorybookPage(
                        pageNumber = num,
                        narrationText = "$childName and $mascotName smiled together as their cozy adventure continued on page $num!",
                        illustrationPrompt = "$childName and $mascotName smiling together in a cozy sunlit scene continuing: $ideaPrompt",
                        status = StorybookPageStatus.PENDING
                    )
                )
            }
            return GeneratedStorybook(
                id = "book_$nowMillis",
                title = title,
                ideaPrompt = ideaPrompt,
                artStyle = artStyle,
                targetPageCount = trimmed.size,
                childName = childName,
                mascotName = mascotName,
                createdAtMillis = nowMillis,
                pages = trimmed
            )
        }

        fun parseStorybookOutlineJson(
            jsonText: String,
            ideaPrompt: String,
            targetPages: Int,
            artStyle: StorybookArtStyle,
            childName: String,
            mascotName: String,
            nowMillis: Long = System.currentTimeMillis()
        ): GeneratedStorybook {
            val (title, parsedPages) = parseStorybookRawPages(jsonText)
            return finalizeParsedStorybook(
                title = title,
                rawPages = parsedPages,
                ideaPrompt = ideaPrompt,
                targetPages = targetPages,
                artStyle = artStyle,
                childName = childName,
                mascotName = mascotName,
                nowMillis = nowMillis
            )
        }

        fun parseHexColorSafe(rawHex: String, fallback: Long = 0xFFFFCA8AL): Long {
            val cleaned = rawHex.trim()
                .removePrefix("#")
                .removePrefix("0x")
                .removePrefix("0X")
            val parsed = cleaned.toLongOrNull(16) ?: return fallback
            return if (cleaned.length <= 6) {
                0xFF000000L or (parsed and 0x00FFFFFFL)
            } else {
                parsed and 0xFFFFFFFFL
            }
        }

        fun parseAi3dPropJson(
            jsonText: String,
            prompt: String,
            finish: Mascot3dMaterialFinish,
            nowMillis: Long = System.currentTimeMillis()
        ): AiGenerated3dProp {
            val obj = JSONObject(jsonText)
            val title = obj.optString("title", prompt)
                .trim()
                .ifBlank { prompt.trim().ifBlank { "Magic 3D Prop" } }
                .take(36)
            val arr = obj.optJSONArray("parts")
            val parsedParts = buildList {
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val p = arr.optJSONObject(i) ?: continue
                        val prim = p.optString("primitive", "SPHERE")
                            .trim()
                            .uppercase()
                            .takeIf { it in setOf("SPHERE", "BOX", "CYLINDER", "CONE", "TORUS", "CAPSULE", "DISC") }
                            ?: "SPHERE"
                        val tx = p.optDouble("tx", 0.0).toFloat().coerceIn(-0.85f, 0.85f)
                        val ty = p.optDouble("ty", 0.25).toFloat().coerceIn(0.03f, 1.65f)
                        val tz = p.optDouble("tz", 0.0).toFloat().coerceIn(-0.85f, 0.85f)
                        val sx = p.optDouble("sx", 0.35).toFloat().coerceIn(0.06f, 1.35f)
                        val sy = p.optDouble("sy", 0.35).toFloat().coerceIn(0.06f, 1.35f)
                        val sz = p.optDouble("sz", 0.35).toFloat().coerceIn(0.06f, 1.35f)
                        val rx = p.optDouble("rx", 0.0).toFloat().coerceIn(-180f, 180f)
                        val ry = p.optDouble("ry", 0.0).toFloat().coerceIn(-180f, 180f)
                        val rz = p.optDouble("rz", 0.0).toFloat().coerceIn(-180f, 180f)
                        val colorHex = parseHexColorSafe(p.optString("colorHex", "#FFCA8A"))
                        val emissive = p.optDouble("emissive", 0.0).toFloat().coerceIn(0f, 0.9f)
                        add(
                            AiSculptedPartSpec(
                                primitive = prim,
                                tx = tx,
                                ty = ty,
                                tz = tz,
                                sx = sx,
                                sy = sy,
                                sz = sz,
                                rx = rx,
                                ry = ry,
                                rz = rz,
                                colorHex = colorHex,
                                emissive = emissive
                            )
                        )
                    }
                }
            }.take(14)

            val safeParts = parsedParts.ifEmpty {
                listOf(
                    AiSculptedPartSpec("CYLINDER", 0f, 0.22f, 0f, 0.28f, 0.44f, 0.28f, colorHex = 0xFFFFE0B2L),
                    AiSculptedPartSpec("SPHERE", 0f, 0.56f, 0f, 0.62f, 0.42f, 0.62f, colorHex = 0xFFFF8A80L, emissive = 0.25f)
                )
            }
            return AiGenerated3dProp(
                id = "prop_$nowMillis",
                prompt = prompt.trim(),
                title = title,
                finish = finish,
                parts = safeParts,
                createdAtMillis = nowMillis
            )
        }
    }
}
