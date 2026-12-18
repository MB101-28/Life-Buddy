package com.example.data

import com.example.model.AchievementBadge
import com.example.model.DailyHabitLog
import com.example.model.DailyScreenTimeState
import com.example.model.RoutineTask
import com.example.model.ScheduleItem
import com.example.model.UserProfile
import org.json.JSONArray
import org.json.JSONObject

const val FAMILY_BACKUP_SCHEMA_VERSION = 2
const val MAX_BACKUP_FILE_BYTES = 2 * 1024 * 1024 // 2 MB strict safety bound

data class FamilyBackupPayload(
    val schemaVersion: Int,
    val exportedAtMillis: Long,
    val profilePatch: ProfileBackupPatch?,
    val schedules: List<ScheduleBackupEntry>,
    val routines: List<RoutineBackupEntry>,
    val achievements: List<AchievementBackupEntry>,
    val habitLogs: List<HabitLogBackupEntry>,
    val screenTimeLimitMinutes: Int?,
    val liteModeOverrideRaw: String?,
    val reducedMotionEnabled: Boolean?
)

data class ProfileBackupPatch(
    val childName: String?,
    val ageGroup: String?,
    val avatarEmoji: String?,
    val dashboardTitle: String?,
    val greetingText: String?,
    val themeId: String?,
    val themeMode: String?,
    val fontScaleLevel: String?,
    val layoutDensity: String?,
    val cardOrder: List<String>?,
    val hiddenCards: List<String>?,
    val visibleStats: List<String>?,
    val allowChildThemeChange: Boolean?,
    val requireWaterPhoto: Boolean?,
    val autoDeleteApprovedPhotos: Boolean?,
    val weeklyGoalDays: Long?,
    val soundEffectsEnabled: Boolean?,
    val voiceCheerEnabled: Boolean?,
    val positiveMessage: String?,
    val familyRewardText: String?
)

data class ScheduleBackupEntry(
    val id: String,
    val type: String,
    val label: String,
    val message: String,
    val hour: Long,
    val minute: Long,
    val weekdays: List<Long>,
    val enabled: Boolean,
    val snoozeMinutes: Long,
    val soundType: String,
    val vibrate: Boolean
)

data class RoutineBackupEntry(
    val id: String,
    val category: String,
    val title: String,
    val emoji: String,
    val reminderHour: Long?,
    val reminderMinute: Long?,
    val sortOrder: Long,
    val enabled: Boolean
)

data class AchievementBackupEntry(
    val id: String,
    val title: String,
    val description: String,
    val emoji: String,
    val targetDays: Long,
    val metricType: String,
    val unlockedAtMillis: Long?
)

data class HabitLogBackupEntry(
    val dateKey: String,
    val waterCompletedCount: Long,
    val movementCount: Long,
    val morningRoutineDone: Boolean,
    val bedtimeRoutineDone: Boolean
)

data class FamilyBackupPreview(
    val schemaVersion: Int,
    val exportedAtMillis: Long,
    val childName: String,
    val schedulesCount: Int,
    val routinesCount: Int,
    val achievementsCount: Int,
    val habitLogsCount: Int,
    val hasScreenTimeLimit: Boolean,
    val payload: FamilyBackupPayload
)

sealed interface BackupParseResult {
    data class Valid(val preview: FamilyBackupPreview) : BackupParseResult
    data class Invalid(val reason: String) : BackupParseResult
}

object FamilyBackupCodec {

    fun encode(
        profile: UserProfile,
        schedules: List<ScheduleItem>,
        routines: List<RoutineTask>,
        achievements: List<AchievementBadge>,
        habitLogs: List<DailyHabitLog> = emptyList(),
        screenTime: DailyScreenTimeState? = null,
        liteModeOverrideRaw: String? = null,
        reducedMotionEnabled: Boolean? = null,
        exportedAtMillis: Long = System.currentTimeMillis()
    ): String {
        val root = JSONObject()
        root.put("version", FAMILY_BACKUP_SCHEMA_VERSION)
        root.put("app", "LifeBuddy")
        root.put("exportedAtMillis", exportedAtMillis)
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
                    if (r.reminderHour >= 0L) {
                        put("reminderHour", r.reminderHour)
                        put("reminderMinute", r.reminderMinute)
                    }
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
                    put("targetDays", a.targetCount)
                    put("metricType", a.metricType)
                    if (a.unlocked) put("unlockedAtMillis", exportedAtMillis)
                })
            }
        })
        root.put("habitLogs", JSONArray().apply {
            habitLogs.sortedByDescending { it.dateKey }.take(90).forEach { log ->
                put(JSONObject().apply {
                    put("dateKey", log.dateKey)
                    put("waterCompletedCount", log.waterCompletedCount)
                    put("movementCount", log.movementCount)
                    put("morningRoutineDone", log.morningRoutineDone)
                    put("bedtimeRoutineDone", log.bedtimeRoutineDone)
                })
            }
        })
        if (screenTime != null) {
            root.put("screenTimeLimitMinutes", screenTime.dailyLimitMinutes)
        }
        if (!liteModeOverrideRaw.isNullOrBlank()) {
            root.put("liteModeOverride", liteModeOverrideRaw)
        }
        if (reducedMotionEnabled != null) {
            root.put("reducedMotionEnabled", reducedMotionEnabled)
        }
        return root.toString(2)
    }

    fun parseAndValidate(rawJson: String): BackupParseResult {
        if (rawJson.isBlank()) {
            return BackupParseResult.Invalid("Backup file is empty.")
        }
        if (rawJson.toByteArray(Charsets.UTF_8).size > MAX_BACKUP_FILE_BYTES) {
            return BackupParseResult.Invalid("Backup file is too large (max 2 MB).")
        }
        val root = runCatching { JSONObject(rawJson) }.getOrNull()
            ?: return BackupParseResult.Invalid("This file is not a valid LifeBuddy JSON backup.")

        val version = root.optInt("version", 1)
        if (version !in 1..FAMILY_BACKUP_SCHEMA_VERSION + 2) {
            return BackupParseResult.Invalid("Unsupported backup version ($version).")
        }
        val hasAnySection = root.has("profile") ||
            root.has("schedules") ||
            root.has("routines") ||
            root.has("achievements") ||
            root.has("habitLogs")
        if (!hasAnySection) {
            return BackupParseResult.Invalid("No LifeBuddy wellness data found in this file.")
        }

        val pObj = root.optJSONObject("profile")
        val profilePatch = pObj?.let { p ->
            ProfileBackupPatch(
                childName = p.optStringOrNull("childName"),
                ageGroup = p.optStringOrNull("ageGroup"),
                avatarEmoji = p.optStringOrNull("avatarEmoji"),
                dashboardTitle = p.optStringOrNull("dashboardTitle"),
                greetingText = p.optStringOrNull("greetingText"),
                themeId = p.optStringOrNull("themeId"),
                themeMode = p.optStringOrNull("themeMode"),
                fontScaleLevel = p.optStringOrNull("fontScaleLevel"),
                layoutDensity = p.optStringOrNull("layoutDensity"),
                cardOrder = p.optStringListOrNull("cardOrder"),
                hiddenCards = p.optStringListOrNull("hiddenCards"),
                visibleStats = p.optStringListOrNull("visibleStats"),
                allowChildThemeChange = if (p.has("allowChildThemeChange")) p.optBoolean("allowChildThemeChange") else null,
                requireWaterPhoto = if (p.has("requireWaterPhoto")) p.optBoolean("requireWaterPhoto") else null,
                autoDeleteApprovedPhotos = if (p.has("autoDeleteApprovedPhotos")) p.optBoolean("autoDeleteApprovedPhotos") else null,
                weeklyGoalDays = if (p.has("weeklyGoalDays")) p.optLong("weeklyGoalDays").coerceIn(1L, 7L) else null,
                soundEffectsEnabled = if (p.has("soundEffectsEnabled")) p.optBoolean("soundEffectsEnabled") else null,
                voiceCheerEnabled = if (p.has("voiceCheerEnabled")) p.optBoolean("voiceCheerEnabled") else null,
                positiveMessage = p.optStringOrNull("positiveMessage"),
                familyRewardText = p.optStringOrNull("familyRewardText")
            )
        }

        val schedules = buildList {
            val arr = root.optJSONArray("schedules") ?: return@buildList
            for (i in 0 until minOf(arr.length(), 100)) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id").trim()
                if (id.isEmpty()) continue
                val daysArr = obj.optJSONArray("weekdays")
                val days = if (daysArr != null) {
                    List(daysArr.length()) { idx -> daysArr.optLong(idx).coerceIn(1L, 7L) }.distinct()
                } else {
                    listOf(1L, 2L, 3L, 4L, 5L, 6L, 7L)
                }
                add(
                    ScheduleBackupEntry(
                        id = id,
                        type = obj.optString("type", "HYDRATION"),
                        label = obj.optString("label", "Reminder").take(80),
                        message = obj.optString("message", "").take(200),
                        hour = obj.optLong("hour", 8L).coerceIn(0L, 23L),
                        minute = obj.optLong("minute", 0L).coerceIn(0L, 59L),
                        weekdays = days,
                        enabled = obj.optBoolean("enabled", true),
                        snoozeMinutes = obj.optLong("snoozeMinutes", 5L).coerceIn(1L, 60L),
                        soundType = obj.optString("soundType", "SOFT_CHIME"),
                        vibrate = obj.optBoolean("vibrate", true)
                    )
                )
            }
        }

        val routines = buildList {
            val arr = root.optJSONArray("routines") ?: return@buildList
            for (i in 0 until minOf(arr.length(), 100)) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id").trim()
                if (id.isEmpty()) continue
                add(
                    RoutineBackupEntry(
                        id = id,
                        category = obj.optString("category", "MORNING"),
                        title = obj.optString("title", "Routine").take(80),
                        emoji = obj.optString("emoji", "✨").take(8),
                        reminderHour = if (obj.has("reminderHour") && !obj.isNull("reminderHour")) {
                            obj.optLong("reminderHour").coerceIn(0L, 23L)
                        } else {
                            null
                        },
                        reminderMinute = if (obj.has("reminderMinute") && !obj.isNull("reminderMinute")) {
                            obj.optLong("reminderMinute").coerceIn(0L, 59L)
                        } else {
                            null
                        },
                        sortOrder = obj.optLong("sortOrder", i.toLong()),
                        enabled = obj.optBoolean("enabled", true)
                    )
                )
            }
        }

        val achievements = buildList {
            val arr = root.optJSONArray("achievements") ?: return@buildList
            for (i in 0 until minOf(arr.length(), 100)) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id").trim()
                if (id.isEmpty()) continue
                add(
                    AchievementBackupEntry(
                        id = id,
                        title = obj.optString("title", "Badge").take(60),
                        description = obj.optString("description", "").take(160),
                        emoji = obj.optString("emoji", "🏆").take(8),
                        targetDays = obj.optLong("targetDays", 3L).coerceIn(1L, 365L),
                        metricType = obj.optString("metricType", "HYDRATION_DAYS"),
                        unlockedAtMillis = if (obj.has("unlockedAtMillis") && !obj.isNull("unlockedAtMillis")) {
                            obj.optLong("unlockedAtMillis")
                        } else {
                            null
                        }
                    )
                )
            }
        }

        val habitLogs = buildList {
            val arr = root.optJSONArray("habitLogs") ?: return@buildList
            for (i in 0 until minOf(arr.length(), 120)) {
                val obj = arr.optJSONObject(i) ?: continue
                val dateKey = obj.optString("dateKey").trim()
                if (dateKey.length < 8) continue
                add(
                    HabitLogBackupEntry(
                        dateKey = dateKey,
                        waterCompletedCount = obj.optLong("waterCompletedCount", 0L).coerceIn(0L, 30L),
                        movementCount = obj.optLong("movementCount", 0L).coerceIn(0L, 30L),
                        morningRoutineDone = obj.optBoolean("morningRoutineDone", false),
                        bedtimeRoutineDone = obj.optBoolean("bedtimeRoutineDone", false)
                    )
                )
            }
        }

        val screenTimeLimit = if (root.has("screenTimeLimitMinutes") && !root.isNull("screenTimeLimitMinutes")) {
            root.optInt("screenTimeLimitMinutes", 180).coerceIn(15, 720)
        } else {
            null
        }
        val liteModeRaw = root.optStringOrNull("liteModeOverride")
        val reducedMotion = if (root.has("reducedMotionEnabled") && !root.isNull("reducedMotionEnabled")) {
            root.optBoolean("reducedMotionEnabled")
        } else {
            null
        }
        val exportedAt = root.optLong("exportedAtMillis", 0L)

        val payload = FamilyBackupPayload(
            schemaVersion = version,
            exportedAtMillis = exportedAt,
            profilePatch = profilePatch,
            schedules = schedules,
            routines = routines,
            achievements = achievements,
            habitLogs = habitLogs,
            screenTimeLimitMinutes = screenTimeLimit,
            liteModeOverrideRaw = liteModeRaw,
            reducedMotionEnabled = reducedMotion
        )
        return BackupParseResult.Valid(
            FamilyBackupPreview(
                schemaVersion = version,
                exportedAtMillis = exportedAt,
                childName = profilePatch?.childName?.takeIf { it.isNotBlank() } ?: "Buddy",
                schedulesCount = schedules.size,
                routinesCount = routines.size,
                achievementsCount = achievements.size,
                habitLogsCount = habitLogs.size,
                hasScreenTimeLimit = screenTimeLimit != null,
                payload = payload
            )
        )
    }

    private fun JSONObject.optStringOrNull(key: String): String? {
        if (!has(key) || isNull(key)) return null
        return optString(key).takeIf { it.isNotBlank() }
    }

    private fun JSONObject.optStringListOrNull(key: String): List<String>? {
        val arr = optJSONArray(key) ?: return null
        return List(arr.length()) { idx -> arr.optString(idx) }.filter { it.isNotBlank() }
    }
}
