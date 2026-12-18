package com.example.viewmodel

import android.app.PendingIntent
import android.content.Context
import android.os.Build
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.OfflineBuddyIntelligence
import com.example.audio.SleepAudioEngine
import com.example.audio.SleepAudioPlaybackState
import com.example.background.AlarmScheduler
import com.example.background.MaintenanceWorker
import com.example.background.NotificationHelper
import com.example.compat.AndroidCompat
import com.example.data.BackupParseResult
import com.example.data.ConnectivityStatus
import com.example.data.FamilyBackupCodec
import com.example.data.FamilyBackupPreview
import com.example.data.LifeBuddyRepository
import com.example.data.LocalPreferencesStore
import com.example.data.NetworkMonitor
import com.example.data.PhotoPrivacyManager
import com.example.data.StorybookStorageAndPdf
import com.example.performance.LiteModeOverride
import com.example.performance.PerformanceRuntime
import com.example.email.EmailSendResult
import com.example.email.GuardianEmailSender
import com.example.email.GuardianEmailSnapshot
import com.example.guard.AppGuardManager
import com.example.ui.motion.CelebrationEventBus
import com.example.ui.motion.CelebrationStyle
import com.example.guard.AppGuardOverlayController
import com.example.guard.InstalledLaunchableApp
import com.example.model.AchievementBadge
import com.example.model.AppGuardConfig
import com.example.model.AppGuardPermissionStatus
import com.example.model.AutoDigestFrequency
import com.example.model.BedtimeStory
import com.example.model.BuddyRewardItem
import com.example.model.BuddyVoicePersona
import com.example.model.CheckInPhotoRecord
import com.example.model.CozyRoomState
import com.example.model.CustomVoiceClip
import com.example.model.CustomVoiceSlot
import com.example.model.DEFAULT_KID_ID
import com.example.model.DEFAULT_PARENT_GUARDIAN_EMAIL
import com.example.model.DEFAULT_SLEEP_LOCK_DURATION_HOURS
import com.example.model.DEFAULT_STARTER_RUG_ID
import com.example.model.DailyHabitLog
import com.example.model.DailyHealthAssessment
import com.example.model.DailyQuest
import com.example.model.DailyScreenTimeState
import com.example.model.DreamCheckInEntry
import com.example.model.FamilyKidProfile
import com.example.model.FamilyLeaderboardEntry
import com.example.model.FamilyRegistry
import com.example.model.FontScaleLevel
import com.example.model.GeneratedStorybook
import com.example.model.GuardianPasscodeVaultRecord
import com.example.model.HabitIntegrityState
import com.example.model.HabitLockdownConfig
import com.example.model.HabitLockdownState
import com.example.model.HydrationStreakState
import com.example.model.LockScope
import com.example.model.QuickHabitKind
import com.example.model.evaluateHabitClockIntegrity
import com.example.model.evaluateHydrationStreak
import com.example.model.evaluateQuickHabitClaim
import com.example.model.computeWeeklyWellnessReport
import com.example.model.MAX_DAILY_SCREEN_TIME_MINUTES
import com.example.model.MascotAccessory
import com.example.model.MascotBondState
import com.example.model.MascotConfig
import com.example.model.MascotHabitat
import com.example.model.MascotInventory
import com.example.model.MascotOutfit
import com.example.model.MascotPetPal
import com.example.model.MascotRoomDecor
import com.example.model.MascotRoomEffect
import com.example.model.MascotTreat
import com.example.model.MetricType
import com.example.model.MorningMood
import com.example.model.MorningSummaryState
import com.example.model.PasscodeRotationReason
import com.example.model.PasscodeVerifyResult
import com.example.model.RoomFurnitureItem
import com.example.model.RoomViewMode
import com.example.model.RotatingPasscodeState
import com.example.model.RoutineCategory
import com.example.model.RoutineTask
import com.example.model.ScheduleItem
import com.example.model.ScheduleType
import com.example.model.ScheduleType.HYDRATION
import com.example.model.ScreenResetActivity
import com.example.model.SleepAmbientTrack
import com.example.model.SleepLockAnchor
import com.example.model.SleepLockConfig
import com.example.model.SleepTimerOption
import com.example.model.SoundType
import com.example.model.StarEarnReason
import com.example.model.StarRewardsState
import com.example.model.StoryVoiceCadence
import com.example.model.StreakState
import com.example.model.SystemHealthSnapshot
import com.example.model.TamperEvent
import com.example.model.TamperEventType
import com.example.model.UserProfile
import com.example.model.VoicePreferencesState
import com.example.model.WidgetSnapshotData
import com.example.model.WidgetStyleConfig
import com.example.model.applyMascotPet
import com.example.model.applyMascotTreat
import com.example.model.applyStarEarn
import com.example.model.bringPlacedFurnitureToFront
import com.example.model.buyOrPlaceRoomFurniture
import com.example.model.claimDailyQuestReward
import com.example.model.evaluateBedtimeWarningWindow
import com.example.model.evaluateDailyHealthAssessment
import com.example.model.evaluateDailyStreakRollover
import com.example.model.evaluateMissedCheckInLockdown
import com.example.model.evaluateSleepLockSecure
import com.example.model.evaluateSleepLockWindow
import com.example.model.evaluateStrictDailyStreakRollover
import com.example.model.generateSixDigitLockdownCode
import com.example.model.isValidEmailFormat
import com.example.model.maskEmailAddress
import com.example.model.mergeCozyRoomCatalog
import com.example.model.movePlacedRoomFurniture
import com.example.model.purchaseAndEquipAccessory
import com.example.model.purchaseAndEquipHabitat
import com.example.model.purchaseAndEquipOutfit
import com.example.model.purchaseAndEquipPetPal
import com.example.model.purchaseAndEquipRoomDecor
import com.example.model.purchaseAndEquipRoomEffect
import com.example.model.purchaseFreezeShield
import com.example.model.recordStreakGoalMet
import com.example.model.refreshDailyTreatTokensIfNeeded
import com.example.model.rotatePasscodeState
import com.example.model.sha256Hex
import com.example.model.stowPlacedFurniture
import com.example.model.syncDailyQuestsProgress
import com.example.model.togglePlacedFurnitureFlip
import com.example.model.verifyAndRotateOnAttempt
import com.example.model.verifyLockdownPasscode
import com.example.widget.LifeBuddyWidgetUpdater
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.withContext
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

class LifeBuddyViewModel(
    private val repository: LifeBuddyRepository,
    private val localStore: LocalPreferencesStore,
    private val alarmScheduler: AlarmScheduler,
    private val photoManager: PhotoPrivacyManager,
    private val appContext: Context,
    private val currentUserId: String,
    private val displayName: String?,
    val isGuestMode: Boolean = false,
    private val signedInEmail: String? = null
) : ViewModel() {

    private val networkMonitor = NetworkMonitor(appContext)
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

    @OptIn(ExperimentalCoroutinesApi::class)
    val habitIntegrityState: StateFlow<HabitIntegrityState> = localStore.activeKidIdFlow
        .flatMapLatest { kidId -> localStore.kidHabitIntegrityFlow(kidId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), HabitIntegrityState())

    private val _previewProfile = MutableStateFlow<UserProfile?>(null)
    val previewProfile: StateFlow<UserProfile?> = _previewProfile.asStateFlow()

    private val _localPhotos = MutableStateFlow<List<CheckInPhotoRecord>>(emptyList())
    val localPhotos: StateFlow<List<CheckInPhotoRecord>> = _localPhotos.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _systemHealth = MutableStateFlow(
        SystemHealthSnapshot(
            notificationsGranted = true,
            exactAlarmAllowed = true,
            batteryOptimizationIgnored = false,
            activeSchedulesCount = 0,
            nextAlarmLabel = null,
            nextAlarmTimeMillis = null,
            lastNotificationMillis = null,
            lastBootRecoveryMillis = null,
            lastRecoveryReason = null
        )
    )
    val systemHealth: StateFlow<SystemHealthSnapshot> = _systemHealth.asStateFlow()

    val activeRingingScheduleId: StateFlow<String?> = localStore.activeRingingScheduleIdFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val treeBuddyPending: StateFlow<Boolean> = localStore.treeBuddyPendingFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), true)

    val activeWaterPasscode: StateFlow<String?> = localStore.activeWaterPasscodeFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val familyRegistry: StateFlow<FamilyRegistry> = localStore.familyRegistryFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), FamilyRegistry())

    val activeKidId: StateFlow<String> = localStore.activeKidIdFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DEFAULT_KID_ID)

    val familyLeaderboard: StateFlow<List<FamilyLeaderboardEntry>> = localStore.familyLeaderboardFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val screenTimeState: StateFlow<DailyScreenTimeState> = localStore.activeKidIdFlow
        .flatMapLatest { kidId -> localStore.kidScreenTimeFlow(kidId) }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000L),
            DailyScreenTimeState(
                dateKey = LifeBuddyRepository.todayDateKey(),
                usedMinutes = 0,
                dailyLimitMinutes = MAX_DAILY_SCREEN_TIME_MINUTES
            )
        )

    @OptIn(ExperimentalCoroutinesApi::class)
    val mascotConfig: StateFlow<MascotConfig> = localStore.activeKidIdFlow
        .flatMapLatest { kidId -> localStore.kidMascotConfigFlow(kidId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), MascotConfig())

    @OptIn(ExperimentalCoroutinesApi::class)
    val mascotInventory: StateFlow<MascotInventory> = localStore.activeKidIdFlow
        .flatMapLatest { kidId -> localStore.kidMascotInventoryFlow(kidId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), MascotInventory())

    @OptIn(ExperimentalCoroutinesApi::class)
    val mascotBondState: StateFlow<MascotBondState> = localStore.activeKidIdFlow
        .flatMapLatest { kidId -> localStore.kidMascotBondFlow(kidId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), MascotBondState())

    private val _isRoomCatalogSyncing = MutableStateFlow(false)
    val isRoomCatalogSyncing: StateFlow<Boolean> = _isRoomCatalogSyncing.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val cozyRoomState: StateFlow<CozyRoomState> = localStore.activeKidIdFlow.flatMapLatest { kidId ->
        if (isGuestMode || kidId != DEFAULT_KID_ID) {
            localStore.kidCozyRoomStateFlow(kidId)
        } else {
            isOnline.flatMapLatest { online ->
                if (!online) {
                    localStore.kidCozyRoomStateFlow(DEFAULT_KID_ID)
                } else {
                    repository.observeCozyRoom(currentUserId)
                        .flatMapLatest { remote ->
                            if (remote != null) {
                                viewModelScope.launch {
                                    localStore.saveKidCozyRoomState(DEFAULT_KID_ID, remote)
                                }
                                kotlinx.coroutines.flow.flowOf(remote)
                            } else {
                                localStore.kidCozyRoomStateFlow(DEFAULT_KID_ID)
                            }
                        }
                        .catch { error ->
                            val firestoreError = unwrapFirestoreError(error)
                            if (firestoreError == null && error is CancellationException) throw error
                            Log.w(TAG, "Error observing cozyRoom, falling back to cache", firestoreError ?: error)
                            emitAll(localStore.kidCozyRoomStateFlow(DEFAULT_KID_ID))
                        }
                }
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), CozyRoomState())

    val roomCatalogItems: StateFlow<List<RoomFurnitureItem>> = combine(
        isOnline,
        localStore.cachedOnlineRoomCatalogFlow,
        cozyRoomState
    ) { online, cachedOnline, room ->
        mergeCozyRoomCatalog(
            isOnline = online,
            cachedOnlineItems = cachedOnline,
            ownedItemIds = room.ownedItemIds
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000L),
        mergeCozyRoomCatalog(
            isOnline = false,
            cachedOnlineItems = emptyList(),
            ownedItemIds = setOf(DEFAULT_STARTER_RUG_ID)
        )
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    val storybooks: StateFlow<List<GeneratedStorybook>> = localStore.activeKidIdFlow
        .flatMapLatest { kidId -> localStore.kidStorybooksFlow(kidId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val voiceCheerEnabled: StateFlow<Boolean> = localStore.activeKidIdFlow
        .flatMapLatest { kidId -> localStore.kidVoiceCheerFlow(kidId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), true)

    @OptIn(ExperimentalCoroutinesApi::class)
    val voicePrefs: StateFlow<VoicePreferencesState> = localStore.activeKidIdFlow
        .flatMapLatest { kidId -> localStore.kidVoicePrefsFlow(kidId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), VoicePreferencesState())

    val reducedMotionEnabled: StateFlow<Boolean> = localStore.reducedMotionFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)

    val liteModeOverride: StateFlow<LiteModeOverride> = localStore.liteModeOverrideFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), LiteModeOverride.AUTO)

    val lastBackupExportMillis: StateFlow<Long> = localStore.lastBackupExportMillisFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 0L)

    fun setLiteModeOverride(override: LiteModeOverride) {
        PerformanceRuntime.applyLiteModeOverride(override)
        viewModelScope.launch {
            localStore.setLiteModeOverride(override)
        }
    }

    private val sleepAudioEngine = SleepAudioEngine(appContext)
    val sleepAudioState: StateFlow<SleepAudioPlaybackState> = sleepAudioEngine.state

    val sleepLockConfig: StateFlow<SleepLockConfig> = localStore.sleepLockConfigFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), SleepLockConfig())

    val sleepLockAnchor: StateFlow<SleepLockAnchor> = localStore.sleepLockAnchorFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), SleepLockAnchor())

    @OptIn(ExperimentalCoroutinesApi::class)
    val starRewardsState: StateFlow<StarRewardsState> = localStore.activeKidIdFlow
        .flatMapLatest { kidId -> localStore.kidStarRewardsFlow(kidId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), StarRewardsState())

    @OptIn(ExperimentalCoroutinesApi::class)
    val streakState: StateFlow<StreakState> = localStore.activeKidIdFlow
        .flatMapLatest { kidId -> localStore.kidStreakStateFlow(kidId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), StreakState())

    @OptIn(ExperimentalCoroutinesApi::class)
    val dailyQuests: StateFlow<List<DailyQuest>> = localStore.activeKidIdFlow
        .flatMapLatest { kidId -> localStore.kidDailyQuestsFlow(kidId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val morningSummary: StateFlow<MorningSummaryState> = localStore.activeKidIdFlow
        .flatMapLatest { kidId -> localStore.kidMorningSummaryFlow(kidId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), MorningSummaryState())

    @OptIn(ExperimentalCoroutinesApi::class)
    val dreamEntries: StateFlow<List<DreamCheckInEntry>> = localStore.activeKidIdFlow
        .flatMapLatest { kidId -> localStore.kidDreamEntriesFlow(kidId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val habitLockdownConfig: StateFlow<HabitLockdownConfig> = localStore.habitLockdownConfigFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), HabitLockdownConfig())

    @OptIn(ExperimentalCoroutinesApi::class)
    val habitLockdownState: StateFlow<HabitLockdownState> = localStore.activeKidIdFlow
        .flatMapLatest { kidId -> localStore.kidHabitLockdownStateFlow(kidId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), HabitLockdownState())

    private val _pendingEmailConsentIntent = MutableStateFlow<PendingIntent?>(null)
    val pendingEmailConsentIntent: StateFlow<PendingIntent?> = _pendingEmailConsentIntent.asStateFlow()

    val tamperEvents: StateFlow<List<TamperEvent>> = localStore.tamperEventsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val widgetStyleConfig: StateFlow<WidgetStyleConfig> = localStore.widgetStyleConfigFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), WidgetStyleConfig())

    val rotatingPasscodeState: StateFlow<RotatingPasscodeState> = localStore.rotatingPasscodeStateFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), RotatingPasscodeState())

    val appGuardConfig: StateFlow<AppGuardConfig> = localStore.appGuardConfigFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AppGuardConfig())

    private val _appGuardPermissions = MutableStateFlow(AppGuardManager.getPermissionStatus(appContext))
    val appGuardPermissions: StateFlow<AppGuardPermissionStatus> = _appGuardPermissions.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val parentVaultRecord: StateFlow<GuardianPasscodeVaultRecord?> = if (isGuestMode) {
        MutableStateFlow<GuardianPasscodeVaultRecord?>(null).asStateFlow()
    } else {
        isOnline.flatMapLatest { online ->
            if (!online) {
                kotlinx.coroutines.flow.flowOf(null)
            } else {
                repository.observeGuardianPasscodeVault(currentUserId)
                    .catch { error ->
                        val firestoreError = unwrapFirestoreError(error)
                        if (firestoreError == null && error is CancellationException) throw error
                        Log.w(TAG, "Error observing guardianVault", firestoreError ?: error)
                        emit(null)
                    }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)
    }

    private var isRetryingPendingPasscodeEmail = false

    @OptIn(ExperimentalCoroutinesApi::class)
    val profileState: StateFlow<UiState<UserProfile>> = localStore.activeKidIdFlow.flatMapLatest { kidId ->
        if (isGuestMode || kidId != DEFAULT_KID_ID) {
            val fallbackName = if (kidId == DEFAULT_KID_ID) displayName ?: "Buddy" else "Buddy"
            localStore.kidProfileFlow(kidId, currentUserId, fallbackName)
                .map<UserProfile, UiState<UserProfile>> { UiState.Success(it) }
        } else {
            isOnline.flatMapLatest { online ->
                if (!online) {
                    localStore.cachedProfileFlow(currentUserId, displayName ?: "Buddy")
                        .map<UserProfile, UiState<UserProfile>> { UiState.Success(it) }
                } else {
                    repository.observeUserProfile(currentUserId)
                        .map<UserProfile?, UiState<UserProfile>> { profile ->
                            val resolved = profile ?: LocalPreferencesStore.defaultProfile(currentUserId, displayName ?: "Buddy")
                            viewModelScope.launch {
                                localStore.saveCachedProfile(resolved)
                                localStore.saveKidProfile(DEFAULT_KID_ID, resolved)
                            }
                            UiState.Success(resolved)
                        }
                        .catch { error ->
                            val firestoreError = unwrapFirestoreError(error)
                            if (firestoreError == null && error is CancellationException) throw error
                            val root = firestoreError ?: error
                            Log.w(TAG, "Error observing profile, falling back to cache", root)
                            emitAll(
                                localStore.cachedProfileFlow(currentUserId, displayName ?: "Buddy")
                                    .map { UiState.Success(it) }
                            )
                        }
                }
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    @OptIn(ExperimentalCoroutinesApi::class)
    val schedulesState: StateFlow<UiState<List<ScheduleItem>>> = localStore.activeKidIdFlow.flatMapLatest { kidId ->
        if (isGuestMode || kidId != DEFAULT_KID_ID) {
            localStore.kidSchedulesFlow(kidId, currentUserId)
                .map<List<ScheduleItem>, UiState<List<ScheduleItem>>> { list ->
                    viewModelScope.launch {
                        alarmScheduler.rescheduleAll(list)
                        refreshSystemHealth(list)
                    }
                    UiState.Success(list)
                }
        } else {
            isOnline.flatMapLatest { online ->
                if (!online) {
                    localStore.cachedSchedulesFlow.map<List<ScheduleItem>, UiState<List<ScheduleItem>>> { list ->
                        viewModelScope.launch {
                            alarmScheduler.rescheduleAll(list)
                            refreshSystemHealth(list)
                        }
                        UiState.Success(list)
                    }
                } else {
                    repository.observeSchedules(currentUserId)
                        .map<List<ScheduleItem>, UiState<List<ScheduleItem>>> { list ->
                            viewModelScope.launch {
                                localStore.saveCachedSchedules(list)
                                alarmScheduler.rescheduleAll(list)
                                refreshSystemHealth(list)
                            }
                            UiState.Success(list)
                        }
                        .catch { error ->
                            val firestoreError = unwrapFirestoreError(error)
                            if (firestoreError == null && error is CancellationException) throw error
                            val root = firestoreError ?: error
                            Log.w(TAG, "Error observing schedules, falling back to cache", root)
                            emitAll(
                                localStore.cachedSchedulesFlow.map { cached ->
                                    alarmScheduler.rescheduleAll(cached)
                                    refreshSystemHealth(cached)
                                    UiState.Success(cached)
                                }
                            )
                        }
                }
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    @OptIn(ExperimentalCoroutinesApi::class)
    val routinesState: StateFlow<UiState<List<RoutineTask>>> = localStore.activeKidIdFlow.flatMapLatest { kidId ->
        if (isGuestMode || kidId != DEFAULT_KID_ID) {
            localStore.kidRoutinesFlow(kidId, currentUserId)
                .map<List<RoutineTask>, UiState<List<RoutineTask>>> { UiState.Success(it) }
        } else {
            isOnline.flatMapLatest { online ->
                if (!online) {
                    localStore.cachedRoutinesFlow(currentUserId)
                        .map<List<RoutineTask>, UiState<List<RoutineTask>>> { UiState.Success(it) }
                } else {
                    repository.observeRoutines(currentUserId)
                        .map<List<RoutineTask>, UiState<List<RoutineTask>>> { list ->
                            viewModelScope.launch { localStore.saveCachedRoutines(list) }
                            UiState.Success(list)
                        }
                        .catch { error ->
                            val firestoreError = unwrapFirestoreError(error)
                            if (firestoreError == null && error is CancellationException) throw error
                            val root = firestoreError ?: error
                            Log.w(TAG, "Error observing routines, falling back to cache", root)
                            emitAll(
                                localStore.cachedRoutinesFlow(currentUserId)
                                    .map { UiState.Success(it) }
                            )
                        }
                }
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    @OptIn(ExperimentalCoroutinesApi::class)
    val habitLogsState: StateFlow<UiState<List<DailyHabitLog>>> = localStore.activeKidIdFlow.flatMapLatest { kidId ->
        if (isGuestMode || kidId != DEFAULT_KID_ID) {
            localStore.kidHabitLogsFlow(kidId, currentUserId)
                .map<List<DailyHabitLog>, UiState<List<DailyHabitLog>>> { UiState.Success(it) }
        } else {
            isOnline.flatMapLatest { online ->
                if (!online) {
                    localStore.cachedHabitLogsFlow(currentUserId)
                        .map<List<DailyHabitLog>, UiState<List<DailyHabitLog>>> { UiState.Success(it) }
                } else {
                    repository.observeHabitLogs(currentUserId)
                        .map<List<DailyHabitLog>, UiState<List<DailyHabitLog>>> { logs ->
                            viewModelScope.launch { localStore.saveCachedHabitLogs(logs) }
                            UiState.Success(logs)
                        }
                        .catch { error ->
                            val firestoreError = unwrapFirestoreError(error)
                            if (firestoreError == null && error is CancellationException) throw error
                            val root = firestoreError ?: error
                            Log.w(TAG, "Error observing habit logs, falling back to cache", root)
                            emitAll(
                                localStore.cachedHabitLogsFlow(currentUserId)
                                    .map { UiState.Success(it) }
                            )
                        }
                }
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    @OptIn(ExperimentalCoroutinesApi::class)
    val achievementsState: StateFlow<UiState<List<AchievementBadge>>> = localStore.activeKidIdFlow.flatMapLatest { kidId ->
        if (isGuestMode || kidId != DEFAULT_KID_ID) {
            localStore.kidAchievementsFlow(kidId, currentUserId)
                .map<List<AchievementBadge>, UiState<List<AchievementBadge>>> { UiState.Success(it) }
        } else {
            isOnline.flatMapLatest { online ->
                if (!online) {
                    localStore.cachedAchievementsFlow(currentUserId)
                        .map<List<AchievementBadge>, UiState<List<AchievementBadge>>> { UiState.Success(it) }
                } else {
                    repository.observeAchievements(currentUserId)
                        .map<List<AchievementBadge>, UiState<List<AchievementBadge>>> { badges ->
                            val cached = localStore.getCachedAchievements(currentUserId)
                            val cachedMap = cached.associateBy { it.id }
                            val remoteIds = badges.map { it.id }.toSet()
                            val localExtras = LocalPreferencesStore.defaultAchievements(currentUserId)
                                .filter { it.id !in remoteIds }
                                .map { def ->
                                    val prev = cachedMap[def.id]
                                    if (prev != null) def.copy(unlocked = prev.unlocked) else def
                                }
                            val merged = badges.map { b ->
                                val defStars = LocalPreferencesStore.defaultAchievements(currentUserId)
                                    .firstOrNull { it.id == b.id }?.rewardStars ?: b.rewardStars
                                b.copy(rewardStars = defStars)
                            } + localExtras
                            viewModelScope.launch { localStore.saveCachedAchievements(merged) }
                            UiState.Success(merged)
                        }
                        .catch { error ->
                            val firestoreError = unwrapFirestoreError(error)
                            if (firestoreError == null && error is CancellationException) throw error
                            val root = firestoreError ?: error
                            Log.w(TAG, "Error observing achievements, falling back to cache", root)
                            emitAll(
                                localStore.cachedAchievementsFlow(currentUserId)
                                    .map { UiState.Success(it) }
                            )
                        }
                }
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    init {
        viewModelScope.launch {
            NotificationHelper.ensureChannels(appContext)
            MaintenanceWorker.enqueuePeriodic(appContext)
            localStore.setLastSyncedUid(currentUserId)
            launch(kotlinx.coroutines.Dispatchers.IO) {
                runCatching {
                    photoManager.pruneOldPhotos()
                    val cutoff = System.currentTimeMillis() - 3_600_000L
                    appContext.cacheDir.listFiles()?.forEach { f ->
                        if ((f.name.startsWith("fp_water_") || f.name.startsWith("voice_tx_")) && f.lastModified() < cutoff) {
                            f.delete()
                        }
                    }
                }
            }
            if (isGuestMode) {
                localStore.ensureGuestSeeded()
            } else if (networkMonitor.isOnlineNow()) {
                val seedResult = repository.ensureSeededUser(currentUserId, displayName)
                if (seedResult.isFailure) {
                    val err = seedResult.exceptionOrNull()
                    if (err != null && !OfflineBuddyIntelligence.isNetworkException(err)) {
                        _statusBanner.value = err.message
                    }
                }
                syncCozyRoomCatalog(userTriggered = false)
            }
            val currentLockCfg = localStore.getHabitLockdownConfig()
            val cleanSignedInEmail = signedInEmail?.trim().orEmpty()
            val resolvedEmail = when {
                isValidEmailFormat(currentLockCfg.guardianEmail) -> currentLockCfg.guardianEmail.trim()
                isValidEmailFormat(cleanSignedInEmail) -> cleanSignedInEmail
                else -> DEFAULT_PARENT_GUARDIAN_EMAIL
            }
            if (currentLockCfg.guardianEmail.trim() != resolvedEmail) {
                localStore.saveHabitLockdownConfig(currentLockCfg.copy(guardianEmail = resolvedEmail))
            }
            val currentPasscodeState = localStore.getRotatingPasscodeState()
            if (currentPasscodeState.activeCodeHash.isBlank()) {
                rotateAndDeliverPasscode(
                    reason = PasscodeRotationReason.INITIAL_SETUP,
                    lockScope = LockScope.NONE,
                    lockTitle = "Parent Standby Passcode",
                    details = "Initial rotating parent passcode generated for ${maskEmailAddress(resolvedEmail)}."
                )
            } else if (currentPasscodeState.recipientEmail != resolvedEmail && currentPasscodeState.recipientEmail.isBlank()) {
                localStore.saveRotatingPasscodeState(currentPasscodeState.copy(recipientEmail = resolvedEmail))
            }
        }
        viewModelScope.launch {
            isOnline.collect { online ->
                val passState = localStore.getRotatingPasscodeState()
                if (online &&
                    passState.pendingEmailDelivery &&
                    passState.pendingEmailCode.length == 6 &&
                    !isRetryingPendingPasscodeEmail
                ) {
                    retryPendingPasscodeEmail()
                }
            }
        }
        val guardBoundaryTicker = kotlinx.coroutines.flow.flow {
            while (true) {
                emit(System.currentTimeMillis())
                kotlinx.coroutines.delay(30_000L)
            }
        }
        viewModelScope.launch {
            combine(
                sleepLockConfig,
                sleepLockAnchor,
                habitLockdownState,
                appGuardConfig,
                guardBoundaryTicker
            ) { lockCfg, anchor, habitState, guardCfg, nowWall ->
                val nowElapsed = SystemClock.elapsedRealtime()
                val eval = evaluateSleepLockSecure(
                    config = lockCfg,
                    anchor = anchor,
                    nowWallMillis = nowWall,
                    nowElapsedMs = nowElapsed,
                    isAutoTimeEnabled = AlarmScheduler.isDeviceAutoTimeEnabled(appContext)
                )
                Triple(eval.status, habitState.isLocked, guardCfg)
            }.collect { (sleepStatus, habitLocked, guardCfg) ->
                val shouldRunGuard = sleepStatus.isLocked ||
                    habitLocked ||
                    (guardCfg.enabled && guardCfg.lockedExtraPackages.isNotEmpty())
                if (shouldRunGuard) {
                    AppGuardManager.evaluateActiveSnapshot(appContext, localStore)
                } else {
                    AppGuardManager.invalidateCachedSnapshot()
                }
                AppGuardManager.syncServiceState(appContext, shouldRun = shouldRunGuard)
                if (sleepStatus.isLocked && rotatingPasscodeState.value.lockScope != LockScope.SLEEP_LOCK) {
                    rotateAndDeliverPasscode(
                        reason = PasscodeRotationReason.SLEEP_LOCK_START,
                        lockScope = LockScope.SLEEP_LOCK,
                        lockTitle = "Bedtime Sleep Lock",
                        details = "Whole-phone Sleep Lock started until ${sleepStatus.unlockTimeFormatted}."
                    )
                }
            }
        }
        sleepAudioEngine.setOnStoryCompletedListener { onBedtimeStoryCompleted() }
        viewModelScope.launch {
            voicePrefs.collect { prefs ->
                sleepAudioEngine.updateVoicePreferences(prefs)
            }
        }
        viewModelScope.launch {
            combine(profileState, mascotConfig) { pState, mascot ->
                val child = (pState as? UiState.Success)?.data?.childName ?: "Buddy"
                child to mascot.name
            }.collect { (child, mascotName) ->
                sleepAudioEngine.setStoryPersonalization(child, mascotName)
            }
        }
        viewModelScope.launch {
            localStore.activeKidIdFlow.collect { kidId ->
                evaluateStreakRolloverForKid(kidId)
                refreshDailyQuestsForKid(kidId)
                refreshHabitIntegrityForKid(kidId)
                val todayKey = LifeBuddyRepository.todayDateKey()
                val bond = localStore.kidMascotBondFlow(kidId).first()
                val refreshed = refreshDailyTreatTokensIfNeeded(bond, todayKey)
                if (refreshed != bond) {
                    localStore.saveKidMascotBond(kidId, refreshed)
                }
                val existingBooks = localStore.kidStorybooksFlow(kidId).first()
                val mascotName = localStore.kidMascotConfigFlow(kidId).first().name
                val childName = localStore.kidProfileFlow(kidId, currentUserId, displayName ?: "Buddy").first().childName
                val seeded = withContext(Dispatchers.IO) {
                    StorybookStorageAndPdf.ensurePrebuiltBooksSeeded(
                        context = appContext,
                        existingBooks = existingBooks,
                        childName = childName,
                        mascotName = mascotName
                    )
                }
                if (seeded != null) {
                    localStore.saveKidStorybooks(kidId, seeded)
                }
            }
        }
        viewModelScope.launch {
            combine(
                localStore.approvedPhotoIdsFlow,
                localStore.lastNotificationMillisFlow,
                localStore.lastBootRecoveryMillisFlow
            ) { approvedIds, _, _ ->
                photoManager.listLocalPhotos(approvedIds)
            }.collect { photos ->
                _localPhotos.value = photos
                val currentSchedules = (schedulesState.value as? UiState.Success)?.data ?: emptyList()
                refreshSystemHealth(currentSchedules)
            }
        }
        viewModelScope.launch {
            localStore.sleepLockConfigFlow.collect { config ->
                val nowWall = System.currentTimeMillis()
                val nowElapsed = SystemClock.elapsedRealtime()
                val eval = evaluateSleepLockSecure(
                    config = config,
                    anchor = localStore.getSleepLockAnchor(),
                    nowWallMillis = nowWall,
                    nowElapsedMs = nowElapsed,
                    isAutoTimeEnabled = AlarmScheduler.isDeviceAutoTimeEnabled(appContext)
                )
                alarmScheduler.rescheduleSleepLock(
                    config = config,
                    nowMillis = nowWall,
                    resolvedStatus = eval.status
                )
                if (!eval.status.isLocked) {
                    NotificationHelper.cancelSleepLockNotification(appContext)
                }
            }
        }
        viewModelScope.launch {
            var lastPushedSnapshot: WidgetSnapshotData? = null
            combine(
                profileState,
                schedulesState,
                habitLogsState,
                starRewardsState,
                sleepLockConfig,
                widgetStyleConfig,
                mascotConfig,
                streakState
            ) { values ->
                @Suppress("UNCHECKED_CAST")
                val pState = values[0] as UiState<UserProfile>
                @Suppress("UNCHECKED_CAST")
                val sState = values[1] as UiState<List<ScheduleItem>>
                @Suppress("UNCHECKED_CAST")
                val hState = values[2] as UiState<List<DailyHabitLog>>
                val rewards = values[3] as StarRewardsState
                val lockCfg = values[4] as SleepLockConfig
                val styleCfg = values[5] as WidgetStyleConfig
                val mascot = values[6] as MascotConfig
                val streak = values[7] as StreakState

                val profile = (pState as? UiState.Success)?.data
                    ?: LocalPreferencesStore.defaultProfile(currentUserId, displayName ?: "Buddy")
                val schedules = (sState as? UiState.Success)?.data ?: emptyList()
                val logs = (hState as? UiState.Success)?.data ?: emptyList()
                val todayKey = LifeBuddyRepository.todayDateKey()
                val todayLog = logs.firstOrNull { it.dateKey == todayKey } ?: DailyHabitLog(dateKey = todayKey)
                val waterTarget = schedules.count { it.resolvedType() == ScheduleType.HYDRATION && it.enabled }.coerceAtLeast(1)
                val nextAlarm = AlarmScheduler.findNextAlarm(schedules, ScheduleType.ALARM)?.first?.formattedTime() ?: "6:00 AM"
                val lockEval = evaluateSleepLockSecure(
                    config = lockCfg,
                    anchor = sleepLockAnchor.value,
                    nowWallMillis = System.currentTimeMillis(),
                    nowElapsedMs = SystemClock.elapsedRealtime(),
                    isAutoTimeEnabled = AlarmScheduler.isDeviceAutoTimeEnabled(appContext)
                )
                WidgetSnapshotData(
                    childName = profile.childName,
                    mascotName = mascot.name,
                    mascotEmoji = mascot.species.emoji,
                    petPalEmoji = if (mascot.petPal == MascotPetPal.NONE) "" else mascot.petPal.emoji,
                    petPalTitle = if (mascot.petPal == MascotPetPal.NONE) "" else mascot.petPal.title,
                    streakDays = streak.currentStreakDays,
                    waterCount = todayLog.waterCompletedCount.toInt(),
                    waterTarget = waterTarget,
                    starBalance = rewards.starBalance,
                    nextAlarmText = nextAlarm,
                    sleepStatusText = when {
                        lockEval.status.isLocked -> "Until ${lockEval.status.unlockTimeFormatted}"
                        !lockCfg.enabled -> "Paused"
                        else -> "Lock ${lockCfg.formattedStartTime()}"
                    },
                    isSleepLocked = lockEval.status.isLocked,
                    styleConfig = styleCfg
                )
            }.collect { snap ->
                if (snap != lastPushedSnapshot) {
                    lastPushedSnapshot = snap
                    localStore.saveWidgetSnapshot(snap)
                    LifeBuddyWidgetUpdater.refreshAll(appContext)
                }
            }
        }
    }

    val dailyHealthAssessment: StateFlow<DailyHealthAssessment> = combine(
        habitLogsState,
        schedulesState,
        routinesState,
        screenTimeState,
        mascotConfig
    ) { hState, sState, rState, screen, mascot ->
        val logs = (hState as? UiState.Success)?.data ?: emptyList()
        val schedules = (sState as? UiState.Success)?.data ?: emptyList()
        val routines = (rState as? UiState.Success)?.data ?: emptyList()
        val today = LifeBuddyRepository.todayDateKey()
        val todayLog = logs.firstOrNull { it.dateKey == today }
        val waterTarget = schedules.count { it.resolvedType() == ScheduleType.HYDRATION && it.enabled }.coerceAtLeast(3)
        val enabledRoutines = routines.filter { it.enabled }
        val routinesDone = enabledRoutines.count { it.isCompletedOn(today) }
        evaluateDailyHealthAssessment(
            todayLog = todayLog,
            waterTarget = waterTarget,
            routinesDone = routinesDone,
            routinesTotal = enabledRoutines.size,
            screenState = screen,
            mascotName = mascot.name
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000L),
        evaluateDailyHealthAssessment(
            todayLog = null,
            waterTarget = 3,
            routinesDone = 0,
            routinesTotal = 0,
            screenState = DailyScreenTimeState(dateKey = LifeBuddyRepository.todayDateKey())
        )
    )

    val hydrationStreakState: StateFlow<HydrationStreakState> = combine(
        habitLogsState,
        schedulesState
    ) { hState, sState ->
        val logs = (hState as? UiState.Success)?.data ?: emptyList()
        val schedules = (sState as? UiState.Success)?.data ?: emptyList()
        val waterTarget = schedules.count { it.resolvedType() == HYDRATION && it.enabled }.coerceAtLeast(3)
        evaluateHydrationStreak(
            logs = logs,
            todayKey = LifeBuddyRepository.todayDateKey(),
            dailyTargetCups = waterTarget
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000L),
        HydrationStreakState()
    )

    fun setLivePreviewProfile(profile: UserProfile?) {
        _previewProfile.value = profile
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun currentProfileOrDefault(): UserProfile {
        return _previewProfile.value
            ?: (profileState.value as? UiState.Success)?.data
            ?: LocalPreferencesStore.defaultProfile(currentUserId, displayName ?: "Buddy")
    }

    fun saveProfile(updated: UserProfile, showToast: Boolean = true) {
        viewModelScope.launch {
            val kidId = localStore.getActiveKidId()
            if (isGuestMode || kidId != DEFAULT_KID_ID) {
                localStore.saveKidProfile(kidId, updated)
                _previewProfile.value = null
                if (showToast) _statusBanner.value = "Settings saved on device ✨"
            } else if (!networkMonitor.isOnlineNow()) {
                localStore.saveCachedProfile(updated)
                localStore.saveKidProfile(DEFAULT_KID_ID, updated)
                _previewProfile.value = null
                if (showToast) _statusBanner.value = "Settings saved on device (syncs when online)"
                viewModelScope.launch { runCatching { repository.updateUserProfile(updated) } }
            } else {
                val res = repository.updateUserProfile(updated)
                if (res.isSuccess) {
                    _previewProfile.value = null
                    localStore.saveCachedProfile(updated)
                    localStore.saveKidProfile(DEFAULT_KID_ID, updated)
                    if (showToast) _statusBanner.value = "Settings saved ✨"
                } else {
                    _statusBanner.value = res.exceptionOrNull()?.message ?: "Could not save settings"
                }
            }
        }
    }

    fun verifyGuardianPin(enteredPin: String): Boolean {
        val currentHash = currentProfileOrDefault().guardianPinHash
        val enteredHash = LocalPreferencesStore.hashPin(enteredPin)
        return currentHash == enteredHash
    }

    fun updateGuardianPin(newPin: String) {
        if (newPin.length != 4 || !newPin.all { it.isDigit() }) {
            _statusBanner.value = "PIN must be 4 digits"
            return
        }
        val updated = currentProfileOrDefault().copy(
            guardianPinHash = LocalPreferencesStore.hashPin(newPin)
        )
        saveProfile(updated)
        _statusBanner.value = "Guardian PIN updated 🔒"
    }

    fun saveSchedule(item: ScheduleItem) {
        viewModelScope.launch {
            val kidId = localStore.getActiveKidId()
            if (isGuestMode || kidId != DEFAULT_KID_ID) {
                val current = localStore.kidSchedulesFlow(kidId, currentUserId).first().toMutableList()
                val idx = current.indexOfFirst { it.id == item.id }
                if (idx >= 0) current[idx] = item else current.add(item)
                val sorted = current.sortedWith(compareBy({ it.hourInt() }, { it.minuteInt() }))
                localStore.saveKidSchedules(kidId, sorted)
                alarmScheduler.rescheduleAll(sorted)
                _statusBanner.value = "${item.type.lowercase().replaceFirstChar { it.uppercase() }} reminder saved ⏰"
            } else if (!networkMonitor.isOnlineNow()) {
                val current = localStore.getCachedSchedules().toMutableList()
                val idx = current.indexOfFirst { it.id == item.id }
                if (idx >= 0) current[idx] = item else current.add(item)
                val sorted = current.sortedWith(compareBy({ it.hourInt() }, { it.minuteInt() }))
                localStore.saveCachedSchedules(sorted)
                alarmScheduler.rescheduleAll(sorted)
                _statusBanner.value = "${item.type.lowercase().replaceFirstChar { it.uppercase() }} reminder saved offline ⏰"
                viewModelScope.launch { runCatching { repository.upsertSchedule(item) } }
            } else {
                val res = repository.upsertSchedule(item)
                if (res.isSuccess) {
                    _statusBanner.value = "${item.type.lowercase().replaceFirstChar { it.uppercase() }} reminder saved ⏰"
                } else {
                    _statusBanner.value = res.exceptionOrNull()?.message ?: "Could not save schedule"
                }
            }
        }
    }

    fun deleteSchedule(scheduleId: String) {
        viewModelScope.launch {
            alarmScheduler.cancelSchedule(scheduleId)
            val kidId = localStore.getActiveKidId()
            if (isGuestMode || kidId != DEFAULT_KID_ID) {
                val updated = localStore.kidSchedulesFlow(kidId, currentUserId).first().filterNot { it.id == scheduleId }
                localStore.saveKidSchedules(kidId, updated)
                _statusBanner.value = "Reminder removed"
            } else if (!networkMonitor.isOnlineNow()) {
                val updated = localStore.getCachedSchedules().filterNot { it.id == scheduleId }
                localStore.saveCachedSchedules(updated)
                _statusBanner.value = "Reminder removed offline"
                viewModelScope.launch { runCatching { repository.deleteSchedule(scheduleId) } }
            } else {
                val res = repository.deleteSchedule(scheduleId)
                if (res.isSuccess) {
                    _statusBanner.value = "Reminder removed"
                } else {
                    _statusBanner.value = res.exceptionOrNull()?.message ?: "Could not delete reminder"
                }
            }
        }
    }

    fun snoozeScheduleNow(schedule: ScheduleItem) {
        viewModelScope.launch {
            NotificationHelper.cancelNotification(appContext, schedule.id)
            localStore.clearActiveRingingAlarm()
            alarmScheduler.scheduleSnooze(schedule, schedule.snoozeInt())
            _statusBanner.value = "Snoozed for ${schedule.snoozeInt()} minutes 😴"
        }
    }

    fun stopRingingAlarm(scheduleId: String) {
        viewModelScope.launch {
            NotificationHelper.cancelNotification(appContext, scheduleId)
            localStore.clearActiveRingingAlarm()
            val schedules = (schedulesState.value as? UiState.Success)?.data ?: emptyList()
            alarmScheduler.rescheduleAll(schedules)
            _statusBanner.value = "Good morning! Alarm stopped ☀️"
        }
    }

    fun setAllowMobileDataForAi(enabled: Boolean) {
        viewModelScope.launch {
            localStore.setAllowMobileDataForAi(enabled)
            _statusBanner.value = "AI connection preference updated."
        }
    }

    private suspend fun refreshHabitIntegrityForKid(kidId: String): Boolean {
        val prev = localStore.getKidHabitIntegrity(kidId)
        val eval = evaluateHabitClockIntegrity(
            state = prev,
            nowWallMillis = System.currentTimeMillis(),
            nowElapsedMs = SystemClock.elapsedRealtime(),
            isAutoTimeEnabled = AlarmScheduler.isDeviceAutoTimeEnabled(appContext),
            todayKey = LifeBuddyRepository.todayDateKey()
        )
        localStore.saveKidHabitIntegrity(kidId, eval.updatedState)
        if (eval.tamperDetectedNow) {
            localStore.recordTamperEvent(
                type = TamperEventType.CLOCK_JUMP,
                message = eval.reason
            )
        }
        return !eval.isPaused
    }

    fun quickLogWaterSip() {
        viewModelScope.launch {
            val kidId = localStore.getActiveKidId()
            val prev = localStore.getKidHabitIntegrity(kidId)
            val claim = evaluateQuickHabitClaim(
                state = prev,
                kind = QuickHabitKind.WATER,
                nowWallMillis = System.currentTimeMillis(),
                nowElapsedMs = SystemClock.elapsedRealtime(),
                isAutoTimeEnabled = AlarmScheduler.isDeviceAutoTimeEnabled(appContext),
                todayKey = LifeBuddyRepository.todayDateKey()
            )
            localStore.saveKidHabitIntegrity(kidId, claim.updatedState)
            if (claim.clockTamperDetected) {
                localStore.recordTamperEvent(TamperEventType.CLOCK_JUMP, claim.reason)
            }
            if (!claim.allowed) {
                _statusBanner.value = claim.reason
                return@launch
            }
            completeWaterCheckIn(missed = false, bypassIntegrityCheck = true)
        }
    }

    fun quickLogMovementBreak() {
        viewModelScope.launch {
            val kidId = localStore.getActiveKidId()
            val prev = localStore.getKidHabitIntegrity(kidId)
            val claim = evaluateQuickHabitClaim(
                state = prev,
                kind = QuickHabitKind.MOVEMENT,
                nowWallMillis = System.currentTimeMillis(),
                nowElapsedMs = SystemClock.elapsedRealtime(),
                isAutoTimeEnabled = AlarmScheduler.isDeviceAutoTimeEnabled(appContext),
                todayKey = LifeBuddyRepository.todayDateKey()
            )
            localStore.saveKidHabitIntegrity(kidId, claim.updatedState)
            if (claim.clockTamperDetected) {
                localStore.recordTamperEvent(TamperEventType.CLOCK_JUMP, claim.reason)
            }
            if (!claim.allowed) {
                _statusBanner.value = claim.reason
                return@launch
            }
            completeMovementBreak(bypassIntegrityCheck = true)
        }
    }

    fun completeWaterCheckIn(missed: Boolean = false, bypassIntegrityCheck: Boolean = false) {
        viewModelScope.launch {
            val kidId = localStore.getActiveKidId()
            if (!missed && !bypassIntegrityCheck && !refreshHabitIntegrityForKid(kidId)) {
                _statusBanner.value = "Clock change detected—water rewards paused for 10 min ⏳"
                return@launch
            }
            val schedules = (schedulesState.value as? UiState.Success)?.data ?: emptyList()
            val bedtime = schedules.firstOrNull { it.resolvedType() == ScheduleType.BEDTIME }
            val alarm = schedules.firstOrNull { it.resolvedType() == ScheduleType.ALARM }
            val bedMin = (bedtime?.hourInt() ?: 23) * 60 + (bedtime?.minuteInt() ?: 0)
            val wakeMin = (alarm?.hourInt() ?: 6) * 60 + (alarm?.minuteInt() ?: 0)
            val useLocalOnly = isGuestMode || kidId != DEFAULT_KID_ID

            val ok = if (useLocalOnly || !networkMonitor.isOnlineNow()) {
                updateLocalTodayLog(bedMin, wakeMin) { log ->
                    if (missed) {
                        log.copy(waterMissedCount = log.waterMissedCount + 1L)
                    } else {
                        log.copy(waterCompletedCount = log.waterCompletedCount + 1L)
                    }
                }
                if (!useLocalOnly) {
                    viewModelScope.launch { runCatching { repository.recordWaterCheckIn(missed, bedMin, wakeMin) } }
                }
                true
            } else {
                val res = repository.recordWaterCheckIn(missed, bedMin, wakeMin)
                if (res.isFailure) {
                    _statusBanner.value = res.exceptionOrNull()?.message ?: "Could not log water check-in"
                    false
                } else true
            }

            if (ok) {
                schedules.filter { it.resolvedType() == ScheduleType.HYDRATION }.forEach {
                    NotificationHelper.cancelNotification(appContext, it.id)
                }
                if (!missed) {
                    localStore.earnKidStars(
                        kidId = kidId,
                        title = StarEarnReason.WATER_CHECKIN.label,
                        emoji = StarEarnReason.WATER_CHECKIN.emoji,
                        stars = StarEarnReason.WATER_CHECKIN.stars
                    )
                    markStreakGoalMetForKid(kidId)
                    refreshDailyQuestsForKid(kidId, waterDelta = 1)
                    _statusBanner.value = "Awesome! Water check-in complete +${StarEarnReason.WATER_CHECKIN.stars}⭐ 💧✨"
                    CelebrationEventBus.emit(
                        style = CelebrationStyle.WATER_SPLASH,
                        badgeText = "💧 Water Hero! +${StarEarnReason.WATER_CHECKIN.stars}⭐"
                    )
                    speakReminderSlotCheer(
                        CustomVoiceSlot.WATER_REMINDER,
                        "Way to go ${currentProfileOrDefault().childName}! Awesome water check in!"
                    )
                } else {
                    triggerMissedCheckInLockdownForKid(
                        kidId = kidId,
                        reason = "Skipped water check-in 💧"
                    )
                }
                evaluateBadges()
            }
        }
    }

    fun completeMovementBreak(bypassIntegrityCheck: Boolean = false) {
        viewModelScope.launch {
            val kidId = localStore.getActiveKidId()
            if (!bypassIntegrityCheck && !refreshHabitIntegrityForKid(kidId)) {
                _statusBanner.value = "Clock change detected—movement stars paused for 10 min ⏳"
                return@launch
            }
            val schedules = (schedulesState.value as? UiState.Success)?.data ?: emptyList()
            val bedtime = schedules.firstOrNull { it.resolvedType() == ScheduleType.BEDTIME }
            val alarm = schedules.firstOrNull { it.resolvedType() == ScheduleType.ALARM }
            val bedMin = (bedtime?.hourInt() ?: 23) * 60 + (bedtime?.minuteInt() ?: 0)
            val wakeMin = (alarm?.hourInt() ?: 6) * 60 + (alarm?.minuteInt() ?: 0)
            val useLocalOnly = isGuestMode || kidId != DEFAULT_KID_ID

            val ok = if (useLocalOnly || !networkMonitor.isOnlineNow()) {
                updateLocalTodayLog(bedMin, wakeMin) { log ->
                    log.copy(movementCount = log.movementCount + 1L)
                }
                if (!useLocalOnly) {
                    viewModelScope.launch { runCatching { repository.recordMovementBreak(bedMin, wakeMin) } }
                }
                true
            } else {
                val res = repository.recordMovementBreak(bedMin, wakeMin)
                if (res.isFailure) {
                    _statusBanner.value = res.exceptionOrNull()?.message ?: "Could not record movement break"
                    false
                } else true
            }

            if (ok) {
                localStore.earnKidStars(
                    kidId = kidId,
                    title = StarEarnReason.MOVEMENT_BREAK.label,
                    emoji = StarEarnReason.MOVEMENT_BREAK.emoji,
                    stars = StarEarnReason.MOVEMENT_BREAK.stars
                )
                markStreakGoalMetForKid(kidId)
                refreshDailyQuestsForKid(kidId, movementDelta = 1)
                _statusBanner.value = "Great movement break! +${StarEarnReason.MOVEMENT_BREAK.stars}⭐ 🏃✨"
                CelebrationEventBus.emit(
                    style = CelebrationStyle.CONFETTI_SHOWER,
                    badgeText = "🏃 Move Break! +${StarEarnReason.MOVEMENT_BREAK.stars}⭐"
                )
                speakReminderSlotCheer(
                    CustomVoiceSlot.MOVEMENT_CHEER,
                    "Awesome move break ${currentProfileOrDefault().childName}! High five!"
                )
                evaluateBadges()
            }
        }
    }

    fun toggleRoutineTask(task: RoutineTask, allRoutines: List<RoutineTask>) {
        val today = LifeBuddyRepository.todayDateKey()
        val updatedCompletedDate = if (task.isCompletedOn(today)) "" else today
        val updatedTask = task.copy(completedDateKey = updatedCompletedDate)
        viewModelScope.launch {
            val kidId = localStore.getActiveKidId()
            val refreshed = allRoutines.map { if (it.id == task.id) updatedTask else it }
            val morningTasks = refreshed.filter { it.enabled && it.resolvedCategory() == RoutineCategory.MORNING }
            val bedtimeTasks = refreshed.filter { it.enabled && it.resolvedCategory() == RoutineCategory.BEDTIME }
            val morningDone = morningTasks.isNotEmpty() && morningTasks.all { it.isCompletedOn(today) }
            val bedtimeDone = bedtimeTasks.isNotEmpty() && bedtimeTasks.all { it.isCompletedOn(today) }
            val useLocalOnly = isGuestMode || kidId != DEFAULT_KID_ID

            val ok = if (useLocalOnly) {
                localStore.saveKidRoutines(kidId, refreshed)
                updateLocalTodayLog(23 * 60, 6 * 60) { log ->
                    log.copy(morningRoutineDone = morningDone, bedtimeRoutineDone = bedtimeDone)
                }
                evaluateBadges()
                true
            } else if (!networkMonitor.isOnlineNow()) {
                localStore.saveCachedRoutines(refreshed)
                updateLocalTodayLog(23 * 60, 6 * 60) { log ->
                    log.copy(morningRoutineDone = morningDone, bedtimeRoutineDone = bedtimeDone)
                }
                evaluateBadges()
                viewModelScope.launch {
                    runCatching {
                        repository.upsertRoutine(updatedTask)
                        repository.updateTodayRoutineStatus(morningDone = morningDone, bedtimeDone = bedtimeDone)
                    }
                }
                true
            } else {
                val res = repository.upsertRoutine(updatedTask)
                if (res.isSuccess) {
                    repository.updateTodayRoutineStatus(morningDone = morningDone, bedtimeDone = bedtimeDone)
                    evaluateBadges()
                    true
                } else {
                    _statusBanner.value = res.exceptionOrNull()?.message ?: "Could not update task"
                    false
                }
            }
            if (ok && updatedCompletedDate.isNotEmpty()) {
                localStore.earnKidStars(
                    kidId = kidId,
                    title = "${task.title} Done",
                    emoji = task.emoji.ifBlank { StarEarnReason.ROUTINE_STEP.emoji },
                    stars = StarEarnReason.ROUTINE_STEP.stars
                )
                markStreakGoalMetForKid(kidId)
                val doneCount = refreshed.count { it.enabled && it.isCompletedOn(today) }
                refreshDailyQuestsForKid(kidId, explicitRoutinesDone = doneCount)
                val finishedCategory = (task.resolvedCategory() == RoutineCategory.MORNING && morningDone) ||
                    (task.resolvedCategory() == RoutineCategory.BEDTIME && bedtimeDone)
                if (finishedCategory) {
                    CelebrationEventBus.emit(
                        style = CelebrationStyle.FIREWORK_MILESTONE,
                        badgeText = "🎆 ${task.resolvedCategory().label} Routine Complete!"
                    )
                } else {
                    CelebrationEventBus.emit(
                        style = CelebrationStyle.STAR_FOUNTAIN,
                        badgeText = "⭐ ${task.title} Done! +${StarEarnReason.ROUTINE_STEP.stars}⭐"
                    )
                }
            }
        }
    }

    fun saveRoutineTask(task: RoutineTask) {
        viewModelScope.launch {
            val kidId = localStore.getActiveKidId()
            if (isGuestMode || kidId != DEFAULT_KID_ID) {
                val current = localStore.kidRoutinesFlow(kidId, currentUserId).first().toMutableList()
                val idx = current.indexOfFirst { it.id == task.id }
                if (idx >= 0) current[idx] = task else current.add(task)
                localStore.saveKidRoutines(kidId, current.sortedBy { it.sortOrder })
                _statusBanner.value = "Routine task saved ✅"
            } else if (!networkMonitor.isOnlineNow()) {
                val current = localStore.getCachedRoutines(currentUserId).toMutableList()
                val idx = current.indexOfFirst { it.id == task.id }
                if (idx >= 0) current[idx] = task else current.add(task)
                localStore.saveCachedRoutines(current.sortedBy { it.sortOrder })
                _statusBanner.value = "Routine task saved offline ✅"
                viewModelScope.launch { runCatching { repository.upsertRoutine(task) } }
            } else {
                val res = repository.upsertRoutine(task)
                _statusBanner.value = if (res.isSuccess) "Routine task saved ✅" else (res.exceptionOrNull()?.message ?: "Error saving task")
            }
        }
    }

    fun deleteRoutineTask(taskId: String) {
        viewModelScope.launch {
            val kidId = localStore.getActiveKidId()
            if (isGuestMode || kidId != DEFAULT_KID_ID) {
                val updated = localStore.kidRoutinesFlow(kidId, currentUserId).first().filterNot { it.id == taskId }
                localStore.saveKidRoutines(kidId, updated)
                _statusBanner.value = "Routine task deleted"
            } else if (!networkMonitor.isOnlineNow()) {
                val updated = localStore.getCachedRoutines(currentUserId).filterNot { it.id == taskId }
                localStore.saveCachedRoutines(updated)
                _statusBanner.value = "Routine task deleted offline"
                viewModelScope.launch { runCatching { repository.deleteRoutine(taskId) } }
            } else {
                val res = repository.deleteRoutine(taskId)
                _statusBanner.value = if (res.isSuccess) "Routine task deleted" else (res.exceptionOrNull()?.message ?: "Error deleting task")
            }
        }
    }

    fun toggleSleepPrepItem(itemId: String, currentSelected: List<String>) {
        val updated = if (itemId in currentSelected) currentSelected - itemId else currentSelected + itemId
        viewModelScope.launch {
            val kidId = localStore.getActiveKidId()
            val schedules = (schedulesState.value as? UiState.Success)?.data ?: emptyList()
            val bedtime = schedules.firstOrNull { it.resolvedType() == ScheduleType.BEDTIME }
            val alarm = schedules.firstOrNull { it.resolvedType() == ScheduleType.ALARM }
            val bedMin = (bedtime?.hourInt() ?: 23) * 60 + (bedtime?.minuteInt() ?: 0)
            val wakeMin = (alarm?.hourInt() ?: 6) * 60 + (alarm?.minuteInt() ?: 0)
            val useLocalOnly = isGuestMode || kidId != DEFAULT_KID_ID
            if (useLocalOnly || !networkMonitor.isOnlineNow()) {
                updateLocalTodayLog(bedMin, wakeMin) { log ->
                    log.copy(
                        bedtimeRoutineDone = updated.size >= 3,
                        sleepChecklistIds = updated
                    )
                }
                if (!useLocalOnly) {
                    viewModelScope.launch {
                        runCatching {
                            repository.updateTodayRoutineStatus(
                                bedtimeDone = updated.size >= 3,
                                sleepChecklistIds = updated,
                                bedtimeMinutes = bedMin,
                                wakeMinutes = wakeMin
                            )
                        }
                    }
                }
            } else {
                repository.updateTodayRoutineStatus(
                    bedtimeDone = updated.size >= 3,
                    sleepChecklistIds = updated,
                    bedtimeMinutes = bedMin,
                    wakeMinutes = wakeMin
                )
            }
            refreshDailyQuestsForKid(kidId, explicitSleepItems = updated.size)
        }
    }

    fun saveAchievement(badge: AchievementBadge) {
        viewModelScope.launch {
            val kidId = localStore.getActiveKidId()
            if (isGuestMode || kidId != DEFAULT_KID_ID) {
                val current = localStore.kidAchievementsFlow(kidId, currentUserId).first().toMutableList()
                val idx = current.indexOfFirst { it.id == badge.id }
                if (idx >= 0) current[idx] = badge else current.add(badge)
                localStore.saveKidAchievements(kidId, current)
                _statusBanner.value = "Achievement updated 🌟"
            } else if (!networkMonitor.isOnlineNow()) {
                val current = localStore.getCachedAchievements(currentUserId).toMutableList()
                val idx = current.indexOfFirst { it.id == badge.id }
                if (idx >= 0) current[idx] = badge else current.add(badge)
                localStore.saveCachedAchievements(current)
                _statusBanner.value = "Achievement updated offline 🌟"
                viewModelScope.launch { runCatching { repository.upsertAchievement(badge) } }
            } else {
                val res = repository.upsertAchievement(badge)
                _statusBanner.value = if (res.isSuccess) "Achievement updated 🌟" else (res.exceptionOrNull()?.message ?: "Failed to save badge")
            }
        }
    }

    fun deleteAchievement(badgeId: String) {
        viewModelScope.launch {
            val kidId = localStore.getActiveKidId()
            if (isGuestMode || kidId != DEFAULT_KID_ID) {
                val updated = localStore.kidAchievementsFlow(kidId, currentUserId).first().filterNot { it.id == badgeId }
                localStore.saveKidAchievements(kidId, updated)
            } else if (!networkMonitor.isOnlineNow()) {
                val updated = localStore.getCachedAchievements(currentUserId).filterNot { it.id == badgeId }
                localStore.saveCachedAchievements(updated)
                viewModelScope.launch { runCatching { repository.deleteAchievement(badgeId) } }
            } else {
                repository.deleteAchievement(badgeId)
            }
        }
    }

    fun createPhotoCaptureTarget() = photoManager.createPrivateCaptureTarget()

    fun createVideoCaptureTarget() = photoManager.createPrivateVideoTarget()

    fun deleteTempVideo(filePath: String) {
        photoManager.deleteTempVideo(filePath)
    }

    fun triggerTreeBuddyReminder() {
        viewModelScope.launch {
            localStore.setTreeBuddyPending(true)
            _statusBanner.value = "Little Tree Buddy popped up! Drink a full cup of water for your passcode 🌱"
        }
    }

    suspend fun issuePasscodeAfterFullGlass(): String {
        val code = localStore.issueWaterPasscode()
        val kidId = localStore.getActiveKidId()
        val schedules = (schedulesState.value as? UiState.Success)?.data ?: emptyList()
        val bedtime = schedules.firstOrNull { it.resolvedType() == ScheduleType.BEDTIME }
        val alarm = schedules.firstOrNull { it.resolvedType() == ScheduleType.ALARM }
        val bedMin = (bedtime?.hourInt() ?: 23) * 60 + (bedtime?.minuteInt() ?: 0)
        val wakeMin = (alarm?.hourInt() ?: 6) * 60 + (alarm?.minuteInt() ?: 0)
        val useLocalOnly = isGuestMode || kidId != DEFAULT_KID_ID
        val ok = if (useLocalOnly || !networkMonitor.isOnlineNow()) {
            updateLocalTodayLog(bedMin, wakeMin) { log ->
                log.copy(waterCompletedCount = log.waterCompletedCount + 1L)
            }
            if (!useLocalOnly) {
                viewModelScope.launch { runCatching { repository.recordWaterCheckIn(false, bedMin, wakeMin) } }
            }
            true
        } else {
            repository.recordWaterCheckIn(false, bedMin, wakeMin).isSuccess
        }
        if (ok) {
            schedules.filter { it.resolvedType() == ScheduleType.HYDRATION }.forEach {
                NotificationHelper.cancelNotification(appContext, it.id)
            }
            localStore.earnKidStars(
                kidId = kidId,
                title = StarEarnReason.WATER_CHECKIN.label,
                emoji = StarEarnReason.WATER_CHECKIN.emoji,
                stars = StarEarnReason.WATER_CHECKIN.stars
            )
            markStreakGoalMetForKid(kidId)
            refreshDailyQuestsForKid(kidId, waterDelta = 1)
            evaluateBadges()
        }
        return code
    }

    fun unlockTreeBuddyWithPasscode(entered: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val guardianHash = currentProfileOrDefault().guardianPinHash
            val ok = localStore.verifyAndClearTreeBuddyPasscode(entered, guardianHash)
            if (ok) {
                _statusBanner.value = "Little Tree Buddy is blooming happy! 🌳✨"
                CelebrationEventBus.emit(
                    style = CelebrationStyle.FIREWORK_MILESTONE,
                    badgeText = "🌳✨ Tree Buddy Blooming!"
                )
            }
            onResult(ok)
        }
    }

    fun recordForegroundScreenMinute() {
        viewModelScope.launch {
            val kidId = localStore.getActiveKidId()
            localStore.addKidScreenTimeMinutes(kidId, 1)
        }
    }

    fun logOutsideScreenMinutes(minutes: Int) {
        viewModelScope.launch {
            val kidId = localStore.getActiveKidId()
            refreshHabitIntegrityForKid(kidId)
            localStore.addKidScreenTimeMinutes(kidId, minutes)
            _statusBanner.value = "Added ${minutes}m to today's screen tracker ⏳"
        }
    }

    fun updateScreenTimeLimit(limitMinutes: Int) {
        viewModelScope.launch {
            val kidId = localStore.getActiveKidId()
            val clamped = LocalPreferencesStore.clampScreenTimeLimit(limitMinutes)
            localStore.setKidScreenTimeLimitMinutes(kidId, clamped)
            _statusBanner.value = "Daily screen limit set (max 5h) ⏳"
        }
    }

    fun completeTenMinuteActivityReset(activity: ScreenResetActivity) {
        viewModelScope.launch {
            val kidId = localStore.getActiveKidId()
            localStore.resetKidScreenTimeAfterActivity(kidId)
            val mascot = mascotConfig.value
            localStore.updateKidMascotStatusMessage(
                kidId,
                "Woohoo! Awesome 10-minute ${activity.title.lowercase()} break! Your screen time is freshly reset! ${activity.emoji}✨"
            )
            localStore.earnKidStars(
                kidId = kidId,
                title = StarEarnReason.SCREEN_RESET.label,
                emoji = activity.emoji,
                stars = StarEarnReason.SCREEN_RESET.stars
            )
            refreshDailyQuestsForKid(kidId, movementDelta = 1)
            completeMovementBreak()
            _statusBanner.value = "Screen time cleared after 10m ${activity.title}! +${StarEarnReason.SCREEN_RESET.stars}⭐ 🎉"
            Log.d(TAG, "Screen time reset for mascot ${mascot.name}")
        }
    }

    fun saveMascotConfig(config: MascotConfig) {
        viewModelScope.launch {
            val kidId = localStore.getActiveKidId()
            localStore.saveKidMascotConfig(kidId, config)
        }
    }

    fun updateMascotStatusMessage(message: String) {
        viewModelScope.launch {
            val kidId = localStore.getActiveKidId()
            localStore.updateKidMascotStatusMessage(kidId, message)
        }
    }

    fun applyGeneratedMascotImage(imagePath: String) {
        viewModelScope.launch {
            val kidId = localStore.getActiveKidId()
            val current = mascotConfig.value
            localStore.saveKidMascotConfig(
                kidId,
                current.copy(
                    customImagePath = imagePath,
                    useCustomImage = true,
                    latestUpdate = "Ta-da! Check out my brand-new AI mascot look! ✨🎨"
                )
            )
            _statusBanner.value = "New AI mascot saved to Home & Mascot Studio! 🎨✨"
        }
    }

    fun syncSleepLockAnchorIfNeeded(
        previousAnchor: SleepLockAnchor,
        nextAnchor: SleepLockAnchor
    ) {
        val stateChanged = previousAnchor.activeLockSaved != nextAnchor.activeLockSaved ||
            previousAnchor.tamperDetected != nextAnchor.tamperDetected ||
            previousAnchor.lockedWindowEndMillis != nextAnchor.lockedWindowEndMillis ||
            previousAnchor.lastWallMillis == 0L ||
            nextAnchor.lastElapsedMs < previousAnchor.lastElapsedMs
        val elapsedSinceLastPersist = nextAnchor.lastElapsedMs - previousAnchor.lastElapsedMs
        if (stateChanged || elapsedSinceLastPersist >= 30_000L) {
            viewModelScope.launch {
                localStore.saveSleepLockAnchor(nextAnchor)
                if (!previousAnchor.tamperDetected && nextAnchor.tamperDetected) {
                    val eventType = if (!AlarmScheduler.isDeviceAutoTimeEnabled(appContext)) {
                        TamperEventType.REBOOT_MANUAL_TIME
                    } else {
                        TamperEventType.CLOCK_JUMP
                    }
                    localStore.recordTamperEvent(
                        type = eventType,
                        message = nextAnchor.tamperReason.ifBlank { "Device time changed unexpectedly." }
                    )
                }
                if (previousAnchor.activeLockSaved && !nextAnchor.activeLockSaved && !nextAnchor.tamperDetected &&
                    sleepLockConfig.value.overrideUntilMillis <= System.currentTimeMillis()
                ) {
                    val kidId = localStore.getActiveKidId()
                    localStore.earnKidStars(
                        kidId = kidId,
                        title = StarEarnReason.SLEEP_NIGHT.label,
                        emoji = StarEarnReason.SLEEP_NIGHT.emoji,
                        stars = StarEarnReason.SLEEP_NIGHT.stars
                    )
                    localStore.recordNightSleepCelebration(
                        kidId = kidId,
                        sleepHoursLabel = "${sleepLockConfig.value.clampedDurationHours}h",
                        starsEarned = StarEarnReason.SLEEP_NIGHT.stars
                    )
                }
            }
        }
    }

    fun selectAmbientTrack(track: SleepAmbientTrack) = sleepAudioEngine.selectAmbientTrack(track)
    fun toggleAmbientAudio() = sleepAudioEngine.toggleAmbient()
    fun selectBedtimeStory(story: BedtimeStory) = sleepAudioEngine.selectStory(story)
    fun toggleBedtimeStory() = sleepAudioEngine.toggleStory()
    fun selectStoryCadence(cadence: StoryVoiceCadence) = sleepAudioEngine.selectStoryCadence(cadence)
    fun jumpToStoryParagraph(index: Int) = sleepAudioEngine.jumpToStoryParagraph(index)
    fun selectSleepTimer(option: SleepTimerOption) = sleepAudioEngine.selectTimerOption(option)
    fun stopSleepAudio() = sleepAudioEngine.stopAll()

    fun setVoiceCheerEnabled(enabled: Boolean) {
        viewModelScope.launch {
            val kidId = localStore.getActiveKidId()
            localStore.saveKidVoiceCheerEnabled(kidId, enabled)
            _statusBanner.value = if (enabled) {
                "Buddy Voice Cheer turned ON 🔊✨"
            } else {
                "Buddy Voice Cheer turned OFF 🔇"
            }
            if (enabled) {
                speakDaytimeCheer("Hi ${currentProfileOrDefault().childName}! Buddy Voice Cheer is ready!")
            }
        }
    }

    fun setReducedMotionEnabled(enabled: Boolean) {
        viewModelScope.launch {
            localStore.setReducedMotionEnabled(enabled)
            _statusBanner.value = if (enabled) {
                "Reduced Motion ON ✨ Gentle calm transitions enabled"
            } else {
                "Full Playful Animations ON 🎉 Sparkles and bouncy springs active!"
            }
        }
    }

    fun speakDaytimeCheer(message: String) {
        val profile = currentProfileOrDefault()
        if (!voiceCheerEnabled.value || !profile.soundEffectsEnabled) return
        val lockCfg = sleepLockConfig.value
        val quietHours = evaluateBedtimeWarningWindow(lockCfg).isActive ||
            evaluateSleepLockWindow(lockCfg).isLocked
        sleepAudioEngine.speakBuddyCheer(message, quietHoursActive = quietHours)
    }

    fun speakReminderSlotCheer(slot: CustomVoiceSlot, fallbackMessage: String) {
        val profile = currentProfileOrDefault()
        if (!voiceCheerEnabled.value || !profile.soundEffectsEnabled) return
        val lockCfg = sleepLockConfig.value
        val quietHours = evaluateBedtimeWarningWindow(lockCfg).isActive ||
            evaluateSleepLockWindow(lockCfg).isLocked
        sleepAudioEngine.speakReminderWithOptionalCustomVoice(
            slot = slot,
            fallbackText = fallbackMessage,
            quietHoursActive = quietHours
        )
    }

    fun selectVoicePersona(persona: BuddyVoicePersona) {
        viewModelScope.launch {
            val kidId = localStore.getActiveKidId()
            val cur = localStore.kidVoicePrefsFlow(kidId).first()
            localStore.saveKidVoicePrefs(kidId, cur.copy(selectedPersona = persona))
            _statusBanner.value = "${persona.emoji} Voice set to ${persona.title}!"
        }
    }

    fun previewVoicePersona(persona: BuddyVoicePersona) {
        sleepAudioEngine.previewVoicePersona(
            persona = persona,
            childName = currentProfileOrDefault().childName,
            mascotName = mascotConfig.value.name
        )
    }

    fun setPreferCustomVoiceRecordings(prefer: Boolean) {
        viewModelScope.launch {
            val kidId = localStore.getActiveKidId()
            val cur = localStore.kidVoicePrefsFlow(kidId).first()
            localStore.saveKidVoicePrefs(kidId, cur.copy(preferCustomRecordings = prefer))
        }
    }

    fun createCustomVoiceTarget(slot: CustomVoiceSlot): File {
        val dir = File(appContext.filesDir, "custom_voices").apply { mkdirs() }
        val kidId = activeKidId.value
        return File(dir, slot.fileNameForKid(kidId))
    }

    fun saveCustomVoiceClip(slot: CustomVoiceSlot, filePath: String) {
        viewModelScope.launch {
            val kidId = localStore.getActiveKidId()
            val cur = localStore.kidVoicePrefsFlow(kidId).first()
            val updated = cur.copy(
                customClips = cur.customClips + (
                    slot to CustomVoiceClip(
                        slot = slot,
                        filePath = filePath,
                        recordedAtMillis = System.currentTimeMillis()
                    )
                )
            )
            localStore.saveKidVoicePrefs(kidId, updated)
            _statusBanner.value = "${slot.emoji} Saved your custom voice for ${slot.title}!"
        }
    }

    fun playCustomVoiceClip(slot: CustomVoiceSlot) {
        val clip = voicePrefs.value.clipFor(slot) ?: return
        val played = sleepAudioEngine.playCustomVoiceClip(clip.filePath)
        if (!played) {
            _statusBanner.value = "Couldn't play that recording — try recording again! 🎙️"
        }
    }

    fun deleteCustomVoiceClip(slot: CustomVoiceSlot) {
        viewModelScope.launch {
            val kidId = localStore.getActiveKidId()
            val cur = localStore.kidVoicePrefsFlow(kidId).first()
            val old = cur.customClips[slot]
            if (old != null) {
                runCatching { File(old.filePath).delete() }
            }
            localStore.saveKidVoicePrefs(kidId, cur.copy(customClips = cur.customClips - slot))
            _statusBanner.value = "${slot.emoji} Removed custom recording for ${slot.title}"
        }
    }

    private fun onBedtimeStoryCompleted() {
        viewModelScope.launch {
            val kidId = localStore.getActiveKidId()
            val current = localStore.kidMascotBondFlow(kidId).first()
            val updated = current.copy(storiesReadCount = current.storiesReadCount + 1)
            localStore.saveKidMascotBond(kidId, updated)
            evaluateBadges()
        }
    }

    fun petMascot(isRubGesture: Boolean = false) {
        viewModelScope.launch {
            val kidId = localStore.getActiveKidId()
            val today = LifeBuddyRepository.todayDateKey()
            val mascot = localStore.kidMascotConfigFlow(kidId).first()
            val currentBond = localStore.kidMascotBondFlow(kidId).first()
            val childName = currentProfileOrDefault().childName
            val (nextBond, bonusStars) = applyMascotPet(
                state = currentBond,
                mascotName = mascot.name,
                childName = childName,
                petPal = mascot.petPal,
                todayKey = today,
                isRubGesture = isRubGesture
            )
            localStore.saveKidMascotBond(kidId, nextBond)
            if (bonusStars > 0) {
                localStore.earnKidStars(
                    kidId = kidId,
                    title = "Mascot Bond Level ${nextBond.bondLevel}",
                    emoji = "💖",
                    stars = bonusStars
                )
                _statusBanner.value = "💖 ${mascot.name} reached Bond Lv.${nextBond.bondLevel}! +$bonusStars ⭐"
                speakDaytimeCheer("Yay $childName! You and ${mascot.name} reached Bond Level ${nextBond.bondLevel}!")
            } else if (nextBond.totalPets % 4 == 1) {
                speakDaytimeCheer("Hehe! ${mascot.name} loves gentle pets, $childName!")
            }
            evaluateBadges()
        }
    }

    fun syncCozyRoomCatalog(userTriggered: Boolean = true) {
        viewModelScope.launch {
            if (isGuestMode) {
                if (userTriggered) {
                    _statusBanner.value = "🌿 Offline Starter Shop ready! Sign in with Google to sync Cloud furniture ☁️"
                }
                return@launch
            }
            if (!networkMonitor.isOnlineNow()) {
                if (userTriggered) {
                    _statusBanner.value = "Offline mode — Starter & cached Cozy Room items ready!"
                }
                return@launch
            }
            _isRoomCatalogSyncing.value = true
            val result = repository.fetchOnlineRoomCatalog()
            _isRoomCatalogSyncing.value = false
            if (result.isSuccess) {
                val items = result.getOrNull().orEmpty()
                if (items.isNotEmpty()) {
                    localStore.saveCachedOnlineRoomCatalog(items)
                }
                if (userTriggered) {
                    _statusBanner.value = "☁️ Cloud Cozy Room catalog & layout synced! ✨"
                }
            } else if (userTriggered) {
                _statusBanner.value = "Using offline & cached Cozy Room catalog 🌿"
            }
        }
    }

    fun buyOrPlaceRoomFurnitureItem(item: RoomFurnitureItem) {
        viewModelScope.launch {
            val kidId = localStore.getActiveKidId()
            val room = localStore.kidCozyRoomStateFlow(kidId).first()
            val rewards = localStore.kidStarRewardsFlow(kidId).first()
            val wasOwned = room.owns(item.id)
            val wasPlaced = room.isPlaced(item.id)
            val (pair, ok) = buyOrPlaceRoomFurniture(item, room, rewards)
            if (!ok) {
                _statusBanner.value = "Need ${item.starCost - rewards.starBalance} more ⭐ for ${item.title}!"
                return@launch
            }
            val (nextRoom, nextRewards) = pair
            localStore.saveKidStarRewards(kidId, nextRewards)
            persistCozyRoomState(kidId, nextRoom)
            _statusBanner.value = when {
                !wasOwned -> "🎉 Unlocked & placed ${item.emoji} ${item.title} (-${item.starCost}⭐)"
                !wasPlaced -> "${item.emoji} ${item.title} placed in ${mascotConfig.value.name}'s room!"
                else -> "${item.emoji} ${item.title} is already in your cozy room! ✨"
            }
            if (!wasOwned) {
                CelebrationEventBus.emit(
                    style = CelebrationStyle.STAR_FOUNTAIN,
                    badgeText = "🛋️ Unlocked ${item.emoji} ${item.title}!"
                )
            }
        }
    }

    fun moveRoomFurniture(instanceId: String, xFraction: Float, yFraction: Float) {
        viewModelScope.launch {
            val kidId = localStore.getActiveKidId()
            val current = localStore.kidCozyRoomStateFlow(kidId).first()
            val updated = movePlacedRoomFurniture(current, instanceId, xFraction, yFraction)
            persistCozyRoomState(kidId, updated)
        }
    }

    fun bringRoomFurnitureFront(instanceId: String) {
        viewModelScope.launch {
            val kidId = localStore.getActiveKidId()
            val current = localStore.kidCozyRoomStateFlow(kidId).first()
            persistCozyRoomState(kidId, bringPlacedFurnitureToFront(current, instanceId))
        }
    }

    fun flipRoomFurniture(instanceId: String) {
        viewModelScope.launch {
            val kidId = localStore.getActiveKidId()
            val current = localStore.kidCozyRoomStateFlow(kidId).first()
            persistCozyRoomState(kidId, togglePlacedFurnitureFlip(current, instanceId))
        }
    }

    fun stowRoomFurniture(instanceId: String) {
        viewModelScope.launch {
            val kidId = localStore.getActiveKidId()
            val current = localStore.kidCozyRoomStateFlow(kidId).first()
            persistCozyRoomState(kidId, stowPlacedFurniture(current, instanceId))
            _statusBanner.value = "📦 Item tucked away into inventory!"
        }
    }

    fun changeRoomWallpaper(wallpaperId: String) {
        viewModelScope.launch {
            val kidId = localStore.getActiveKidId()
            val current = localStore.kidCozyRoomStateFlow(kidId).first()
            persistCozyRoomState(kidId, current.copy(wallpaperId = wallpaperId))
        }
    }

    fun setRoomViewMode(mode: RoomViewMode) {
        viewModelScope.launch {
            val kidId = localStore.getActiveKidId()
            val current = localStore.kidCozyRoomStateFlow(kidId).first()
            persistCozyRoomState(kidId, current.copy(viewMode = mode))
        }
    }

    fun tidyCozyRoom() {
        viewModelScope.launch {
            val kidId = localStore.getActiveKidId()
            val current = localStore.kidCozyRoomStateFlow(kidId).first()
            val keptRug = current.placedItems.filter { it.itemId == DEFAULT_STARTER_RUG_ID }
            persistCozyRoomState(kidId, current.copy(placedItems = keptRug))
            _statusBanner.value = "🧹 Cozy Room tidied! Everything is safe in your bag."
        }
    }

    private suspend fun persistCozyRoomState(kidId: String, state: CozyRoomState) {
        localStore.saveKidCozyRoomState(kidId, state)
        if (!isGuestMode && kidId == DEFAULT_KID_ID && networkMonitor.isOnlineNow()) {
            runCatching { repository.saveCozyRoomState(state) }
        }
    }

    fun upsertStorybookOffline(book: GeneratedStorybook) {
        viewModelScope.launch {
            val kidId = localStore.getActiveKidId()
            val current = localStore.kidStorybooksFlow(kidId).first()
            val updated = (listOf(book) + current.filterNot { it.id == book.id }).take(24)
            localStore.saveKidStorybooks(kidId, updated)
        }
    }

    fun deleteStorybookOffline(bookId: String) {
        viewModelScope.launch {
            val kidId = localStore.getActiveKidId()
            val current = localStore.kidStorybooksFlow(kidId).first()
            localStore.saveKidStorybooks(kidId, current.filterNot { it.id == bookId })
            StorybookStorageAndPdf.deleteBookFiles(appContext, bookId)
            _statusBanner.value = "Storybook removed from offline shelf 🗑️"
        }
    }

    fun readStorybookAloud(book: GeneratedStorybook, startPageIndex: Int = 0) {
        val story = book.toBedtimeStory()
        sleepAudioEngine.selectStory(story)
        if (!sleepAudioEngine.state.value.isStoryPlaying) {
            sleepAudioEngine.startStory()
        }
        if (startPageIndex > 0) {
            sleepAudioEngine.jumpToStoryParagraph(startPageIndex)
        }
    }

    fun stopStorybookAloud() {
        sleepAudioEngine.stopStory()
    }

    fun shareStorybookPdf(book: GeneratedStorybook) {
        viewModelScope.launch {
            val result = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                StorybookStorageAndPdf.exportStorybookToPdf(appContext, book)
            }
            val file = result.getOrNull()
            if (file == null) {
                _statusBanner.value = result.exceptionOrNull()?.localizedMessage ?: "Couldn't create storybook PDF."
                return@launch
            }
            runCatching {
                val chooser = StorybookStorageAndPdf.buildSharePdfIntent(appContext, file, book.title).apply {
                    addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                appContext.startActivity(chooser)
                _statusBanner.value = "📄 PDF ready! Save to Files or share offline."
            }.onFailure { err ->
                _statusBanner.value = "PDF saved to ${file.name} (${err.localizedMessage ?: "no share app"})"
            }
        }
    }

    fun downloadStorybookPdf(book: GeneratedStorybook) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                StorybookStorageAndPdf.savePdfToDownloads(appContext, book)
            }
            _statusBanner.value = result.getOrElse {
                it.localizedMessage ?: "Couldn't save storybook PDF to Downloads."
            }
        }
    }

    fun feedMascotTreat(treat: MascotTreat) {
        viewModelScope.launch {
            val kidId = localStore.getActiveKidId()
            val today = LifeBuddyRepository.todayDateKey()
            val mascot = localStore.kidMascotConfigFlow(kidId).first()
            val currentBond = localStore.kidMascotBondFlow(kidId).first()
            val rewards = localStore.kidStarRewardsFlow(kidId).first()
            val childName = currentProfileOrDefault().childName
            val (triple, ok) = applyMascotTreat(
                treat = treat,
                state = currentBond,
                rewards = rewards,
                mascotName = mascot.name,
                childName = childName,
                todayKey = today
            )
            if (!ok) {
                _statusBanner.value = "Need ${treat.starCost - rewards.starBalance} more ⭐ (or wait for tomorrow's free treats)!"
                return@launch
            }
            val (nextBond, nextRewardsRaw, levelBonusStars) = triple
            val finalRewards = if (levelBonusStars > 0) {
                applyStarEarn(
                    state = nextRewardsRaw,
                    title = "Mascot Bond Level ${nextBond.bondLevel}",
                    emoji = "💖",
                    stars = levelBonusStars
                )
            } else {
                nextRewardsRaw
            }
            localStore.saveKidMascotBond(kidId, nextBond)
            localStore.saveKidStarRewards(kidId, finalRewards)
            _statusBanner.value = if (levelBonusStars > 0) {
                CelebrationEventBus.emit(
                    style = CelebrationStyle.FIREWORK_MILESTONE,
                    badgeText = "💖 ${mascot.name} Bond Lv.${nextBond.bondLevel}! +$levelBonusStars⭐"
                )
                "💖 ${treat.emoji} ${mascot.name} loved ${treat.title} & leveled up to Lv.${nextBond.bondLevel}! +$levelBonusStars ⭐"
            } else {
                CelebrationEventBus.emit(
                    style = CelebrationStyle.STAR_FOUNTAIN,
                    badgeText = "${treat.emoji} ${mascot.name} loved the treat!"
                )
                "${treat.emoji} ${nextBond.lastReactionText}"
            }
            speakDaytimeCheer(
                if (levelBonusStars > 0) {
                    "Woohoo $childName! ${mascot.name} loved the ${treat.title} and reached Level ${nextBond.bondLevel}!"
                } else {
                    "Yum! ${mascot.name} loved the ${treat.title}!"
                }
            )
            evaluateBadges()
        }
    }

    fun claimTrophyReward(badge: AchievementBadge) {
        viewModelScope.launch {
            val kidId = localStore.getActiveKidId()
            val currentBond = localStore.kidMascotBondFlow(kidId).first()
            if (!badge.unlocked || badge.id in currentBond.claimedTrophyIds) return@launch
            val updatedBond = currentBond.copy(claimedTrophyIds = currentBond.claimedTrophyIds + badge.id)
            localStore.saveKidMascotBond(kidId, updatedBond)
            localStore.earnKidStars(
                kidId = kidId,
                title = "Trophy Claimed: ${badge.title}",
                emoji = badge.emoji,
                stars = badge.rewardStars
            )
            _statusBanner.value = "🏆 Claimed ${badge.emoji} ${badge.title}! +${badge.rewardStars} ⭐"
            CelebrationEventBus.emit(
                style = CelebrationStyle.FIREWORK_MILESTONE,
                badgeText = "🏆 ${badge.title} +${badge.rewardStars}⭐"
            )
            speakDaytimeCheer("Woohoo ${currentProfileOrDefault().childName}! You claimed the ${badge.title} trophy!")
        }
    }

    fun redeemRewardWithParentPin(item: BuddyRewardItem, pin: String): Boolean {
        if (!verifyGuardianPin(pin)) return false
        val current = starRewardsState.value
        if (!item.enabled || current.starBalance < item.costStars) return false
        viewModelScope.launch {
            val (_, redeemed) = localStore.redeemRewardItem(item)
            if (redeemed) {
                _statusBanner.value = "🎉 Approved! Redeemed ${item.emoji} ${item.title} (-${item.costStars}⭐)"
                CelebrationEventBus.emit(
                    style = CelebrationStyle.CONFETTI_SHOWER,
                    badgeText = "🎁 Redeemed ${item.emoji} ${item.title}!"
                )
            }
        }
        return true
    }

    fun saveRewardItem(item: BuddyRewardItem) {
        viewModelScope.launch {
            val current = localStore.getStarRewardsState().catalog.toMutableList()
            val idx = current.indexOfFirst { it.id == item.id }
            if (idx >= 0) current[idx] = item else current.add(item)
            localStore.saveRewardCatalog(current)
            _statusBanner.value = "🎁 Reward saved: ${item.emoji} ${item.title}"
        }
    }

    fun deleteRewardItem(rewardId: String) {
        viewModelScope.launch {
            val updated = localStore.getStarRewardsState().catalog.filterNot { it.id == rewardId }
            localStore.saveRewardCatalog(updated)
            _statusBanner.value = "Reward removed"
        }
    }

    fun recordTamperAlert(type: TamperEventType, message: String) {
        viewModelScope.launch {
            localStore.recordTamperEvent(type, message)
        }
    }

    fun clearTamperAlerts() {
        viewModelScope.launch {
            localStore.clearTamperEvents()
            _statusBanner.value = "Security alerts log cleared 🛡️"
        }
    }

    fun saveWidgetStyleConfig(config: WidgetStyleConfig) {
        viewModelScope.launch {
            localStore.saveWidgetStyleConfig(config)
            LifeBuddyWidgetUpdater.refreshAll(appContext)
            _statusBanner.value = "✨ Home Screen Widget updated!"
        }
    }

    fun pinWidgetToHomeScreen(config: WidgetStyleConfig, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            localStore.saveWidgetStyleConfig(config)
            LifeBuddyWidgetUpdater.refreshAll(appContext)
            val pinned = LifeBuddyWidgetUpdater.requestPin(appContext)
            _statusBanner.value = if (pinned) {
                "📌 Check your Home Screen to place the LifeBuddy widget!"
            } else {
                "✨ Widget saved! Long-press your Home Screen → Widgets → LifeBuddy to place it."
            }
            onResult(pinned)
        }
    }

    override fun onCleared() {
        super.onCleared()
        sleepAudioEngine.release()
    }

    fun startManualSleepLockNow(durationHours: Int = DEFAULT_SLEEP_LOCK_DURATION_HOURS) {
        viewModelScope.launch {
            refreshAppGuardPermissions()
            val perms = _appGuardPermissions.value
            if (!perms.isAllShieldsLiveReady) {
                _statusBanner.value = "🛡️ Turn on all 3 Android shields (${perms.coreReadyCount}/3 active) before starting Sleep Lock."
                return@launch
            }
            val nowWall = System.currentTimeMillis()
            val nowElapsed = SystemClock.elapsedRealtime()
            val updated = localStore.startManualSleepLock(nowWall, durationHours)
            localStore.resetSleepLockAnchor(nowWall, nowElapsed)
            val eval = evaluateSleepLockWindow(updated, nowWall)
            alarmScheduler.rescheduleSleepLock(updated, nowWall, eval)
            NotificationHelper.showSleepLockPopupNotification(appContext, updated, eval)
            AppGuardManager.evaluateActiveSnapshot(appContext, localStore)
            AppGuardManager.syncServiceState(appContext, shouldRun = true)
            val finalized = rotateAndDeliverPasscode(
                reason = PasscodeRotationReason.SLEEP_LOCK_START,
                lockScope = LockScope.SLEEP_LOCK,
                lockTitle = "8-Hour Bedtime Sleep Lock",
                details = "Manual ${eval.durationHours}-hour Sleep Lock started until ${eval.unlockTimeFormatted}."
            )
            AppGuardManager.evaluateActiveSnapshot(appContext, localStore)
            val emailSummary = if (finalized.isEmailDeliveredForCurrentCode) {
                "Code #${finalized.rotationSequence} emailed to ${maskEmail(finalized.resolvedRecipientEmail)}."
            } else {
                "Email status: ${finalized.lastEmailStatus}"
            }
            _statusBanner.value = "🌙 8h Sleep Lock active until ${eval.unlockTimeFormatted}! $emailSummary"
        }
    }

    fun updateSleepLockConfig(updated: SleepLockConfig) {
        viewModelScope.launch {
            val nowWall = System.currentTimeMillis()
            val nowElapsed = SystemClock.elapsedRealtime()
            localStore.saveSleepLockConfig(updated)
            localStore.resetSleepLockAnchor(nowWall, nowElapsed)
            alarmScheduler.rescheduleSleepLock(updated, nowWall)
            val snap = AppGuardManager.evaluateActiveSnapshot(appContext, localStore)
            if (!updated.enabled && updated.manualLockUntilMillis <= nowWall) {
                NotificationHelper.cancelSleepLockNotification(appContext)
                AppGuardOverlayController.dismiss(appContext)
            } else if (snap.isSleepLocked) {
                AppGuardManager.syncServiceState(appContext, shouldRun = true)
            }
            _statusBanner.value = if (updated.enabled) {
                "🌙 Sleep Lock set: ${updated.formattedStartTime()} → ${updated.formattedUnlockTime()} (${updated.clampedDurationHours}h)"
            } else {
                "🌙 Night Sleep Lock paused"
            }
        }
    }

    fun unlockSleepLockWithParentPin(enteredPin: String): Boolean {
        return verifySleepLockUnlock(enteredPin) is PasscodeVerifyResult.Valid
    }

    fun verifySleepLockUnlock(enteredCode: String): PasscodeVerifyResult {
        val current = rotatingPasscodeState.value
        val result = verifyAndRotateOnAttempt(
            enteredCode = enteredCode,
            current = current,
            reasonOnUnlock = PasscodeRotationReason.POST_UNLOCK_ROTATION,
            nextScopeOnUnlock = LockScope.NONE
        )
        viewModelScope.launch {
            val delivered = handleVerifyOutcome(
                result = result,
                lockTitleOnFailure = "Bedtime Sleep Lock",
                detailsOnUnlock = "Sleep Lock unlocked tonight; rotated to fresh standby passcode."
            )
            if (result is PasscodeVerifyResult.Valid) {
                val nowWall = System.currentTimeMillis()
                val nowElapsed = SystemClock.elapsedRealtime()
                val config = sleepLockConfig.value
                localStore.clearManualSleepLock()
                val scheduledOnly = evaluateSleepLockWindow(
                    config.copy(manualLockStartMillis = 0L, manualLockUntilMillis = 0L),
                    nowWall
                )
                if (scheduledOnly.isLocked || nowWall in scheduledOnly.activeWindowStartMillis until scheduledOnly.activeWindowEndMillis) {
                    localStore.setSleepLockOverrideUntil(scheduledOnly.activeWindowEndMillis)
                }
                localStore.resetSleepLockAnchor(nowWall, nowElapsed)
                AppGuardManager.invalidateCachedSnapshot()
                NotificationHelper.cancelSleepLockNotification(appContext)
                AppGuardOverlayController.dismiss(appContext)
                _statusBanner.value = if (delivered?.isEmailDeliveredForCurrentCode == true) {
                    "Sleep Lock unlocked — new code #${delivered.rotationSequence} emailed to ${maskEmail(delivered.resolvedRecipientEmail)}"
                } else {
                    "Sleep Lock unlocked — rotated to code #${delivered?.rotationSequence ?: result.rotatedState.rotationSequence} (${delivered?.lastEmailStatus ?: "email pending setup"})"
                }
            }
        }
        return result
    }

    fun rearmSleepLockTonight() {
        viewModelScope.launch {
            val nowWall = System.currentTimeMillis()
            val nowElapsed = SystemClock.elapsedRealtime()
            localStore.clearSleepLockOverride()
            localStore.resetSleepLockAnchor(nowWall, nowElapsed)
            val refreshed = localStore.getSleepLockConfig()
            alarmScheduler.rescheduleSleepLock(refreshed, nowWall)
            val eval = evaluateSleepLockWindow(refreshed, nowWall)
            AppGuardManager.invalidateCachedSnapshot()
            if (eval.isLocked) {
                AppGuardManager.evaluateActiveSnapshot(appContext, localStore)
                AppGuardManager.syncServiceState(appContext, shouldRun = true)
                rotateAndDeliverPasscode(
                    reason = PasscodeRotationReason.SLEEP_LOCK_START,
                    lockScope = LockScope.SLEEP_LOCK,
                    lockTitle = "Bedtime Sleep Lock",
                    details = "Sleep Lock re-armed until ${eval.unlockTimeFormatted}."
                )
                AppGuardManager.evaluateActiveSnapshot(appContext, localStore)
            }
            _statusBanner.value = "🌙 Night Sleep Lock re-armed"
        }
    }

    fun clearSleepLockNotification() {
        NotificationHelper.cancelSleepLockNotification(appContext)
    }

    // =====================================================================
    // Multi-Kid Profiles, Streaks & Shields, Mascot Boutique, Quests,
    // Morning Summary & Dream Journal, Habit Lockdown & Email Passcode
    // =====================================================================

    fun switchActiveKidWithPin(kidId: String, enteredPin: String): Boolean {
        if (!verifyGuardianPin(enteredPin)) return false
        viewModelScope.launch {
            localStore.switchActiveKid(kidId)
            val name = familyRegistry.value.kids.firstOrNull { it.id == kidId }?.name ?: "Buddy"
            _statusBanner.value = "Switched profile to $name ✨"
        }
        return true
    }

    fun switchActiveKidFromGuardian(kidId: String) {
        viewModelScope.launch {
            localStore.switchActiveKid(kidId)
            val name = familyRegistry.value.kids.firstOrNull { it.id == kidId }?.name ?: "Buddy"
            _statusBanner.value = "Switched profile to $name ✨"
        }
    }

    fun addFamilyKidWithPin(name: String, avatarEmoji: String, enteredPin: String): Boolean {
        if (!verifyGuardianPin(enteredPin)) return false
        viewModelScope.launch {
            val created = localStore.addFamilyKid(name, avatarEmoji)
            _statusBanner.value = "Added ${created.avatarEmoji} ${created.name} to Family Profiles!"
        }
        return true
    }

    fun addFamilyKidFromGuardian(name: String, avatarEmoji: String) {
        viewModelScope.launch {
            val created = localStore.addFamilyKid(name, avatarEmoji)
            _statusBanner.value = "Added ${created.avatarEmoji} ${created.name} to Family Profiles!"
        }
    }

    fun deleteFamilyKid(kidId: String) {
        viewModelScope.launch {
            val ok = localStore.deleteFamilyKid(kidId)
            _statusBanner.value = if (ok) {
                "Family kid profile removed"
            } else {
                "Keep at least one kid profile active"
            }
        }
    }

    fun buyFreezeShield() {
        viewModelScope.launch {
            val kidId = localStore.getActiveKidId()
            val rewards = localStore.kidStarRewardsFlow(kidId).first()
            val streak = localStore.kidStreakStateFlow(kidId).first()
            val (updatedRewards, updatedStreak, ok) = purchaseFreezeShield(rewards, streak)
            if (ok) {
                localStore.saveKidStarRewards(kidId, updatedRewards)
                localStore.saveKidStreakState(kidId, updatedStreak)
                _statusBanner.value = "🛡️ Streak Freeze Shield unlocked! (${updatedStreak.freezeShieldCount}/3)"
            } else {
                _statusBanner.value = if (streak.freezeShieldCount >= 3) {
                    "You already have the max 3 Freeze Shields! 🛡️"
                } else {
                    "Need 40 ⭐ to buy a Streak Freeze Shield"
                }
            }
        }
    }

    fun buyOrEquipMascotAccessory(accessory: MascotAccessory) {
        viewModelScope.launch {
            val kidId = localStore.getActiveKidId()
            val mascot = localStore.kidMascotConfigFlow(kidId).first()
            val inventory = localStore.kidMascotInventoryFlow(kidId).first()
            val rewards = localStore.kidStarRewardsFlow(kidId).first()
            val wasOwned = inventory.ownsAccessory(accessory)
            val cost = com.example.model.accessoryStarPrice(accessory)
            val (triple, ok) = purchaseAndEquipAccessory(accessory, mascot, inventory, rewards)
            if (ok) {
                localStore.saveKidMascotConfig(kidId, triple.first.copy(useCustomImage = false))
                localStore.saveKidMascotInventory(kidId, triple.second)
                localStore.saveKidStarRewards(kidId, triple.third)
                _statusBanner.value = if (wasOwned) {
                    "${accessory.emoji} ${accessory.title} equipped!"
                } else {
                    CelebrationEventBus.emit(
                        style = CelebrationStyle.STAR_FOUNTAIN,
                        badgeText = "✨ Unlocked ${accessory.emoji} ${accessory.title}!"
                    )
                    "🎉 Unlocked ${accessory.emoji} ${accessory.title} (-${cost}⭐)"
                }
            } else {
                _statusBanner.value = "Need ${cost - rewards.starBalance} more ⭐ for ${accessory.title}!"
            }
        }
    }

    fun buyOrEquipMascotDecor(decor: MascotRoomDecor) {
        viewModelScope.launch {
            val kidId = localStore.getActiveKidId()
            val mascot = localStore.kidMascotConfigFlow(kidId).first()
            val inventory = localStore.kidMascotInventoryFlow(kidId).first()
            val rewards = localStore.kidStarRewardsFlow(kidId).first()
            val wasOwned = inventory.ownsDecor(decor)
            val (triple, ok) = purchaseAndEquipRoomDecor(decor, mascot, inventory, rewards)
            if (ok) {
                localStore.saveKidMascotConfig(kidId, triple.first.copy(useCustomImage = false))
                localStore.saveKidMascotInventory(kidId, triple.second)
                localStore.saveKidStarRewards(kidId, triple.third)
                _statusBanner.value = if (wasOwned) {
                    "${decor.emoji} ${decor.title} placed in Cozy Room!"
                } else {
                    "🎉 Unlocked ${decor.emoji} ${decor.title} (-${decor.starCost}⭐)"
                }
            } else {
                _statusBanner.value = "Need ${decor.starCost - rewards.starBalance} more ⭐ for ${decor.title}!"
            }
        }
    }

    fun buyOrEquipMascotHabitat(habitat: MascotHabitat) {
        viewModelScope.launch {
            val kidId = localStore.getActiveKidId()
            val mascot = localStore.kidMascotConfigFlow(kidId).first()
            val inventory = localStore.kidMascotInventoryFlow(kidId).first()
            val rewards = localStore.kidStarRewardsFlow(kidId).first()
            val wasOwned = inventory.ownsHabitat(habitat)
            val cost = com.example.model.habitatStarPrice(habitat)
            val (triple, ok) = purchaseAndEquipHabitat(habitat, mascot, inventory, rewards)
            if (ok) {
                localStore.saveKidMascotConfig(kidId, triple.first.copy(useCustomImage = false))
                localStore.saveKidMascotInventory(kidId, triple.second)
                localStore.saveKidStarRewards(kidId, triple.third)
                _statusBanner.value = if (wasOwned) {
                    "${habitat.emoji} ${habitat.title} habitat equipped!"
                } else {
                    "🎉 Unlocked ${habitat.emoji} ${habitat.title} (-${cost}⭐)"
                }
            } else {
                _statusBanner.value = "Need ${cost - rewards.starBalance} more ⭐ for ${habitat.title}!"
            }
        }
    }

    fun buyOrEquipMascotOutfit(outfit: MascotOutfit) {
        viewModelScope.launch {
            val kidId = localStore.getActiveKidId()
            val mascot = localStore.kidMascotConfigFlow(kidId).first()
            val inventory = localStore.kidMascotInventoryFlow(kidId).first()
            val rewards = localStore.kidStarRewardsFlow(kidId).first()
            val wasOwned = inventory.ownsOutfit(outfit)
            val (triple, ok) = purchaseAndEquipOutfit(outfit, mascot, inventory, rewards)
            if (ok) {
                localStore.saveKidMascotConfig(kidId, triple.first.copy(useCustomImage = false))
                localStore.saveKidMascotInventory(kidId, triple.second)
                localStore.saveKidStarRewards(kidId, triple.third)
                _statusBanner.value = if (wasOwned) {
                    "${outfit.emoji} ${outfit.title} equipped!"
                } else {
                    CelebrationEventBus.emit(
                        style = CelebrationStyle.STAR_FOUNTAIN,
                        badgeText = "🧥 Unlocked ${outfit.emoji} ${outfit.title}!"
                    )
                    "🎉 Unlocked & equipped ${outfit.emoji} ${outfit.title} (-${outfit.starCost}⭐)"
                }
            } else {
                _statusBanner.value = "Need ${outfit.starCost - rewards.starBalance} more ⭐ for ${outfit.title}!"
            }
        }
    }

    fun buyOrEquipMascotPetPal(petPal: MascotPetPal) {
        viewModelScope.launch {
            val kidId = localStore.getActiveKidId()
            val mascot = localStore.kidMascotConfigFlow(kidId).first()
            val inventory = localStore.kidMascotInventoryFlow(kidId).first()
            val rewards = localStore.kidStarRewardsFlow(kidId).first()
            val wasOwned = inventory.ownsPetPal(petPal)
            val (triple, ok) = purchaseAndEquipPetPal(petPal, mascot, inventory, rewards)
            if (ok) {
                localStore.saveKidMascotConfig(kidId, triple.first.copy(useCustomImage = false))
                localStore.saveKidMascotInventory(kidId, triple.second)
                localStore.saveKidStarRewards(kidId, triple.third)
                _statusBanner.value = if (wasOwned) {
                    "${petPal.emoji} ${petPal.title} joined your mascot!"
                } else {
                    "🎉 Adopted ${petPal.emoji} ${petPal.title} (-${petPal.starCost}⭐)"
                }
            } else {
                _statusBanner.value = "Need ${petPal.starCost - rewards.starBalance} more ⭐ for ${petPal.title}!"
            }
        }
    }

    fun buyOrEquipMascotRoomEffect(effect: MascotRoomEffect) {
        viewModelScope.launch {
            val kidId = localStore.getActiveKidId()
            val mascot = localStore.kidMascotConfigFlow(kidId).first()
            val inventory = localStore.kidMascotInventoryFlow(kidId).first()
            val rewards = localStore.kidStarRewardsFlow(kidId).first()
            val wasOwned = inventory.ownsRoomEffect(effect)
            val (triple, ok) = purchaseAndEquipRoomEffect(effect, mascot, inventory, rewards)
            if (ok) {
                localStore.saveKidMascotConfig(kidId, triple.first.copy(useCustomImage = false))
                localStore.saveKidMascotInventory(kidId, triple.second)
                localStore.saveKidStarRewards(kidId, triple.third)
                _statusBanner.value = if (wasOwned) {
                    "${effect.emoji} ${effect.title} turned on!"
                } else {
                    "🎉 Unlocked ${effect.emoji} ${effect.title} (-${effect.starCost}⭐)"
                }
            } else {
                _statusBanner.value = "Need ${effect.starCost - rewards.starBalance} more ⭐ for ${effect.title}!"
            }
        }
    }

    fun claimDailyQuest(questId: String) {
        viewModelScope.launch {
            val kidId = localStore.getActiveKidId()
            val quests = localStore.kidDailyQuestsFlow(kidId).first()
            val rewards = localStore.kidStarRewardsFlow(kidId).first()
            val (updatedQuests, updatedRewards, claimed) = claimDailyQuestReward(quests, questId, rewards)
            if (claimed) {
                val target = quests.firstOrNull { it.id == questId }
                localStore.saveKidDailyQuests(kidId, updatedQuests)
                localStore.saveKidStarRewards(kidId, updatedRewards)
                _statusBanner.value = "🎯 Quest Complete! +${target?.rewardStars ?: 15} ⭐"
                CelebrationEventBus.emit(
                    style = CelebrationStyle.FIREWORK_MILESTONE,
                    badgeText = "🎯 Quest Complete! +${target?.rewardStars ?: 15}⭐"
                )
            }
        }
    }

    fun saveMorningDreamCheckIn(mood: MorningMood, note: String) {
        viewModelScope.launch {
            val kidId = localStore.getActiveKidId()
            val today = LifeBuddyRepository.todayDateKey()
            val summary = localStore.kidMorningSummaryFlow(kidId).first()
            val entry = DreamCheckInEntry(
                id = "dream_${System.currentTimeMillis()}",
                dateKey = today,
                mood = mood,
                note = note.trim().take(160),
                timestampMillis = System.currentTimeMillis()
            )
            localStore.addKidDreamEntry(kidId, entry)
            localStore.saveKidMorningSummary(kidId, summary.copy(dateKey = today, checkInDone = true))
            if (!summary.checkInDone) {
                localStore.earnKidStars(kidId, "Morning Dream Check-In", mood.emoji, 5)
                _statusBanner.value = "${mood.emoji} Morning check-in saved! +5 ⭐"
            } else {
                _statusBanner.value = "${mood.emoji} Morning check-in updated!"
            }
        }
    }

    fun dismissMorningSummary() {
        viewModelScope.launch {
            val kidId = localStore.getActiveKidId()
            val today = LifeBuddyRepository.todayDateKey()
            val current = localStore.kidMorningSummaryFlow(kidId).first()
            localStore.saveKidMorningSummary(kidId, current.copy(dateKey = today, dismissed = true))
        }
    }

    fun updateParentPasscodeEmail(rawEmail: String, sendStandbyCodeNow: Boolean = false) {
        viewModelScope.launch {
            val cleanEmail = rawEmail.trim()
            if (!isValidEmailFormat(cleanEmail)) {
                _statusBanner.value = "Please enter a valid parent email address."
                return@launch
            }
            val currentCfg = localStore.getHabitLockdownConfig()
            localStore.saveHabitLockdownConfig(currentCfg.copy(guardianEmail = cleanEmail))
            val curPass = localStore.getRotatingPasscodeState()
            localStore.saveRotatingPasscodeState(
                curPass.copy(
                    recipientEmail = cleanEmail,
                    lastEmailSentTo = cleanEmail
                )
            )
            AppGuardManager.invalidateCachedSnapshot()
            AppGuardManager.evaluateActiveSnapshot(appContext, localStore)
            if (sendStandbyCodeNow || !curPass.isEmailDeliveredForCurrentCode) {
                val scopeTitle = if (curPass.lockScope == LockScope.NONE) {
                    "Parent Standby Passcode"
                } else {
                    curPass.lockScope.label
                }
                val delivered = rotateAndDeliverPasscode(
                    reason = PasscodeRotationReason.MANUAL_ROTATE,
                    lockScope = curPass.lockScope,
                    lockTitle = scopeTitle,
                    details = "Parent passcode email updated to ${maskEmailAddress(cleanEmail)}."
                )
                _statusBanner.value = if (delivered.isEmailDeliveredForCurrentCode) {
                    "✅ Saved $cleanEmail & emailed standby code #${delivered.rotationSequence}!"
                } else {
                    "📧 Saved $cleanEmail (${delivered.lastEmailStatus})"
                }
            } else {
                _statusBanner.value = "📧 Passcode email saved: $cleanEmail"
            }
        }
    }

    fun saveHabitLockdownConfig(config: HabitLockdownConfig) {
        viewModelScope.launch {
            val cleanEmail = config.guardianEmail.trim().ifBlank { DEFAULT_PARENT_GUARDIAN_EMAIL }
            localStore.saveHabitLockdownConfig(config.copy(guardianEmail = cleanEmail))
            val curPass = localStore.getRotatingPasscodeState()
            if (isValidEmailFormat(cleanEmail) && curPass.recipientEmail != cleanEmail) {
                localStore.saveRotatingPasscodeState(curPass.copy(recipientEmail = cleanEmail, lastEmailSentTo = cleanEmail))
            }
            AppGuardManager.invalidateCachedSnapshot()
            _statusBanner.value = "Habit Lockdown & parent email saved"
        }
    }

    fun updateAutoDigestFrequency(frequency: AutoDigestFrequency) {
        viewModelScope.launch {
            val curCfg = localStore.getHabitLockdownConfig()
            localStore.saveHabitLockdownConfig(curCfg.copy(autoDigestFrequency = frequency))
            _statusBanner.value = when (frequency) {
                AutoDigestFrequency.OFF -> "📊 Auto wellness digests paused"
                else -> "📊 Auto ${frequency.label} wellness digests enabled"
            }
        }
    }

    fun sendParentTestEmail(
        rawEmail: String,
        onResult: ((Boolean, String) -> Unit)? = null
    ) {
        viewModelScope.launch {
            val cleanEmail = rawEmail.trim()
            if (!isValidEmailFormat(cleanEmail)) {
                val msg = "Please enter a valid parent email address first."
                _statusBanner.value = msg
                onResult?.invoke(false, msg)
                return@launch
            }
            val currentCfg = localStore.getHabitLockdownConfig()
            if (currentCfg.guardianEmail.trim() != cleanEmail) {
                localStore.saveHabitLockdownConfig(currentCfg.copy(guardianEmail = cleanEmail))
            }
            val curPass = localStore.getRotatingPasscodeState()
            if (curPass.recipientEmail.trim() != cleanEmail) {
                localStore.saveRotatingPasscodeState(
                    curPass.copy(recipientEmail = cleanEmail, lastEmailSentTo = cleanEmail)
                )
            }
            val kidId = localStore.getActiveKidId()
            val childName = familyRegistry.value.kids.firstOrNull { it.id == kidId }?.name
                ?: currentProfileOrDefault().childName
            val snapshot = buildLiveEmailSnapshot()
            when (
                val res = GuardianEmailSender.sendDiagnosticTestEmail(
                    context = appContext,
                    recipientEmail = cleanEmail,
                    childName = childName,
                    snapshot = snapshot
                )
            ) {
                is EmailSendResult.Sent -> {
                    val okMsg = "✅ Test email delivered to ${maskEmail(cleanEmail)} via ${res.viaChannel}!"
                    _statusBanner.value = okMsg
                    onResult?.invoke(true, okMsg)
                }
                is EmailSendResult.NeedsConsent -> {
                    _pendingEmailConsentIntent.value = res.pendingIntent
                    _statusBanner.value = res.message
                    onResult?.invoke(false, res.message)
                }
                is EmailSendResult.Failed -> {
                    _statusBanner.value = res.message
                    onResult?.invoke(false, res.message)
                }
            }
        }
    }

    fun sendWellnessDigestNow(
        periodLabel: String = "Weekly",
        onResult: ((Boolean, String) -> Unit)? = null
    ) {
        viewModelScope.launch {
            val cfg = localStore.getHabitLockdownConfig()
            val curPass = localStore.getRotatingPasscodeState()
            val recipient = cfg.guardianEmail.trim()
                .takeIf { isValidEmailFormat(it) }
                ?: curPass.resolvedRecipientEmail
            if (!isValidEmailFormat(recipient)) {
                val msg = "Please save a valid parent email first to send wellness digests."
                _statusBanner.value = msg
                onResult?.invoke(false, msg)
                return@launch
            }
            val kidId = localStore.getActiveKidId()
            val childName = familyRegistry.value.kids.firstOrNull { it.id == kidId }?.name
                ?: currentProfileOrDefault().childName
            val liveLogs = (habitLogsState.value as? UiState.Success)?.data ?: emptyList()
            val liveRoutines = (routinesState.value as? UiState.Success)?.data ?: emptyList()
            val todayKey = LifeBuddyRepository.todayDateKey()
            val doneToday = liveRoutines.count { it.enabled && it.isCompletedOn(todayKey) }
            val report = computeWeeklyWellnessReport(
                logs = liveLogs,
                routinesCompletedToday = doneToday,
                starHistory = starRewardsState.value.history,
                tamperEvents = tamperEvents.value
            )
            val snapshot = buildLiveEmailSnapshot()
            val screenState = screenTimeState.value
            when (
                val res = GuardianEmailSender.sendWellnessDigestEmail(
                    context = appContext,
                    recipientEmail = recipient,
                    childName = childName,
                    digestPeriodLabel = periodLabel,
                    report = report,
                    snapshot = snapshot,
                    screenUsedMinutesToday = screenState.usedMinutes,
                    screenLimitMinutes = screenState.clampedLimitMinutes
                )
            ) {
                is EmailSendResult.Sent -> {
                    val statusMsg = "📊 $periodLabel digest sent to ${maskEmail(recipient)} via ${res.viaChannel}"
                    localStore.saveHabitLockdownConfig(
                        cfg.copy(
                            lastDigestSentMillis = System.currentTimeMillis(),
                            lastDigestStatus = statusMsg
                        )
                    )
                    _statusBanner.value = statusMsg
                    onResult?.invoke(true, statusMsg)
                }
                is EmailSendResult.NeedsConsent -> {
                    _pendingEmailConsentIntent.value = res.pendingIntent
                    _statusBanner.value = res.message
                    onResult?.invoke(false, res.message)
                }
                is EmailSendResult.Failed -> {
                    localStore.saveHabitLockdownConfig(cfg.copy(lastDigestStatus = res.message))
                    _statusBanner.value = res.message
                    onResult?.invoke(false, res.message)
                }
            }
        }
    }

    private suspend fun buildLiveEmailSnapshot(): GuardianEmailSnapshot {
        val baseSnapshot = AppGuardManager.buildEmailSnapshot(appContext, localStore)
        val todayKey = LifeBuddyRepository.todayDateKey()
        val liveLogs = (habitLogsState.value as? UiState.Success)?.data
        val liveSchedules = (schedulesState.value as? UiState.Success)?.data
        val liveRoutines = (routinesState.value as? UiState.Success)?.data
        val livePerms = AppGuardManager.getPermissionStatus(appContext).also {
            _appGuardPermissions.value = it
        }
        val liveMascot = mascotConfig.value
        val liveStreak = streakState.value.currentStreakDays.coerceAtLeast(baseSnapshot.streakDays)
        val liveWaterCompleted = liveLogs?.firstOrNull { it.dateKey == todayKey }
            ?.waterCompletedCount?.toInt()?.coerceAtLeast(0)
            ?: baseSnapshot.waterCompleted
        val liveWaterGoal = liveSchedules?.count {
            it.resolvedType() == ScheduleType.HYDRATION && it.enabled
        }?.coerceAtLeast(3) ?: baseSnapshot.waterGoal
        val enabledLiveRoutines = liveRoutines?.filter { it.enabled }
        val liveRoutinesTotal = enabledLiveRoutines?.size?.coerceAtLeast(1) ?: baseSnapshot.routinesTotal
        val liveRoutinesCompleted = enabledLiveRoutines?.count { it.isCompletedOn(todayKey) }
            ?: baseSnapshot.routinesCompleted
        return baseSnapshot.copy(
            activeShieldsCount = livePerms.coreReadyCount,
            overlayReady = livePerms.overlayGranted,
            accessibilityReady = livePerms.accessibilityEnabled && livePerms.accessibilityBoundLive,
            usageAccessReady = livePerms.usageStatsGranted,
            waterCompleted = liveWaterCompleted,
            waterGoal = liveWaterGoal,
            routinesCompleted = liveRoutinesCompleted,
            routinesTotal = liveRoutinesTotal,
            streakDays = liveStreak,
            mascotEmoji = liveMascot.species.emoji,
            mascotName = liveMascot.name.ifBlank { baseSnapshot.mascotName }
        )
    }

    fun refreshAppGuardPermissions() {
        _appGuardPermissions.value = AppGuardManager.getPermissionStatus(appContext)
    }

    fun getInstalledLaunchableApps(): List<InstalledLaunchableApp> =
        AppGuardManager.queryInstalledLaunchableApps(appContext)

    fun saveAppGuardConfig(config: AppGuardConfig) {
        viewModelScope.launch {
            localStore.saveAppGuardConfig(config)
            AppGuardManager.invalidateCachedSnapshot()
            AppGuardManager.evaluateActiveSnapshot(appContext, localStore)
            _statusBanner.value = if (config.enabled) {
                "Whole-Phone App Guard updated"
            } else {
                "Whole-Phone App Guard paused"
            }
        }
    }

    fun canUnlockGuardianWithParentAccount(): Boolean =
        !isGuestMode && !signedInEmail.isNullOrBlank()

    fun verifyGuardianModeAccess(enteredCode: String): PasscodeVerifyResult {
        val current = rotatingPasscodeState.value
        val result = verifyAndRotateOnAttempt(
            enteredCode = enteredCode,
            current = current,
            reasonOnUnlock = PasscodeRotationReason.POST_UNLOCK_ROTATION,
            nextScopeOnUnlock = current.lockScope
        )
        viewModelScope.launch {
            handleVerifyOutcome(
                result = result,
                lockTitleOnFailure = "Guardian Mode Verification",
                detailsOnUnlock = "Guardian Mode accessed; standby passcode rotated automatically."
            )
        }
        return result
    }

    fun manualRotateAndEmailPasscode() {
        viewModelScope.launch {
            val cur = localStore.getRotatingPasscodeState()
            val scopeTitle = if (cur.lockScope == LockScope.NONE) "Guardian Standby Passcode" else cur.lockScope.label
            val finalized = rotateAndDeliverPasscode(
                reason = PasscodeRotationReason.MANUAL_ROTATE,
                lockScope = cur.lockScope,
                lockTitle = scopeTitle,
                details = "New one-time rotating passcode requested for ${maskEmailAddress(cur.resolvedRecipientEmail)}."
            )
            _statusBanner.value = if (finalized.isEmailDeliveredForCurrentCode) {
                "✅ ${finalized.lastEmailStatus}"
            } else {
                "⏳ ${finalized.lastEmailStatus}"
            }
        }
    }

    fun connectGmailAutoSend() {
        viewModelScope.launch {
            when (val res = GuardianEmailSender.requestGmailAuthorization(appContext)) {
                is EmailSendResult.Sent -> {
                    val cfg = localStore.getHabitLockdownConfig()
                    localStore.saveHabitLockdownConfig(cfg.copy(gmailConnected = true))
                    _statusBanner.value = "Gmail auto-send connected for rotating passcode emails"
                    retryPendingPasscodeEmail()
                }
                is EmailSendResult.NeedsConsent -> {
                    _pendingEmailConsentIntent.value = res.pendingIntent
                    _statusBanner.value = res.message
                }
                is EmailSendResult.Failed -> {
                    _statusBanner.value = res.message
                }
            }
        }
    }

    fun consumePendingEmailConsentIntent() {
        _pendingEmailConsentIntent.value = null
    }

    fun handleGmailConsentCompleted(granted: Boolean) {
        viewModelScope.launch {
            if (granted) {
                val cfg = localStore.getHabitLockdownConfig()
                localStore.saveHabitLockdownConfig(cfg.copy(gmailConnected = true))
                _statusBanner.value = "Gmail auto-send ready"
                retryPendingPasscodeEmail()
            } else {
                _statusBanner.value = "Gmail permission skipped — rotating codes remain available in Parent Cloud Vault"
            }
        }
    }

    fun reportMissedHabitCheckIn(reason: String = "Missed a required habit check-in") {
        viewModelScope.launch {
            val kidId = localStore.getActiveKidId()
            triggerMissedCheckInLockdownForKid(kidId, reason)
        }
    }

    fun resendLockdownPasscodeEmail() {
        viewModelScope.launch {
            val kidId = localStore.getActiveKidId()
            val state = localStore.getKidHabitLockdownState(kidId)
            val lockScope = if (state.isLocked) LockScope.HABIT_LOCKDOWN else rotatingPasscodeState.value.lockScope
            val lockTitle = if (state.isLocked) "Habit Lockdown & App Guard" else "Sleep Lock & App Guard"
            val rotated = rotateAndDeliverPasscode(
                reason = PasscodeRotationReason.MANUAL_ROTATE,
                lockScope = lockScope,
                lockTitle = lockTitle,
                details = "Fresh one-time passcode requested."
            )
            if (state.isLocked) {
                localStore.saveKidHabitLockdownState(
                    kidId,
                    state.copy(
                        passcodeHash = rotated.activeCodeHash,
                        lastEmailSentTo = rotated.lastEmailSentTo,
                        lastEmailStatus = rotated.lastEmailStatus,
                        lastCodeSentMillis = rotated.lastEmailSentMillis
                    )
                )
            }
        }
    }

    fun unlockHabitLockdownWithCode(enteredCode: String): Boolean {
        return verifyHabitLockdownUnlock(enteredCode) is PasscodeVerifyResult.Valid
    }

    fun verifyHabitLockdownUnlock(enteredCode: String): PasscodeVerifyResult {
        val current = rotatingPasscodeState.value
        val result = verifyAndRotateOnAttempt(
            enteredCode = enteredCode,
            current = current,
            reasonOnUnlock = PasscodeRotationReason.POST_UNLOCK_ROTATION,
            nextScopeOnUnlock = LockScope.NONE
        )
        viewModelScope.launch {
            val delivered = handleVerifyOutcome(
                result = result,
                lockTitleOnFailure = "Habit Lockdown & App Guard",
                detailsOnUnlock = "Habit Lockdown unlocked; passcode rotated automatically."
            )
            if (result is PasscodeVerifyResult.Valid) {
                val kidId = localStore.getActiveKidId()
                val msg = if (delivered?.isEmailDeliveredForCurrentCode == true) {
                    "LifeBuddy unlocked — new passcode #${delivered.rotationSequence} emailed to ${maskEmail(delivered.resolvedRecipientEmail)}"
                } else {
                    "LifeBuddy unlocked — rotated to code #${delivered?.rotationSequence ?: result.rotatedState.rotationSequence} (${delivered?.lastEmailStatus ?: "email pending"})"
                }
                clearHabitLockdownForKid(kidId, msg)
                AppGuardOverlayController.dismiss(appContext)
            }
        }
        return result
    }

    fun unlockHabitLockdownFromGuardian() {
        viewModelScope.launch {
            val kidId = localStore.getActiveKidId()
            clearHabitLockdownForKid(kidId, "Habit Lockdown cleared by Guardian")
            AppGuardOverlayController.dismiss(appContext)
            rotateAndDeliverPasscode(
                reason = PasscodeRotationReason.POST_UNLOCK_ROTATION,
                lockScope = LockScope.NONE,
                lockTitle = "Standby Parent Passcode",
                details = "Habit Lockdown cleared by guardian; passcode rotated."
            )
        }
    }

    private suspend fun clearHabitLockdownForKid(kidId: String, banner: String) {
        val today = LifeBuddyRepository.todayDateKey()
        localStore.saveKidHabitLockdownState(
            kidId,
            HabitLockdownState(
                dateKey = today,
                missedCountToday = 0,
                isLocked = false
            )
        )
        AppGuardManager.invalidateCachedSnapshot()
        _statusBanner.value = banner
    }

    private suspend fun triggerMissedCheckInLockdownForKid(kidId: String, reason: String) {
        val today = LifeBuddyRepository.todayDateKey()
        val config = localStore.getHabitLockdownConfig()
        val current = localStore.getKidHabitLockdownState(kidId)
        val (nextState, generatedCode) = evaluateMissedCheckInLockdown(
            config = config,
            current = current,
            todayKey = today,
            reason = reason
        )
        if (generatedCode != null) {
            val rotated = rotateAndDeliverPasscode(
                reason = PasscodeRotationReason.HABIT_LOCKDOWN_START,
                lockScope = LockScope.HABIT_LOCKDOWN,
                lockTitle = "Habit Lockdown & App Guard",
                details = nextState.lockReason
            )
            localStore.saveKidHabitLockdownState(
                kidId,
                nextState.copy(
                    passcodeHash = rotated.activeCodeHash,
                    lastEmailSentTo = rotated.lastEmailSentTo,
                    lastEmailStatus = rotated.lastEmailStatus,
                    lastCodeSentMillis = rotated.lastEmailSentMillis
                )
            )
            AppGuardManager.evaluateActiveSnapshot(appContext, localStore)
            localStore.recordTamperEvent(
                type = TamperEventType.HABIT_LOCKDOWN,
                message = nextState.lockReason
            )
        } else {
            localStore.saveKidHabitLockdownState(kidId, nextState)
            _statusBanner.value = if (config.enabled) {
                "Missed check-in (${nextState.missedCountToday}/${config.clampedThreshold}) — next skip locks device until Parent unlocks!"
            } else {
                "Logged gently — another water break will come later 💧"
            }
        }
    }

    private suspend fun handleVerifyOutcome(
        result: PasscodeVerifyResult,
        lockTitleOnFailure: String,
        detailsOnUnlock: String
    ): RotatingPasscodeState? {
        return when (result) {
            is PasscodeVerifyResult.Valid -> {
                localStore.saveRotatingPasscodeState(result.rotatedState)
                AppGuardManager.invalidateCachedSnapshot()
                deliverSpecificRotatedCode(
                    state = result.rotatedState,
                    code = result.newStandbyCode,
                    lockTitle = "Standby Parent Passcode",
                    details = detailsOnUnlock
                )
            }
            is PasscodeVerifyResult.Invalid -> {
                localStore.saveRotatingPasscodeState(result.updatedState)
                AppGuardManager.invalidateCachedSnapshot()
                result.updatedState
            }
            is PasscodeVerifyResult.Cooldown -> null
            is PasscodeVerifyResult.AutoRotatedAfterFailures -> {
                localStore.saveRotatingPasscodeState(result.rotatedState)
                AppGuardManager.invalidateCachedSnapshot()
                localStore.recordTamperEvent(
                    type = TamperEventType.APP_GUARD_BYPASS_ATTEMPT,
                    message = "5 wrong passcode attempts — rotated code #${result.rotatedState.rotationSequence} for ${maskEmailAddress(result.rotatedState.resolvedRecipientEmail)}"
                )
                deliverSpecificRotatedCode(
                    state = result.rotatedState,
                    code = result.newCode,
                    lockTitle = lockTitleOnFailure,
                    details = "5 failed unlock attempts detected. Passcode rotated automatically."
                )
            }
        }
    }

    private suspend fun rotateAndDeliverPasscode(
        reason: PasscodeRotationReason,
        lockScope: LockScope,
        lockTitle: String,
        details: String
    ): RotatingPasscodeState {
        val current = localStore.getRotatingPasscodeState()
        val configuredEmail = localStore.getHabitLockdownConfig().guardianEmail.trim()
            .takeIf { isValidEmailFormat(it) } ?: current.resolvedRecipientEmail
        val (rotated, newCode) = rotatePasscodeState(
            current = current.copy(recipientEmail = configuredEmail),
            reason = reason,
            lockScope = lockScope,
            nowMillis = System.currentTimeMillis()
        )
        localStore.saveRotatingPasscodeState(rotated)
        AppGuardManager.invalidateCachedSnapshot()
        return deliverSpecificRotatedCode(
            state = rotated,
            code = newCode,
            lockTitle = lockTitle,
            details = details
        )
    }

    private suspend fun deliverSpecificRotatedCode(
        state: RotatingPasscodeState,
        code: String,
        lockTitle: String,
        details: String
    ): RotatingPasscodeState {
        val kidId = localStore.getActiveKidId()
        val childName = familyRegistry.value.kids.firstOrNull { it.id == kidId }?.name
            ?: currentProfileOrDefault().childName

        val vaultSynced = if (!isGuestMode && networkMonitor.isOnlineNow()) {
            repository.upsertGuardianPasscodeVault(
                recipientEmail = state.resolvedRecipientEmail,
                activeCode = code,
                activeCodeHash = state.activeCodeHash,
                rotationSequence = state.rotationSequence,
                reason = state.lastRotationReason,
                lockScope = state.lockScope,
                emailDelivered = false
            ).isSuccess
        } else {
            false
        }

        val baseSnapshot = AppGuardManager.buildEmailSnapshot(appContext, localStore)
        val todayKey = LifeBuddyRepository.todayDateKey()
        val liveLogs = (habitLogsState.value as? UiState.Success)?.data
        val liveSchedules = (schedulesState.value as? UiState.Success)?.data
        val liveRoutines = (routinesState.value as? UiState.Success)?.data
        val livePerms = AppGuardManager.getPermissionStatus(appContext).also {
            _appGuardPermissions.value = it
        }
        val liveMascot = mascotConfig.value
        val liveStreak = streakState.value.currentStreakDays.coerceAtLeast(baseSnapshot.streakDays)
        val liveWaterCompleted = liveLogs?.firstOrNull { it.dateKey == todayKey }
            ?.waterCompletedCount?.toInt()?.coerceAtLeast(0)
            ?: baseSnapshot.waterCompleted
        val liveWaterGoal = liveSchedules?.count {
            it.resolvedType() == ScheduleType.HYDRATION && it.enabled
        }?.coerceAtLeast(3) ?: baseSnapshot.waterGoal
        val enabledLiveRoutines = liveRoutines?.filter { it.enabled }
        val liveRoutinesTotal = enabledLiveRoutines?.size?.coerceAtLeast(1) ?: baseSnapshot.routinesTotal
        val liveRoutinesCompleted = enabledLiveRoutines?.count { it.isCompletedOn(todayKey) }
            ?: baseSnapshot.routinesCompleted
        val emailSnapshot = baseSnapshot.copy(
            activeShieldsCount = livePerms.coreReadyCount,
            overlayReady = livePerms.overlayGranted,
            accessibilityReady = livePerms.accessibilityEnabled && livePerms.accessibilityBoundLive,
            usageAccessReady = livePerms.usageStatsGranted,
            waterCompleted = liveWaterCompleted,
            waterGoal = liveWaterGoal,
            routinesCompleted = liveRoutinesCompleted,
            routinesTotal = liveRoutinesTotal,
            streakDays = liveStreak,
            mascotEmoji = liveMascot.species.emoji,
            mascotName = liveMascot.name.ifBlank { baseSnapshot.mascotName }
        )

        val emailResult = if (isValidEmailFormat(state.resolvedRecipientEmail)) {
            GuardianEmailSender.sendRotatingPasscodeEmail(
                context = appContext,
                recipientEmail = state.resolvedRecipientEmail,
                childName = childName,
                passcode = code,
                reason = details,
                lockTitle = lockTitle,
                rotationSequence = state.rotationSequence,
                snapshot = emailSnapshot
            )
        } else {
            EmailSendResult.Failed("Invalid parent email")
        }

        val finalized = when (emailResult) {
            is EmailSendResult.Sent -> {
                if (!isGuestMode && networkMonitor.isOnlineNow()) {
                    runCatching {
                        repository.upsertGuardianPasscodeVault(
                            recipientEmail = state.resolvedRecipientEmail,
                            activeCode = code,
                            activeCodeHash = state.activeCodeHash,
                            rotationSequence = state.rotationSequence,
                            reason = state.lastRotationReason,
                            lockScope = state.lockScope,
                            emailDelivered = true
                        )
                    }
                }
                localStore.recordTamperEvent(
                    type = TamperEventType.EMAIL_PASSCODE_SENT,
                    message = "Passcode #${state.rotationSequence} emailed via ${emailResult.viaChannel} to ${maskEmail(emailResult.recipientEmail)}"
                )
                state.copy(
                    lastEmailSentTo = emailResult.recipientEmail,
                    lastEmailStatus = "One-time code #${state.rotationSequence} emailed via ${emailResult.viaChannel} to ${maskEmail(emailResult.recipientEmail)}",
                    lastEmailSentMillis = System.currentTimeMillis(),
                    pendingEmailDelivery = false,
                    pendingEmailCode = "",
                    vaultCodeSynced = vaultSynced
                )
            }
            is EmailSendResult.NeedsConsent -> {
                _pendingEmailConsentIntent.value = emailResult.pendingIntent
                state.copy(
                    lastEmailSentTo = state.resolvedRecipientEmail,
                    lastEmailStatus = emailResult.message,
                    pendingEmailDelivery = true,
                    vaultCodeSynced = vaultSynced
                )
            }
            is EmailSendResult.Failed -> state.copy(
                lastEmailSentTo = state.resolvedRecipientEmail,
                lastEmailStatus = emailResult.message,
                pendingEmailDelivery = true,
                vaultCodeSynced = vaultSynced
            )
        }
        localStore.saveRotatingPasscodeState(finalized)
        if (habitLockdownState.value.isLocked) {
            localStore.saveKidHabitLockdownState(
                kidId,
                habitLockdownState.value.copy(
                    passcodeHash = finalized.activeCodeHash,
                    lastEmailSentTo = finalized.lastEmailSentTo,
                    lastEmailStatus = finalized.lastEmailStatus,
                    lastCodeSentMillis = finalized.lastEmailSentMillis
                )
            )
        }
        return finalized
    }

    private suspend fun retryPendingPasscodeEmail() {
        if (isRetryingPendingPasscodeEmail) return
        isRetryingPendingPasscodeEmail = true
        try {
            val cur = localStore.getRotatingPasscodeState()
            if (cur.pendingEmailDelivery && cur.pendingEmailCode.length == 6 && networkMonitor.isOnlineNow()) {
                deliverSpecificRotatedCode(
                    state = cur,
                    code = cur.pendingEmailCode,
                    lockTitle = if (cur.lockScope == LockScope.NONE) "Standby Parent Passcode" else cur.lockScope.label,
                    details = "Delivered automatically after reconnecting (${cur.lastRotationReason.label})."
                )
            }
        } finally {
            isRetryingPendingPasscodeEmail = false
        }
    }

    private suspend fun evaluateStreakRolloverForKid(kidId: String) {
        val today = LifeBuddyRepository.todayDateKey()
        val yesterday = yesterdayDateKey()
        val logs = localStore.kidHabitLogsFlow(kidId, currentUserId).first()
        val schedules = localStore.kidSchedulesFlow(kidId, currentUserId).first()
        val waterTarget = schedules.count { it.resolvedType() == ScheduleType.HYDRATION && it.enabled }.coerceAtLeast(3)
        val current = localStore.kidStreakStateFlow(kidId).first()
        val rolled = evaluateStrictDailyStreakRollover(
            state = current,
            logs = logs,
            todayKey = today,
            yesterdayKey = yesterday,
            waterTarget = waterTarget
        )
        if (rolled != current) {
            localStore.saveKidStreakState(kidId, rolled)
            if (rolled.autoProtectedDateKey == yesterday && rolled.autoProtectedDateKey != current.autoProtectedDateKey) {
                _statusBanner.value = "🛡️ Freeze Shield protected your ${rolled.currentStreakDays}-day streak!"
            } else if (rolled.currentStreakDays == 0 && current.currentStreakDays > 0) {
                _statusBanner.value = "💪 Yesterday missed 55+ health points — let's build a stronger streak starting today!"
            }
        }
    }

    private suspend fun markStreakGoalMetForKid(kidId: String) {
        val today = LifeBuddyRepository.todayDateKey()
        val current = localStore.kidStreakStateFlow(kidId).first()
        val updated = recordStreakGoalMet(current, today)
        if (updated != current) {
            localStore.saveKidStreakState(kidId, updated)
        }
    }

    private suspend fun refreshDailyQuestsForKid(
        kidId: String,
        waterDelta: Int = 0,
        movementDelta: Int = 0,
        explicitRoutinesDone: Int? = null,
        explicitSleepItems: Int? = null
    ) {
        val today = LifeBuddyRepository.todayDateKey()
        val quests = localStore.kidDailyQuestsFlow(kidId).first()
        val logs = localStore.kidHabitLogsFlow(kidId, currentUserId).first()
        val todayLog = logs.firstOrNull { it.dateKey == today } ?: DailyHabitLog(dateKey = today)
        val routinesDone = explicitRoutinesDone ?: localStore.kidRoutinesFlow(kidId, currentUserId).first()
            .count { it.enabled && it.isCompletedOn(today) }
        val screenResets = localStore.kidScreenTimeFlow(kidId).first().resetsEarnedToday
        val mergedLog = todayLog.copy(
            waterCompletedCount = maxOf(todayLog.waterCompletedCount, todayLog.waterCompletedCount + waterDelta.coerceAtLeast(0)),
            movementCount = maxOf(todayLog.movementCount, todayLog.movementCount + movementDelta.coerceAtLeast(0)),
            sleepChecklistIds = if (explicitSleepItems != null) {
                List(explicitSleepItems) { "prep_$it" }
            } else {
                todayLog.sleepChecklistIds
            }
        )
        val synced = syncDailyQuestsProgress(
            quests = quests,
            todayLog = mergedLog,
            routinesDoneToday = routinesDone,
            screenResetsToday = screenResets
        )
        if (synced != quests) {
            localStore.saveKidDailyQuests(kidId, synced)
        }
    }

    private fun yesterdayDateKey(): String {
        val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }

    private fun maskEmail(email: String): String {
        val trimmed = email.trim()
        val at = trimmed.indexOf('@')
        if (at <= 1) return trimmed
        val prefix = trimmed.substring(0, 2)
        val domain = trimmed.substring(at)
        return "$prefix***$domain"
    }

    private suspend fun updateLocalTodayLog(
        bedMin: Int,
        wakeMin: Int,
        transform: (DailyHabitLog) -> DailyHabitLog
    ) {
        val today = LifeBuddyRepository.todayDateKey()
        val kidId = localStore.getActiveKidId()
        val targetUid = if (isGuestMode) LocalPreferencesStore.GUEST_UID else currentUserId
        val useKidOnly = isGuestMode || kidId != DEFAULT_KID_ID
        val current = if (useKidOnly) {
            localStore.kidHabitLogsFlow(kidId, targetUid).first().toMutableList()
        } else {
            localStore.getCachedHabitLogs(targetUid).toMutableList()
        }
        val idx = current.indexOfFirst { it.dateKey == today }
        val base = if (idx >= 0) {
            current[idx]
        } else {
            DailyHabitLog(
                id = today,
                userId = targetUid,
                dateKey = today,
                plannedBedtimeMinutes = bedMin.toLong(),
                plannedWakeMinutes = wakeMin.toLong()
            )
        }
        val updated = transform(base)
        if (idx >= 0) current[idx] = updated else current.add(0, updated)
        if (useKidOnly) {
            localStore.saveKidHabitLogs(kidId, current)
        } else {
            localStore.saveCachedHabitLogs(current)
            localStore.saveKidHabitLogs(DEFAULT_KID_ID, current)
        }
    }

    fun refreshLocalPhotos() {
        viewModelScope.launch {
            val approved = localStore.approvedPhotoIdsFlow
            approved.collect { ids ->
                _localPhotos.value = photoManager.listLocalPhotos(ids)
                return@collect
            }
        }
    }

    fun reloadPhotosSnapshot() {
        viewModelScope.launch {
            val approved = emptySet<String>()
            _localPhotos.value = photoManager.listLocalPhotos(approved)
            localStore.approvedPhotoIdsFlow.collect { ids ->
                _localPhotos.value = photoManager.listLocalPhotos(ids)
            }
        }
    }

    fun approvePhoto(photo: CheckInPhotoRecord) {
        viewModelScope.launch {
            val autoDelete = currentProfileOrDefault().autoDeleteApprovedPhotos
            if (autoDelete) {
                photoManager.deletePhoto(photo.filePath)
                _statusBanner.value = "Photo reviewed and automatically deleted for privacy 🔒"
            } else {
                localStore.markPhotoApproved(photo.id)
                _statusBanner.value = "Photo marked as reviewed ✅"
            }
            _localPhotos.value = _localPhotos.value.filterNot { it.id == photo.id && autoDelete }
                .map { if (it.id == photo.id) it.copy(approved = true) else it }
        }
    }

    fun deletePhoto(photo: CheckInPhotoRecord) {
        viewModelScope.launch {
            photoManager.deletePhoto(photo.filePath)
            _localPhotos.value = _localPhotos.value.filterNot { it.id == photo.id }
            _statusBanner.value = "Photo deleted from device 🗑️"
        }
    }

    fun deleteAllLocalPhotos() {
        viewModelScope.launch {
            val count = photoManager.deleteAllPhotos()
            localStore.clearApprovedPhotoIds()
            _localPhotos.value = emptyList()
            _statusBanner.value = "Deleted $count local photo(s)"
        }
    }

    fun refreshSystemHealth(schedules: List<ScheduleItem>? = null) {
        viewModelScope.launch {
            val activeList = schedules ?: (schedulesState.value as? UiState.Success)?.data ?: emptyList()
            val next = AlarmScheduler.findNextAlarm(activeList)
            val telemetry = localStore.getSnapshotTelemetry()
            val ignoringBattery = AndroidCompat.isIgnoringBatteryOptimizations(appContext)
            _systemHealth.value = SystemHealthSnapshot(
                notificationsGranted = NotificationHelper.hasNotificationPermission(appContext),
                exactAlarmAllowed = alarmScheduler.canScheduleExactAlarms(),
                batteryOptimizationIgnored = ignoringBattery,
                activeSchedulesCount = activeList.count { it.enabled },
                nextAlarmLabel = next?.first?.label,
                nextAlarmTimeMillis = next?.second,
                lastNotificationMillis = telemetry.first,
                lastBootRecoveryMillis = telemetry.second,
                lastRecoveryReason = telemetry.third
            )
        }
    }

    fun buildBackupJson(): String {
        val profile = currentProfileOrDefault()
        val schedules = (schedulesState.value as? UiState.Success)?.data ?: emptyList()
        val routines = (routinesState.value as? UiState.Success)?.data ?: emptyList()
        val badges = (achievementsState.value as? UiState.Success)?.data ?: emptyList()
        val logs = (habitLogsState.value as? UiState.Success)?.data ?: emptyList()
        val nowMillis = System.currentTimeMillis()
        viewModelScope.launch {
            localStore.setLastBackupExportMillis(nowMillis)
        }
        return FamilyBackupCodec.encode(
            profile = profile,
            schedules = schedules,
            routines = routines,
            achievements = badges,
            habitLogs = logs,
            screenTime = screenTimeState.value,
            liteModeOverrideRaw = liteModeOverride.value.name,
            reducedMotionEnabled = reducedMotionEnabled.value,
            exportedAtMillis = nowMillis
        )
    }

    fun restoreBackupPreview(preview: FamilyBackupPreview) {
        viewModelScope.launch {
            try {
                val payload = preview.payload
                val current = currentProfileOrDefault()
                payload.profilePatch?.let { patch ->
                    val updatedProfile = current.copy(
                        childName = patch.childName ?: current.childName,
                        ageGroup = patch.ageGroup ?: current.ageGroup,
                        avatarEmoji = patch.avatarEmoji ?: current.avatarEmoji,
                        dashboardTitle = patch.dashboardTitle ?: current.dashboardTitle,
                        greetingText = patch.greetingText ?: current.greetingText,
                        themeId = patch.themeId ?: current.themeId,
                        themeMode = patch.themeMode ?: current.themeMode,
                        fontScaleLevel = patch.fontScaleLevel ?: current.fontScaleLevel,
                        layoutDensity = patch.layoutDensity ?: current.layoutDensity,
                        cardOrder = patch.cardOrder ?: current.cardOrder,
                        hiddenCards = patch.hiddenCards ?: current.hiddenCards,
                        visibleStats = patch.visibleStats ?: current.visibleStats,
                        allowChildThemeChange = patch.allowChildThemeChange ?: current.allowChildThemeChange,
                        requireWaterPhoto = patch.requireWaterPhoto ?: current.requireWaterPhoto,
                        autoDeleteApprovedPhotos = patch.autoDeleteApprovedPhotos ?: current.autoDeleteApprovedPhotos,
                        weeklyGoalDays = patch.weeklyGoalDays ?: current.weeklyGoalDays,
                        soundEffectsEnabled = patch.soundEffectsEnabled ?: current.soundEffectsEnabled,
                        voiceCheerEnabled = patch.voiceCheerEnabled ?: current.voiceCheerEnabled,
                        positiveMessage = patch.positiveMessage ?: current.positiveMessage,
                        familyRewardText = patch.familyRewardText ?: current.familyRewardText
                    )
                    saveProfile(updatedProfile)
                }

                payload.schedules.forEach { s ->
                    saveSchedule(
                        ScheduleItem(
                            id = s.id,
                            userId = currentUserId,
                            type = s.type,
                            label = s.label,
                            message = s.message,
                            hour = s.hour,
                            minute = s.minute,
                            weekdays = s.weekdays,
                            enabled = s.enabled,
                            snoozeMinutes = s.snoozeMinutes,
                            soundType = s.soundType,
                            vibrate = s.vibrate
                        )
                    )
                }

                payload.routines.forEach { r ->
                    saveRoutineTask(
                        RoutineTask(
                            id = r.id,
                            userId = currentUserId,
                            category = r.category,
                            title = r.title,
                            emoji = r.emoji,
                            reminderHour = r.reminderHour ?: -1L,
                            reminderMinute = r.reminderMinute ?: 0L,
                            sortOrder = r.sortOrder,
                            enabled = r.enabled
                        )
                    )
                }

                payload.achievements.forEach { a ->
                    saveAchievement(
                        AchievementBadge(
                            id = a.id,
                            userId = currentUserId,
                            title = a.title,
                            description = a.description,
                            emoji = a.emoji,
                            targetCount = a.targetDays,
                            metricType = a.metricType,
                            unlocked = a.unlockedAtMillis != null
                        )
                    )
                }

                if (payload.habitLogs.isNotEmpty()) {
                    localStore.mergeRestoredHabitLogs(currentUserId, payload.habitLogs)
                }
                payload.screenTimeLimitMinutes?.let { limit ->
                    localStore.setScreenTimeLimitMinutes(limit)
                }
                payload.liteModeOverrideRaw?.let { raw ->
                    val parsed = LiteModeOverride.fromRaw(raw)
                    PerformanceRuntime.applyLiteModeOverride(parsed)
                    localStore.setLiteModeOverride(parsed)
                }
                payload.reducedMotionEnabled?.let { reduced ->
                    localStore.setReducedMotionEnabled(reduced)
                }
                refreshSystemHealth()
                _statusBanner.value = "Family backup restored and alarms rescheduled ✅"
            } catch (e: Exception) {
                _statusBanner.value = "Could not restore backup: ${e.localizedMessage ?: "unknown error"}"
            }
        }
    }

    fun importBackupJson(jsonText: String) {
        viewModelScope.launch {
            try {
                val root = JSONObject(jsonText)
                val current = currentProfileOrDefault()
                val pObj = root.optJSONObject("profile")
                if (pObj != null) {
                    val cardOrder = pObj.optJSONArray("cardOrder")?.let { arr ->
                        List(arr.length()) { arr.getString(it) }
                    } ?: current.cardOrder
                    val hiddenCards = pObj.optJSONArray("hiddenCards")?.let { arr ->
                        List(arr.length()) { arr.getString(it) }
                    } ?: current.hiddenCards
                    val visibleStats = pObj.optJSONArray("visibleStats")?.let { arr ->
                        List(arr.length()) { arr.getString(it) }
                    } ?: current.visibleStats

                    val updatedProfile = current.copy(
                        childName = pObj.optString("childName", current.childName),
                        ageGroup = pObj.optString("ageGroup", current.ageGroup),
                        avatarEmoji = pObj.optString("avatarEmoji", current.avatarEmoji),
                        dashboardTitle = pObj.optString("dashboardTitle", current.dashboardTitle),
                        greetingText = pObj.optString("greetingText", current.greetingText),
                        themeId = pObj.optString("themeId", current.themeId),
                        themeMode = pObj.optString("themeMode", current.themeMode),
                        fontScaleLevel = pObj.optString("fontScaleLevel", current.fontScaleLevel),
                        layoutDensity = pObj.optString("layoutDensity", current.layoutDensity),
                        cardOrder = cardOrder,
                        hiddenCards = hiddenCards,
                        visibleStats = visibleStats,
                        allowChildThemeChange = pObj.optBoolean("allowChildThemeChange", current.allowChildThemeChange),
                        requireWaterPhoto = pObj.optBoolean("requireWaterPhoto", current.requireWaterPhoto),
                        autoDeleteApprovedPhotos = pObj.optBoolean("autoDeleteApprovedPhotos", current.autoDeleteApprovedPhotos),
                        weeklyGoalDays = pObj.optLong("weeklyGoalDays", current.weeklyGoalDays),
                        soundEffectsEnabled = pObj.optBoolean("soundEffectsEnabled", current.soundEffectsEnabled),
                        positiveMessage = pObj.optString("positiveMessage", current.positiveMessage),
                        familyRewardText = pObj.optString("familyRewardText", current.familyRewardText)
                    )
                    repository.updateUserProfile(updatedProfile)
                }

                val schedArr = root.optJSONArray("schedules")
                if (schedArr != null) {
                    for (i in 0 until schedArr.length()) {
                        val s = schedArr.getJSONObject(i)
                        val daysArr = s.optJSONArray("weekdays")
                        val days = if (daysArr != null) {
                            List(daysArr.length()) { daysArr.getLong(it) }
                        } else {
                            listOf(1L, 2L, 3L, 4L, 5L, 6L, 7L)
                        }
                        if (isGuestMode) {
                            saveSchedule(
                                ScheduleItem(
                                    id = s.optString("id", "imp_${System.currentTimeMillis()}_$i"),
                                    userId = currentUserId,
                                    type = s.optString("type", ScheduleType.HYDRATION.name),
                                    label = s.optString("label", "Reminder"),
                                    message = s.optString("message", ""),
                                    hour = s.optLong("hour", 10L),
                                    minute = s.optLong("minute", 0L),
                                    weekdays = days,
                                    enabled = s.optBoolean("enabled", true),
                                    snoozeMinutes = s.optLong("snoozeMinutes", 10L),
                                    soundType = s.optString("soundType", SoundType.GENTLE_CHIME.name),
                                    vibrate = s.optBoolean("vibrate", true)
                                )
                            )
                        } else {
                            repository.upsertSchedule(
                                ScheduleItem(
                                    id = s.optString("id", "imp_${System.currentTimeMillis()}_$i"),
                                    userId = currentUserId,
                                    type = s.optString("type", ScheduleType.HYDRATION.name),
                                    label = s.optString("label", "Reminder"),
                                    message = s.optString("message", ""),
                                    hour = s.optLong("hour", 10L),
                                    minute = s.optLong("minute", 0L),
                                    weekdays = days,
                                    enabled = s.optBoolean("enabled", true),
                                    snoozeMinutes = s.optLong("snoozeMinutes", 10L),
                                    soundType = s.optString("soundType", SoundType.GENTLE_CHIME.name),
                                    vibrate = s.optBoolean("vibrate", true)
                                )
                            )
                        }
                    }
                }
                _statusBanner.value = "Settings imported and alarms rescheduled ✅"
            } catch (e: Exception) {
                _statusBanner.value = "Invalid backup JSON: ${e.localizedMessage}"
            }
        }
    }

    fun resetCategory(category: String) {
        viewModelScope.launch {
            val current = currentProfileOrDefault()
            val defaults = LocalPreferencesStore.defaultProfile(currentUserId, current.childName)
            when (category) {
                "THEME" -> saveProfile(
                    current.copy(
                        themeId = defaults.themeId,
                        themeMode = defaults.themeMode,
                        fontScaleLevel = defaults.fontScaleLevel,
                        layoutDensity = defaults.layoutDensity
                    )
                )
                "DASHBOARD" -> saveProfile(
                    current.copy(
                        dashboardTitle = defaults.dashboardTitle,
                        greetingText = defaults.greetingText,
                        cardOrder = defaults.cardOrder,
                        hiddenCards = emptyList(),
                        visibleStats = defaults.visibleStats
                    )
                )
                "SCHEDULES" -> {
                    val defaultList = LocalPreferencesStore.defaultSchedules(currentUserId)
                    if (isGuestMode) {
                        localStore.saveGuestSchedules(defaultList)
                        alarmScheduler.rescheduleAll(defaultList)
                    } else {
                        val existing = (schedulesState.value as? UiState.Success)?.data ?: emptyList()
                        existing.forEach {
                            alarmScheduler.cancelSchedule(it.id)
                            repository.deleteSchedule(it.id)
                        }
                        defaultList.forEach {
                            repository.upsertSchedule(it)
                        }
                    }
                    _statusBanner.value = "Schedules reset to defaults ⏰"
                }
                "ALL" -> {
                    val existing = (schedulesState.value as? UiState.Success)?.data ?: emptyList()
                    existing.forEach { alarmScheduler.cancelSchedule(it.id) }
                    if (isGuestMode) {
                        localStore.saveGuestProfile(defaults)
                        val defSched = LocalPreferencesStore.defaultSchedules(currentUserId)
                        localStore.saveGuestSchedules(defSched)
                        localStore.saveGuestRoutines(LocalPreferencesStore.defaultRoutines(currentUserId))
                        localStore.saveGuestAchievements(LocalPreferencesStore.defaultAchievements(currentUserId))
                        alarmScheduler.rescheduleAll(defSched)
                    } else {
                        repository.resetAllDefaults(displayName)
                    }
                    _statusBanner.value = "All LifeBuddy settings restored to defaults 🌿"
                }
            }
        }
    }

    fun deleteAllData(onComplete: () -> Unit) {
        viewModelScope.launch {
            val existing = (schedulesState.value as? UiState.Success)?.data ?: emptyList()
            existing.forEach { alarmScheduler.cancelSchedule(it.id) }
            photoManager.deleteAllPhotos()
            runCatching {
                java.io.File(appContext.filesDir, "storybooks").deleteRecursively()
                java.io.File(appContext.filesDir, "storybook_pdfs").deleteRecursively()
            }
            localStore.clearAllLocalTelemetry()
            if (!isGuestMode) {
                repository.deleteAllUserData()
            }
            _statusBanner.value = "All local & cloud data deleted"
            onComplete()
        }
    }

    private fun evaluateBadges() {
        viewModelScope.launch {
            val kidId = localStore.getActiveKidId()
            val logs = (habitLogsState.value as? UiState.Success)?.data ?: return@launch
            val badges = (achievementsState.value as? UiState.Success)?.data ?: return@launch
            val bond = localStore.kidMascotBondFlow(kidId).first()
            val totalWater = logs.sumOf { it.waterCompletedCount }
            val totalMove = logs.sumOf { it.movementCount }
            val totalSleep = logs.count { it.bedtimeRoutineDone }.toLong()
            val activeDays = logs.count { it.waterCompletedCount > 0 || it.morningRoutineDone || it.bedtimeRoutineDone }.toLong()
            val bondLevel = bond.bondLevel.toLong()
            val storiesRead = bond.storiesReadCount.toLong()

            badges.forEach { badge ->
                val metric = badge.resolvedMetric()
                val metricValue = when (metric) {
                    MetricType.WATER -> totalWater
                    MetricType.MOVEMENT -> totalMove
                    MetricType.SLEEP -> totalSleep
                    MetricType.STREAK -> activeDays
                    MetricType.BOND -> bondLevel
                    MetricType.STORIES -> storiesRead
                }
                if (!badge.unlocked && metricValue >= badge.targetCount) {
                    val unlockedBadge = badge.copy(unlocked = true)
                    val isFirestoreAllowedMetric = metric == MetricType.WATER ||
                        metric == MetricType.MOVEMENT ||
                        metric == MetricType.SLEEP ||
                        metric == MetricType.STREAK

                    if (isGuestMode || kidId != DEFAULT_KID_ID || !isFirestoreAllowedMetric) {
                        val currentList = if (isGuestMode || kidId != DEFAULT_KID_ID) {
                            localStore.kidAchievementsFlow(kidId, currentUserId).first()
                        } else {
                            localStore.getCachedAchievements(currentUserId)
                        }
                        val updated = currentList.map {
                            if (it.id == badge.id) unlockedBadge else it
                        }
                        if (isGuestMode || kidId != DEFAULT_KID_ID) {
                            localStore.saveKidAchievements(kidId, updated)
                        } else {
                            localStore.saveCachedAchievements(updated)
                        }
                    } else if (!networkMonitor.isOnlineNow()) {
                        val updated = localStore.getCachedAchievements(currentUserId).map {
                            if (it.id == badge.id) unlockedBadge else it
                        }
                        localStore.saveCachedAchievements(updated)
                        viewModelScope.launch { runCatching { repository.upsertAchievement(unlockedBadge) } }
                    } else {
                        repository.upsertAchievement(unlockedBadge)
                    }
                }
            }
        }
    }

    private fun unwrapFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    private companion object {
        const val TAG = "LifeBuddyViewModel"
    }
}
