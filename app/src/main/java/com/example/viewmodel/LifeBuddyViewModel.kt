package com.example.viewmodel

import android.content.Context
import android.os.Build
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.OfflineBuddyIntelligence
import com.example.background.AlarmScheduler
import com.example.background.MaintenanceWorker
import com.example.background.NotificationHelper
import com.example.data.LifeBuddyRepository
import com.example.data.LocalPreferencesStore
import com.example.data.NetworkMonitor
import com.example.data.PhotoPrivacyManager
import com.example.model.AchievementBadge
import com.example.model.CheckInPhotoRecord
import com.example.model.DailyHabitLog
import com.example.model.DailyScreenTimeState
import com.example.model.MAX_DAILY_SCREEN_TIME_MINUTES
import com.example.model.MascotConfig
import com.example.model.RoutineCategory
import com.example.model.RoutineTask
import com.example.model.ScheduleItem
import com.example.model.ScheduleType
import com.example.model.ScreenResetActivity
import com.example.model.SleepLockAnchor
import com.example.model.SleepLockConfig
import com.example.model.SoundType
import com.example.model.SystemHealthSnapshot
import com.example.model.UserProfile
import com.example.model.evaluateSleepLockSecure
import com.example.model.evaluateSleepLockWindow
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
    val isGuestMode: Boolean = false
) : ViewModel() {

    private val networkMonitor = NetworkMonitor(appContext)
    val isOnline: StateFlow<Boolean> = networkMonitor.isOnlineFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), networkMonitor.isOnlineNow())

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

    val screenTimeState: StateFlow<DailyScreenTimeState> = localStore.screenTimeFlow
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000L),
            DailyScreenTimeState(
                dateKey = LifeBuddyRepository.todayDateKey(),
                usedMinutes = 0,
                dailyLimitMinutes = MAX_DAILY_SCREEN_TIME_MINUTES
            )
        )

    val mascotConfig: StateFlow<MascotConfig> = localStore.mascotConfigFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), MascotConfig())

    val sleepLockConfig: StateFlow<SleepLockConfig> = localStore.sleepLockConfigFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), SleepLockConfig())

    val sleepLockAnchor: StateFlow<SleepLockAnchor> = localStore.sleepLockAnchorFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), SleepLockAnchor())

    @OptIn(ExperimentalCoroutinesApi::class)
    val profileState: StateFlow<UiState<UserProfile>> = if (isGuestMode) {
        localStore.guestProfileFlow
            .map<UserProfile, UiState<UserProfile>> { UiState.Success(it) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)
    } else {
        isOnline.flatMapLatest { online ->
            if (!online) {
                localStore.cachedProfileFlow(currentUserId, displayName ?: "Buddy")
                    .map<UserProfile, UiState<UserProfile>> { UiState.Success(it) }
            } else {
                repository.observeUserProfile(currentUserId)
                    .map<UserProfile?, UiState<UserProfile>> { profile ->
                        val resolved = profile ?: LocalPreferencesStore.defaultProfile(currentUserId, displayName ?: "Buddy")
                        viewModelScope.launch { localStore.saveCachedProfile(resolved) }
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
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val schedulesState: StateFlow<UiState<List<ScheduleItem>>> = if (isGuestMode) {
        localStore.guestSchedulesFlow
            .map<List<ScheduleItem>, UiState<List<ScheduleItem>>> { list ->
                viewModelScope.launch {
                    alarmScheduler.rescheduleAll(list)
                    refreshSystemHealth(list)
                }
                UiState.Success(list)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)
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
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val routinesState: StateFlow<UiState<List<RoutineTask>>> = if (isGuestMode) {
        localStore.guestRoutinesFlow
            .map<List<RoutineTask>, UiState<List<RoutineTask>>> { UiState.Success(it) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)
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
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val habitLogsState: StateFlow<UiState<List<DailyHabitLog>>> = if (isGuestMode) {
        localStore.guestHabitLogsFlow
            .map<List<DailyHabitLog>, UiState<List<DailyHabitLog>>> { UiState.Success(it) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)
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
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val achievementsState: StateFlow<UiState<List<AchievementBadge>>> = if (isGuestMode) {
        localStore.guestAchievementsFlow
            .map<List<AchievementBadge>, UiState<List<AchievementBadge>>> { UiState.Success(it) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)
    } else {
        isOnline.flatMapLatest { online ->
            if (!online) {
                localStore.cachedAchievementsFlow(currentUserId)
                    .map<List<AchievementBadge>, UiState<List<AchievementBadge>>> { UiState.Success(it) }
            } else {
                repository.observeAchievements(currentUserId)
                    .map<List<AchievementBadge>, UiState<List<AchievementBadge>>> { badges ->
                        viewModelScope.launch { localStore.saveCachedAchievements(badges) }
                        UiState.Success(badges)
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
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)
    }

    init {
        viewModelScope.launch {
            NotificationHelper.ensureChannels(appContext)
            MaintenanceWorker.enqueuePeriodic(appContext)
            localStore.setLastSyncedUid(currentUserId)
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
    }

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
            if (isGuestMode) {
                localStore.saveGuestProfile(updated)
                _previewProfile.value = null
                if (showToast) _statusBanner.value = "Settings saved on device ✨"
            } else if (!networkMonitor.isOnlineNow()) {
                localStore.saveCachedProfile(updated)
                _previewProfile.value = null
                if (showToast) _statusBanner.value = "Settings saved offline (syncs when online) ✈️"
                viewModelScope.launch { runCatching { repository.updateUserProfile(updated) } }
            } else {
                val res = repository.updateUserProfile(updated)
                if (res.isSuccess) {
                    _previewProfile.value = null
                    localStore.saveCachedProfile(updated)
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
            if (isGuestMode) {
                val current = localStore.guestSchedulesFlow.first().toMutableList()
                val idx = current.indexOfFirst { it.id == item.id }
                if (idx >= 0) current[idx] = item else current.add(item)
                val sorted = current.sortedWith(compareBy({ it.hourInt() }, { it.minuteInt() }))
                localStore.saveGuestSchedules(sorted)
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
            if (isGuestMode) {
                val updated = localStore.guestSchedulesFlow.first().filterNot { it.id == scheduleId }
                localStore.saveGuestSchedules(updated)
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

    fun completeWaterCheckIn(missed: Boolean = false) {
        viewModelScope.launch {
            val schedules = (schedulesState.value as? UiState.Success)?.data ?: emptyList()
            val bedtime = schedules.firstOrNull { it.resolvedType() == ScheduleType.BEDTIME }
            val alarm = schedules.firstOrNull { it.resolvedType() == ScheduleType.ALARM }
            val bedMin = (bedtime?.hourInt() ?: 23) * 60 + (bedtime?.minuteInt() ?: 0)
            val wakeMin = (alarm?.hourInt() ?: 6) * 60 + (alarm?.minuteInt() ?: 0)

            val ok = if (isGuestMode || !networkMonitor.isOnlineNow()) {
                updateLocalTodayLog(bedMin, wakeMin) { log ->
                    if (missed) {
                        log.copy(waterMissedCount = log.waterMissedCount + 1L)
                    } else {
                        log.copy(waterCompletedCount = log.waterCompletedCount + 1L)
                    }
                }
                if (!isGuestMode) {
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
                _statusBanner.value = if (missed) {
                    "Logged gently — another water break will come later 💧"
                } else {
                    "Awesome! Water check-in complete 💧✨"
                }
                evaluateBadges()
            }
        }
    }

    fun completeMovementBreak() {
        viewModelScope.launch {
            val schedules = (schedulesState.value as? UiState.Success)?.data ?: emptyList()
            val bedtime = schedules.firstOrNull { it.resolvedType() == ScheduleType.BEDTIME }
            val alarm = schedules.firstOrNull { it.resolvedType() == ScheduleType.ALARM }
            val bedMin = (bedtime?.hourInt() ?: 23) * 60 + (bedtime?.minuteInt() ?: 0)
            val wakeMin = (alarm?.hourInt() ?: 6) * 60 + (alarm?.minuteInt() ?: 0)

            val ok = if (isGuestMode || !networkMonitor.isOnlineNow()) {
                updateLocalTodayLog(bedMin, wakeMin) { log ->
                    log.copy(movementCount = log.movementCount + 1L)
                }
                if (!isGuestMode) {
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
                _statusBanner.value = "Great movement break! Your body thanks you 🏃✨"
                evaluateBadges()
            }
        }
    }

    fun toggleRoutineTask(task: RoutineTask, allRoutines: List<RoutineTask>) {
        val today = LifeBuddyRepository.todayDateKey()
        val updatedCompletedDate = if (task.isCompletedOn(today)) "" else today
        val updatedTask = task.copy(completedDateKey = updatedCompletedDate)
        viewModelScope.launch {
            val refreshed = allRoutines.map { if (it.id == task.id) updatedTask else it }
            val morningTasks = refreshed.filter { it.enabled && it.resolvedCategory() == RoutineCategory.MORNING }
            val bedtimeTasks = refreshed.filter { it.enabled && it.resolvedCategory() == RoutineCategory.BEDTIME }
            val morningDone = morningTasks.isNotEmpty() && morningTasks.all { it.isCompletedOn(today) }
            val bedtimeDone = bedtimeTasks.isNotEmpty() && bedtimeTasks.all { it.isCompletedOn(today) }

            if (isGuestMode) {
                localStore.saveGuestRoutines(refreshed)
                updateLocalTodayLog(23 * 60, 6 * 60) { log ->
                    log.copy(morningRoutineDone = morningDone, bedtimeRoutineDone = bedtimeDone)
                }
                evaluateBadges()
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
            } else {
                val res = repository.upsertRoutine(updatedTask)
                if (res.isSuccess) {
                    repository.updateTodayRoutineStatus(morningDone = morningDone, bedtimeDone = bedtimeDone)
                    evaluateBadges()
                } else {
                    _statusBanner.value = res.exceptionOrNull()?.message ?: "Could not update task"
                }
            }
        }
    }

    fun saveRoutineTask(task: RoutineTask) {
        viewModelScope.launch {
            if (isGuestMode) {
                val current = localStore.guestRoutinesFlow.first().toMutableList()
                val idx = current.indexOfFirst { it.id == task.id }
                if (idx >= 0) current[idx] = task else current.add(task)
                localStore.saveGuestRoutines(current.sortedBy { it.sortOrder })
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
            if (isGuestMode) {
                val updated = localStore.guestRoutinesFlow.first().filterNot { it.id == taskId }
                localStore.saveGuestRoutines(updated)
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
            val schedules = (schedulesState.value as? UiState.Success)?.data ?: emptyList()
            val bedtime = schedules.firstOrNull { it.resolvedType() == ScheduleType.BEDTIME }
            val alarm = schedules.firstOrNull { it.resolvedType() == ScheduleType.ALARM }
            val bedMin = (bedtime?.hourInt() ?: 23) * 60 + (bedtime?.minuteInt() ?: 0)
            val wakeMin = (alarm?.hourInt() ?: 6) * 60 + (alarm?.minuteInt() ?: 0)
            if (isGuestMode || !networkMonitor.isOnlineNow()) {
                updateLocalTodayLog(bedMin, wakeMin) { log ->
                    log.copy(
                        bedtimeRoutineDone = updated.size >= 3,
                        sleepChecklistIds = updated
                    )
                }
                if (!isGuestMode) {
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
        }
    }

    fun saveAchievement(badge: AchievementBadge) {
        viewModelScope.launch {
            if (isGuestMode) {
                val current = localStore.guestAchievementsFlow.first().toMutableList()
                val idx = current.indexOfFirst { it.id == badge.id }
                if (idx >= 0) current[idx] = badge else current.add(badge)
                localStore.saveGuestAchievements(current)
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
            if (isGuestMode) {
                val updated = localStore.guestAchievementsFlow.first().filterNot { it.id == badgeId }
                localStore.saveGuestAchievements(updated)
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
        val schedules = (schedulesState.value as? UiState.Success)?.data ?: emptyList()
        val bedtime = schedules.firstOrNull { it.resolvedType() == ScheduleType.BEDTIME }
        val alarm = schedules.firstOrNull { it.resolvedType() == ScheduleType.ALARM }
        val bedMin = (bedtime?.hourInt() ?: 23) * 60 + (bedtime?.minuteInt() ?: 0)
        val wakeMin = (alarm?.hourInt() ?: 6) * 60 + (alarm?.minuteInt() ?: 0)
        val ok = if (isGuestMode || !networkMonitor.isOnlineNow()) {
            updateLocalTodayLog(bedMin, wakeMin) { log ->
                log.copy(waterCompletedCount = log.waterCompletedCount + 1L)
            }
            if (!isGuestMode) {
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
            }
            onResult(ok)
        }
    }

    fun recordForegroundScreenMinute() {
        viewModelScope.launch {
            localStore.addScreenTimeMinutes(1)
        }
    }

    fun logOutsideScreenMinutes(minutes: Int) {
        viewModelScope.launch {
            localStore.addScreenTimeMinutes(minutes)
            _statusBanner.value = "Added ${minutes}m to today's screen tracker ⏳"
        }
    }

    fun updateScreenTimeLimit(limitMinutes: Int) {
        viewModelScope.launch {
            val clamped = LocalPreferencesStore.clampScreenTimeLimit(limitMinutes)
            localStore.setScreenTimeLimitMinutes(clamped)
            _statusBanner.value = "Daily screen limit set (max 5h) ⏳"
        }
    }

    fun completeTenMinuteActivityReset(activity: ScreenResetActivity) {
        viewModelScope.launch {
            localStore.resetScreenTimeAfterActivity()
            val mascot = mascotConfig.value
            localStore.updateMascotStatusMessage(
                "Woohoo! Awesome 10-minute ${activity.title.lowercase()} break! Your screen time is freshly reset! ${activity.emoji}✨"
            )
            completeMovementBreak()
            _statusBanner.value = "Screen time cleared after 10m ${activity.title}! 🎉"
            Log.d(TAG, "Screen time reset for mascot ${mascot.name}")
        }
    }

    fun saveMascotConfig(config: MascotConfig) {
        viewModelScope.launch {
            localStore.saveMascotConfig(config)
        }
    }

    fun updateMascotStatusMessage(message: String) {
        viewModelScope.launch {
            localStore.updateMascotStatusMessage(message)
        }
    }

    fun applyGeneratedMascotImage(imagePath: String) {
        viewModelScope.launch {
            val current = mascotConfig.value
            localStore.saveMascotConfig(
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
            }
        }
    }

    fun updateSleepLockConfig(updated: SleepLockConfig) {
        viewModelScope.launch {
            val nowWall = System.currentTimeMillis()
            val nowElapsed = SystemClock.elapsedRealtime()
            localStore.saveSleepLockConfig(updated)
            localStore.resetSleepLockAnchor(nowWall, nowElapsed)
            alarmScheduler.rescheduleSleepLock(updated, nowWall)
            if (!updated.enabled) {
                NotificationHelper.cancelSleepLockNotification(appContext)
            }
            _statusBanner.value = if (updated.enabled) {
                "🌙 Sleep Lock set: ${updated.formattedStartTime()} → ${updated.formattedUnlockTime()} (${updated.clampedDurationHours}h)"
            } else {
                "🌙 Night Sleep Lock paused"
            }
        }
    }

    fun unlockSleepLockWithParentPin(enteredPin: String): Boolean {
        if (!verifyGuardianPin(enteredPin)) return false
        viewModelScope.launch {
            val nowWall = System.currentTimeMillis()
            val nowElapsed = SystemClock.elapsedRealtime()
            val config = sleepLockConfig.value
            val wallStatus = evaluateSleepLockWindow(config, nowWall)
            if (wallStatus.isLocked || wallStatus.remainingMillis > 0L || nowWall in wallStatus.activeWindowStartMillis until wallStatus.activeWindowEndMillis) {
                localStore.setSleepLockOverrideUntil(wallStatus.activeWindowEndMillis)
            }
            localStore.resetSleepLockAnchor(nowWall, nowElapsed)
            NotificationHelper.cancelSleepLockNotification(appContext)
            _statusBanner.value = "🔓 Sleep Lock unlocked for tonight by parent"
        }
        return true
    }

    fun rearmSleepLockTonight() {
        viewModelScope.launch {
            val nowWall = System.currentTimeMillis()
            val nowElapsed = SystemClock.elapsedRealtime()
            localStore.clearSleepLockOverride()
            localStore.resetSleepLockAnchor(nowWall, nowElapsed)
            val refreshed = localStore.getSleepLockConfig()
            alarmScheduler.rescheduleSleepLock(refreshed, nowWall)
            _statusBanner.value = "🌙 Night Sleep Lock re-armed"
        }
    }

    fun clearSleepLockNotification() {
        NotificationHelper.cancelSleepLockNotification(appContext)
    }

    private suspend fun updateLocalTodayLog(
        bedMin: Int,
        wakeMin: Int,
        transform: (DailyHabitLog) -> DailyHabitLog
    ) {
        val today = LifeBuddyRepository.todayDateKey()
        val targetUid = if (isGuestMode) LocalPreferencesStore.GUEST_UID else currentUserId
        val current = if (isGuestMode) {
            localStore.guestHabitLogsFlow.first().toMutableList()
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
        if (isGuestMode) {
            localStore.saveGuestHabitLogs(current)
        } else {
            localStore.saveCachedHabitLogs(current)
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
            val pm = appContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
            val ignoringBattery = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && pm != null) {
                pm.isIgnoringBatteryOptimizations(appContext.packageName)
            } else {
                true
            }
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
        return localStore.exportSettingsJson(profile, schedules, routines, badges)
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
            val logs = (habitLogsState.value as? UiState.Success)?.data ?: return@launch
            val badges = (achievementsState.value as? UiState.Success)?.data ?: return@launch
            val totalWater = logs.sumOf { it.waterCompletedCount }
            val totalMove = logs.sumOf { it.movementCount }
            val totalSleep = logs.count { it.bedtimeRoutineDone }.toLong()
            val activeDays = logs.count { it.waterCompletedCount > 0 || it.morningRoutineDone || it.bedtimeRoutineDone }.toLong()

            badges.forEach { badge ->
                val metricValue = when (badge.resolvedMetric().name) {
                    "WATER" -> totalWater
                    "MOVEMENT" -> totalMove
                    "SLEEP" -> totalSleep
                    else -> activeDays
                }
                if (!badge.unlocked && metricValue >= badge.targetCount) {
                    val unlockedBadge = badge.copy(unlocked = true)
                    if (isGuestMode) {
                        val updated = localStore.guestAchievementsFlow.first().map {
                            if (it.id == badge.id) unlockedBadge else it
                        }
                        localStore.saveGuestAchievements(updated)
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
