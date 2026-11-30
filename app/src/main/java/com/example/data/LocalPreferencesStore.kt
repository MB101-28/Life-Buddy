package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ai.WaterClipFingerprint
import com.example.model.AchievementBadge
import com.example.model.AgeGroup
import com.example.model.DailyHabitLog
import com.example.model.DailyScreenTimeState
import com.example.model.DashboardCardId
import com.example.model.FontScaleLevel
import com.example.model.LayoutDensity
import com.example.model.MAX_DAILY_SCREEN_TIME_MINUTES
import com.example.model.MascotAccessory
import com.example.model.MascotConfig
import com.example.model.MascotExpression
import com.example.model.MascotHabitat
import com.example.model.MascotPalette
import com.example.model.MascotSpecies
import com.example.model.MetricType
import com.example.model.RoutineCategory
import com.example.model.RoutineTask
import com.example.model.DEFAULT_SLEEP_LOCK_DURATION_HOURS
import com.example.model.DEFAULT_SLEEP_LOCK_START_HOUR
import com.example.model.DEFAULT_SLEEP_LOCK_START_MINUTE
import com.example.model.ScheduleItem
import com.example.model.ScheduleType
import com.example.model.SleepLockAnchor
import com.example.model.SleepLockConfig
import com.example.model.SoundType
import com.example.model.ThemeId
import com.example.model.ThemeMode
import com.example.model.UserProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest

private val Context.lifeBuddyDataStore by preferencesDataStore(name = "lifebuddy_prefs")

class LocalPreferencesStore(private val context: Context) {

    private object Keys {
        val CACHED_SCHEDULES_JSON = stringPreferencesKey("cached_schedules_json")
        val APPROVED_PHOTO_IDS = stringPreferencesKey("approved_photo_ids")
        val LAST_NOTIFICATION_MILLIS = longPreferencesKey("last_notification_millis")
        val LAST_BOOT_RECOVERY_MILLIS = longPreferencesKey("last_boot_recovery_millis")
        val LAST_RECOVERY_REASON = stringPreferencesKey("last_recovery_reason")
        val LAST_RESCHEDULE_COUNT = intPreferencesKey("last_reschedule_count")
        val ACTIVE_RINGING_SCHEDULE_ID = stringPreferencesKey("active_ringing_schedule_id")
        val LAST_SYNCED_UID = stringPreferencesKey("last_synced_uid")
        val CACHED_PROFILE_JSON = stringPreferencesKey("cached_profile_json")
        val CACHED_ROUTINES_JSON = stringPreferencesKey("cached_routines_json")
        val CACHED_HABIT_LOGS_JSON = stringPreferencesKey("cached_habit_logs_json")
        val CACHED_ACHIEVEMENTS_JSON = stringPreferencesKey("cached_achievements_json")
        val TREE_BUDDY_PENDING = booleanPreferencesKey("tree_buddy_pending")
        val ACTIVE_WATER_PASSCODE = stringPreferencesKey("active_water_passcode")
        val LAST_PASSCODE_UNLOCK_MILLIS = longPreferencesKey("last_passcode_unlock_millis")

        val IS_GUEST_MODE = booleanPreferencesKey("is_guest_mode")
        val GUEST_PROFILE_JSON = stringPreferencesKey("guest_profile_json")
        val GUEST_SCHEDULES_JSON = stringPreferencesKey("guest_schedules_json")
        val GUEST_ROUTINES_JSON = stringPreferencesKey("guest_routines_json")
        val GUEST_HABIT_LOGS_JSON = stringPreferencesKey("guest_habit_logs_json")
        val GUEST_ACHIEVEMENTS_JSON = stringPreferencesKey("guest_achievements_json")

        val SCREEN_TIME_DATE_KEY = stringPreferencesKey("screen_time_date_key")
        val SCREEN_TIME_USED_MINUTES = intPreferencesKey("screen_time_used_minutes")
        val SCREEN_TIME_LIMIT_MINUTES = intPreferencesKey("screen_time_limit_minutes")
        val SCREEN_TIME_RESETS_TODAY = intPreferencesKey("screen_time_resets_today")

        val MASCOT_CONFIG_JSON = stringPreferencesKey("mascot_config_json")
        val WATER_CLIP_FINGERPRINTS_JSON = stringPreferencesKey("water_clip_fingerprints_json")
        val SLEEP_LOCK_CONFIG_JSON = stringPreferencesKey("sleep_lock_config_json")
        val SLEEP_LOCK_ANCHOR_JSON = stringPreferencesKey("sleep_lock_anchor_json")
    }

    val isGuestModeFlow: Flow<Boolean> = context.lifeBuddyDataStore.data.map { prefs ->
        prefs[Keys.IS_GUEST_MODE] ?: false
    }

    val guestProfileFlow: Flow<UserProfile> = context.lifeBuddyDataStore.data.map { prefs ->
        decodeProfileJson(prefs[Keys.GUEST_PROFILE_JSON], GUEST_UID)
            ?: defaultProfile(GUEST_UID, "Buddy")
    }

    val guestSchedulesFlow: Flow<List<ScheduleItem>> = context.lifeBuddyDataStore.data.map { prefs ->
        decodeSchedulesJson(prefs[Keys.GUEST_SCHEDULES_JSON]) ?: defaultSchedules(GUEST_UID)
    }

    val guestRoutinesFlow: Flow<List<RoutineTask>> = context.lifeBuddyDataStore.data.map { prefs ->
        decodeRoutinesJson(prefs[Keys.GUEST_ROUTINES_JSON]) ?: defaultRoutines(GUEST_UID)
    }

    val guestHabitLogsFlow: Flow<List<DailyHabitLog>> = context.lifeBuddyDataStore.data.map { prefs ->
        decodeHabitLogsJson(prefs[Keys.GUEST_HABIT_LOGS_JSON]) ?: listOf(
            DailyHabitLog(
                id = LifeBuddyRepository.todayDateKey(),
                userId = GUEST_UID,
                dateKey = LifeBuddyRepository.todayDateKey()
            )
        )
    }

    val guestAchievementsFlow: Flow<List<AchievementBadge>> = context.lifeBuddyDataStore.data.map { prefs ->
        decodeAchievementsJson(prefs[Keys.GUEST_ACHIEVEMENTS_JSON]) ?: defaultAchievements(GUEST_UID)
    }

    val screenTimeFlow: Flow<DailyScreenTimeState> = context.lifeBuddyDataStore.data.map { prefs ->
        val today = LifeBuddyRepository.todayDateKey()
        val storedDate = prefs[Keys.SCREEN_TIME_DATE_KEY] ?: today
        val limit = clampScreenTimeLimit(prefs[Keys.SCREEN_TIME_LIMIT_MINUTES] ?: MAX_DAILY_SCREEN_TIME_MINUTES)
        if (storedDate != today) {
            DailyScreenTimeState(
                dateKey = today,
                usedMinutes = 0,
                dailyLimitMinutes = limit,
                resetsEarnedToday = 0
            )
        } else {
            DailyScreenTimeState(
                dateKey = today,
                usedMinutes = (prefs[Keys.SCREEN_TIME_USED_MINUTES] ?: 0).coerceAtLeast(0),
                dailyLimitMinutes = limit,
                resetsEarnedToday = (prefs[Keys.SCREEN_TIME_RESETS_TODAY] ?: 0).coerceAtLeast(0)
            )
        }
    }

    val mascotConfigFlow: Flow<MascotConfig> = context.lifeBuddyDataStore.data.map { prefs ->
        decodeMascotConfigJson(prefs[Keys.MASCOT_CONFIG_JSON]) ?: MascotConfig()
    }

    val sleepLockConfigFlow: Flow<SleepLockConfig> = context.lifeBuddyDataStore.data.map { prefs ->
        decodeSleepLockConfigJson(prefs[Keys.SLEEP_LOCK_CONFIG_JSON]) ?: SleepLockConfig()
    }

    val sleepLockAnchorFlow: Flow<SleepLockAnchor> = context.lifeBuddyDataStore.data.map { prefs ->
        decodeSleepLockAnchorJson(prefs[Keys.SLEEP_LOCK_ANCHOR_JSON]) ?: SleepLockAnchor()
    }

    val treeBuddyPendingFlow: Flow<Boolean> = context.lifeBuddyDataStore.data.map { prefs ->
        prefs[Keys.TREE_BUDDY_PENDING] ?: true
    }

    val activeWaterPasscodeFlow: Flow<String?> = context.lifeBuddyDataStore.data.map { prefs ->
        prefs[Keys.ACTIVE_WATER_PASSCODE]
    }

    val approvedPhotoIdsFlow: Flow<Set<String>> = context.lifeBuddyDataStore.data.map { prefs ->
        decodeStringSet(prefs[Keys.APPROVED_PHOTO_IDS])
    }

    val lastNotificationMillisFlow: Flow<Long?> = context.lifeBuddyDataStore.data.map {
        it[Keys.LAST_NOTIFICATION_MILLIS]
    }

    val lastBootRecoveryMillisFlow: Flow<Long?> = context.lifeBuddyDataStore.data.map {
        it[Keys.LAST_BOOT_RECOVERY_MILLIS]
    }

    val lastRecoveryReasonFlow: Flow<String?> = context.lifeBuddyDataStore.data.map {
        it[Keys.LAST_RECOVERY_REASON]
    }

    val activeRingingScheduleIdFlow: Flow<String?> = context.lifeBuddyDataStore.data.map {
        it[Keys.ACTIVE_RINGING_SCHEDULE_ID]
    }

    suspend fun saveCachedSchedules(schedules: List<ScheduleItem>) {
        val arr = JSONArray()
        schedules.forEach { s ->
            arr.put(JSONObject().apply {
                put("id", s.id)
                put("userId", s.userId)
                put("type", s.type)
                put("label", s.label)
                put("message", s.message)
                put("hour", s.hour)
                put("minute", s.minute)
                put("weekdays", JSONArray(s.weekdays))
                put("enabled", s.enabled)
                put("snoozeMinutes", s.snoozeMinutes)
                put("soundType", s.soundType)
                put("vibrate", s.vibrate)
            })
        }
        context.lifeBuddyDataStore.edit { prefs ->
            prefs[Keys.CACHED_SCHEDULES_JSON] = arr.toString()
        }
    }

    suspend fun getCachedSchedules(): List<ScheduleItem> {
        val raw = context.lifeBuddyDataStore.data.first()[Keys.CACHED_SCHEDULES_JSON]
        if (raw.isNullOrBlank()) return defaultSchedules("local")
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val weekdaysArr = obj.optJSONArray("weekdays")
                    val weekdays = buildList {
                        if (weekdaysArr != null) {
                            for (j in 0 until weekdaysArr.length()) {
                                add(weekdaysArr.getLong(j))
                            }
                        }
                    }.ifEmpty { listOf(1L, 2L, 3L, 4L, 5L, 6L, 7L) }
                    add(
                        ScheduleItem(
                            id = obj.optString("id"),
                            userId = obj.optString("userId"),
                            type = obj.optString("type", ScheduleType.HYDRATION.name),
                            label = obj.optString("label", "Reminder"),
                            message = obj.optString("message", ""),
                            hour = obj.optLong("hour", 10L),
                            minute = obj.optLong("minute", 0L),
                            weekdays = weekdays,
                            enabled = obj.optBoolean("enabled", true),
                            snoozeMinutes = obj.optLong("snoozeMinutes", 10L),
                            soundType = obj.optString("soundType", SoundType.GENTLE_CHIME.name),
                            vibrate = obj.optBoolean("vibrate", true)
                        )
                    )
                }
            }
        } catch (_: Exception) {
            defaultSchedules("local")
        }
    }

    suspend fun saveCachedProfile(profile: UserProfile) {
        val json = JSONObject().apply {
            put("childName", profile.childName)
            put("ageGroup", profile.ageGroup)
            put("avatarEmoji", profile.avatarEmoji)
            put("avatarPhotoUri", profile.avatarPhotoUri)
            put("dashboardTitle", profile.dashboardTitle)
            put("greetingText", profile.greetingText)
            put("themeId", profile.themeId)
            put("themeMode", profile.themeMode)
            put("fontScaleLevel", profile.fontScaleLevel)
            put("layoutDensity", profile.layoutDensity)
            put("cardOrder", JSONArray(profile.cardOrder))
            put("hiddenCards", JSONArray(profile.hiddenCards))
            put("visibleStats", JSONArray(profile.visibleStats))
            put("allowChildThemeChange", profile.allowChildThemeChange)
            put("requireWaterPhoto", profile.requireWaterPhoto)
            put("autoDeleteApprovedPhotos", profile.autoDeleteApprovedPhotos)
            put("weeklyGoalDays", profile.weeklyGoalDays)
            put("soundEffectsEnabled", profile.soundEffectsEnabled)
            put("positiveMessage", profile.positiveMessage)
            put("familyRewardText", profile.familyRewardText)
        }
        context.lifeBuddyDataStore.edit {
            it[Keys.CACHED_PROFILE_JSON] = json.toString()
        }
    }

    suspend fun getCachedProfile(uid: String, fallbackName: String = "Buddy"): UserProfile {
        val raw = context.lifeBuddyDataStore.data.first()[Keys.CACHED_PROFILE_JSON]
        return decodeProfileJson(raw, uid) ?: defaultProfile(uid, fallbackName)
    }

    suspend fun saveCachedRoutines(routines: List<RoutineTask>) {
        context.lifeBuddyDataStore.edit { prefs ->
            prefs[Keys.CACHED_ROUTINES_JSON] = encodeRoutinesJson(routines)
        }
    }

    suspend fun getCachedRoutines(uid: String): List<RoutineTask> {
        val raw = context.lifeBuddyDataStore.data.first()[Keys.CACHED_ROUTINES_JSON]
        return decodeRoutinesJson(raw) ?: defaultRoutines(uid)
    }

    suspend fun saveCachedHabitLogs(logs: List<DailyHabitLog>) {
        context.lifeBuddyDataStore.edit { prefs ->
            prefs[Keys.CACHED_HABIT_LOGS_JSON] = encodeHabitLogsJson(logs)
        }
    }

    suspend fun getCachedHabitLogs(uid: String): List<DailyHabitLog> {
        val raw = context.lifeBuddyDataStore.data.first()[Keys.CACHED_HABIT_LOGS_JSON]
        return decodeHabitLogsJson(raw) ?: listOf(
            DailyHabitLog(
                id = LifeBuddyRepository.todayDateKey(),
                userId = uid,
                dateKey = LifeBuddyRepository.todayDateKey()
            )
        )
    }

    suspend fun saveCachedAchievements(badges: List<AchievementBadge>) {
        context.lifeBuddyDataStore.edit { prefs ->
            prefs[Keys.CACHED_ACHIEVEMENTS_JSON] = encodeAchievementsJson(badges)
        }
    }

    suspend fun getCachedAchievements(uid: String): List<AchievementBadge> {
        val raw = context.lifeBuddyDataStore.data.first()[Keys.CACHED_ACHIEVEMENTS_JSON]
        return decodeAchievementsJson(raw) ?: defaultAchievements(uid)
    }

    fun cachedProfileFlow(uid: String, fallbackName: String = "Buddy"): Flow<UserProfile> =
        context.lifeBuddyDataStore.data.map { prefs ->
            decodeProfileJson(prefs[Keys.CACHED_PROFILE_JSON], uid) ?: defaultProfile(uid, fallbackName)
        }

    val cachedSchedulesFlow: Flow<List<ScheduleItem>> =
        context.lifeBuddyDataStore.data.map { prefs ->
            decodeSchedulesJson(prefs[Keys.CACHED_SCHEDULES_JSON]) ?: defaultSchedules("local")
        }

    fun cachedRoutinesFlow(uid: String): Flow<List<RoutineTask>> =
        context.lifeBuddyDataStore.data.map { prefs ->
            decodeRoutinesJson(prefs[Keys.CACHED_ROUTINES_JSON]) ?: defaultRoutines(uid)
        }

    fun cachedHabitLogsFlow(uid: String): Flow<List<DailyHabitLog>> =
        context.lifeBuddyDataStore.data.map { prefs ->
            decodeHabitLogsJson(prefs[Keys.CACHED_HABIT_LOGS_JSON]) ?: listOf(
                DailyHabitLog(
                    id = LifeBuddyRepository.todayDateKey(),
                    userId = uid,
                    dateKey = LifeBuddyRepository.todayDateKey()
                )
            )
        }

    fun cachedAchievementsFlow(uid: String): Flow<List<AchievementBadge>> =
        context.lifeBuddyDataStore.data.map { prefs ->
            decodeAchievementsJson(prefs[Keys.CACHED_ACHIEVEMENTS_JSON]) ?: defaultAchievements(uid)
        }

    suspend fun recordNotificationFired(scheduleId: String, type: ScheduleType) {
        context.lifeBuddyDataStore.edit { prefs ->
            prefs[Keys.LAST_NOTIFICATION_MILLIS] = System.currentTimeMillis()
            if (type == ScheduleType.ALARM) {
                prefs[Keys.ACTIVE_RINGING_SCHEDULE_ID] = scheduleId
            }
            if (type == ScheduleType.HYDRATION) {
                prefs[Keys.TREE_BUDDY_PENDING] = true
            }
        }
    }

    suspend fun setTreeBuddyPending(pending: Boolean) {
        context.lifeBuddyDataStore.edit { prefs ->
            prefs[Keys.TREE_BUDDY_PENDING] = pending
            if (pending) {
                prefs.remove(Keys.ACTIVE_WATER_PASSCODE)
            }
        }
    }

    suspend fun issueWaterPasscode(): String {
        val code = (1000..9999).random().toString()
        context.lifeBuddyDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_WATER_PASSCODE] = code
        }
        return code
    }

    suspend fun verifyAndClearTreeBuddyPasscode(entered: String, guardianPinHash: String): Boolean {
        val prefs = context.lifeBuddyDataStore.data.first()
        val waterCode = prefs[Keys.ACTIVE_WATER_PASSCODE]
        if (isPasscodeAccepted(entered, waterCode, guardianPinHash)) {
            context.lifeBuddyDataStore.edit { editPrefs ->
                editPrefs[Keys.TREE_BUDDY_PENDING] = false
                editPrefs.remove(Keys.ACTIVE_WATER_PASSCODE)
                editPrefs[Keys.LAST_PASSCODE_UNLOCK_MILLIS] = System.currentTimeMillis()
            }
            return true
        }
        return false
    }

    suspend fun clearActiveRingingAlarm() {
        context.lifeBuddyDataStore.edit { prefs ->
            prefs.remove(Keys.ACTIVE_RINGING_SCHEDULE_ID)
        }
    }

    suspend fun recordBootRecovery(reason: String, rescheduledCount: Int) {
        context.lifeBuddyDataStore.edit { prefs ->
            prefs[Keys.LAST_BOOT_RECOVERY_MILLIS] = System.currentTimeMillis()
            prefs[Keys.LAST_RECOVERY_REASON] = reason
            prefs[Keys.LAST_RESCHEDULE_COUNT] = rescheduledCount
        }
    }

    suspend fun markPhotoApproved(photoId: String) {
        context.lifeBuddyDataStore.edit { prefs ->
            val current = decodeStringSet(prefs[Keys.APPROVED_PHOTO_IDS]).toMutableSet()
            current.add(photoId)
            prefs[Keys.APPROVED_PHOTO_IDS] = JSONArray(current.toList()).toString()
        }
    }

    suspend fun clearApprovedPhotoIds() {
        context.lifeBuddyDataStore.edit { prefs ->
            prefs.remove(Keys.APPROVED_PHOTO_IDS)
        }
    }

    suspend fun getSnapshotTelemetry(): Triple<Long?, Long?, String?> {
        val prefs: Preferences = context.lifeBuddyDataStore.data.first()
        return Triple(
            prefs[Keys.LAST_NOTIFICATION_MILLIS],
            prefs[Keys.LAST_BOOT_RECOVERY_MILLIS],
            prefs[Keys.LAST_RECOVERY_REASON]
        )
    }

    suspend fun setLastSyncedUid(uid: String) {
        context.lifeBuddyDataStore.edit { it[Keys.LAST_SYNCED_UID] = uid }
    }

    suspend fun clearAllLocalTelemetry() {
        context.lifeBuddyDataStore.edit { it.clear() }
    }

    suspend fun setGuestMode(enabled: Boolean) {
        context.lifeBuddyDataStore.edit { prefs ->
            prefs[Keys.IS_GUEST_MODE] = enabled
        }
    }

    suspend fun ensureGuestSeeded() {
        context.lifeBuddyDataStore.edit { prefs ->
            if (prefs[Keys.GUEST_PROFILE_JSON].isNullOrBlank()) {
                prefs[Keys.GUEST_PROFILE_JSON] = encodeProfileJson(defaultProfile(GUEST_UID, "Buddy"))
            }
            if (prefs[Keys.GUEST_SCHEDULES_JSON].isNullOrBlank()) {
                prefs[Keys.GUEST_SCHEDULES_JSON] = encodeSchedulesJson(defaultSchedules(GUEST_UID))
            }
            if (prefs[Keys.GUEST_ROUTINES_JSON].isNullOrBlank()) {
                prefs[Keys.GUEST_ROUTINES_JSON] = encodeRoutinesJson(defaultRoutines(GUEST_UID))
            }
            if (prefs[Keys.GUEST_ACHIEVEMENTS_JSON].isNullOrBlank()) {
                prefs[Keys.GUEST_ACHIEVEMENTS_JSON] = encodeAchievementsJson(defaultAchievements(GUEST_UID))
            }
            if (prefs[Keys.GUEST_HABIT_LOGS_JSON].isNullOrBlank()) {
                val today = LifeBuddyRepository.todayDateKey()
                prefs[Keys.GUEST_HABIT_LOGS_JSON] = encodeHabitLogsJson(
                    listOf(DailyHabitLog(id = today, userId = GUEST_UID, dateKey = today))
                )
            }
        }
    }

    suspend fun saveGuestProfile(profile: UserProfile) {
        context.lifeBuddyDataStore.edit {
            it[Keys.GUEST_PROFILE_JSON] = encodeProfileJson(profile)
        }
    }

    suspend fun saveGuestSchedules(schedules: List<ScheduleItem>) {
        context.lifeBuddyDataStore.edit {
            it[Keys.GUEST_SCHEDULES_JSON] = encodeSchedulesJson(schedules)
            it[Keys.CACHED_SCHEDULES_JSON] = encodeSchedulesJson(schedules)
        }
    }

    suspend fun saveGuestRoutines(routines: List<RoutineTask>) {
        context.lifeBuddyDataStore.edit {
            it[Keys.GUEST_ROUTINES_JSON] = encodeRoutinesJson(routines)
        }
    }

    suspend fun saveGuestHabitLogs(logs: List<DailyHabitLog>) {
        context.lifeBuddyDataStore.edit {
            it[Keys.GUEST_HABIT_LOGS_JSON] = encodeHabitLogsJson(logs)
        }
    }

    suspend fun saveGuestAchievements(badges: List<AchievementBadge>) {
        context.lifeBuddyDataStore.edit {
            it[Keys.GUEST_ACHIEVEMENTS_JSON] = encodeAchievementsJson(badges)
        }
    }

    suspend fun addScreenTimeMinutes(delta: Int) {
        if (delta <= 0) return
        val today = LifeBuddyRepository.todayDateKey()
        context.lifeBuddyDataStore.edit { prefs ->
            val storedDate = prefs[Keys.SCREEN_TIME_DATE_KEY]
            val currentUsed = if (storedDate == today) (prefs[Keys.SCREEN_TIME_USED_MINUTES] ?: 0) else 0
            val currentResets = if (storedDate == today) (prefs[Keys.SCREEN_TIME_RESETS_TODAY] ?: 0) else 0
            val limit = clampScreenTimeLimit(prefs[Keys.SCREEN_TIME_LIMIT_MINUTES] ?: MAX_DAILY_SCREEN_TIME_MINUTES)
            prefs[Keys.SCREEN_TIME_DATE_KEY] = today
            prefs[Keys.SCREEN_TIME_USED_MINUTES] = (currentUsed + delta).coerceAtMost(limit)
            prefs[Keys.SCREEN_TIME_RESETS_TODAY] = currentResets
        }
    }

    suspend fun setScreenTimeLimitMinutes(limitMinutes: Int) {
        val clamped = clampScreenTimeLimit(limitMinutes)
        context.lifeBuddyDataStore.edit { prefs ->
            prefs[Keys.SCREEN_TIME_LIMIT_MINUTES] = clamped
        }
    }

    suspend fun resetScreenTimeAfterActivity() {
        val today = LifeBuddyRepository.todayDateKey()
        context.lifeBuddyDataStore.edit { prefs ->
            val storedDate = prefs[Keys.SCREEN_TIME_DATE_KEY]
            val currentResets = if (storedDate == today) (prefs[Keys.SCREEN_TIME_RESETS_TODAY] ?: 0) else 0
            prefs[Keys.SCREEN_TIME_DATE_KEY] = today
            prefs[Keys.SCREEN_TIME_USED_MINUTES] = 0
            prefs[Keys.SCREEN_TIME_RESETS_TODAY] = currentResets + 1
        }
    }

    suspend fun saveMascotConfig(config: MascotConfig) {
        val cleanName = config.name.trim().take(24).ifBlank { "Sprout" }
        val sanitized = config.copy(name = cleanName)
        context.lifeBuddyDataStore.edit { prefs ->
            prefs[Keys.MASCOT_CONFIG_JSON] = encodeMascotConfigJson(sanitized)
        }
    }

    suspend fun updateMascotStatusMessage(message: String) {
        val clean = message.trim().take(220)
        if (clean.isBlank()) return
        context.lifeBuddyDataStore.edit { prefs ->
            val current = decodeMascotConfigJson(prefs[Keys.MASCOT_CONFIG_JSON]) ?: MascotConfig()
            prefs[Keys.MASCOT_CONFIG_JSON] = encodeMascotConfigJson(current.copy(latestUpdate = clean))
        }
    }

    suspend fun getWaterClipFingerprints(): List<WaterClipFingerprint> {
        val raw = context.lifeBuddyDataStore.data.first()[Keys.WATER_CLIP_FINGERPRINTS_JSON]
        return decodeWaterClipFingerprintsJson(raw)
    }

    suspend fun saveVerifiedWaterClipFingerprint(fingerprint: WaterClipFingerprint) {
        if (fingerprint.sha256.isBlank()) return
        context.lifeBuddyDataStore.edit { prefs ->
            val existing = decodeWaterClipFingerprintsJson(prefs[Keys.WATER_CLIP_FINGERPRINTS_JSON])
            if (existing.any { it.sha256.equals(fingerprint.sha256, ignoreCase = true) }) {
                return@edit
            }
            val updated = existing + fingerprint
            prefs[Keys.WATER_CLIP_FINGERPRINTS_JSON] = encodeWaterClipFingerprintsJson(updated)
        }
    }

    suspend fun getSleepLockConfig(): SleepLockConfig {
        val raw = context.lifeBuddyDataStore.data.first()[Keys.SLEEP_LOCK_CONFIG_JSON]
        return decodeSleepLockConfigJson(raw) ?: SleepLockConfig()
    }

    suspend fun saveSleepLockConfig(config: SleepLockConfig) {
        val sanitized = config.copy(
            startHour = config.clampedStartHour,
            startMinute = config.clampedStartMinute,
            durationHours = config.clampedDurationHours
        )
        context.lifeBuddyDataStore.edit { prefs ->
            prefs[Keys.SLEEP_LOCK_CONFIG_JSON] = encodeSleepLockConfigJson(sanitized)
        }
    }

    suspend fun setSleepLockOverrideUntil(untilMillis: Long) {
        context.lifeBuddyDataStore.edit { prefs ->
            val current = decodeSleepLockConfigJson(prefs[Keys.SLEEP_LOCK_CONFIG_JSON]) ?: SleepLockConfig()
            prefs[Keys.SLEEP_LOCK_CONFIG_JSON] = encodeSleepLockConfigJson(
                current.copy(overrideUntilMillis = untilMillis.coerceAtLeast(0L))
            )
        }
    }

    suspend fun clearSleepLockOverride() {
        setSleepLockOverrideUntil(0L)
    }

    suspend fun getSleepLockAnchor(): SleepLockAnchor {
        val raw = context.lifeBuddyDataStore.data.first()[Keys.SLEEP_LOCK_ANCHOR_JSON]
        return decodeSleepLockAnchorJson(raw) ?: SleepLockAnchor()
    }

    suspend fun saveSleepLockAnchor(anchor: SleepLockAnchor) {
        context.lifeBuddyDataStore.edit { prefs ->
            prefs[Keys.SLEEP_LOCK_ANCHOR_JSON] = encodeSleepLockAnchorJson(anchor)
        }
    }

    suspend fun resetSleepLockAnchor(nowWallMillis: Long, nowElapsedMs: Long) {
        saveSleepLockAnchor(
            SleepLockAnchor(
                activeLockSaved = false,
                lastWallMillis = nowWallMillis,
                lastElapsedMs = nowElapsedMs,
                tamperDetected = false,
                tamperReason = ""
            )
        )
    }

    fun exportSettingsJson(
        profile: UserProfile,
        schedules: List<ScheduleItem>,
        routines: List<RoutineTask>,
        achievements: List<AchievementBadge>
    ): String {
        val root = JSONObject()
        root.put("version", 1)
        root.put("exportedAtMillis", System.currentTimeMillis())
        root.put("profile", JSONObject().apply {
            put("childName", profile.childName)
            put("ageGroup", profile.ageGroup)
            put("avatarEmoji", profile.avatarEmoji)
            put("dashboardTitle", profile.dashboardTitle)
            put("greetingText", profile.greetingText)
            put("themeId", profile.themeId)
            put("themeMode", profile.themeMode)
            put("fontScaleLevel", profile.fontScaleLevel)
            put("layoutDensity", profile.layoutDensity)
            put("cardOrder", JSONArray(profile.cardOrder))
            put("hiddenCards", JSONArray(profile.hiddenCards))
            put("visibleStats", JSONArray(profile.visibleStats))
            put("allowChildThemeChange", profile.allowChildThemeChange)
            put("requireWaterPhoto", profile.requireWaterPhoto)
            put("autoDeleteApprovedPhotos", profile.autoDeleteApprovedPhotos)
            put("weeklyGoalDays", profile.weeklyGoalDays)
            put("soundEffectsEnabled", profile.soundEffectsEnabled)
            put("positiveMessage", profile.positiveMessage)
            put("familyRewardText", profile.familyRewardText)
        })
        root.put("schedules", JSONArray().apply {
            schedules.forEach { s ->
                put(JSONObject().apply {
                    put("id", s.id)
                    put("type", s.type)
                    put("label", s.label)
                    put("message", s.message)
                    put("hour", s.hour)
                    put("minute", s.minute)
                    put("weekdays", JSONArray(s.weekdays))
                    put("enabled", s.enabled)
                    put("snoozeMinutes", s.snoozeMinutes)
                    put("soundType", s.soundType)
                    put("vibrate", s.vibrate)
                })
            }
        })
        root.put("routines", JSONArray().apply {
            routines.forEach { r ->
                put(JSONObject().apply {
                    put("id", r.id)
                    put("category", r.category)
                    put("title", r.title)
                    put("emoji", r.emoji)
                    put("reminderHour", r.reminderHour)
                    put("reminderMinute", r.reminderMinute)
                    put("sortOrder", r.sortOrder)
                    put("enabled", r.enabled)
                })
            }
        })
        root.put("achievements", JSONArray().apply {
            achievements.forEach { a ->
                put(JSONObject().apply {
                    put("id", a.id)
                    put("title", a.title)
                    put("description", a.description)
                    put("emoji", a.emoji)
                    put("targetCount", a.targetCount)
                    put("metricType", a.metricType)
                    put("rewardNote", a.rewardNote)
                })
            }
        })
        return root.toString(2)
    }

    private fun encodeProfileJson(profile: UserProfile): String = JSONObject().apply {
        put("childName", profile.childName)
        put("ageGroup", profile.ageGroup)
        put("avatarEmoji", profile.avatarEmoji)
        put("avatarPhotoUri", profile.avatarPhotoUri)
        put("dashboardTitle", profile.dashboardTitle)
        put("greetingText", profile.greetingText)
        put("themeId", profile.themeId)
        put("themeMode", profile.themeMode)
        put("fontScaleLevel", profile.fontScaleLevel)
        put("layoutDensity", profile.layoutDensity)
        put("cardOrder", JSONArray(profile.cardOrder))
        put("hiddenCards", JSONArray(profile.hiddenCards))
        put("visibleStats", JSONArray(profile.visibleStats))
        put("guardianPinHash", profile.guardianPinHash)
        put("allowChildThemeChange", profile.allowChildThemeChange)
        put("requireWaterPhoto", profile.requireWaterPhoto)
        put("autoDeleteApprovedPhotos", profile.autoDeleteApprovedPhotos)
        put("weeklyGoalDays", profile.weeklyGoalDays)
        put("soundEffectsEnabled", profile.soundEffectsEnabled)
        put("positiveMessage", profile.positiveMessage)
        put("familyRewardText", profile.familyRewardText)
    }.toString()

    private fun decodeProfileJson(raw: String?, uid: String): UserProfile? {
        if (raw.isNullOrBlank()) return null
        return try {
            val obj = JSONObject(raw)
            val cardOrder = obj.optJSONArray("cardOrder")?.let { arr ->
                List(arr.length()) { arr.getString(it) }
            } ?: DashboardCardId.defaultOrder
            val hiddenCards = obj.optJSONArray("hiddenCards")?.let { arr ->
                List(arr.length()) { arr.getString(it) }
            } ?: emptyList()
            val visibleStats = obj.optJSONArray("visibleStats")?.let { arr ->
                List(arr.length()) { arr.getString(it) }
            } ?: listOf("WATER", "ROUTINES", "SLEEP", "MOVEMENT")
            UserProfile(
                id = uid,
                userId = uid,
                childName = obj.optString("childName", "Buddy"),
                ageGroup = obj.optString("ageGroup", AgeGroup.AGE_9_11.name),
                avatarEmoji = obj.optString("avatarEmoji", "🌿"),
                avatarPhotoUri = obj.optString("avatarPhotoUri", ""),
                dashboardTitle = obj.optString("dashboardTitle", "LifeBuddy"),
                greetingText = obj.optString("greetingText", "Hello"),
                themeId = obj.optString("themeId", ThemeId.FOREST_MINT.name),
                themeMode = obj.optString("themeMode", ThemeMode.SYSTEM.name),
                fontScaleLevel = obj.optString("fontScaleLevel", FontScaleLevel.NORMAL.name),
                layoutDensity = obj.optString("layoutDensity", LayoutDensity.COMFORTABLE.name),
                cardOrder = cardOrder,
                hiddenCards = hiddenCards,
                visibleStats = visibleStats,
                guardianPinHash = obj.optString("guardianPinHash", hashPin(DEFAULT_GUARDIAN_PIN)),
                allowChildThemeChange = obj.optBoolean("allowChildThemeChange", true),
                requireWaterPhoto = obj.optBoolean("requireWaterPhoto", false),
                autoDeleteApprovedPhotos = obj.optBoolean("autoDeleteApprovedPhotos", true),
                weeklyGoalDays = obj.optLong("weeklyGoalDays", 5L),
                soundEffectsEnabled = obj.optBoolean("soundEffectsEnabled", true),
                positiveMessage = obj.optString("positiveMessage", "Small healthy steps each day help you feel your best! 🌿✨"),
                familyRewardText = obj.optString("familyRewardText", "Family park adventure or board game night 🎲")
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun encodeSchedulesJson(schedules: List<ScheduleItem>): String = JSONArray().apply {
        schedules.forEach { s ->
            put(JSONObject().apply {
                put("id", s.id)
                put("userId", s.userId)
                put("type", s.type)
                put("label", s.label)
                put("message", s.message)
                put("hour", s.hour)
                put("minute", s.minute)
                put("weekdays", JSONArray(s.weekdays))
                put("enabled", s.enabled)
                put("snoozeMinutes", s.snoozeMinutes)
                put("soundType", s.soundType)
                put("vibrate", s.vibrate)
            })
        }
    }.toString()

    private fun decodeSchedulesJson(raw: String?): List<ScheduleItem>? {
        if (raw.isNullOrBlank()) return null
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val weekdaysArr = obj.optJSONArray("weekdays")
                    val weekdays = buildList {
                        if (weekdaysArr != null) {
                            for (j in 0 until weekdaysArr.length()) add(weekdaysArr.getLong(j))
                        }
                    }.ifEmpty { listOf(1L, 2L, 3L, 4L, 5L, 6L, 7L) }
                    add(
                        ScheduleItem(
                            id = obj.optString("id"),
                            userId = obj.optString("userId", GUEST_UID),
                            type = obj.optString("type", ScheduleType.HYDRATION.name),
                            label = obj.optString("label", "Reminder"),
                            message = obj.optString("message", ""),
                            hour = obj.optLong("hour", 10L),
                            minute = obj.optLong("minute", 0L),
                            weekdays = weekdays,
                            enabled = obj.optBoolean("enabled", true),
                            snoozeMinutes = obj.optLong("snoozeMinutes", 10L),
                            soundType = obj.optString("soundType", SoundType.GENTLE_CHIME.name),
                            vibrate = obj.optBoolean("vibrate", true)
                        )
                    )
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun encodeRoutinesJson(routines: List<RoutineTask>): String = JSONArray().apply {
        routines.forEach { r ->
            put(JSONObject().apply {
                put("id", r.id)
                put("userId", r.userId)
                put("category", r.category)
                put("title", r.title)
                put("emoji", r.emoji)
                put("reminderHour", r.reminderHour)
                put("reminderMinute", r.reminderMinute)
                put("sortOrder", r.sortOrder)
                put("enabled", r.enabled)
                put("completedDateKey", r.completedDateKey)
            })
        }
    }.toString()

    private fun decodeRoutinesJson(raw: String?): List<RoutineTask>? {
        if (raw.isNullOrBlank()) return null
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        RoutineTask(
                            id = obj.optString("id"),
                            userId = obj.optString("userId", GUEST_UID),
                            category = obj.optString("category", RoutineCategory.MORNING.name),
                            title = obj.optString("title", "Healthy Habit"),
                            emoji = obj.optString("emoji", "✨"),
                            reminderHour = obj.optLong("reminderHour", 8L),
                            reminderMinute = obj.optLong("reminderMinute", 0L),
                            sortOrder = obj.optLong("sortOrder", i.toLong()),
                            enabled = obj.optBoolean("enabled", true),
                            completedDateKey = obj.optString("completedDateKey", "")
                        )
                    )
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun encodeHabitLogsJson(logs: List<DailyHabitLog>): String = JSONArray().apply {
        logs.forEach { l ->
            put(JSONObject().apply {
                put("id", l.id)
                put("userId", l.userId)
                put("dateKey", l.dateKey)
                put("waterCompletedCount", l.waterCompletedCount)
                put("waterMissedCount", l.waterMissedCount)
                put("morningRoutineDone", l.morningRoutineDone)
                put("bedtimeRoutineDone", l.bedtimeRoutineDone)
                put("sleepChecklistIds", JSONArray(l.sleepChecklistIds))
                put("movementCount", l.movementCount)
                put("plannedBedtimeMinutes", l.plannedBedtimeMinutes)
                put("plannedWakeMinutes", l.plannedWakeMinutes)
            })
        }
    }.toString()

    private fun decodeHabitLogsJson(raw: String?): List<DailyHabitLog>? {
        if (raw.isNullOrBlank()) return null
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val sleepArr = obj.optJSONArray("sleepChecklistIds")
                        ?: obj.optJSONArray("sleepChecklistCompletedIds")
                    val sleepIds = buildList {
                        if (sleepArr != null) {
                            for (j in 0 until sleepArr.length()) add(sleepArr.getString(j))
                        }
                    }
                    add(
                        DailyHabitLog(
                            id = obj.optString("id"),
                            userId = obj.optString("userId", GUEST_UID),
                            dateKey = obj.optString("dateKey"),
                            waterCompletedCount = obj.optLong("waterCompletedCount", 0L),
                            waterMissedCount = obj.optLong("waterMissedCount", 0L),
                            morningRoutineDone = obj.optBoolean("morningRoutineDone", false),
                            bedtimeRoutineDone = obj.optBoolean("bedtimeRoutineDone", false),
                            sleepChecklistIds = sleepIds,
                            movementCount = obj.optLong("movementCount", 0L),
                            plannedBedtimeMinutes = obj.optLong("plannedBedtimeMinutes", obj.optLong("bedtimeMinutes", 23L * 60L)),
                            plannedWakeMinutes = obj.optLong("plannedWakeMinutes", obj.optLong("wakeMinutes", 6L * 60L))
                        )
                    )
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun encodeAchievementsJson(badges: List<AchievementBadge>): String = JSONArray().apply {
        badges.forEach { b ->
            put(JSONObject().apply {
                put("id", b.id)
                put("userId", b.userId)
                put("title", b.title)
                put("description", b.description)
                put("emoji", b.emoji)
                put("targetCount", b.targetCount)
                put("metricType", b.metricType)
                put("rewardNote", b.rewardNote)
                put("unlocked", b.unlocked)
            })
        }
    }.toString()

    private fun decodeAchievementsJson(raw: String?): List<AchievementBadge>? {
        if (raw.isNullOrBlank()) return null
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        AchievementBadge(
                            id = obj.optString("id"),
                            userId = obj.optString("userId", GUEST_UID),
                            title = obj.optString("title", "Badge"),
                            description = obj.optString("description", ""),
                            emoji = obj.optString("emoji", "🏅"),
                            targetCount = obj.optLong("targetCount", 3L),
                            metricType = obj.optString("metricType", MetricType.WATER.name),
                            rewardNote = obj.optString("rewardNote", ""),
                            unlocked = obj.optBoolean("unlocked", false)
                        )
                    )
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun encodeMascotConfigJson(config: MascotConfig): String = JSONObject().apply {
        put("name", config.name)
        put("species", config.species.name)
        put("palette", config.palette.name)
        put("expression", config.expression.name)
        put("accessory", config.accessory.name)
        put("habitat", config.habitat.name)
        put("latestUpdate", config.latestUpdate)
        put("customImagePath", config.customImagePath)
        put("useCustomImage", config.useCustomImage)
    }.toString()

    private fun decodeMascotConfigJson(raw: String?): MascotConfig? {
        if (raw.isNullOrBlank()) return null
        return try {
            val obj = JSONObject(raw)
            MascotConfig(
                name = obj.optString("name", "Sprout").ifBlank { "Sprout" },
                species = MascotSpecies.fromRaw(obj.optString("species")),
                palette = MascotPalette.fromRaw(obj.optString("palette")),
                expression = MascotExpression.fromRaw(obj.optString("expression")),
                accessory = MascotAccessory.fromRaw(obj.optString("accessory")),
                habitat = MascotHabitat.fromRaw(obj.optString("habitat")),
                latestUpdate = obj.optString(
                    "latestUpdate",
                    "Hi friend! Tap Refresh Update anytime and let's balance water, stretches, and screen time today! 🌱💧"
                ),
                customImagePath = obj.optString("customImagePath", ""),
                useCustomImage = obj.optBoolean("useCustomImage", true)
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun decodeStringSet(raw: String?): Set<String> {
        if (raw.isNullOrBlank()) return emptySet()
        return try {
            val arr = JSONArray(raw)
            buildSet {
                for (i in 0 until arr.length()) add(arr.getString(i))
            }
        } catch (_: Exception) {
            emptySet()
        }
    }

    companion object {
        const val DEFAULT_GUARDIAN_PIN = "1234"
        const val GUEST_UID = "guest_local"

        fun clampScreenTimeLimit(minutes: Int): Int =
            minutes.coerceIn(30, MAX_DAILY_SCREEN_TIME_MINUTES)

        fun hashPin(pin: String): String {
            val bytes = MessageDigest.getInstance("SHA-256").digest(pin.toByteArray())
            return bytes.joinToString("") { "%02x".format(it) }
        }

        fun isPasscodeAccepted(
            entered: String,
            activeWaterCode: String?,
            guardianPinHash: String
        ): Boolean {
            val trimmed = entered.trim()
            if (trimmed.length != 4 || trimmed.any { !it.isDigit() }) return false
            val matchesWater = !activeWaterCode.isNullOrBlank() && activeWaterCode == trimmed
            val matchesGuardian = guardianPinHash.isNotBlank() && hashPin(trimmed) == guardianPinHash
            return matchesWater || matchesGuardian
        }

        fun encodeWaterClipFingerprintsJson(fingerprints: List<WaterClipFingerprint>): String =
            com.example.ai.WaterVideoFingerprintEngine.encodeHistory(fingerprints)

        fun decodeWaterClipFingerprintsJson(raw: String?): List<WaterClipFingerprint> =
            com.example.ai.WaterVideoFingerprintEngine.decodeHistory(raw)

        fun encodeSleepLockConfigJson(config: SleepLockConfig): String = JSONObject().apply {
            put("enabled", config.enabled)
            put("startHour", config.clampedStartHour)
            put("startMinute", config.clampedStartMinute)
            put("durationHours", config.clampedDurationHours)
            put("overrideUntilMillis", config.overrideUntilMillis)
        }.toString()

        fun decodeSleepLockConfigJson(raw: String?): SleepLockConfig? {
            if (raw.isNullOrBlank()) return null
            return try {
                val obj = JSONObject(raw)
                SleepLockConfig(
                    enabled = obj.optBoolean("enabled", true),
                    startHour = obj.optInt("startHour", DEFAULT_SLEEP_LOCK_START_HOUR),
                    startMinute = obj.optInt("startMinute", DEFAULT_SLEEP_LOCK_START_MINUTE),
                    durationHours = obj.optInt("durationHours", DEFAULT_SLEEP_LOCK_DURATION_HOURS),
                    overrideUntilMillis = obj.optLong("overrideUntilMillis", 0L)
                )
            } catch (_: Exception) {
                null
            }
        }

        fun encodeSleepLockAnchorJson(anchor: SleepLockAnchor): String = JSONObject().apply {
            put("activeLockSaved", anchor.activeLockSaved)
            put("lockedWindowStartMillis", anchor.lockedWindowStartMillis)
            put("lockedWindowEndMillis", anchor.lockedWindowEndMillis)
            put("anchorElapsedMs", anchor.anchorElapsedMs)
            put("anchorRemainingMillis", anchor.anchorRemainingMillis)
            put("lastWallMillis", anchor.lastWallMillis)
            put("lastElapsedMs", anchor.lastElapsedMs)
            put("tamperDetected", anchor.tamperDetected)
            put("tamperReason", anchor.tamperReason)
        }.toString()

        fun decodeSleepLockAnchorJson(raw: String?): SleepLockAnchor? {
            if (raw.isNullOrBlank()) return null
            return try {
                val obj = JSONObject(raw)
                SleepLockAnchor(
                    activeLockSaved = obj.optBoolean("activeLockSaved", false),
                    lockedWindowStartMillis = obj.optLong("lockedWindowStartMillis", 0L),
                    lockedWindowEndMillis = obj.optLong("lockedWindowEndMillis", 0L),
                    anchorElapsedMs = obj.optLong("anchorElapsedMs", 0L),
                    anchorRemainingMillis = obj.optLong("anchorRemainingMillis", 0L),
                    lastWallMillis = obj.optLong("lastWallMillis", 0L),
                    lastElapsedMs = obj.optLong("lastElapsedMs", 0L),
                    tamperDetected = obj.optBoolean("tamperDetected", false),
                    tamperReason = obj.optString("tamperReason", "")
                )
            } catch (_: Exception) {
                null
            }
        }

        fun defaultProfile(uid: String, childName: String = "Buddy"): UserProfile = UserProfile(
            id = uid,
            userId = uid,
            childName = childName.take(40).ifBlank { "Buddy" },
            ageGroup = AgeGroup.AGE_9_11.name,
            avatarEmoji = "🌿",
            dashboardTitle = "LifeBuddy",
            greetingText = "Hello",
            themeId = ThemeId.FOREST_MINT.name,
            themeMode = ThemeMode.SYSTEM.name,
            fontScaleLevel = FontScaleLevel.NORMAL.name,
            layoutDensity = LayoutDensity.COMFORTABLE.name,
            cardOrder = DashboardCardId.defaultOrder,
            hiddenCards = emptyList(),
            visibleStats = listOf("WATER", "ROUTINES", "SLEEP", "MOVEMENT"),
            guardianPinHash = hashPin(DEFAULT_GUARDIAN_PIN),
            allowChildThemeChange = true,
            requireWaterPhoto = false,
            autoDeleteApprovedPhotos = true,
            weeklyGoalDays = 5L,
            soundEffectsEnabled = true,
            positiveMessage = "Small healthy steps each day help you feel your best! 🌿✨",
            familyRewardText = "Family park adventure or board game night 🎲"
        )

        fun defaultSchedules(uid: String): List<ScheduleItem> {
            val allDays = listOf(1L, 2L, 3L, 4L, 5L, 6L, 7L)
            return listOf(
                ScheduleItem(
                    id = "hyd_morning_10am",
                    userId = uid,
                    type = ScheduleType.HYDRATION.name,
                    label = "Morning Water Break",
                    message = "Time for a refreshing water break! 💧",
                    hour = 10L,
                    minute = 0L,
                    weekdays = allDays,
                    enabled = true,
                    snoozeMinutes = 10L,
                    soundType = SoundType.GENTLE_CHIME.name,
                    vibrate = true
                ),
                ScheduleItem(
                    id = "hyd_afternoon_2pm",
                    userId = uid,
                    type = ScheduleType.HYDRATION.name,
                    label = "Afternoon Sip",
                    message = "Time for a refreshing water break! 🌿",
                    hour = 14L,
                    minute = 30L,
                    weekdays = allDays,
                    enabled = true,
                    snoozeMinutes = 10L,
                    soundType = SoundType.GENTLE_CHIME.name,
                    vibrate = true
                ),
                ScheduleItem(
                    id = "alarm_morning_6am",
                    userId = uid,
                    type = ScheduleType.ALARM.name,
                    label = "Morning Sunshine Alarm",
                    message = "Good morning! Time to rise and shine ☀️",
                    hour = 6L,
                    minute = 0L,
                    weekdays = allDays,
                    enabled = true,
                    snoozeMinutes = 5L,
                    soundType = SoundType.MORNING_BELL.name,
                    vibrate = true
                ),
                ScheduleItem(
                    id = "move_stretch_3pm",
                    userId = uid,
                    type = ScheduleType.MOVEMENT.name,
                    label = "Stretch & Screen Break",
                    message = "Stand up, stretch your arms, and rest your eyes! 🏃",
                    hour = 15L,
                    minute = 30L,
                    weekdays = listOf(1L, 2L, 3L, 4L, 5L),
                    enabled = true,
                    snoozeMinutes = 15L,
                    soundType = SoundType.FOREST_BIRDS.name,
                    vibrate = true
                ),
                ScheduleItem(
                    id = "winddown_1030pm",
                    userId = uid,
                    type = ScheduleType.WIND_DOWN.name,
                    label = "Evening Wind-Down",
                    message = "Time to dim lights, put devices away, and get cozy 🌇",
                    hour = 22L,
                    minute = 30L,
                    weekdays = allDays,
                    enabled = true,
                    snoozeMinutes = 10L,
                    soundType = SoundType.OCEAN_WAVES.name,
                    vibrate = false
                ),
                ScheduleItem(
                    id = "bedtime_11pm",
                    userId = uid,
                    type = ScheduleType.BEDTIME.name,
                    label = "Bedtime Routine",
                    message = "Sweet dreams ahead! Let's finish our bedtime checklist 🌙",
                    hour = 23L,
                    minute = 0L,
                    weekdays = allDays,
                    enabled = true,
                    snoozeMinutes = 10L,
                    soundType = SoundType.OCEAN_WAVES.name,
                    vibrate = false
                )
            )
        }

        fun defaultRoutines(uid: String): List<RoutineTask> = listOf(
            RoutineTask("m1", uid, RoutineCategory.MORNING.name, "Make my bed", "🛏️", 6L, 15L, 0L, true, ""),
            RoutineTask("m2", uid, RoutineCategory.MORNING.name, "Brush teeth & wash face", "🪥", 6L, 25L, 1L, true, ""),
            RoutineTask("m3", uid, RoutineCategory.MORNING.name, "Eat a healthy breakfast", "🥣", 6L, 45L, 2L, true, ""),
            RoutineTask("m4", uid, RoutineCategory.MORNING.name, "Pack water bottle & bag", "🎒", 7L, 15L, 3L, true, ""),
            RoutineTask("a1", uid, RoutineCategory.AFTER_SCHOOL.name, "Drink a refreshing cup of water", "💧", 15L, 30L, 0L, true, ""),
            RoutineTask("a2", uid, RoutineCategory.AFTER_SCHOOL.name, "15 minutes of outdoor play or stretch", "🌳", 16L, 0L, 1L, true, ""),
            RoutineTask("e1", uid, RoutineCategory.EVENING.name, "Tidy backpack and desk", "📚", 19L, 30L, 0L, true, ""),
            RoutineTask("e2", uid, RoutineCategory.EVENING.name, "Screen break before sleep", "📵", 22L, 0L, 1L, true, ""),
            RoutineTask("b1", uid, RoutineCategory.BEDTIME.name, "Put on cozy pajamas", "🛌", 22L, 35L, 0L, true, ""),
            RoutineTask("b2", uid, RoutineCategory.BEDTIME.name, "Brush teeth for 2 minutes", "🪥", 22L, 45L, 1L, true, ""),
            RoutineTask("b3", uid, RoutineCategory.BEDTIME.name, "Read or listen to a calm story", "📖", 22L, 50L, 2L, true, "")
        )

        fun defaultAchievements(uid: String): List<AchievementBadge> = listOf(
            AchievementBadge(
                id = "badge_water_hero",
                userId = uid,
                title = "Hydration Hero",
                description = "Complete 5 refreshing water check-ins",
                emoji = "💧",
                targetCount = 5L,
                metricType = MetricType.WATER.name,
                rewardNote = "Pick a favorite fruit snack!",
                unlocked = false
            ),
            AchievementBadge(
                id = "badge_mover",
                userId = uid,
                title = "Happy Mover",
                description = "Take 3 gentle stretch or outdoor breaks",
                emoji = "🏃",
                targetCount = 3L,
                metricType = MetricType.MOVEMENT.name,
                rewardNote = "Extra outdoor playtime",
                unlocked = false
            ),
            AchievementBadge(
                id = "badge_sleep_star",
                userId = uid,
                title = "Dreamy Star",
                description = "Finish 3 calm bedtime routines",
                emoji = "🌙",
                targetCount = 3L,
                metricType = MetricType.SLEEP.name,
                rewardNote = "Choose a bedtime story",
                unlocked = false
            ),
            AchievementBadge(
                id = "badge_steady_sprout",
                userId = uid,
                title = "Steady Sprout",
                description = "Show up for 5 positive habit days",
                emoji = "🌱",
                targetCount = 5L,
                metricType = MetricType.STREAK.name,
                rewardNote = "Weekend family picnic!",
                unlocked = false
            )
        )
    }
}
