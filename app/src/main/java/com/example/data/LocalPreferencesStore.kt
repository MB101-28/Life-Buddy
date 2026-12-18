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
import com.example.model.AppGuardConfig
import com.example.model.BuddyRewardItem
import com.example.model.CozyRoomState
import com.example.model.DailyHabitLog
import com.example.model.DailyScreenTimeState
import com.example.model.DashboardCardId
import com.example.model.FontScaleLevel
import com.example.model.GeneratedStorybook
import com.example.model.LayoutDensity
import com.example.model.MAX_DAILY_SCREEN_TIME_MINUTES
import com.example.model.MascotAccessory
import com.example.model.MascotBondState
import com.example.model.MascotConfig
import com.example.model.MascotExpression
import com.example.model.MascotHabitat
import com.example.model.MascotOutfit
import com.example.model.MascotPalette
import com.example.model.MascotPetPal
import com.example.model.MascotRoomEffect
import com.example.model.MascotSpecies
import com.example.model.MetricType
import com.example.model.RoomFurnitureItem
import com.example.model.RotatingPasscodeState
import com.example.model.RoutineCategory
import com.example.model.RoutineTask
import com.example.model.DEFAULT_KID_ID
import com.example.model.DEFAULT_SLEEP_LOCK_DURATION_HOURS
import com.example.model.DEFAULT_SLEEP_LOCK_START_HOUR
import com.example.model.DEFAULT_SLEEP_LOCK_START_MINUTE
import com.example.model.MAX_SLEEP_LOCK_DURATION_HOURS
import com.example.model.DailyQuest
import com.example.model.DreamCheckInEntry
import com.example.model.FamilyKidProfile
import com.example.model.FamilyLeaderboardEntry
import com.example.model.FamilyRegistry
import com.example.model.HabitIntegrityState
import com.example.model.HabitLockdownConfig
import com.example.model.HabitLockdownState
import com.example.model.MascotInventory
import com.example.model.MascotRoomDecor
import com.example.model.MorningSummaryState
import com.example.model.ScheduleItem
import com.example.model.ScheduleType
import com.example.model.SleepLockAnchor
import com.example.model.SleepLockConfig
import com.example.model.SoundType
import com.example.model.StarHistoryEntry
import com.example.model.StarRewardsState
import com.example.model.StreakState
import com.example.model.TamperEvent
import com.example.model.TamperEventType
import com.example.model.ThemeId
import com.example.model.ThemeMode
import com.example.model.UserProfile
import com.example.model.VoicePreferencesState
import com.example.model.WidgetCornerStyle
import com.example.model.WidgetSnapshotData
import com.example.model.WidgetStyleConfig
import com.example.model.WidgetThemePreset
import com.example.model.applyStarEarn
import com.example.model.applyStarRedeem
import com.example.model.defaultRewardsCatalog
import com.example.model.generateDailyQuests
import com.example.model.isValidEmailFormat
import com.example.model.presetForAgeGroup
import com.example.performance.LiteModeOverride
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
        val STAR_REWARDS_JSON = stringPreferencesKey("star_rewards_json")
        val TAMPER_EVENTS_JSON = stringPreferencesKey("tamper_events_json")
        val WIDGET_STYLE_CONFIG_JSON = stringPreferencesKey("widget_style_config_json")
        val WIDGET_SNAPSHOT_JSON = stringPreferencesKey("widget_snapshot_json")
        val FAMILY_REGISTRY_JSON = stringPreferencesKey("family_registry_json")
        val HABIT_LOCKDOWN_CONFIG_JSON = stringPreferencesKey("habit_lockdown_config_json")
        val ROTATING_PASSCODE_STATE_JSON = stringPreferencesKey("rotating_passcode_state_json")
        val APP_GUARD_CONFIG_JSON = stringPreferencesKey("app_guard_config_json")
        val CACHED_ROOM_CATALOG_JSON = stringPreferencesKey("cached_room_catalog_json")
        val ALLOW_MOBILE_DATA_FOR_AI = booleanPreferencesKey("allow_mobile_data_for_ai")
        val REDUCED_MOTION_ENABLED = booleanPreferencesKey("reduced_motion_enabled")
        val LITE_MODE_OVERRIDE = stringPreferencesKey("lite_mode_override")
        val LAST_BACKUP_EXPORT_MILLIS = longPreferencesKey("last_backup_export_millis")
        val ACTIVITY_CLIP_FINGERPRINTS_JSON = stringPreferencesKey("activity_clip_fingerprints_json")
        val WATER_PHOTO_FINGERPRINTS_JSON = stringPreferencesKey("water_photo_fingerprints_json")

        fun kidKey(kidId: String, suffix: String) =
            stringPreferencesKey("kid_${kidId.ifBlank { DEFAULT_KID_ID }}_$suffix")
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

    val starRewardsFlow: Flow<StarRewardsState> = context.lifeBuddyDataStore.data.map { prefs ->
        decodeStarRewardsJson(prefs[Keys.STAR_REWARDS_JSON]) ?: StarRewardsState()
    }

    val tamperEventsFlow: Flow<List<TamperEvent>> = context.lifeBuddyDataStore.data.map { prefs ->
        decodeTamperEventsJson(prefs[Keys.TAMPER_EVENTS_JSON])
    }

    val widgetStyleConfigFlow: Flow<WidgetStyleConfig> = context.lifeBuddyDataStore.data.map { prefs ->
        decodeWidgetStyleConfigJson(prefs[Keys.WIDGET_STYLE_CONFIG_JSON]) ?: WidgetStyleConfig()
    }

    val familyRegistryFlow: Flow<FamilyRegistry> = context.lifeBuddyDataStore.data.map { prefs ->
        resolveFamilyRegistry(prefs)
    }

    val activeKidIdFlow: Flow<String> = familyRegistryFlow.map { it.activeKidId }

    val habitLockdownConfigFlow: Flow<HabitLockdownConfig> = context.lifeBuddyDataStore.data.map { prefs ->
        FamilyDataCodecs.decodeHabitLockdownConfigJson(prefs[Keys.HABIT_LOCKDOWN_CONFIG_JSON])
            ?: HabitLockdownConfig()
    }

    val rotatingPasscodeStateFlow: Flow<RotatingPasscodeState> = context.lifeBuddyDataStore.data.map { prefs ->
        FamilyDataCodecs.decodeRotatingPasscodeStateJson(prefs[Keys.ROTATING_PASSCODE_STATE_JSON])
            ?: RotatingPasscodeState()
    }

    val appGuardConfigFlow: Flow<AppGuardConfig> = context.lifeBuddyDataStore.data.map { prefs ->
        FamilyDataCodecs.decodeAppGuardConfigJson(prefs[Keys.APP_GUARD_CONFIG_JSON])
            ?: AppGuardConfig()
    }

    val familyLeaderboardFlow: Flow<List<FamilyLeaderboardEntry>> = context.lifeBuddyDataStore.data.map { prefs ->
        val registry = resolveFamilyRegistry(prefs)
        val today = LifeBuddyRepository.todayDateKey()
        val weekAgoMillis = System.currentTimeMillis() - 7L * 86_400_000L
        registry.kids.map { kid ->
            val rewards = readKidStarRewards(prefs, kid.id)
            val streak = readKidStreak(prefs, kid.id)
            val logs = readKidHabitLogs(prefs, kid.id, GUEST_UID)
            val todayWater = logs.firstOrNull { it.dateKey == today }?.waterCompletedCount?.toInt() ?: 0
            val weeklyStars = rewards.history
                .filter { it.deltaStars > 0 && it.timestampMillis >= weekAgoMillis }
                .sumOf { it.deltaStars }
            FamilyLeaderboardEntry(
                kidId = kid.id,
                name = kid.name,
                avatarEmoji = kid.avatarEmoji,
                weeklyStars = weeklyStars,
                totalStars = rewards.totalStarsEarned,
                currentStreakDays = streak.currentStreakDays,
                waterToday = todayWater,
                isCurrentKid = kid.id == registry.activeKidId
            )
        }.sortedWith(compareByDescending<FamilyLeaderboardEntry> { it.weeklyStars }.thenByDescending { it.currentStreakDays })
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
            put("voiceCheerEnabled", profile.voiceCheerEnabled)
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

    suspend fun applyOnboardingSetup(
        childName: String,
        avatarEmoji: String,
        ageGroup: AgeGroup,
        parentEmail: String
    ) {
        val cleanName = childName.trim().take(28).ifBlank { "Buddy" }
        val cleanEmoji = avatarEmoji.trim().take(4).ifBlank { "🌿" }
        val preset = presetForAgeGroup(ageGroup)
        val cleanEmail = parentEmail.trim()

        ensureGuestSeeded()
        context.lifeBuddyDataStore.edit { prefs ->
            val currentPrimary = readKidProfile(prefs, DEFAULT_KID_ID, GUEST_UID, cleanName)
            val updatedProfile = currentPrimary.copy(
                childName = cleanName,
                avatarEmoji = cleanEmoji,
                ageGroup = ageGroup.name
            )
            val encodedProfile = encodeProfileJson(updatedProfile)
            prefs[Keys.kidKey(DEFAULT_KID_ID, "profile")] = encodedProfile
            prefs[Keys.GUEST_PROFILE_JSON] = encodedProfile
            prefs[Keys.CACHED_PROFILE_JSON] = encodedProfile

            val reg = resolveFamilyRegistry(prefs)
            val updatedKids = reg.kids.map {
                if (it.id == DEFAULT_KID_ID) it.copy(name = cleanName, avatarEmoji = cleanEmoji) else it
            }
            prefs[Keys.FAMILY_REGISTRY_JSON] = FamilyDataCodecs.encodeFamilyRegistryJson(reg.copy(kids = updatedKids))

            val existingSleep = decodeSleepLockConfigJson(prefs[Keys.SLEEP_LOCK_CONFIG_JSON]) ?: SleepLockConfig()
            prefs[Keys.SLEEP_LOCK_CONFIG_JSON] = encodeSleepLockConfigJson(
                existingSleep.copy(
                    startHour = preset.bedtimeHour,
                    startMinute = preset.bedtimeMinute,
                    durationHours = preset.sleepDurationHours
                )
            )
            prefs[Keys.SCREEN_TIME_LIMIT_MINUTES] = preset.screenLimitMinutes

            val schedules = readKidSchedules(prefs, DEFAULT_KID_ID, GUEST_UID).map { item ->
                when (item.resolvedType()) {
                    ScheduleType.BEDTIME -> item.copy(
                        hour = preset.bedtimeHour.toLong(),
                        minute = preset.bedtimeMinute.toLong()
                    )
                    ScheduleType.ALARM -> item.copy(
                        hour = preset.wakeHour.toLong(),
                        minute = preset.wakeMinute.toLong()
                    )
                    else -> item
                }
            }
            val encodedSchedules = encodeSchedulesJson(schedules)
            prefs[Keys.kidKey(DEFAULT_KID_ID, "schedules")] = encodedSchedules
            prefs[Keys.GUEST_SCHEDULES_JSON] = encodedSchedules
            prefs[Keys.CACHED_SCHEDULES_JSON] = encodedSchedules

            if (isValidEmailFormat(cleanEmail)) {
                val curCfg = FamilyDataCodecs.decodeHabitLockdownConfigJson(prefs[Keys.HABIT_LOCKDOWN_CONFIG_JSON])
                    ?: HabitLockdownConfig()
                prefs[Keys.HABIT_LOCKDOWN_CONFIG_JSON] = FamilyDataCodecs.encodeHabitLockdownConfigJson(
                    curCfg.copy(guardianEmail = cleanEmail)
                )
                val curPass = FamilyDataCodecs.decodeRotatingPasscodeStateJson(prefs[Keys.ROTATING_PASSCODE_STATE_JSON])
                    ?: RotatingPasscodeState()
                prefs[Keys.ROTATING_PASSCODE_STATE_JSON] = FamilyDataCodecs.encodeRotatingPasscodeStateJson(
                    curPass.copy(recipientEmail = cleanEmail, lastEmailSentTo = cleanEmail)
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

    val allowMobileDataForAiFlow: Flow<Boolean> = context.lifeBuddyDataStore.data.map { prefs ->
        prefs[Keys.ALLOW_MOBILE_DATA_FOR_AI] ?: false
    }

    suspend fun setAllowMobileDataForAi(enabled: Boolean) {
        context.lifeBuddyDataStore.edit { prefs ->
            prefs[Keys.ALLOW_MOBILE_DATA_FOR_AI] = enabled
        }
    }

    val reducedMotionFlow: Flow<Boolean> = context.lifeBuddyDataStore.data.map { prefs ->
        prefs[Keys.REDUCED_MOTION_ENABLED] ?: false
    }

    suspend fun setReducedMotionEnabled(enabled: Boolean) {
        context.lifeBuddyDataStore.edit { prefs ->
            prefs[Keys.REDUCED_MOTION_ENABLED] = enabled
        }
    }

    val liteModeOverrideFlow: Flow<LiteModeOverride> = context.lifeBuddyDataStore.data.map { prefs ->
        LiteModeOverride.fromRaw(prefs[Keys.LITE_MODE_OVERRIDE])
    }

    suspend fun setLiteModeOverride(override: LiteModeOverride) {
        context.lifeBuddyDataStore.edit { prefs ->
            prefs[Keys.LITE_MODE_OVERRIDE] = override.name
        }
    }

    val lastBackupExportMillisFlow: Flow<Long> = context.lifeBuddyDataStore.data.map { prefs ->
        prefs[Keys.LAST_BACKUP_EXPORT_MILLIS] ?: 0L
    }

    suspend fun setLastBackupExportMillis(timestampMillis: Long) {
        context.lifeBuddyDataStore.edit { prefs ->
            prefs[Keys.LAST_BACKUP_EXPORT_MILLIS] = timestampMillis
        }
    }

    suspend fun mergeRestoredHabitLogs(
        uid: String,
        entries: List<HabitLogBackupEntry>
    ) {
        if (entries.isEmpty()) return
        context.lifeBuddyDataStore.edit { prefs ->
            val key = if (uid == GUEST_UID) Keys.GUEST_HABIT_LOGS_JSON else Keys.CACHED_HABIT_LOGS_JSON
            val existing = decodeHabitLogsJson(prefs[key]).orEmpty().associateBy { it.dateKey }.toMutableMap()
            entries.forEach { entry ->
                existing[entry.dateKey] = DailyHabitLog(
                    id = entry.dateKey,
                    userId = uid,
                    dateKey = entry.dateKey,
                    waterCompletedCount = entry.waterCompletedCount,
                    movementCount = entry.movementCount,
                    morningRoutineDone = entry.morningRoutineDone,
                    bedtimeRoutineDone = entry.bedtimeRoutineDone
                )
            }
            val merged = existing.values.sortedByDescending { it.dateKey }.take(90)
            prefs[key] = encodeHabitLogsJson(merged)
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
            val updated = (existing + fingerprint).takeLast(60)
            prefs[Keys.WATER_CLIP_FINGERPRINTS_JSON] = encodeWaterClipFingerprintsJson(updated)
        }
    }

    suspend fun getActivityClipFingerprints(): List<WaterClipFingerprint> {
        val raw = context.lifeBuddyDataStore.data.first()[Keys.ACTIVITY_CLIP_FINGERPRINTS_JSON]
        return decodeWaterClipFingerprintsJson(raw)
    }

    suspend fun saveVerifiedActivityClipFingerprint(fingerprint: WaterClipFingerprint) {
        if (fingerprint.sha256.isBlank()) return
        context.lifeBuddyDataStore.edit { prefs ->
            val existing = decodeWaterClipFingerprintsJson(prefs[Keys.ACTIVITY_CLIP_FINGERPRINTS_JSON])
            if (existing.any { it.sha256.equals(fingerprint.sha256, ignoreCase = true) }) {
                return@edit
            }
            val updated = (existing + fingerprint).takeLast(60)
            prefs[Keys.ACTIVITY_CLIP_FINGERPRINTS_JSON] = encodeWaterClipFingerprintsJson(updated)
        }
    }

    suspend fun getWaterPhotoFingerprints(): List<WaterClipFingerprint> {
        val raw = context.lifeBuddyDataStore.data.first()[Keys.WATER_PHOTO_FINGERPRINTS_JSON]
        return decodeWaterClipFingerprintsJson(raw)
    }

    suspend fun saveVerifiedWaterPhotoFingerprint(fingerprint: WaterClipFingerprint) {
        if (fingerprint.sha256.isBlank()) return
        context.lifeBuddyDataStore.edit { prefs ->
            val existing = decodeWaterClipFingerprintsJson(prefs[Keys.WATER_PHOTO_FINGERPRINTS_JSON])
            if (existing.any { it.sha256.equals(fingerprint.sha256, ignoreCase = true) }) {
                return@edit
            }
            val updated = (existing + fingerprint).takeLast(60)
            prefs[Keys.WATER_PHOTO_FINGERPRINTS_JSON] = encodeWaterClipFingerprintsJson(updated)
        }
    }

    fun kidHabitIntegrityFlow(kidId: String): Flow<HabitIntegrityState> =
        context.lifeBuddyDataStore.data.map { prefs ->
            decodeHabitIntegrityJson(prefs[Keys.kidKey(kidId, "habit_integrity")]) ?: HabitIntegrityState()
        }

    suspend fun getKidHabitIntegrity(kidId: String): HabitIntegrityState {
        val prefs = context.lifeBuddyDataStore.data.first()
        return decodeHabitIntegrityJson(prefs[Keys.kidKey(kidId, "habit_integrity")]) ?: HabitIntegrityState()
    }

    suspend fun saveKidHabitIntegrity(kidId: String, state: HabitIntegrityState) {
        context.lifeBuddyDataStore.edit { prefs ->
            prefs[Keys.kidKey(kidId, "habit_integrity")] = encodeHabitIntegrityJson(state)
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

    suspend fun startManualSleepLock(
        nowMillis: Long,
        durationHours: Int = DEFAULT_SLEEP_LOCK_DURATION_HOURS
    ): SleepLockConfig {
        val safeHours = durationHours.coerceIn(1, MAX_SLEEP_LOCK_DURATION_HOURS)
        val endMillis = nowMillis + safeHours * 3_600_000L
        var resultConfig = SleepLockConfig()
        context.lifeBuddyDataStore.edit { prefs ->
            val current = decodeSleepLockConfigJson(prefs[Keys.SLEEP_LOCK_CONFIG_JSON]) ?: SleepLockConfig()
            val updated = current.copy(
                overrideUntilMillis = 0L,
                manualLockStartMillis = nowMillis,
                manualLockUntilMillis = endMillis,
                manualLockDurationHours = safeHours
            )
            resultConfig = updated
            prefs[Keys.SLEEP_LOCK_CONFIG_JSON] = encodeSleepLockConfigJson(updated)
        }
        return resultConfig
    }

    suspend fun clearManualSleepLock() {
        context.lifeBuddyDataStore.edit { prefs ->
            val current = decodeSleepLockConfigJson(prefs[Keys.SLEEP_LOCK_CONFIG_JSON]) ?: SleepLockConfig()
            prefs[Keys.SLEEP_LOCK_CONFIG_JSON] = encodeSleepLockConfigJson(
                current.copy(
                    manualLockStartMillis = 0L,
                    manualLockUntilMillis = 0L
                )
            )
        }
    }

    suspend fun setSleepLockOverrideUntil(untilMillis: Long) {
        context.lifeBuddyDataStore.edit { prefs ->
            val current = decodeSleepLockConfigJson(prefs[Keys.SLEEP_LOCK_CONFIG_JSON]) ?: SleepLockConfig()
            prefs[Keys.SLEEP_LOCK_CONFIG_JSON] = encodeSleepLockConfigJson(
                current.copy(
                    overrideUntilMillis = untilMillis.coerceAtLeast(0L),
                    manualLockStartMillis = 0L,
                    manualLockUntilMillis = 0L
                )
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

    suspend fun getActiveKidId(): String {
        val prefs = context.lifeBuddyDataStore.data.first()
        return resolveFamilyRegistry(prefs).activeKidId
    }

    suspend fun getFamilyRegistry(): FamilyRegistry {
        val prefs = context.lifeBuddyDataStore.data.first()
        return resolveFamilyRegistry(prefs)
    }

    suspend fun switchActiveKid(kidId: String) {
        context.lifeBuddyDataStore.edit { prefs ->
            val current = resolveFamilyRegistry(prefs)
            if (current.kids.any { it.id == kidId }) {
                prefs[Keys.FAMILY_REGISTRY_JSON] = FamilyDataCodecs.encodeFamilyRegistryJson(
                    current.copy(activeKidId = kidId)
                )
            }
        }
    }

    suspend fun addFamilyKid(name: String, avatarEmoji: String): FamilyKidProfile {
        val cleanName = name.trim().take(28).ifBlank { "Buddy" }
        val cleanEmoji = avatarEmoji.trim().take(4).ifBlank { "🌟" }
        val created = FamilyKidProfile(
            id = "kid_${System.currentTimeMillis()}_${(10..99).random()}",
            name = cleanName,
            avatarEmoji = cleanEmoji,
            createdAtMillis = System.currentTimeMillis()
        )
        context.lifeBuddyDataStore.edit { prefs ->
            val current = resolveFamilyRegistry(prefs)
            val updatedKids = current.kids + created
            val parentPinHash = readKidProfile(prefs, current.activeKidId, GUEST_UID, "Buddy").guardianPinHash
            val newProfile = defaultProfile(GUEST_UID, cleanName).copy(
                avatarEmoji = cleanEmoji,
                guardianPinHash = parentPinHash
            )
            prefs[Keys.kidKey(created.id, "profile")] = encodeProfileJson(newProfile)
            prefs[Keys.kidKey(created.id, "schedules")] = encodeSchedulesJson(defaultSchedules(GUEST_UID))
            prefs[Keys.kidKey(created.id, "routines")] = encodeRoutinesJson(defaultRoutines(GUEST_UID))
            prefs[Keys.kidKey(created.id, "achievements")] = encodeAchievementsJson(defaultAchievements(GUEST_UID))
            val today = LifeBuddyRepository.todayDateKey()
            prefs[Keys.kidKey(created.id, "habit_logs")] = encodeHabitLogsJson(
                listOf(DailyHabitLog(id = today, userId = GUEST_UID, dateKey = today))
            )
            prefs[Keys.FAMILY_REGISTRY_JSON] = FamilyDataCodecs.encodeFamilyRegistryJson(
                current.copy(activeKidId = created.id, kids = updatedKids)
            )
        }
        return created
    }

    suspend fun deleteFamilyKid(kidId: String): Boolean {
        var deleted = false
        context.lifeBuddyDataStore.edit { prefs ->
            val current = resolveFamilyRegistry(prefs)
            if (current.kids.size <= 1) return@edit
            val remaining = current.kids.filterNot { it.id == kidId }
            if (remaining.size == current.kids.size) return@edit
            val nextActive = if (current.activeKidId == kidId) remaining.first().id else current.activeKidId
            prefs[Keys.FAMILY_REGISTRY_JSON] = FamilyDataCodecs.encodeFamilyRegistryJson(
                current.copy(activeKidId = nextActive, kids = remaining)
            )
            deleted = true
        }
        return deleted
    }

    fun kidProfileFlow(kidId: String, uid: String, defaultName: String): Flow<UserProfile> =
        context.lifeBuddyDataStore.data.map { prefs ->
            readKidProfile(prefs, kidId, uid, defaultName)
        }

    suspend fun saveKidProfile(kidId: String, profile: UserProfile) {
        context.lifeBuddyDataStore.edit { prefs ->
            val encoded = encodeProfileJson(profile)
            prefs[Keys.kidKey(kidId, "profile")] = encoded
            if (kidId == DEFAULT_KID_ID) {
                prefs[Keys.GUEST_PROFILE_JSON] = encoded
            }
            val reg = resolveFamilyRegistry(prefs)
            val updatedKids = reg.kids.map {
                if (it.id == kidId) it.copy(name = profile.childName.ifBlank { it.name }, avatarEmoji = profile.avatarEmoji.ifBlank { it.avatarEmoji }) else it
            }
            prefs[Keys.FAMILY_REGISTRY_JSON] = FamilyDataCodecs.encodeFamilyRegistryJson(reg.copy(kids = updatedKids))
        }
    }

    fun kidSchedulesFlow(kidId: String, uid: String): Flow<List<ScheduleItem>> =
        context.lifeBuddyDataStore.data.map { prefs ->
            readKidSchedules(prefs, kidId, uid)
        }

    suspend fun saveKidSchedules(kidId: String, schedules: List<ScheduleItem>) {
        context.lifeBuddyDataStore.edit { prefs ->
            val encoded = encodeSchedulesJson(schedules)
            prefs[Keys.kidKey(kidId, "schedules")] = encoded
            if (kidId == DEFAULT_KID_ID) {
                prefs[Keys.GUEST_SCHEDULES_JSON] = encoded
            }
            prefs[Keys.CACHED_SCHEDULES_JSON] = encoded
        }
    }

    fun kidRoutinesFlow(kidId: String, uid: String): Flow<List<RoutineTask>> =
        context.lifeBuddyDataStore.data.map { prefs ->
            readKidRoutines(prefs, kidId, uid)
        }

    suspend fun saveKidRoutines(kidId: String, routines: List<RoutineTask>) {
        context.lifeBuddyDataStore.edit { prefs ->
            val encoded = encodeRoutinesJson(routines)
            prefs[Keys.kidKey(kidId, "routines")] = encoded
            if (kidId == DEFAULT_KID_ID) {
                prefs[Keys.GUEST_ROUTINES_JSON] = encoded
            }
        }
    }

    fun kidHabitLogsFlow(kidId: String, uid: String): Flow<List<DailyHabitLog>> =
        context.lifeBuddyDataStore.data.map { prefs ->
            readKidHabitLogs(prefs, kidId, uid)
        }

    suspend fun saveKidHabitLogs(kidId: String, logs: List<DailyHabitLog>) {
        context.lifeBuddyDataStore.edit { prefs ->
            val encoded = encodeHabitLogsJson(logs)
            prefs[Keys.kidKey(kidId, "habit_logs")] = encoded
            if (kidId == DEFAULT_KID_ID) {
                prefs[Keys.GUEST_HABIT_LOGS_JSON] = encoded
            }
        }
    }

    fun kidAchievementsFlow(kidId: String, uid: String): Flow<List<AchievementBadge>> =
        context.lifeBuddyDataStore.data.map { prefs ->
            readKidAchievements(prefs, kidId, uid)
        }

    suspend fun saveKidAchievements(kidId: String, badges: List<AchievementBadge>) {
        context.lifeBuddyDataStore.edit { prefs ->
            val encoded = encodeAchievementsJson(badges)
            prefs[Keys.kidKey(kidId, "achievements")] = encoded
            if (kidId == DEFAULT_KID_ID) {
                prefs[Keys.GUEST_ACHIEVEMENTS_JSON] = encoded
            }
        }
    }

    fun kidMascotConfigFlow(kidId: String): Flow<MascotConfig> =
        context.lifeBuddyDataStore.data.map { prefs ->
            readKidMascotConfig(prefs, kidId)
        }

    suspend fun saveKidMascotConfig(kidId: String, config: MascotConfig) {
        val cleanName = config.name.trim().take(24).ifBlank { "Sprout" }
        val sanitized = config.copy(name = cleanName)
        context.lifeBuddyDataStore.edit { prefs ->
            val encoded = encodeMascotConfigJson(sanitized)
            prefs[Keys.kidKey(kidId, "mascot")] = encoded
            if (kidId == DEFAULT_KID_ID) {
                prefs[Keys.MASCOT_CONFIG_JSON] = encoded
            }
        }
    }

    suspend fun updateKidMascotStatusMessage(kidId: String, message: String) {
        val clean = message.trim().take(220)
        if (clean.isBlank()) return
        context.lifeBuddyDataStore.edit { prefs ->
            val current = readKidMascotConfig(prefs, kidId)
            val encoded = encodeMascotConfigJson(current.copy(latestUpdate = clean))
            prefs[Keys.kidKey(kidId, "mascot")] = encoded
            if (kidId == DEFAULT_KID_ID) {
                prefs[Keys.MASCOT_CONFIG_JSON] = encoded
            }
        }
    }

    fun kidMascotInventoryFlow(kidId: String): Flow<MascotInventory> =
        context.lifeBuddyDataStore.data.map { prefs ->
            FamilyDataCodecs.decodeMascotInventoryJson(prefs[Keys.kidKey(kidId, "mascot_inventory")])
                ?: MascotInventory()
        }

    suspend fun saveKidMascotInventory(kidId: String, inventory: MascotInventory) {
        context.lifeBuddyDataStore.edit { prefs ->
            prefs[Keys.kidKey(kidId, "mascot_inventory")] = FamilyDataCodecs.encodeMascotInventoryJson(inventory)
        }
    }

    fun kidMascotBondFlow(kidId: String): Flow<MascotBondState> =
        context.lifeBuddyDataStore.data.map { prefs ->
            FamilyDataCodecs.decodeMascotBondJson(prefs[Keys.kidKey(kidId, "mascot_bond")])
                ?: MascotBondState()
        }

    suspend fun saveKidMascotBond(kidId: String, bondState: MascotBondState) {
        context.lifeBuddyDataStore.edit { prefs ->
            prefs[Keys.kidKey(kidId, "mascot_bond")] = FamilyDataCodecs.encodeMascotBondJson(bondState)
        }
    }

    val cachedOnlineRoomCatalogFlow: Flow<List<RoomFurnitureItem>> =
        context.lifeBuddyDataStore.data.map { prefs ->
            FamilyDataCodecs.decodeRoomCatalogJson(prefs[Keys.CACHED_ROOM_CATALOG_JSON]) ?: emptyList()
        }

    suspend fun saveCachedOnlineRoomCatalog(items: List<RoomFurnitureItem>) {
        context.lifeBuddyDataStore.edit { prefs ->
            prefs[Keys.CACHED_ROOM_CATALOG_JSON] = FamilyDataCodecs.encodeRoomCatalogJson(items)
        }
    }

    fun kidCozyRoomStateFlow(kidId: String): Flow<CozyRoomState> =
        context.lifeBuddyDataStore.data.map { prefs ->
            FamilyDataCodecs.decodeCozyRoomStateJson(prefs[Keys.kidKey(kidId, "cozy_room")])
                ?: CozyRoomState()
        }

    suspend fun saveKidCozyRoomState(kidId: String, roomState: CozyRoomState) {
        context.lifeBuddyDataStore.edit { prefs ->
            prefs[Keys.kidKey(kidId, "cozy_room")] = FamilyDataCodecs.encodeCozyRoomStateJson(roomState)
        }
    }

    fun kidStorybooksFlow(kidId: String): Flow<List<GeneratedStorybook>> =
        context.lifeBuddyDataStore.data.map { prefs ->
            FamilyDataCodecs.decodeStorybooksJson(prefs[Keys.kidKey(kidId, "storybooks")])
        }

    suspend fun saveKidStorybooks(kidId: String, books: List<GeneratedStorybook>) {
        context.lifeBuddyDataStore.edit { prefs ->
            prefs[Keys.kidKey(kidId, "storybooks")] = FamilyDataCodecs.encodeStorybooksJson(books)
        }
    }

    fun kidVoiceCheerFlow(kidId: String): Flow<Boolean> =
        context.lifeBuddyDataStore.data.map { prefs ->
            prefs[Keys.kidKey(kidId, "voice_cheer_enabled")]?.toBooleanStrictOrNull() ?: true
        }

    suspend fun saveKidVoiceCheerEnabled(kidId: String, enabled: Boolean) {
        context.lifeBuddyDataStore.edit { prefs ->
            prefs[Keys.kidKey(kidId, "voice_cheer_enabled")] = enabled.toString()
        }
    }

    fun kidVoicePrefsFlow(kidId: String): Flow<VoicePreferencesState> =
        context.lifeBuddyDataStore.data.map { prefs ->
            FamilyDataCodecs.decodeVoicePrefsJson(prefs[Keys.kidKey(kidId, "voice_prefs")])
                ?: VoicePreferencesState()
        }

    suspend fun saveKidVoicePrefs(kidId: String, state: VoicePreferencesState) {
        context.lifeBuddyDataStore.edit { prefs ->
            prefs[Keys.kidKey(kidId, "voice_prefs")] = FamilyDataCodecs.encodeVoicePrefsJson(state)
        }
    }

    fun kidStarRewardsFlow(kidId: String): Flow<StarRewardsState> =
        context.lifeBuddyDataStore.data.map { prefs ->
            readKidStarRewards(prefs, kidId)
        }

    suspend fun saveKidStarRewards(kidId: String, state: StarRewardsState) {
        context.lifeBuddyDataStore.edit { prefs ->
            val encoded = encodeStarRewardsJson(state)
            prefs[Keys.kidKey(kidId, "star_rewards")] = encoded
            if (kidId == DEFAULT_KID_ID) {
                prefs[Keys.STAR_REWARDS_JSON] = encoded
            }
        }
    }

    suspend fun earnKidStars(
        kidId: String,
        title: String,
        emoji: String,
        stars: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): StarRewardsState {
        var result = StarRewardsState()
        context.lifeBuddyDataStore.edit { prefs ->
            val current = readKidStarRewards(prefs, kidId)
            val updated = applyStarEarn(current, title, emoji, stars, nowMillis)
            val encoded = encodeStarRewardsJson(updated)
            prefs[Keys.kidKey(kidId, "star_rewards")] = encoded
            if (kidId == DEFAULT_KID_ID) {
                prefs[Keys.STAR_REWARDS_JSON] = encoded
            }
            result = updated
        }
        return result
    }

    suspend fun redeemKidRewardItem(
        kidId: String,
        item: BuddyRewardItem,
        nowMillis: Long = System.currentTimeMillis()
    ): Pair<StarRewardsState, Boolean> {
        var result: Pair<StarRewardsState, Boolean> = StarRewardsState() to false
        context.lifeBuddyDataStore.edit { prefs ->
            val current = readKidStarRewards(prefs, kidId)
            val pair = applyStarRedeem(current, item, nowMillis)
            if (pair.second) {
                val encoded = encodeStarRewardsJson(pair.first)
                prefs[Keys.kidKey(kidId, "star_rewards")] = encoded
                if (kidId == DEFAULT_KID_ID) {
                    prefs[Keys.STAR_REWARDS_JSON] = encoded
                }
            }
            result = pair
        }
        return result
    }

    fun kidStreakStateFlow(kidId: String): Flow<StreakState> =
        context.lifeBuddyDataStore.data.map { prefs ->
            readKidStreak(prefs, kidId)
        }

    suspend fun saveKidStreakState(kidId: String, state: StreakState) {
        context.lifeBuddyDataStore.edit { prefs ->
            prefs[Keys.kidKey(kidId, "streak")] = FamilyDataCodecs.encodeStreakJson(state)
        }
    }

    fun kidDailyQuestsFlow(kidId: String): Flow<List<DailyQuest>> =
        context.lifeBuddyDataStore.data.map { prefs ->
            val today = LifeBuddyRepository.todayDateKey()
            val stored = FamilyDataCodecs.decodeDailyQuestsJson(prefs[Keys.kidKey(kidId, "daily_quests")])
            if (stored != null && stored.isNotEmpty() && stored.first().dateKey == today) {
                stored
            } else {
                generateDailyQuests(kidId, today)
            }
        }

    suspend fun saveKidDailyQuests(kidId: String, quests: List<DailyQuest>) {
        context.lifeBuddyDataStore.edit { prefs ->
            prefs[Keys.kidKey(kidId, "daily_quests")] = FamilyDataCodecs.encodeDailyQuestsJson(quests)
        }
    }

    fun kidMorningSummaryFlow(kidId: String): Flow<MorningSummaryState> =
        context.lifeBuddyDataStore.data.map { prefs ->
            val today = LifeBuddyRepository.todayDateKey()
            val stored = FamilyDataCodecs.decodeMorningSummaryJson(prefs[Keys.kidKey(kidId, "morning_summary")])
            if (stored != null && stored.dateKey == today) {
                stored
            } else {
                MorningSummaryState(dateKey = today, dismissed = false, checkInDone = false)
            }
        }

    suspend fun saveKidMorningSummary(kidId: String, summary: MorningSummaryState) {
        context.lifeBuddyDataStore.edit { prefs ->
            prefs[Keys.kidKey(kidId, "morning_summary")] = FamilyDataCodecs.encodeMorningSummaryJson(summary)
        }
    }

    suspend fun recordNightSleepCelebration(kidId: String, sleepHoursLabel: String, starsEarned: Int) {
        val today = LifeBuddyRepository.todayDateKey()
        context.lifeBuddyDataStore.edit { prefs ->
            val current = FamilyDataCodecs.decodeMorningSummaryJson(prefs[Keys.kidKey(kidId, "morning_summary")])
            val updated = if (current != null && current.dateKey == today) {
                current.copy(sleepHoursLabel = sleepHoursLabel, sleepStarsEarnedToday = maxOf(current.sleepStarsEarnedToday, starsEarned))
            } else {
                MorningSummaryState(
                    dateKey = today,
                    sleepHoursLabel = sleepHoursLabel,
                    sleepStarsEarnedToday = starsEarned,
                    dismissed = false,
                    checkInDone = false
                )
            }
            prefs[Keys.kidKey(kidId, "morning_summary")] = FamilyDataCodecs.encodeMorningSummaryJson(updated)
        }
    }

    fun kidDreamEntriesFlow(kidId: String): Flow<List<DreamCheckInEntry>> =
        context.lifeBuddyDataStore.data.map { prefs ->
            FamilyDataCodecs.decodeDreamEntriesJson(prefs[Keys.kidKey(kidId, "dream_entries")])
        }

    suspend fun addKidDreamEntry(kidId: String, entry: DreamCheckInEntry) {
        context.lifeBuddyDataStore.edit { prefs ->
            val current = FamilyDataCodecs.decodeDreamEntriesJson(prefs[Keys.kidKey(kidId, "dream_entries")])
            val next = (listOf(entry) + current.filterNot { it.dateKey == entry.dateKey }).take(21)
            prefs[Keys.kidKey(kidId, "dream_entries")] = FamilyDataCodecs.encodeDreamEntriesJson(next)
        }
    }

    fun kidScreenTimeFlow(kidId: String): Flow<DailyScreenTimeState> =
        context.lifeBuddyDataStore.data.map { prefs ->
            val today = LifeBuddyRepository.todayDateKey()
            val raw = prefs[Keys.kidKey(kidId, "screen_time")]
            if (raw.isNullOrBlank() && kidId == DEFAULT_KID_ID) {
                val storedDate = prefs[Keys.SCREEN_TIME_DATE_KEY] ?: today
                val limit = clampScreenTimeLimit(prefs[Keys.SCREEN_TIME_LIMIT_MINUTES] ?: MAX_DAILY_SCREEN_TIME_MINUTES)
                if (storedDate != today) {
                    DailyScreenTimeState(dateKey = today, usedMinutes = 0, dailyLimitMinutes = limit, resetsEarnedToday = 0)
                } else {
                    DailyScreenTimeState(
                        dateKey = today,
                        usedMinutes = (prefs[Keys.SCREEN_TIME_USED_MINUTES] ?: 0).coerceAtLeast(0),
                        dailyLimitMinutes = limit,
                        resetsEarnedToday = (prefs[Keys.SCREEN_TIME_RESETS_TODAY] ?: 0).coerceAtLeast(0)
                    )
                }
            } else if (!raw.isNullOrBlank()) {
                try {
                    val obj = JSONObject(raw)
                    val storedDate = obj.optString("dateKey", today)
                    val limit = clampScreenTimeLimit(obj.optInt("dailyLimitMinutes", MAX_DAILY_SCREEN_TIME_MINUTES))
                    if (storedDate != today) {
                        DailyScreenTimeState(dateKey = today, usedMinutes = 0, dailyLimitMinutes = limit, resetsEarnedToday = 0)
                    } else {
                        DailyScreenTimeState(
                            dateKey = today,
                            usedMinutes = obj.optInt("usedMinutes", 0).coerceAtLeast(0),
                            dailyLimitMinutes = limit,
                            resetsEarnedToday = obj.optInt("resetsEarnedToday", 0).coerceAtLeast(0)
                        )
                    }
                } catch (_: Exception) {
                    DailyScreenTimeState(dateKey = today, usedMinutes = 0, dailyLimitMinutes = MAX_DAILY_SCREEN_TIME_MINUTES)
                }
            } else {
                DailyScreenTimeState(dateKey = today, usedMinutes = 0, dailyLimitMinutes = MAX_DAILY_SCREEN_TIME_MINUTES)
            }
        }

    suspend fun addKidScreenTimeMinutes(kidId: String, delta: Int) {
        if (delta <= 0) return
        val today = LifeBuddyRepository.todayDateKey()
        context.lifeBuddyDataStore.edit { prefs ->
            val current = readKidScreenTime(prefs, kidId, today)
            val updated = current.copy(usedMinutes = (current.usedMinutes + delta).coerceAtMost(current.clampedLimitMinutes))
            saveKidScreenTimePrefs(prefs, kidId, updated)
        }
    }

    suspend fun setKidScreenTimeLimitMinutes(kidId: String, limitMinutes: Int) {
        val today = LifeBuddyRepository.todayDateKey()
        val clamped = clampScreenTimeLimit(limitMinutes)
        context.lifeBuddyDataStore.edit { prefs ->
            val current = readKidScreenTime(prefs, kidId, today)
            saveKidScreenTimePrefs(prefs, kidId, current.copy(dailyLimitMinutes = clamped))
        }
    }

    suspend fun resetKidScreenTimeAfterActivity(kidId: String) {
        val today = LifeBuddyRepository.todayDateKey()
        context.lifeBuddyDataStore.edit { prefs ->
            val current = readKidScreenTime(prefs, kidId, today)
            saveKidScreenTimePrefs(prefs, kidId, current.copy(usedMinutes = 0, resetsEarnedToday = current.resetsEarnedToday + 1))
        }
    }

    suspend fun getHabitLockdownConfig(): HabitLockdownConfig {
        val prefs = context.lifeBuddyDataStore.data.first()
        return FamilyDataCodecs.decodeHabitLockdownConfigJson(prefs[Keys.HABIT_LOCKDOWN_CONFIG_JSON])
            ?: HabitLockdownConfig()
    }

    suspend fun saveHabitLockdownConfig(config: HabitLockdownConfig) {
        context.lifeBuddyDataStore.edit { prefs ->
            prefs[Keys.HABIT_LOCKDOWN_CONFIG_JSON] = FamilyDataCodecs.encodeHabitLockdownConfigJson(config)
        }
    }

    fun kidHabitLockdownStateFlow(kidId: String): Flow<HabitLockdownState> =
        context.lifeBuddyDataStore.data.map { prefs ->
            readKidHabitLockdownState(prefs, kidId)
        }

    suspend fun getKidHabitLockdownState(kidId: String): HabitLockdownState {
        val prefs = context.lifeBuddyDataStore.data.first()
        return readKidHabitLockdownState(prefs, kidId)
    }

    suspend fun saveKidHabitLockdownState(kidId: String, state: HabitLockdownState) {
        context.lifeBuddyDataStore.edit { prefs ->
            prefs[Keys.kidKey(kidId, "habit_lockdown_state")] = FamilyDataCodecs.encodeHabitLockdownStateJson(state)
        }
    }

    suspend fun getRotatingPasscodeState(): RotatingPasscodeState {
        val prefs = context.lifeBuddyDataStore.data.first()
        return FamilyDataCodecs.decodeRotatingPasscodeStateJson(prefs[Keys.ROTATING_PASSCODE_STATE_JSON])
            ?: RotatingPasscodeState()
    }

    suspend fun saveRotatingPasscodeState(state: RotatingPasscodeState) {
        context.lifeBuddyDataStore.edit { prefs ->
            prefs[Keys.ROTATING_PASSCODE_STATE_JSON] = FamilyDataCodecs.encodeRotatingPasscodeStateJson(state)
        }
    }

    suspend fun getAppGuardConfig(): AppGuardConfig {
        val prefs = context.lifeBuddyDataStore.data.first()
        return FamilyDataCodecs.decodeAppGuardConfigJson(prefs[Keys.APP_GUARD_CONFIG_JSON])
            ?: AppGuardConfig()
    }

    suspend fun saveAppGuardConfig(config: AppGuardConfig) {
        context.lifeBuddyDataStore.edit { prefs ->
            prefs[Keys.APP_GUARD_CONFIG_JSON] = FamilyDataCodecs.encodeAppGuardConfigJson(config)
        }
    }

    suspend fun getStarRewardsState(): StarRewardsState {
        val prefs = context.lifeBuddyDataStore.data.first()
        val activeKid = resolveFamilyRegistry(prefs).activeKidId
        return readKidStarRewards(prefs, activeKid)
    }

    suspend fun earnStars(title: String, emoji: String, stars: Int, nowMillis: Long = System.currentTimeMillis()): StarRewardsState {
        val activeKid = getActiveKidId()
        return earnKidStars(activeKid, title, emoji, stars, nowMillis)
    }

    suspend fun redeemRewardItem(item: BuddyRewardItem, nowMillis: Long = System.currentTimeMillis()): Pair<StarRewardsState, Boolean> {
        val activeKid = getActiveKidId()
        return redeemKidRewardItem(activeKid, item, nowMillis)
    }

    suspend fun saveRewardCatalog(catalog: List<BuddyRewardItem>) {
        val activeKid = getActiveKidId()
        context.lifeBuddyDataStore.edit { prefs ->
            val current = readKidStarRewards(prefs, activeKid)
            val updated = current.copy(catalog = catalog)
            val encoded = encodeStarRewardsJson(updated)
            prefs[Keys.kidKey(activeKid, "star_rewards")] = encoded
            if (activeKid == DEFAULT_KID_ID) {
                prefs[Keys.STAR_REWARDS_JSON] = encoded
            }
        }
    }

    suspend fun recordTamperEvent(type: TamperEventType, message: String, nowMillis: Long = System.currentTimeMillis()) {
        context.lifeBuddyDataStore.edit { prefs ->
            val current = decodeTamperEventsJson(prefs[Keys.TAMPER_EVENTS_JSON])
            val latest = current.firstOrNull()
            // Avoid spamming duplicate back-to-back events of the exact same type & message within 60 seconds
            if (latest != null && latest.type == type && latest.message == message && kotlin.math.abs(nowMillis - latest.timestampMillis) < 60_000L) {
                return@edit
            }
            val next = TamperEvent(
                id = "tamper_${nowMillis}_${(100..999).random()}",
                type = type,
                message = message.take(180),
                timestampMillis = nowMillis
            )
            prefs[Keys.TAMPER_EVENTS_JSON] = encodeTamperEventsJson((listOf(next) + current).take(50))
        }
    }

    suspend fun clearTamperEvents() {
        context.lifeBuddyDataStore.edit { prefs ->
            prefs.remove(Keys.TAMPER_EVENTS_JSON)
        }
    }

    suspend fun getWidgetStyleConfig(): WidgetStyleConfig {
        val raw = context.lifeBuddyDataStore.data.first()[Keys.WIDGET_STYLE_CONFIG_JSON]
        return decodeWidgetStyleConfigJson(raw) ?: WidgetStyleConfig()
    }

    suspend fun saveWidgetStyleConfig(config: WidgetStyleConfig) {
        val sanitized = config.copy(
            mascotBadgeEmoji = config.mascotBadgeEmoji.ifBlank { "🌳" }.take(8),
            customGreeting = config.customGreeting.trim().take(48).ifBlank { "Stay hydrated & shine!" }
        )
        context.lifeBuddyDataStore.edit { prefs ->
            prefs[Keys.WIDGET_STYLE_CONFIG_JSON] = encodeWidgetStyleConfigJson(sanitized)
            val snap = decodeWidgetSnapshotJson(prefs[Keys.WIDGET_SNAPSHOT_JSON]) ?: WidgetSnapshotData()
            prefs[Keys.WIDGET_SNAPSHOT_JSON] = encodeWidgetSnapshotJson(snap.copy(styleConfig = sanitized))
        }
    }

    suspend fun getWidgetSnapshot(): WidgetSnapshotData {
        val prefs = context.lifeBuddyDataStore.data.first()
        val snap = decodeWidgetSnapshotJson(prefs[Keys.WIDGET_SNAPSHOT_JSON]) ?: WidgetSnapshotData()
        val style = decodeWidgetStyleConfigJson(prefs[Keys.WIDGET_STYLE_CONFIG_JSON]) ?: snap.styleConfig
        val activeKid = resolveFamilyRegistry(prefs).activeKidId
        val stars = readKidStarRewards(prefs, activeKid).starBalance
        return snap.copy(styleConfig = style, starBalance = stars)
    }

    suspend fun saveWidgetSnapshot(snapshot: WidgetSnapshotData) {
        context.lifeBuddyDataStore.edit { prefs ->
            prefs[Keys.WIDGET_SNAPSHOT_JSON] = encodeWidgetSnapshotJson(snapshot)
        }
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
            put("voiceCheerEnabled", profile.voiceCheerEnabled)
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
        put("voiceCheerEnabled", profile.voiceCheerEnabled)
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
                voiceCheerEnabled = obj.optBoolean("voiceCheerEnabled", true),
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
                put("rewardStars", b.rewardStars)
                put("unlocked", b.unlocked)
            })
        }
    }.toString()

    private fun decodeAchievementsJson(raw: String?): List<AchievementBadge>? {
        if (raw.isNullOrBlank()) return null
        return try {
            val arr = JSONArray(raw)
            val parsed = buildList {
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
                            rewardStars = obj.optInt("rewardStars", 15).coerceIn(5, 100),
                            unlocked = obj.optBoolean("unlocked", false)
                        )
                    )
                }
            }
            val uid = parsed.firstOrNull()?.userId?.ifBlank { GUEST_UID } ?: GUEST_UID
            val existingIds = parsed.map { it.id }.toSet()
            parsed + defaultAchievements(uid).filter { it.id !in existingIds }
        } catch (_: Exception) {
            null
        }
    }

    private fun resolveFamilyRegistry(prefs: Preferences): FamilyRegistry {
        val existing = FamilyDataCodecs.decodeFamilyRegistryJson(prefs[Keys.FAMILY_REGISTRY_JSON])
        if (existing != null) return existing
        val primary = decodeProfileJson(prefs[Keys.GUEST_PROFILE_JSON], GUEST_UID)
        return FamilyRegistry(
            activeKidId = DEFAULT_KID_ID,
            kids = listOf(
                FamilyKidProfile(
                    id = DEFAULT_KID_ID,
                    name = primary?.childName?.ifBlank { "Buddy" } ?: "Buddy",
                    avatarEmoji = primary?.avatarEmoji?.ifBlank { "🌿" } ?: "🌿",
                    createdAtMillis = 0L
                )
            )
        )
    }

    private fun readKidProfile(prefs: Preferences, kidId: String, uid: String, defaultName: String): UserProfile {
        val raw = prefs[Keys.kidKey(kidId, "profile")]
            ?: if (kidId == DEFAULT_KID_ID) prefs[Keys.GUEST_PROFILE_JSON] else null
        return decodeProfileJson(raw, uid) ?: defaultProfile(uid, defaultName)
    }

    private fun readKidSchedules(prefs: Preferences, kidId: String, uid: String): List<ScheduleItem> {
        val raw = prefs[Keys.kidKey(kidId, "schedules")]
            ?: if (kidId == DEFAULT_KID_ID) prefs[Keys.GUEST_SCHEDULES_JSON] else null
        return decodeSchedulesJson(raw) ?: defaultSchedules(uid)
    }

    private fun readKidRoutines(prefs: Preferences, kidId: String, uid: String): List<RoutineTask> {
        val raw = prefs[Keys.kidKey(kidId, "routines")]
            ?: if (kidId == DEFAULT_KID_ID) prefs[Keys.GUEST_ROUTINES_JSON] else null
        return decodeRoutinesJson(raw) ?: defaultRoutines(uid)
    }

    private fun readKidHabitLogs(prefs: Preferences, kidId: String, uid: String): List<DailyHabitLog> {
        val raw = prefs[Keys.kidKey(kidId, "habit_logs")]
            ?: if (kidId == DEFAULT_KID_ID) prefs[Keys.GUEST_HABIT_LOGS_JSON] else null
        val today = LifeBuddyRepository.todayDateKey()
        return decodeHabitLogsJson(raw) ?: listOf(DailyHabitLog(id = today, userId = uid, dateKey = today))
    }

    private fun readKidAchievements(prefs: Preferences, kidId: String, uid: String): List<AchievementBadge> {
        val raw = prefs[Keys.kidKey(kidId, "achievements")]
            ?: if (kidId == DEFAULT_KID_ID) prefs[Keys.GUEST_ACHIEVEMENTS_JSON] else null
        return decodeAchievementsJson(raw) ?: defaultAchievements(uid)
    }

    private fun readKidMascotConfig(prefs: Preferences, kidId: String): MascotConfig {
        val raw = prefs[Keys.kidKey(kidId, "mascot")]
            ?: if (kidId == DEFAULT_KID_ID) prefs[Keys.MASCOT_CONFIG_JSON] else null
        return decodeMascotConfigJson(raw) ?: MascotConfig()
    }

    private fun readKidStarRewards(prefs: Preferences, kidId: String): StarRewardsState {
        val raw = prefs[Keys.kidKey(kidId, "star_rewards")]
            ?: if (kidId == DEFAULT_KID_ID) prefs[Keys.STAR_REWARDS_JSON] else null
        return decodeStarRewardsJson(raw) ?: StarRewardsState()
    }

    private fun readKidStreak(prefs: Preferences, kidId: String): StreakState =
        FamilyDataCodecs.decodeStreakJson(prefs[Keys.kidKey(kidId, "streak")]) ?: StreakState()

    private fun readKidHabitLockdownState(prefs: Preferences, kidId: String): HabitLockdownState {
        val today = LifeBuddyRepository.todayDateKey()
        val stored = FamilyDataCodecs.decodeHabitLockdownStateJson(prefs[Keys.kidKey(kidId, "habit_lockdown_state")])
            ?: return HabitLockdownState(dateKey = today)
        return if (stored.dateKey == today || stored.isLocked) {
            stored
        } else {
            HabitLockdownState(dateKey = today)
        }
    }

    private fun readKidScreenTime(prefs: Preferences, kidId: String, today: String): DailyScreenTimeState {
        val raw = prefs[Keys.kidKey(kidId, "screen_time")]
        if (raw.isNullOrBlank() && kidId == DEFAULT_KID_ID) {
            val storedDate = prefs[Keys.SCREEN_TIME_DATE_KEY] ?: today
            val limit = clampScreenTimeLimit(prefs[Keys.SCREEN_TIME_LIMIT_MINUTES] ?: MAX_DAILY_SCREEN_TIME_MINUTES)
            return if (storedDate != today) {
                DailyScreenTimeState(dateKey = today, usedMinutes = 0, dailyLimitMinutes = limit, resetsEarnedToday = 0)
            } else {
                DailyScreenTimeState(
                    dateKey = today,
                    usedMinutes = (prefs[Keys.SCREEN_TIME_USED_MINUTES] ?: 0).coerceAtLeast(0),
                    dailyLimitMinutes = limit,
                    resetsEarnedToday = (prefs[Keys.SCREEN_TIME_RESETS_TODAY] ?: 0).coerceAtLeast(0)
                )
            }
        }
        if (raw.isNullOrBlank()) return DailyScreenTimeState(dateKey = today, usedMinutes = 0, dailyLimitMinutes = MAX_DAILY_SCREEN_TIME_MINUTES)
        return try {
            val obj = JSONObject(raw)
            val storedDate = obj.optString("dateKey", today)
            val limit = clampScreenTimeLimit(obj.optInt("dailyLimitMinutes", MAX_DAILY_SCREEN_TIME_MINUTES))
            if (storedDate != today) {
                DailyScreenTimeState(dateKey = today, usedMinutes = 0, dailyLimitMinutes = limit, resetsEarnedToday = 0)
            } else {
                DailyScreenTimeState(
                    dateKey = today,
                    usedMinutes = obj.optInt("usedMinutes", 0).coerceAtLeast(0),
                    dailyLimitMinutes = limit,
                    resetsEarnedToday = obj.optInt("resetsEarnedToday", 0).coerceAtLeast(0)
                )
            }
        } catch (_: Exception) {
            DailyScreenTimeState(dateKey = today, usedMinutes = 0, dailyLimitMinutes = MAX_DAILY_SCREEN_TIME_MINUTES)
        }
    }

    private fun saveKidScreenTimePrefs(
        prefs: androidx.datastore.preferences.core.MutablePreferences,
        kidId: String,
        state: DailyScreenTimeState
    ) {
        prefs[Keys.kidKey(kidId, "screen_time")] = JSONObject().apply {
            put("dateKey", state.dateKey)
            put("usedMinutes", state.usedMinutes)
            put("dailyLimitMinutes", state.clampedLimitMinutes)
            put("resetsEarnedToday", state.resetsEarnedToday)
        }.toString()
        if (kidId == DEFAULT_KID_ID) {
            prefs[Keys.SCREEN_TIME_DATE_KEY] = state.dateKey
            prefs[Keys.SCREEN_TIME_USED_MINUTES] = state.usedMinutes
            prefs[Keys.SCREEN_TIME_LIMIT_MINUTES] = state.clampedLimitMinutes
            prefs[Keys.SCREEN_TIME_RESETS_TODAY] = state.resetsEarnedToday
        }
    }

    private fun encodeMascotConfigJson(config: MascotConfig): String = JSONObject().apply {
        put("name", config.name)
        put("species", config.species.name)
        put("palette", config.palette.name)
        put("expression", config.expression.name)
        put("accessory", config.accessory.name)
        put("habitat", config.habitat.name)
        put("roomDecor", config.roomDecor.name)
        put("outfit", config.outfit.name)
        put("petPal", config.petPal.name)
        put("roomEffect", config.roomEffect.name)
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
                roomDecor = MascotRoomDecor.fromRaw(obj.optString("roomDecor")),
                outfit = MascotOutfit.fromRaw(obj.optString("outfit")),
                petPal = MascotPetPal.fromRaw(obj.optString("petPal")),
                roomEffect = MascotRoomEffect.fromRaw(obj.optString("roomEffect")),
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
            put("manualLockStartMillis", config.manualLockStartMillis)
            put("manualLockUntilMillis", config.manualLockUntilMillis)
            put("manualLockDurationHours", config.clampedManualDurationHours)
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
                    overrideUntilMillis = obj.optLong("overrideUntilMillis", 0L),
                    manualLockStartMillis = obj.optLong("manualLockStartMillis", 0L),
                    manualLockUntilMillis = obj.optLong("manualLockUntilMillis", 0L),
                    manualLockDurationHours = obj.optInt("manualLockDurationHours", DEFAULT_SLEEP_LOCK_DURATION_HOURS)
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

        fun encodeStarRewardsJson(state: StarRewardsState): String = JSONObject().apply {
            put("starBalance", state.starBalance)
            put("totalStarsEarned", state.totalStarsEarned)
            put("catalog", JSONArray().apply {
                state.catalog.forEach { item ->
                    put(JSONObject().apply {
                        put("id", item.id)
                        put("title", item.title)
                        put("emoji", item.emoji)
                        put("costStars", item.costStars)
                        put("description", item.description)
                        put("enabled", item.enabled)
                    })
                }
            })
            put("history", JSONArray().apply {
                state.history.forEach { h ->
                    put(JSONObject().apply {
                        put("id", h.id)
                        put("title", h.title)
                        put("emoji", h.emoji)
                        put("deltaStars", h.deltaStars)
                        put("timestampMillis", h.timestampMillis)
                    })
                }
            })
        }.toString()

        fun decodeStarRewardsJson(raw: String?): StarRewardsState? {
            if (raw.isNullOrBlank()) return null
            return try {
                val obj = JSONObject(raw)
                val catArr = obj.optJSONArray("catalog")
                val catalog = if (catArr != null && catArr.length() > 0) {
                    buildList {
                        for (i in 0 until catArr.length()) {
                            val c = catArr.getJSONObject(i)
                            add(
                                BuddyRewardItem(
                                    id = c.optString("id", "rew_$i"),
                                    title = c.optString("title", "Family Reward"),
                                    emoji = c.optString("emoji", "🎁"),
                                    costStars = c.optInt("costStars", 30).coerceAtLeast(5),
                                    description = c.optString("description", ""),
                                    enabled = c.optBoolean("enabled", true)
                                )
                            )
                        }
                    }
                } else {
                    defaultRewardsCatalog()
                }
                val histArr = obj.optJSONArray("history")
                val history = buildList {
                    if (histArr != null) {
                        for (i in 0 until histArr.length()) {
                            val h = histArr.getJSONObject(i)
                            add(
                                StarHistoryEntry(
                                    id = h.optString("id", "h_$i"),
                                    title = h.optString("title", "Buddy Stars"),
                                    emoji = h.optString("emoji", "⭐"),
                                    deltaStars = h.optInt("deltaStars", 0),
                                    timestampMillis = h.optLong("timestampMillis", 0L)
                                )
                            )
                        }
                    }
                }
                StarRewardsState(
                    starBalance = obj.optInt("starBalance", 0).coerceAtLeast(0),
                    totalStarsEarned = obj.optInt("totalStarsEarned", 0).coerceAtLeast(0),
                    catalog = catalog,
                    history = history
                )
            } catch (_: Exception) {
                null
            }
        }

        fun encodeTamperEventsJson(events: List<TamperEvent>): String = JSONArray().apply {
            events.forEach { ev ->
                put(JSONObject().apply {
                    put("id", ev.id)
                    put("type", ev.type.name)
                    put("message", ev.message)
                    put("timestampMillis", ev.timestampMillis)
                })
            }
        }.toString()

        fun decodeTamperEventsJson(raw: String?): List<TamperEvent> {
            if (raw.isNullOrBlank()) return emptyList()
            return try {
                val arr = JSONArray(raw)
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        add(
                            TamperEvent(
                                id = obj.optString("id", "t_$i"),
                                type = TamperEventType.fromRaw(obj.optString("type")),
                                message = obj.optString("message", ""),
                                timestampMillis = obj.optLong("timestampMillis", 0L)
                            )
                        )
                    }
                }
            } catch (_: Exception) {
                emptyList()
            }
        }

        fun encodeHabitIntegrityJson(state: HabitIntegrityState): String = JSONObject().apply {
            put("lastDateKey", state.lastDateKey)
            put("lastWallMillis", state.lastWallMillis)
            put("lastElapsedMs", state.lastElapsedMs)
            put("clockTamperPauseUntilElapsedMs", state.clockTamperPauseUntilElapsedMs)
            put("clockTamperReason", state.clockTamperReason)
            put("quickWaterLastElapsedMs", state.quickWaterLastElapsedMs)
            put("quickWaterTodayCount", state.quickWaterTodayCount)
            put("quickMoveLastElapsedMs", state.quickMoveLastElapsedMs)
            put("quickMoveTodayCount", state.quickMoveTodayCount)
        }.toString()

        fun decodeHabitIntegrityJson(raw: String?): HabitIntegrityState? {
            if (raw.isNullOrBlank()) return null
            return try {
                val obj = JSONObject(raw)
                HabitIntegrityState(
                    lastDateKey = obj.optString("lastDateKey", ""),
                    lastWallMillis = obj.optLong("lastWallMillis", 0L),
                    lastElapsedMs = obj.optLong("lastElapsedMs", 0L),
                    clockTamperPauseUntilElapsedMs = obj.optLong("clockTamperPauseUntilElapsedMs", 0L),
                    clockTamperReason = obj.optString("clockTamperReason", ""),
                    quickWaterLastElapsedMs = obj.optLong("quickWaterLastElapsedMs", -1_200_000L),
                    quickWaterTodayCount = obj.optInt("quickWaterTodayCount", 0).coerceAtLeast(0),
                    quickMoveLastElapsedMs = obj.optLong("quickMoveLastElapsedMs", -1_200_000L),
                    quickMoveTodayCount = obj.optInt("quickMoveTodayCount", 0).coerceAtLeast(0)
                )
            } catch (_: Exception) {
                null
            }
        }

        fun encodeWidgetStyleConfigJson(config: WidgetStyleConfig): String = JSONObject().apply {
            put("preset", config.preset.name)
            put("cornerStyle", config.cornerStyle.name)
            put("mascotBadgeEmoji", config.mascotBadgeEmoji)
            put("cozyStickerEmoji", config.cozyStickerEmoji)
            put("customGreeting", config.customGreeting)
            put("showWater", config.showWater)
            put("showStars", config.showStars)
            put("showSleepStatus", config.showSleepStatus)
            put("showNextAlarm", config.showNextAlarm)
            put("showPetCompanion", config.showPetCompanion)
        }.toString()

        fun decodeWidgetStyleConfigJson(raw: String?): WidgetStyleConfig? {
            if (raw.isNullOrBlank()) return null
            return try {
                val obj = JSONObject(raw)
                WidgetStyleConfig(
                    preset = WidgetThemePreset.fromRaw(obj.optString("preset")),
                    cornerStyle = WidgetCornerStyle.fromRaw(obj.optString("cornerStyle")),
                    mascotBadgeEmoji = obj.optString("mascotBadgeEmoji", "🌳").ifBlank { "🌳" },
                    cozyStickerEmoji = obj.optString("cozyStickerEmoji", "🌸").ifBlank { "🌸" },
                    customGreeting = obj.optString("customGreeting", "Sip water & stay cozy! 🌸").ifBlank { "Sip water & stay cozy! 🌸" },
                    showWater = obj.optBoolean("showWater", true),
                    showStars = obj.optBoolean("showStars", true),
                    showSleepStatus = obj.optBoolean("showSleepStatus", true),
                    showNextAlarm = obj.optBoolean("showNextAlarm", true),
                    showPetCompanion = obj.optBoolean("showPetCompanion", true)
                )
            } catch (_: Exception) {
                null
            }
        }

        fun encodeWidgetSnapshotJson(snapshot: WidgetSnapshotData): String = JSONObject().apply {
            put("childName", snapshot.childName)
            put("mascotName", snapshot.mascotName)
            put("mascotEmoji", snapshot.mascotEmoji)
            put("petPalEmoji", snapshot.petPalEmoji)
            put("petPalTitle", snapshot.petPalTitle)
            put("streakDays", snapshot.streakDays)
            put("waterCount", snapshot.waterCount)
            put("waterTarget", snapshot.waterTarget)
            put("starBalance", snapshot.starBalance)
            put("nextAlarmText", snapshot.nextAlarmText)
            put("sleepStatusText", snapshot.sleepStatusText)
            put("isSleepLocked", snapshot.isSleepLocked)
            put("styleConfig", JSONObject(encodeWidgetStyleConfigJson(snapshot.styleConfig)))
        }.toString()

        fun decodeWidgetSnapshotJson(raw: String?): WidgetSnapshotData? {
            if (raw.isNullOrBlank()) return null
            return try {
                val obj = JSONObject(raw)
                val styleObj = obj.optJSONObject("styleConfig")?.toString()
                WidgetSnapshotData(
                    childName = obj.optString("childName", "Buddy"),
                    mascotName = obj.optString("mascotName", "Sprout").ifBlank { "Sprout" },
                    mascotEmoji = obj.optString("mascotEmoji", "🌳").ifBlank { "🌳" },
                    petPalEmoji = obj.optString("petPalEmoji", ""),
                    petPalTitle = obj.optString("petPalTitle", ""),
                    streakDays = obj.optInt("streakDays", 0).coerceAtLeast(0),
                    waterCount = obj.optInt("waterCount", 0),
                    waterTarget = obj.optInt("waterTarget", 2),
                    starBalance = obj.optInt("starBalance", 0),
                    nextAlarmText = obj.optString("nextAlarmText", "6:00 AM"),
                    sleepStatusText = obj.optString("sleepStatusText", "Lock 11:00 PM"),
                    isSleepLocked = obj.optBoolean("isSleepLocked", false),
                    styleConfig = decodeWidgetStyleConfigJson(styleObj) ?: WidgetStyleConfig()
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
            voiceCheerEnabled = true,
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
                rewardStars = 20,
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
                rewardStars = 20,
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
                rewardStars = 25,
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
                rewardStars = 30,
                unlocked = false
            ),
            AchievementBadge(
                id = "badge_mascot_bestie",
                userId = uid,
                title = "Mascot Bestie",
                description = "Reach Friendship Bond Level 3 with your buddy",
                emoji = "💖",
                targetCount = 3L,
                metricType = MetricType.BOND.name,
                rewardNote = "Cozy high-five & +25 Buddy Stars!",
                rewardStars = 25,
                unlocked = false
            ),
            AchievementBadge(
                id = "badge_story_dreamer",
                userId = uid,
                title = "Story Dreamer",
                description = "Listen to 2 read-aloud bedtime stories",
                emoji = "📖",
                targetCount = 2L,
                metricType = MetricType.STORIES.name,
                rewardNote = "Extra cozy pajama story pick",
                rewardStars = 20,
                unlocked = false
            ),
            AchievementBadge(
                id = "badge_water_wizard",
                userId = uid,
                title = "Water Wizard",
                description = "Complete 15 total hydration check-ins",
                emoji = "🌊",
                targetCount = 15L,
                metricType = MetricType.WATER.name,
                rewardNote = "Star Boutique shopping spree!",
                rewardStars = 35,
                unlocked = false
            ),
            AchievementBadge(
                id = "badge_cozy_soulmates",
                userId = uid,
                title = "Cozy Soulmates",
                description = "Reach Friendship Bond Level 6 with your buddy",
                emoji = "🐾",
                targetCount = 6L,
                metricType = MetricType.BOND.name,
                rewardNote = "Master Mascot Caregiver Trophy!",
                rewardStars = 40,
                unlocked = false
            )
        )
    }
}
