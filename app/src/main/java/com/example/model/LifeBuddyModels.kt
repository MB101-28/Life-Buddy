package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ThemeId(val displayName: String, val emoji: String) {
    FOREST_MINT("Forest Green", "🌿"),
    OCEAN_BLUE("Ocean Blue", "🌊"),
    LAVENDER("Lavender", "💜"),
    SUNSET_ORANGE("Sunset Orange", "🌅"),
    ROSE_PINK("Rose Pink", "🌸"),
    MINIMAL_WHITE("Minimal White", "☁️");

    companion object {
        fun fromRaw(raw: String?): ThemeId =
            entries.firstOrNull { it.name == raw } ?: FOREST_MINT
    }
}

enum class ThemeMode(val displayName: String) {
    SYSTEM("Auto"),
    LIGHT("Light"),
    DARK("Dark");

    companion object {
        fun fromRaw(raw: String?): ThemeMode =
            entries.firstOrNull { it.name == raw } ?: SYSTEM
    }
}

enum class FontScaleLevel(val displayName: String, val multiplier: Float) {
    SMALL("Compact", 0.92f),
    NORMAL("Standard", 1.0f),
    LARGE("Large", 1.12f),
    XLARGE("Extra Large", 1.24f);

    companion object {
        fun fromRaw(raw: String?): FontScaleLevel =
            entries.firstOrNull { it.name == raw } ?: NORMAL
    }
}

enum class LayoutDensity(val displayName: String) {
    COMFORTABLE("Comfortable"),
    COMPACT("Compact");

    companion object {
        fun fromRaw(raw: String?): LayoutDensity =
            entries.firstOrNull { it.name == raw } ?: COMFORTABLE
    }
}

enum class AgeGroup(val label: String, val minRecommendedHours: Int, val maxRecommendedHours: Int) {
    AGE_6_8("Ages 6–8", 9, 12),
    AGE_9_11("Ages 9–11", 9, 11),
    AGE_12_13("Ages 12–13", 8, 10);

    companion object {
        fun fromRaw(raw: String?): AgeGroup =
            entries.firstOrNull { it.name == raw } ?: AGE_9_11
    }
}

data class AgeGroupPreset(
    val ageGroup: AgeGroup,
    val emoji: String,
    val waterCupsTarget: Int,
    val sleepDurationHours: Int,
    val bedtimeHour: Int,
    val bedtimeMinute: Int,
    val wakeHour: Int,
    val wakeMinute: Int,
    val screenLimitMinutes: Int,
    val badgeNote: String
)

fun presetForAgeGroup(ageGroup: AgeGroup): AgeGroupPreset = when (ageGroup) {
    AgeGroup.AGE_6_8 -> AgeGroupPreset(
        ageGroup = AgeGroup.AGE_6_8,
        emoji = "🌱",
        waterCupsTarget = 4,
        sleepDurationHours = 10,
        bedtimeHour = 20,
        bedtimeMinute = 30,
        wakeHour = 6,
        wakeMinute = 30,
        screenLimitMinutes = 120,
        badgeNote = "4 cups/day • 10h sleep • 2h screen balance"
    )
    AgeGroup.AGE_9_11 -> AgeGroupPreset(
        ageGroup = AgeGroup.AGE_9_11,
        emoji = "🌿",
        waterCupsTarget = 6,
        sleepDurationHours = 9,
        bedtimeHour = 21,
        bedtimeMinute = 30,
        wakeHour = 6,
        wakeMinute = 30,
        screenLimitMinutes = 180,
        badgeNote = "6 cups/day • 9h sleep • 3h screen balance"
    )
    AgeGroup.AGE_12_13 -> AgeGroupPreset(
        ageGroup = AgeGroup.AGE_12_13,
        emoji = "🚀",
        waterCupsTarget = 8,
        sleepDurationHours = 9,
        bedtimeHour = 22,
        bedtimeMinute = 30,
        wakeHour = 7,
        wakeMinute = 0,
        screenLimitMinutes = 240,
        badgeNote = "8 cups/day • 9h sleep • 4h screen balance"
    )
}

val onboardingAvatarOptions: List<String> = listOf("🌿", "🦊", "🐻", "🐰", "🦕", "🚀", "🌟", "🦋")

enum class ScheduleType(val label: String, val emoji: String) {
    HYDRATION("Hydration", "💧"),
    ALARM("Morning Alarm", "⏰"),
    WIND_DOWN("Wind-Down", "🌇"),
    BEDTIME("Bedtime", "🌙"),
    MOVEMENT("Movement Break", "🏃");

    companion object {
        fun fromRaw(raw: String?): ScheduleType =
            entries.firstOrNull { it.name == raw } ?: HYDRATION
    }
}

enum class SoundType(val label: String) {
    GENTLE_CHIME("Gentle Chime"),
    FOREST_BIRDS("Forest Birds"),
    OCEAN_WAVES("Ocean Waves"),
    MORNING_BELL("Morning Bell"),
    SILENT("Visual Only");

    companion object {
        fun fromRaw(raw: String?): SoundType =
            entries.firstOrNull { it.name == raw } ?: GENTLE_CHIME
    }
}

enum class RoutineCategory(val label: String, val emoji: String) {
    MORNING("Morning", "☀️"),
    AFTER_SCHOOL("After School", "🎒"),
    EVENING("Evening", "🌇"),
    BEDTIME("Bedtime", "🌙");

    companion object {
        fun fromRaw(raw: String?): RoutineCategory =
            entries.firstOrNull { it.name == raw } ?: MORNING
    }
}

enum class MetricType(val label: String) {
    WATER("Hydration"),
    MOVEMENT("Movement"),
    SLEEP("Sleep Routine"),
    STREAK("Weekly Streak"),
    BOND("Mascot Bond"),
    STORIES("Bedtime Stories");

    companion object {
        fun fromRaw(raw: String?): MetricType =
            entries.firstOrNull { it.name == raw } ?: WATER
    }
}

enum class DashboardCardId(val title: String, val emoji: String) {
    WELLNESS_RING("Daily Wellness Ring", "🌿"),
    HYDRATION("Hydration Reminder", "💧"),
    ALARM("Next Morning Alarm", "⏰"),
    SLEEP("Sleep Schedule", "🌙"),
    ROUTINES("Today's Habits", "✅"),
    WEEKLY("Weekly Progress", "📊"),
    MOTIVATION("Buddy Encouragement", "✨"),
    QUICK_ACTIONS("Quick Actions", "⚡");

    companion object {
        val defaultOrder: List<String> = entries.map { it.name }
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val childName: String = "Buddy",
    val ageGroup: String = AgeGroup.AGE_9_11.name,
    val avatarEmoji: String = "🌿",
    val avatarPhotoUri: String = "",
    val dashboardTitle: String = "LifeBuddy",
    val greetingText: String = "Good Morning",
    val themeId: String = ThemeId.FOREST_MINT.name,
    val themeMode: String = ThemeMode.SYSTEM.name,
    val fontScaleLevel: String = FontScaleLevel.NORMAL.name,
    val layoutDensity: String = LayoutDensity.COMFORTABLE.name,
    val cardOrder: List<String> = DashboardCardId.defaultOrder,
    val hiddenCards: List<String> = emptyList(),
    val visibleStats: List<String> = listOf("WATER", "ROUTINES", "SLEEP", "MOVEMENT"),
    val guardianPinHash: String = "",
    val allowChildThemeChange: Boolean = true,
    val requireWaterPhoto: Boolean = false,
    val autoDeleteApprovedPhotos: Boolean = true,
    val weeklyGoalDays: Long = 5L,
    val soundEffectsEnabled: Boolean = true,
    val voiceCheerEnabled: Boolean = true,
    val positiveMessage: String = "Every sip, stretch, and restful night helps you grow strong! ✨",
    val familyRewardText: String = "Choose Friday family movie or park picnic 🧺",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedThemeId(): ThemeId = ThemeId.fromRaw(themeId)
    fun resolvedThemeMode(): ThemeMode = ThemeMode.fromRaw(themeMode)
    fun resolvedFontScale(): FontScaleLevel = FontScaleLevel.fromRaw(fontScaleLevel)
    fun resolvedDensity(): LayoutDensity = LayoutDensity.fromRaw(layoutDensity)
    fun resolvedAgeGroup(): AgeGroup = AgeGroup.fromRaw(ageGroup)

    fun toCreateMap(uid: String): Map<String, Any> {
        val map = mutableMapOf<String, Any>(
            "userId" to uid,
            "childName" to childName.take(40).ifBlank { "Buddy" },
            "ageGroup" to resolvedAgeGroup().name,
            "avatarEmoji" to avatarEmoji.take(16).ifBlank { "🌿" },
            "dashboardTitle" to dashboardTitle.take(40).ifBlank { "LifeBuddy" },
            "greetingText" to greetingText.take(80).ifBlank { "Good Morning" },
            "themeId" to resolvedThemeId().name,
            "themeMode" to resolvedThemeMode().name,
            "fontScaleLevel" to resolvedFontScale().name,
            "layoutDensity" to resolvedDensity().name,
            "cardOrder" to cardOrder.take(12),
            "hiddenCards" to hiddenCards.take(12),
            "visibleStats" to visibleStats.take(10),
            "guardianPinHash" to guardianPinHash.ifBlank { "03ac674216f3e15c761ee1a5e255f067953623c8b388b4459e13f978d7c846f4" },
            "allowChildThemeChange" to allowChildThemeChange,
            "requireWaterPhoto" to requireWaterPhoto,
            "autoDeleteApprovedPhotos" to autoDeleteApprovedPhotos,
            "weeklyGoalDays" to weeklyGoalDays.coerceIn(1L, 7L),
            "soundEffectsEnabled" to soundEffectsEnabled,
            "positiveMessage" to positiveMessage.take(160).ifBlank { "You're doing great! ✨" },
            "familyRewardText" to familyRewardText.take(160),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (avatarPhotoUri.isNotBlank()) {
            map["avatarPhotoUri"] = avatarPhotoUri.take(500)
        }
        return map
    }
}

@Keep
@IgnoreExtraProperties
data class ScheduleItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: String = ScheduleType.HYDRATION.name,
    val label: String = "Water Break",
    val message: String = "Time for a refreshing water break! 💧",
    val hour: Long = 10L,
    val minute: Long = 0L,
    val weekdays: List<Long> = listOf(1L, 2L, 3L, 4L, 5L, 6L, 7L),
    val enabled: Boolean = true,
    val snoozeMinutes: Long = 10L,
    val soundType: String = SoundType.GENTLE_CHIME.name,
    val vibrate: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedType(): ScheduleType = ScheduleType.fromRaw(type)
    fun resolvedSound(): SoundType = SoundType.fromRaw(soundType)
    fun hourInt(): Int = hour.toInt().coerceIn(0, 23)
    fun minuteInt(): Int = minute.toInt().coerceIn(0, 59)
    fun snoozeInt(): Int = snoozeMinutes.toInt().coerceIn(1, 60)

    fun formattedTime(): String {
        val h = hourInt()
        val m = minuteInt()
        val amPm = if (h < 12) "AM" else "PM"
        val displayH = when {
            h == 0 -> 12
            h > 12 -> h - 12
            else -> h
        }
        return "%d:%02d %s".format(displayH, m, amPm)
    }

    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "type" to resolvedType().name,
        "label" to label.take(60).ifBlank { resolvedType().label },
        "message" to message.take(160),
        "hour" to hourInt().toLong(),
        "minute" to minuteInt().toLong(),
        "weekdays" to weekdays.map { it.coerceIn(1L, 7L) }.distinct().take(7),
        "enabled" to enabled,
        "snoozeMinutes" to snoozeInt().toLong(),
        "soundType" to resolvedSound().name,
        "vibrate" to vibrate,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class RoutineTask(
    @DocumentId val id: String = "",
    val userId: String = "",
    val category: String = RoutineCategory.MORNING.name,
    val title: String = "",
    val emoji: String = "✨",
    val reminderHour: Long = -1L,
    val reminderMinute: Long = 0L,
    val sortOrder: Long = 0L,
    val enabled: Boolean = true,
    val completedDateKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedCategory(): RoutineCategory = RoutineCategory.fromRaw(category)
    fun isCompletedOn(dateKey: String): Boolean = completedDateKey == dateKey

    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "category" to resolvedCategory().name,
        "title" to title.take(80).ifBlank { "Healthy Habit" },
        "emoji" to emoji.take(16).ifBlank { "✨" },
        "reminderHour" to reminderHour.coerceIn(-1L, 23L),
        "reminderMinute" to reminderMinute.coerceIn(0L, 59L),
        "sortOrder" to sortOrder.coerceIn(0L, 500L),
        "enabled" to enabled,
        "completedDateKey" to completedDateKey.take(20),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class DailyHabitLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val waterCompletedCount: Long = 0L,
    val waterMissedCount: Long = 0L,
    val morningRoutineDone: Boolean = false,
    val bedtimeRoutineDone: Boolean = false,
    val movementCount: Long = 0L,
    val sleepChecklistIds: List<String> = emptyList(),
    val plannedBedtimeMinutes: Long = 23L * 60L,
    val plannedWakeMinutes: Long = 6L * 60L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "dateKey" to dateKey.take(20),
        "waterCompletedCount" to waterCompletedCount.coerceIn(0L, 50L),
        "waterMissedCount" to waterMissedCount.coerceIn(0L, 50L),
        "morningRoutineDone" to morningRoutineDone,
        "bedtimeRoutineDone" to bedtimeRoutineDone,
        "movementCount" to movementCount.coerceIn(0L, 50L),
        "sleepChecklistIds" to sleepChecklistIds.take(30),
        "plannedBedtimeMinutes" to plannedBedtimeMinutes.coerceIn(0L, 1439L),
        "plannedWakeMinutes" to plannedWakeMinutes.coerceIn(0L, 1439L),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class AchievementBadge(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val description: String = "",
    val emoji: String = "🌟",
    val targetCount: Long = 3L,
    val metricType: String = MetricType.WATER.name,
    val rewardNote: String = "",
    val rewardStars: Int = 15,
    val unlocked: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedMetric(): MetricType = MetricType.fromRaw(metricType)

    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "title" to title.take(60).ifBlank { "Wellness Star" },
        "description" to description.take(140).ifBlank { "Keep up your healthy rhythm!" },
        "emoji" to emoji.take(16).ifBlank { "🌟" },
        "targetCount" to targetCount.coerceIn(1L, 365L),
        "metricType" to resolvedMetric().name,
        "rewardNote" to rewardNote.take(120),
        "unlocked" to unlocked,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

data class CheckInPhotoRecord(
    val id: String,
    val filePath: String,
    val capturedAtMillis: Long,
    val approved: Boolean = false,
    val note: String = "Cup check-in"
)

data class SystemHealthSnapshot(
    val notificationsGranted: Boolean,
    val exactAlarmAllowed: Boolean,
    val batteryOptimizationIgnored: Boolean,
    val activeSchedulesCount: Int,
    val nextAlarmLabel: String?,
    val nextAlarmTimeMillis: Long?,
    val lastNotificationMillis: Long?,
    val lastBootRecoveryMillis: Long?,
    val lastRecoveryReason: String?
)

data class SleepWindowInfo(
    val durationHours: Float,
    val isSufficient: Boolean,
    val recommendedMinHours: Int,
    val recommendedMaxHours: Int,
    val advisoryMessage: String
)

fun calculateSleepWindow(
    bedtimeMinutes: Int,
    wakeMinutes: Int,
    ageGroup: AgeGroup
): SleepWindowInfo {
    val diffMinutes = if (wakeMinutes > bedtimeMinutes) {
        wakeMinutes - bedtimeMinutes
    } else {
        (24 * 60 - bedtimeMinutes) + wakeMinutes
    }
    val hours = diffMinutes / 60f
    val sufficient = hours >= ageGroup.minRecommendedHours
    val message = if (sufficient) {
        "Great! %.1f hours fits the %d–%d hr window recommended for %s.".format(
            hours, ageGroup.minRecommendedHours, ageGroup.maxRecommendedHours, ageGroup.label
        )
    } else {
        "Heads up: %.1f hours may be shorter than the %d–%d hrs recommended for %s. Consider an earlier bedtime or later wake-up.".format(
            hours, ageGroup.minRecommendedHours, ageGroup.maxRecommendedHours, ageGroup.label
        )
    }
    return SleepWindowInfo(
        durationHours = hours,
        isSufficient = sufficient,
        recommendedMinHours = ageGroup.minRecommendedHours,
        recommendedMaxHours = ageGroup.maxRecommendedHours,
        advisoryMessage = message
    )
}

enum class MuscleGroup(
    val title: String,
    val emoji: String,
    val subtitle: String
) {
    ABDOMEN("Abdomen & Core", "🧘", "Gentle tummy strength for tall posture & balance"),
    BACK("Back & Spine", "🦒", "Happy, flexible back & cozy shoulder posture"),
    ARMS("Arms & Shoulders", "🦅", "Playful upper-body reach and wall pushes"),
    LEGS("Legs & Balance", "🦘", "Springy hops, gentle squats & steady balance"),
    FULL_BODY("Full-Body Stretch", "🌿", "Calm movement & easy breathing together")
}

data class BeginnerExercise(
    val id: String,
    val muscleGroup: MuscleGroup,
    val emoji: String,
    val name: String,
    val durationOrReps: String,
    val howTo: String,
    val beginnerTip: String
)

val beginnerMuscleCatalog: List<BeginnerExercise> = listOf(
    BeginnerExercise(
        id = "abd_dead_bug",
        muscleGroup = MuscleGroup.ABDOMEN,
        emoji = "🐞",
        name = "Slow-Mo Sleepy Bug",
        durationOrReps = "6 slow taps per side",
        howTo = "Lie on your back with knees bent like a table. Gently lower one foot toward the floor, then lift it back up.",
        beginnerTip = "Keep your lower back cozy against the mat and breathe out as your foot taps down."
    ),
    BeginnerExercise(
        id = "abd_bear_hold",
        muscleGroup = MuscleGroup.ABDOMEN,
        emoji = "🐻",
        name = "Mini Bear Hover",
        durationOrReps = "Hold 10–15 seconds",
        howTo = "Start on hands and knees, tuck your toes, and lift your knees just one inch above the floor.",
        beginnerTip = "Keep your knees low and rest anytime if your arms or tummy feel tired."
    ),
    BeginnerExercise(
        id = "abd_seated_march",
        muscleGroup = MuscleGroup.ABDOMEN,
        emoji = "🪑",
        name = "Seated Rainbow Knee Lifts",
        durationOrReps = "8 gentle lifts",
        howTo = "Sit tall on a sturdy chair, hold the sides lightly, and lift one knee at a time like marching slowly.",
        beginnerTip = "Sit tall like a sunflower instead of rounding your shoulders."
    ),
    BeginnerExercise(
        id = "back_cat_cow",
        muscleGroup = MuscleGroup.BACK,
        emoji = "🐱",
        name = "Cat & Cow Stretch",
        durationOrReps = "5 slow breaths",
        howTo = "On hands and knees, arch your back softly like a stretching cat, then look gently forward with a soft belly.",
        beginnerTip = "Move slowly with your breath—stretching should always feel comfy, never sharp."
    ),
    BeginnerExercise(
        id = "back_superhero",
        muscleGroup = MuscleGroup.BACK,
        emoji = "🦸",
        name = "Gentle Superhero Reach",
        durationOrReps = "5 holds × 5 seconds",
        howTo = "Lie on your tummy and lift just your chest and hands slightly off the rug like gliding through clouds.",
        beginnerTip = "Look down at your hands so your neck stays long and relaxed."
    ),
    BeginnerExercise(
        id = "back_wall_angels",
        muscleGroup = MuscleGroup.BACK,
        emoji = "🦋",
        name = "Wall Butterfly Slides",
        durationOrReps = "6 slow slides",
        howTo = "Stand with your back against a wall and slide your bent arms gently up and down like butterfly wings.",
        beginnerTip = "Only slide as high as feels easy and smooth for your shoulders."
    ),
    BeginnerExercise(
        id = "arms_wall_push",
        muscleGroup = MuscleGroup.ARMS,
        emoji = "🧱",
        name = "Standing Wall Push-Ups",
        durationOrReps = "6–8 easy pushes",
        howTo = "Place palms flat on a wall shoulder-width apart, lean gently forward, then push yourself back up.",
        beginnerTip = "Standing closer to the wall makes it extra beginner-friendly!"
    ),
    BeginnerExercise(
        id = "arms_circles",
        muscleGroup = MuscleGroup.ARMS,
        emoji = "🌀",
        name = "Sunshine Arm Circles",
        durationOrReps = "10 small circles each way",
        howTo = "Stretch arms out to the sides and draw small sunny circles forward, then backward.",
        beginnerTip = "Keep your shoulders relaxed away from your ears."
    ),
    BeginnerExercise(
        id = "arms_cloud_reach",
        muscleGroup = MuscleGroup.ARMS,
        emoji = "☁️",
        name = "Alternating Cloud Pickers",
        durationOrReps = "8 reaches per arm",
        howTo = "Reach one hand high toward an imaginary fluffy cloud, lower gently, then switch arms.",
        beginnerTip = "Smile and stretch one side at a time without arching your back."
    ),
    BeginnerExercise(
        id = "legs_frog_squat",
        muscleGroup = MuscleGroup.LEGS,
        emoji = "🐸",
        name = "Soft Frog Knee Bends",
        durationOrReps = "6–8 mini bends",
        howTo = "Stand with feet comfortably wide, bend knees halfway like sitting on a tiny stool, and stand tall.",
        beginnerTip = "Keep both heels flat on the floor like tree roots."
    ),
    BeginnerExercise(
        id = "legs_flamingo",
        muscleGroup = MuscleGroup.LEGS,
        emoji = "🦩",
        name = "Flamingo Balance Challenge",
        durationOrReps = "10 seconds per foot",
        howTo = "Stand near a chair or wall for safety and lift one foot just slightly off the ground.",
        beginnerTip = "Pick a tiny spot ahead of you to look at—it helps your balance stay super steady!"
    ),
    BeginnerExercise(
        id = "legs_calf_rise",
        muscleGroup = MuscleGroup.LEGS,
        emoji = "🌱",
        name = "Growing Sprout Tiptoes",
        durationOrReps = "8 slow rises",
        howTo = "Rise smoothly onto your tiptoes like a growing sprout, pause a moment, and lower gently.",
        beginnerTip = "Hold a wall or counter lightly if you want extra balance."
    ),
    BeginnerExercise(
        id = "full_tree_pose",
        muscleGroup = MuscleGroup.FULL_BODY,
        emoji = "🌳",
        name = "Little Tree Buddy Stretch",
        durationOrReps = "3 calm breaths each side",
        howTo = "Rest one foot gently against your ankle and lift your arms overhead like leafy branches.",
        beginnerTip = "Sway gently in the breeze—wobbling is part of growing!"
    ),
    BeginnerExercise(
        id = "full_rainbow",
        muscleGroup = MuscleGroup.FULL_BODY,
        emoji = "🌈",
        name = "Side Rainbow Arc",
        durationOrReps = "4 arcs each side",
        howTo = "Lift one arm over your head and bend gently sideways like painting a colorful rainbow.",
        beginnerTip = "Keep both feet planted evenly on the floor."
    ),
    BeginnerExercise(
        id = "full_belly_breath",
        muscleGroup = MuscleGroup.FULL_BODY,
        emoji = "🌬️",
        name = "Balloon Belly Breathing",
        durationOrReps = "4 deep breaths",
        howTo = "Place hands softly on your belly, breathe in like filling a balloon, and breathe out slowly.",
        beginnerTip = "Great before bedtime or right after drinking your full glass of water!"
    )
)

const val MAX_DAILY_SCREEN_TIME_MINUTES = 300
const val ACTIVITY_RESET_REQUIRED_SECONDS = 600

fun formatMinutesAsHoursAndMinutes(totalMinutes: Int): String {
    val safe = totalMinutes.coerceAtLeast(0)
    val h = safe / 60
    val m = safe % 60
    return when {
        h > 0 && m > 0 -> "${h}h ${m}m"
        h > 0 -> "${h}h 00m"
        else -> "${m}m"
    }
}

enum class ScreenResetActivity(
    val title: String,
    val emoji: String,
    val promptHint: String
) {
    STRETCHING("Stretching / Yoga", "🧘", "gentle stretching or yoga poses"),
    EXERCISING("Active Play / Workout", "🏃", "jumping jacks, hops, or beginner muscle exercises"),
    READING("Reading a Book", "📖", "reading a physical book or magazine"),
    TIDYING("Tidy Room / Chores", "🧹", "tidying desk, toys, or helping with chores"),
    DRAWING("Drawing / Crafts", "🎨", "drawing, coloring, or building crafts"),
    OUTDOOR_PLAY("Outdoor Time", "🌳", "walking, playing outside, or watering plants")
}

data class DailyScreenTimeState(
    val dateKey: String = "",
    val usedMinutes: Int = 0,
    val dailyLimitMinutes: Int = MAX_DAILY_SCREEN_TIME_MINUTES,
    val resetsEarnedToday: Int = 0
) {
    val clampedLimitMinutes: Int
        get() = dailyLimitMinutes.coerceIn(30, MAX_DAILY_SCREEN_TIME_MINUTES)

    val remainingMinutes: Int
        get() = (clampedLimitMinutes - usedMinutes).coerceAtLeast(0)

    val isLimitReached: Boolean
        get() = usedMinutes >= clampedLimitMinutes

    val usageFraction: Float
        get() = (usedMinutes.toFloat() / clampedLimitMinutes.toFloat()).coerceIn(0f, 1f)
}

enum class MascotSpecies(val title: String, val emoji: String) {
    SPROUT_TREE("Sprout Tree", "🌳"),
    SUNNY_BEAR("Sunny Bear", "🐻"),
    DEWDROP_FOX("Dewdrop Fox", "🦊"),
    STARRY_BUNNY("Starry Bunny", "🐰"),
    LEAFY_DINO("Leafy Dino", "🦕");

    companion object {
        fun fromRaw(raw: String?): MascotSpecies =
            entries.firstOrNull { it.name == raw } ?: SPROUT_TREE
    }
}

enum class MascotPalette(
    val title: String,
    val bodyHex: Long,
    val accentHex: Long,
    val cheekHex: Long
) {
    FOREST_MINT("Forest Mint", 0xFF3E9C73, 0xFFAEE8CA, 0xFFFF9E9E),
    BERRY_BLOSSOM("Berry Blossom", 0xFFD45B8C, 0xFFFFC8DE, 0xFFFF8AA5),
    OCEAN_SKY("Ocean Sky", 0xFF2B88C9, 0xFFB8E6FF, 0xFFFFA5A5),
    HONEY_AMBER("Honey Amber", 0xFFE29434, 0xFFFFE1A6, 0xFFFF8E7A),
    LAVENDER_DREAM("Lavender Dream", 0xFF8167CC, 0xFFDDD2FF, 0xFFFFA6C4),
    PEACH_SUNSET("Peach Sunset", 0xFFE67856, 0xFFFFD3BE, 0xFFFF7D82);

    companion object {
        fun fromRaw(raw: String?): MascotPalette =
            entries.firstOrNull { it.name == raw } ?: FOREST_MINT
    }
}

enum class MascotExpression(val title: String, val emoji: String) {
    HAPPY_GRIN("Happy Grin", "😊"),
    STARRY_EYES("Starry Eyes", "🤩"),
    COZY_WINK("Cozy Wink", "😉"),
    CURIOUS_EXPLORER("Curious", "🧐");

    companion object {
        fun fromRaw(raw: String?): MascotExpression =
            entries.firstOrNull { it.name == raw } ?: HAPPY_GRIN
    }
}

enum class MascotAccessory(val title: String, val emoji: String) {
    NONE("None", "✨"),
    LEAF_CROWN("Leaf Crown", "🌿"),
    BASEBALL_CAP("Sport Cap", "🧢"),
    COOL_SHADES("Cool Shades", "🕶️"),
    COZY_SCARF("Cozy Scarf", "🧣"),
    WIZARD_HAT("Star Hat", "🎩");

    companion object {
        fun fromRaw(raw: String?): MascotAccessory =
            entries.firstOrNull { it.name == raw } ?: LEAF_CROWN
    }
}

enum class MascotHabitat(
    val title: String,
    val emoji: String,
    val skyTopHex: Long,
    val groundHex: Long
) {
    SUNNY_MEADOW("Sunny Meadow", "🌼", 0xFFD9F4FF, 0xFF87D191),
    COZY_TREEHOUSE("Treehouse Nook", "🏡", 0xFFFFEED6, 0xFF9F7552),
    STARRY_CAMP("Starry Night", "🌌", 0xFF222E50, 0xFF3E634E),
    CORAL_COVE("Ocean Breeze", "🌊", 0xFFC5F2FF, 0xFFF3DCA9),
    BLOSSOM_GARDEN("Blossom Garden", "🌸", 0xFFFFE5F0, 0xFFA2D89A);

    companion object {
        fun fromRaw(raw: String?): MascotHabitat =
            entries.firstOrNull { it.name == raw } ?: SUNNY_MEADOW
    }
}

enum class MascotMood(val label: String) {
    THRIVING("Thriving & Glowing ✨"),
    CHEERFUL("Happy & Ready 🌱"),
    NEEDS_BREAK("Needs Water or Screen Break 💧")
}

enum class MascotRoomDecor(
    val title: String,
    val emoji: String,
    val starCost: Int
) {
    NONE("Empty Floor", "✨", 0),
    FAIRY_LIGHTS("Fairy Lights", "💡", 20),
    READING_RUG("Cozy Rug", "🧶", 25),
    POTTED_FERN("Potted Fern", "🪴", 30),
    MINI_BOOKSHELF("Bookshelf", "📚", 40),
    STAR_TELESCOPE("Telescope", "🔭", 55);

    companion object {
        fun fromRaw(raw: String?): MascotRoomDecor =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

enum class MascotOutfit(
    val title: String,
    val emoji: String,
    val starCost: Int,
    val tagline: String
) {
    NONE("Natural Look", "🌱", 0, "Fresh and comfy everyday look"),
    COZY_HOODIE("Cozy Hoodie", "🧥", 25, "Warm pastel fleece with tiny pocket"),
    STARRY_PAJAMAS("Starry PJs", "🌙", 30, "Dreamy night-sky outfit with stars"),
    HERO_CAPE("Hero Cape", "🦸", 35, "Bright flowing cape with star clasp"),
    EXPLORER_VEST("Explorer Vest", "🦺", 40, "Adventure vest for outdoor quests");

    companion object {
        fun fromRaw(raw: String?): MascotOutfit =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

enum class MascotPetPal(
    val title: String,
    val emoji: String,
    val starCost: Int,
    val tagline: String
) {
    NONE("Solo Buddy", "🐾", 0, "Just your main wellness mascot"),
    BABY_DUCKLING("Baby Duckling", "🐥", 25, "Paddles happily beside your buddy"),
    GLOW_FIREFLY("Glow Firefly", "✨", 30, "Hovers softly with a warm lantern glow"),
    BOUNCY_FROG("Bouncy Frog", "🐸", 35, "Cheers you on during water breaks"),
    SLEEPY_KITTEN("Sleepy Kitten", "🐱", 45, "Purrs cozily in your mascot's room");

    companion object {
        fun fromRaw(raw: String?): MascotPetPal =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

enum class MascotRoomEffect(
    val title: String,
    val emoji: String,
    val starCost: Int,
    val tagline: String
) {
    NONE("Calm Breeze", "🍃", 0, "Clean quiet backdrop"),
    FLOATING_SPARKLES("Floating Sparkles", "✨", 20, "Golden & pastel stardust twinkle"),
    BUBBLE_FLOAT("Soap Bubbles", "🫧", 25, "Dreamy iridescent bubbles floating up"),
    CHERRY_BLOSSOMS("Cherry Blossoms", "🌸", 30, "Soft pink petals drifting gently"),
    FIREFLY_GLOW("Firefly Glow", "🌟", 35, "Warm twinkling firefly lanterns");

    companion object {
        fun fromRaw(raw: String?): MascotRoomEffect =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

fun accessoryStarPrice(accessory: MascotAccessory): Int = when (accessory) {
    MascotAccessory.NONE, MascotAccessory.LEAF_CROWN -> 0
    MascotAccessory.BASEBALL_CAP -> 20
    MascotAccessory.COOL_SHADES -> 30
    MascotAccessory.COZY_SCARF -> 35
    MascotAccessory.WIZARD_HAT -> 50
}

fun habitatStarPrice(habitat: MascotHabitat): Int = when (habitat) {
    MascotHabitat.SUNNY_MEADOW, MascotHabitat.COZY_TREEHOUSE -> 0
    MascotHabitat.STARRY_CAMP -> 30
    MascotHabitat.CORAL_COVE -> 35
    MascotHabitat.BLOSSOM_GARDEN -> 45
}

data class MascotConfig(
    val name: String = "Sprout",
    val species: MascotSpecies = MascotSpecies.SPROUT_TREE,
    val palette: MascotPalette = MascotPalette.FOREST_MINT,
    val expression: MascotExpression = MascotExpression.HAPPY_GRIN,
    val accessory: MascotAccessory = MascotAccessory.LEAF_CROWN,
    val habitat: MascotHabitat = MascotHabitat.SUNNY_MEADOW,
    val roomDecor: MascotRoomDecor = MascotRoomDecor.NONE,
    val outfit: MascotOutfit = MascotOutfit.NONE,
    val petPal: MascotPetPal = MascotPetPal.NONE,
    val roomEffect: MascotRoomEffect = MascotRoomEffect.NONE,
    val latestUpdate: String = "Hi friend! Tap Refresh Update anytime and let's balance water, stretches, and screen time today! 🌱💧",
    val customImagePath: String = "",
    val useCustomImage: Boolean = true
)

const val DEFAULT_SLEEP_LOCK_START_HOUR = 23
const val DEFAULT_SLEEP_LOCK_START_MINUTE = 0
const val DEFAULT_SLEEP_LOCK_DURATION_HOURS = 8
const val MIN_SLEEP_LOCK_DURATION_HOURS = 6
const val MAX_SLEEP_LOCK_DURATION_HOURS = 12

fun formatClockTime(hour24: Int, minute: Int): String {
    val safeH = hour24.coerceIn(0, 23)
    val safeM = minute.coerceIn(0, 59)
    val amPm = if (safeH < 12) "AM" else "PM"
    val displayH = when {
        safeH == 0 -> 12
        safeH > 12 -> safeH - 12
        else -> safeH
    }
    return "%d:%02d %s".format(displayH, safeM, amPm)
}

fun formatCountdownHms(remainingMillis: Long): String {
    val totalSeconds = (remainingMillis / 1000L).coerceAtLeast(0L)
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return "%02d:%02d:%02d".format(hours, minutes, seconds)
}

data class SleepLockConfig(
    val enabled: Boolean = true,
    val startHour: Int = DEFAULT_SLEEP_LOCK_START_HOUR,
    val startMinute: Int = DEFAULT_SLEEP_LOCK_START_MINUTE,
    val durationHours: Int = DEFAULT_SLEEP_LOCK_DURATION_HOURS,
    val overrideUntilMillis: Long = 0L,
    val manualLockStartMillis: Long = 0L,
    val manualLockUntilMillis: Long = 0L,
    val manualLockDurationHours: Int = DEFAULT_SLEEP_LOCK_DURATION_HOURS
) {
    val clampedStartHour: Int get() = startHour.coerceIn(0, 23)
    val clampedStartMinute: Int get() = startMinute.coerceIn(0, 59)
    val clampedDurationHours: Int get() = durationHours.coerceIn(MIN_SLEEP_LOCK_DURATION_HOURS, MAX_SLEEP_LOCK_DURATION_HOURS)
    val clampedManualDurationHours: Int get() = manualLockDurationHours.coerceIn(1, MAX_SLEEP_LOCK_DURATION_HOURS)

    fun unlockHour(): Int = (clampedStartHour + clampedDurationHours) % 24
    fun unlockMinute(): Int = clampedStartMinute

    fun formattedStartTime(): String = formatClockTime(clampedStartHour, clampedStartMinute)
    fun formattedUnlockTime(): String = formatClockTime(unlockHour(), unlockMinute())
}

data class SleepLockStatus(
    val isLocked: Boolean,
    val isOverriddenTonight: Boolean,
    val activeWindowStartMillis: Long,
    val activeWindowEndMillis: Long,
    val remainingMillis: Long,
    val startTimeFormatted: String,
    val unlockTimeFormatted: String,
    val durationHours: Int,
    val isTamperLocked: Boolean = false,
    val tamperReason: String = "",
    val isManualLockActive: Boolean = false
)

data class SleepLockAnchor(
    val activeLockSaved: Boolean = false,
    val lockedWindowStartMillis: Long = 0L,
    val lockedWindowEndMillis: Long = 0L,
    val anchorElapsedMs: Long = 0L,
    val anchorRemainingMillis: Long = 0L,
    val lastWallMillis: Long = 0L,
    val lastElapsedMs: Long = 0L,
    val tamperDetected: Boolean = false,
    val tamperReason: String = ""
)

data class SleepLockEvaluationResult(
    val status: SleepLockStatus,
    val updatedAnchor: SleepLockAnchor
)

fun evaluateSleepLockWindow(
    config: SleepLockConfig,
    nowMillis: Long = System.currentTimeMillis()
): SleepLockStatus {
    val durationHours = config.clampedDurationHours
    val durationMillis = durationHours * 3_600_000L
    val startFormatted = config.formattedStartTime()
    val unlockFormatted = config.formattedUnlockTime()

    val todayStartCal = java.util.Calendar.getInstance().apply {
        timeInMillis = nowMillis
        set(java.util.Calendar.HOUR_OF_DAY, config.clampedStartHour)
        set(java.util.Calendar.MINUTE, config.clampedStartMinute)
        set(java.util.Calendar.SECOND, 0)
        set(java.util.Calendar.MILLISECOND, 0)
    }
    val todayStart = todayStartCal.timeInMillis
    val todayEnd = todayStart + durationMillis

    val yesterdayStartCal = (todayStartCal.clone() as java.util.Calendar).apply {
        add(java.util.Calendar.DAY_OF_YEAR, -1)
    }
    val yesterdayStart = yesterdayStartCal.timeInMillis
    val yesterdayEnd = yesterdayStart + durationMillis

    val (windowStart, windowEnd, inWindow) = when {
        nowMillis >= yesterdayStart && nowMillis < yesterdayEnd -> Triple(yesterdayStart, yesterdayEnd, true)
        nowMillis >= todayStart && nowMillis < todayEnd -> Triple(todayStart, todayEnd, true)
        nowMillis < todayStart -> Triple(todayStart, todayEnd, false)
        else -> {
            val tomorrowStartCal = (todayStartCal.clone() as java.util.Calendar).apply {
                add(java.util.Calendar.DAY_OF_YEAR, 1)
            }
            val tomorrowStart = tomorrowStartCal.timeInMillis
            Triple(tomorrowStart, tomorrowStart + durationMillis, false)
        }
    }

    val manualActive = config.manualLockUntilMillis > nowMillis &&
        config.manualLockUntilMillis > config.overrideUntilMillis
    val overriddenTonight = inWindow && config.overrideUntilMillis > nowMillis
    val scheduledLockedNow = config.enabled && inWindow && !overriddenTonight

    if (manualActive && (!scheduledLockedNow || config.manualLockUntilMillis >= windowEnd)) {
        val manualHours = config.clampedManualDurationHours
        val manualStart = if (config.manualLockStartMillis in 1 until config.manualLockUntilMillis) {
            config.manualLockStartMillis
        } else {
            config.manualLockUntilMillis - manualHours * 3_600_000L
        }
        val startCal = java.util.Calendar.getInstance().apply { timeInMillis = manualStart }
        val endCal = java.util.Calendar.getInstance().apply { timeInMillis = config.manualLockUntilMillis }
        val manualStartFmt = formatClockTime(
            startCal.get(java.util.Calendar.HOUR_OF_DAY),
            startCal.get(java.util.Calendar.MINUTE)
        )
        val manualUnlockFmt = formatClockTime(
            endCal.get(java.util.Calendar.HOUR_OF_DAY),
            endCal.get(java.util.Calendar.MINUTE)
        )
        return SleepLockStatus(
            isLocked = true,
            isOverriddenTonight = false,
            activeWindowStartMillis = manualStart,
            activeWindowEndMillis = config.manualLockUntilMillis,
            remainingMillis = (config.manualLockUntilMillis - nowMillis).coerceAtLeast(0L),
            startTimeFormatted = manualStartFmt,
            unlockTimeFormatted = manualUnlockFmt,
            durationHours = manualHours,
            isManualLockActive = true
        )
    }

    if (!config.enabled) {
        return SleepLockStatus(
            isLocked = false,
            isOverriddenTonight = false,
            activeWindowStartMillis = windowStart,
            activeWindowEndMillis = windowEnd,
            remainingMillis = 0L,
            startTimeFormatted = startFormatted,
            unlockTimeFormatted = unlockFormatted,
            durationHours = durationHours
        )
    }

    val lockedNow = scheduledLockedNow
    val remaining = if (lockedNow) (windowEnd - nowMillis).coerceAtLeast(0L) else 0L

    return SleepLockStatus(
        isLocked = lockedNow,
        isOverriddenTonight = overriddenTonight,
        activeWindowStartMillis = windowStart,
        activeWindowEndMillis = windowEnd,
        remainingMillis = remaining,
        startTimeFormatted = startFormatted,
        unlockTimeFormatted = unlockFormatted,
        durationHours = durationHours
    )
}

fun evaluateSleepLockSecure(
    config: SleepLockConfig,
    anchor: SleepLockAnchor,
    nowWallMillis: Long,
    nowElapsedMs: Long,
    isAutoTimeEnabled: Boolean
): SleepLockEvaluationResult {
    val wallStatus = evaluateSleepLockWindow(config, nowWallMillis)

    if (!config.enabled && !wallStatus.isLocked && !anchor.activeLockSaved) {
        return SleepLockEvaluationResult(
            status = wallStatus,
            updatedAnchor = SleepLockAnchor(
                activeLockSaved = false,
                lastWallMillis = nowWallMillis,
                lastElapsedMs = nowElapsedMs,
                tamperDetected = false,
                tamperReason = ""
            )
        )
    }

    // Detect wall-clock tampering compared against monotonic SystemClock.elapsedRealtime()
    var detectedTamperNow = false
    var detectedReason = ""
    if (anchor.lastWallMillis > 0L) {
        if (nowElapsedMs >= anchor.lastElapsedMs) {
            val wallDelta = nowWallMillis - anchor.lastWallMillis
            val elapsedDelta = nowElapsedMs - anchor.lastElapsedMs
            val driftMs = kotlin.math.abs(wallDelta - elapsedDelta)
            val driftThresholdMs = if (!isAutoTimeEnabled || anchor.activeLockSaved) {
                120_000L // 2 min tolerance if manual clock or already inside sleep lock
            } else {
                15 * 60_000L // 15 min tolerance during normal daytime with Auto-Time ON
            }
            if (driftMs > driftThresholdMs) {
                detectedTamperNow = true
                detectedReason = "Device clock changed unexpectedly. Monotonic Sleep Lock timer stays enforced."
            }
        } else {
            // Device rebooted since last seen (elapsedRealtime reset)
            val jumpedBackward = nowWallMillis + 120_000L < anchor.lastWallMillis
            val manualRebootWhileLocked = anchor.activeLockSaved && !isAutoTimeEnabled
            if (jumpedBackward) {
                detectedTamperNow = true
                detectedReason = "Device clock moved backward after restart. Parent PIN required."
            } else if (manualRebootWhileLocked) {
                detectedTamperNow = true
                detectedReason = "Automatic network time is off after restart during Sleep Lock. Parent PIN required."
            }
        }
    }

    val isTamperActive = anchor.tamperDetected || detectedTamperNow
    val resolvedReason = when {
        anchor.tamperDetected && anchor.tamperReason.isNotBlank() -> anchor.tamperReason
        detectedReason.isNotBlank() -> detectedReason
        isTamperActive -> "Clock tampering detected. Parent PIN required."
        else -> ""
    }

    if (anchor.activeLockSaved) {
        val (monotonicRemaining, needsReanchor) = if (nowElapsedMs >= anchor.anchorElapsedMs) {
            val elapsedSinceLock = (nowElapsedMs - anchor.anchorElapsedMs).coerceAtLeast(0L)
            (anchor.anchorRemainingMillis - elapsedSinceLock).coerceAtLeast(0L) to false
        } else {
            // Rebooted while Sleep Lock was active
            val wallRemaining = (anchor.lockedWindowEndMillis - nowWallMillis).coerceAtLeast(0L)
            wallRemaining to true
        }

        if (monotonicRemaining > 0L || isTamperActive) {
            val nextAnchor = anchor.copy(
                activeLockSaved = true,
                anchorElapsedMs = if (needsReanchor) nowElapsedMs else anchor.anchorElapsedMs,
                anchorRemainingMillis = if (needsReanchor) monotonicRemaining else anchor.anchorRemainingMillis,
                lastWallMillis = nowWallMillis,
                lastElapsedMs = nowElapsedMs,
                tamperDetected = isTamperActive,
                tamperReason = resolvedReason
            )
            return SleepLockEvaluationResult(
                status = wallStatus.copy(
                    isLocked = true,
                    isOverriddenTonight = false,
                    activeWindowStartMillis = anchor.lockedWindowStartMillis.takeIf { it > 0L } ?: wallStatus.activeWindowStartMillis,
                    activeWindowEndMillis = anchor.lockedWindowEndMillis.takeIf { it > 0L } ?: wallStatus.activeWindowEndMillis,
                    remainingMillis = monotonicRemaining,
                    isTamperLocked = isTamperActive,
                    tamperReason = resolvedReason,
                    isManualLockActive = wallStatus.isManualLockActive
                ),
                updatedAnchor = nextAnchor
            )
        } else {
            // Sleep Lock duration finished cleanly with zero tampering
            return SleepLockEvaluationResult(
                status = wallStatus.copy(
                    isLocked = false,
                    remainingMillis = 0L,
                    isTamperLocked = false,
                    tamperReason = "",
                    isManualLockActive = false
                ),
                updatedAnchor = SleepLockAnchor(
                    activeLockSaved = false,
                    lastWallMillis = nowWallMillis,
                    lastElapsedMs = nowElapsedMs,
                    tamperDetected = false,
                    tamperReason = ""
                )
            )
        }
    }

    // No active lock was saved yet — check if clock tampering occurred outside the window
    if (isTamperActive) {
        return SleepLockEvaluationResult(
            status = wallStatus.copy(
                isLocked = true,
                isOverriddenTonight = false,
                remainingMillis = 0L,
                isTamperLocked = true,
                tamperReason = resolvedReason
            ),
            updatedAnchor = anchor.copy(
                activeLockSaved = false,
                lastWallMillis = nowWallMillis,
                lastElapsedMs = nowElapsedMs,
                tamperDetected = true,
                tamperReason = resolvedReason
            )
        )
    }

    // Otherwise evaluate wall window and anchor monotonic countdown the instant lock begins
    return if (wallStatus.isLocked) {
        SleepLockEvaluationResult(
            status = wallStatus,
            updatedAnchor = SleepLockAnchor(
                activeLockSaved = true,
                lockedWindowStartMillis = wallStatus.activeWindowStartMillis,
                lockedWindowEndMillis = wallStatus.activeWindowEndMillis,
                anchorElapsedMs = nowElapsedMs,
                anchorRemainingMillis = wallStatus.remainingMillis,
                lastWallMillis = nowWallMillis,
                lastElapsedMs = nowElapsedMs,
                tamperDetected = false,
                tamperReason = ""
            )
        )
    } else {
        SleepLockEvaluationResult(
            status = wallStatus,
            updatedAnchor = SleepLockAnchor(
                activeLockSaved = false,
                lastWallMillis = nowWallMillis,
                lastElapsedMs = nowElapsedMs,
                tamperDetected = false,
                tamperReason = ""
            )
        )
    }
}

fun computeNextSleepLockStartMillis(
    config: SleepLockConfig,
    nowMillis: Long = System.currentTimeMillis()
): Long? {
    if (!config.enabled) return null
    val cal = java.util.Calendar.getInstance().apply {
        timeInMillis = nowMillis
        set(java.util.Calendar.HOUR_OF_DAY, config.clampedStartHour)
        set(java.util.Calendar.MINUTE, config.clampedStartMinute)
        set(java.util.Calendar.SECOND, 0)
        set(java.util.Calendar.MILLISECOND, 0)
    }
    if (cal.timeInMillis <= nowMillis + 1500L) {
        cal.add(java.util.Calendar.DAY_OF_YEAR, 1)
    }
    return cal.timeInMillis
}

const val BEDTIME_WARNING_MINUTES_BEFORE = 30

data class BedtimeWarningStatus(
    val isActive: Boolean,
    val minutesRemaining: Int,
    val lockStartFormatted: String,
    val warningStartMillis: Long,
    val lockStartMillis: Long
)

fun evaluateBedtimeWarningWindow(
    config: SleepLockConfig,
    nowMillis: Long = System.currentTimeMillis()
): BedtimeWarningStatus {
    val startFormatted = config.formattedStartTime()
    val nextLockStart = computeNextSleepLockStartMillis(config, nowMillis)
    if (!config.enabled || nextLockStart == null) {
        return BedtimeWarningStatus(
            isActive = false,
            minutesRemaining = 0,
            lockStartFormatted = startFormatted,
            warningStartMillis = 0L,
            lockStartMillis = 0L
        )
    }
    val warningOffsetMillis = BEDTIME_WARNING_MINUTES_BEFORE * 60_000L
    val warningStart = nextLockStart - warningOffsetMillis
    val lockStatusNow = evaluateSleepLockWindow(config, nowMillis)
    val inWarningWindow = !lockStatusNow.isLocked &&
        !lockStatusNow.isOverriddenTonight &&
        nowMillis in warningStart until nextLockStart
    val minsLeft = if (inWarningWindow) {
        (((nextLockStart - nowMillis) + 59_999L) / 60_000L).toInt().coerceIn(1, BEDTIME_WARNING_MINUTES_BEFORE)
    } else {
        0
    }
    return BedtimeWarningStatus(
        isActive = inWarningWindow,
        minutesRemaining = minsLeft,
        lockStartFormatted = startFormatted,
        warningStartMillis = warningStart,
        lockStartMillis = nextLockStart
    )
}

fun computeNextBedtimeWarningMillis(
    config: SleepLockConfig,
    nowMillis: Long = System.currentTimeMillis()
): Long? {
    if (!config.enabled) return null
    val warningOffsetMillis = BEDTIME_WARNING_MINUTES_BEFORE * 60_000L
    val nextStart = computeNextSleepLockStartMillis(config, nowMillis) ?: return null
    val candidate = nextStart - warningOffsetMillis
    return if (candidate > nowMillis + 1500L) {
        candidate
    } else {
        val nextDayStart = computeNextSleepLockStartMillis(config, nextStart + 5_000L) ?: return null
        nextDayStart - warningOffsetMillis
    }
}

enum class SleepAmbientTrack(
    val title: String,
    val emoji: String,
    val subtitle: String
) {
    SOFT_RAIN("Soft Rain", "🌧️", "Gentle raindrops on leaves"),
    OCEAN_WAVES("Ocean Waves", "🌊", "Slow rolling coastal tide"),
    FOREST_NIGHT("Cozy Night", "🌲", "Warm evening breeze & crickets"),
    WARM_FAN("Warm Pink Noise", "🌬️", "Smooth hush for deep sleep");

    companion object {
        fun fromRaw(raw: String?): SleepAmbientTrack =
            entries.firstOrNull { it.name == raw } ?: SOFT_RAIN
    }
}

enum class SleepTimerOption(val minutes: Int, val label: String) {
    MIN_15(15, "15 min"),
    MIN_30(30, "30 min"),
    MIN_60(60, "60 min")
}

enum class StoryVoiceCadence(
    val label: String,
    val emoji: String,
    val speechRate: Float,
    val pitch: Float
) {
    SLEEPY_SLOW("Sleepy Slow", "🌙", 0.78f, 0.90f),
    WARM_STORYTELLER("Warm Reader", "📖", 0.88f, 0.98f);

    companion object {
        fun fromRaw(raw: String?): StoryVoiceCadence =
            entries.firstOrNull { it.name == raw } ?: SLEEPY_SLOW
    }
}

fun personalizeStoryText(raw: String, childName: String, mascotName: String): String {
    val cleanChild = childName.trim().ifBlank { "Buddy" }
    val cleanMascot = mascotName.trim().ifBlank { "Sprout" }
    return raw
        .replace("{child}", cleanChild)
        .replace("[CHILD]", cleanChild)
        .replace("{mascot}", cleanMascot)
        .replace("[MASCOT]", cleanMascot)
}

data class BedtimeStory(
    val id: String,
    val emoji: String,
    val title: String,
    val durationHint: String,
    val paragraphs: List<String>
)

val builtInBedtimeStories: List<BedtimeStory> = listOf(
    BedtimeStory(
        id = "story_sprout_stars",
        emoji = "🌳",
        title = "Sprout Tree's Starry Nap",
        durationHint = "~3 min calm read",
        paragraphs = listOf(
            "High on a gentle green hill, {mascot} tucked its cozy branches in as the sky turned deep velvet blue.",
            "Fireflies blinked hello to {child} like tiny floating lanterns, drifting softly past mossy roots and clover.",
            "With each slow breath of evening breeze, {mascot} let go of every busy game from today, feeling warm and safe.",
            "Up above, the silver moon smiled softly, whispering that morning sunlight would wait patiently until eight o'clock.",
            "Soon, {mascot} and {child} rested peacefully beneath a blanket of quiet stars."
        )
    ),
    BedtimeStory(
        id = "story_cloud_yawn",
        emoji = "☁️",
        title = "The Little Cloud Who Yawned",
        durationHint = "~3 min calm read",
        paragraphs = listOf(
            "All afternoon, Pip the Cloud floated over sunny meadows, shaping into fluffy bunnies and sailing ships.",
            "When sunset painted the horizon peach and lavender, Pip stretched wide and let out a big, cozy yawn.",
            "One by one, distant hills dimmed their lights, and cool evening air wrapped around the sleepy valleys below.",
            "Pip curled up beside the crescent moon like a soft feather pillow, drifting slower and slower with every breath.",
            "Nothing needed to be hurried anymore—only calm dreams drifting gently across the quiet night."
        )
    ),
    BedtimeStory(
        id = "story_moonlit_brook",
        emoji = "🌊",
        title = "The Whispering Moonlit Brook",
        durationHint = "~3 min calm read",
        paragraphs = listOf(
            "Deep inside Whispering Woods, a silver brook glided over smooth pebbles, singing a soft lullaby.",
            "Tiny paper boats made of autumn leaves rocked gently along the water, carrying away worries from the day.",
            "Owls blinked slowly from tall pine branches while deer rested quietly in beds of soft fern.",
            "The water kept a steady, peaceful rhythm—breathe in calm, breathe out softness, over and over again.",
            "Everything in the forest settled deep into stillness, safe and sound until sunrise."
        )
    ),
    BedtimeStory(
        id = "story_sleepy_turtle",
        emoji = "🐢",
        title = "Sleepy Turtle's Cozy Shell",
        durationHint = "~3 min calm read",
        paragraphs = listOf(
            "By a calm pond ringed with cattails, Toby the Turtle climbed onto his favorite warm river stone.",
            "He pulled in his dusty toes, relaxed his shoulders, and tucked comfortably inside his speckled shell.",
            "Gentle ripples tapped against the shore in a slow, predictable beat like a soft bedtime drum.",
            "Toby remembered his favorite happy moment from today, smiled gently, and closed his eyes.",
            "Wrapped in quiet warmth, he drifted straight into deep, restful sleep."
        )
    ),
    BedtimeStory(
        id = "story_starlight_treehouse",
        emoji = "🏡",
        title = "{child}'s Starlight Treehouse",
        durationHint = "~3 min personalized",
        paragraphs = listOf(
            "Up a winding wooden ladder sat a cozy treehouse glowing with amber fairy lights just for {child} and {mascot}.",
            "Through the round window, soft silver clouds drifted past like sleepy sheep floating over pine treetops.",
            "{mascot} fluffed two warm marshmallow pillows while crickets played a gentle lullaby down below.",
            "Together, they took three slow belly breaths—breathing in cozy starlight, breathing out every busy thought.",
            "With blankets pulled up high, {child} and {mascot} drifted off toward sweet dreams."
        )
    ),
    BedtimeStory(
        id = "story_firefly_lanterns",
        emoji = "🏮",
        title = "The Firefly Lantern Walk",
        durationHint = "~3 min personalized",
        paragraphs = listOf(
            "When twilight turned the garden soft lavender, tiny fireflies lit golden paper lanterns along the mossy path.",
            "{mascot} tipped its cozy hat to each sleepy flower as petals folded shut for the night.",
            "{child} walked quietly beside the glowing lanterns, listening to soft wind chimes ring once, twice, then pause.",
            "At the end of the path waited a warm hammock woven from moonbeams and dandelion fluff.",
            "All the lanterns dimmed to a gentle twinkle as the quiet night tucked everyone safely into sleep."
        )
    ),
    BedtimeStory(
        id = "story_cloud_pillow_express",
        emoji = "🚂",
        title = "{mascot}'s Cloud-Pillow Express",
        durationHint = "~3 min personalized",
        paragraphs = listOf(
            "Every night at bedtime, a silent train made of puffy white clouds glided softly across the starry sky.",
            "Tonight's conductor handed golden dream tickets to {child} and {mascot} inside the coziest velvet carriage.",
            "There were no loud whistles—only the gentle hush of starlight sliding past frosted windows.",
            "Past the Strawberry Moon and over Sleepy Mountain, every passenger grew lighter and warmer.",
            "By the time the train reached Dreamland Station, {child} was already sound asleep."
        )
    ),
    BedtimeStory(
        id = "story_pajama_parade",
        emoji = "🧸",
        title = "The Moonbeam Pajama Parade",
        durationHint = "~3 min personalized",
        paragraphs = listOf(
            "After brushing teeth and sipping a tiny evening sip of water, {child} joined the quiet Moonbeam Pajama Parade.",
            "Little foxes in fuzzy socks and ducklings in nightcaps tiptoed softly across a cloud-soft carpet.",
            "{mascot} carried a glowing star wand that dusted each bedroom corner with calm and quiet.",
            "Every toy settled neatly on its shelf for the night, ready for new adventures tomorrow.",
            "Then the moon dimmed the sky to soft midnight blue, wishing {child} the sweetest dreams."
        )
    )
)

enum class StarEarnReason(val label: String, val emoji: String, val stars: Int) {
    WATER_CHECKIN("Full Water Check-In", "💧", 10),
    MOVEMENT_BREAK("Movement / Stretch Break", "🏃", 10),
    ROUTINE_STEP("Daily Habit Completed", "✅", 5),
    SCREEN_RESET("10m Healthy Screen Reset", "🎬", 20),
    SLEEP_NIGHT("Completed 9h Sleep Night", "🌙", 25)
}

data class BuddyRewardItem(
    val id: String,
    val title: String,
    val emoji: String,
    val costStars: Int,
    val description: String = "",
    val enabled: Boolean = true
)

data class StarHistoryEntry(
    val id: String,
    val title: String,
    val emoji: String,
    val deltaStars: Int,
    val timestampMillis: Long
)

data class StarRewardsState(
    val starBalance: Int = 0,
    val totalStarsEarned: Int = 0,
    val catalog: List<BuddyRewardItem> = defaultRewardsCatalog(),
    val history: List<StarHistoryEntry> = emptyList()
)

fun defaultRewardsCatalog(): List<BuddyRewardItem> = listOf(
    BuddyRewardItem(
        id = "rew_story_pick",
        title = "Pick Tonight's Family Story",
        emoji = "📖",
        costStars = 30,
        description = "Choose the bedtime book or audio adventure tonight"
    ),
    BuddyRewardItem(
        id = "rew_weekend_play",
        title = "Extra 15m Weekend Play",
        emoji = "🎮",
        costStars = 50,
        description = "Bonus weekend playtime approved by a parent"
    ),
    BuddyRewardItem(
        id = "rew_dinner_chef",
        title = "Choose Family Dinner",
        emoji = "🍕",
        costStars = 80,
        description = "Pick the favorite family meal or dessert treat"
    ),
    BuddyRewardItem(
        id = "rew_park_trip",
        title = "Weekend Park Adventure",
        emoji = "🧺",
        costStars = 120,
        description = "Special outdoor picnic or family outing!"
    )
)

fun applyStarEarn(
    state: StarRewardsState,
    title: String,
    emoji: String,
    stars: Int,
    nowMillis: Long = System.currentTimeMillis()
): StarRewardsState {
    if (stars <= 0) return state
    val entry = StarHistoryEntry(
        id = "earn_${nowMillis}_${(100..999).random()}",
        title = title.take(60),
        emoji = emoji.ifBlank { "⭐" },
        deltaStars = stars,
        timestampMillis = nowMillis
    )
    return state.copy(
        starBalance = state.starBalance + stars,
        totalStarsEarned = state.totalStarsEarned + stars,
        history = (listOf(entry) + state.history).take(40)
    )
}

fun applyStarRedeem(
    state: StarRewardsState,
    item: BuddyRewardItem,
    nowMillis: Long = System.currentTimeMillis()
): Pair<StarRewardsState, Boolean> {
    if (!item.enabled || item.costStars <= 0 || state.starBalance < item.costStars) {
        return state to false
    }
    val entry = StarHistoryEntry(
        id = "redeem_${nowMillis}_${(100..999).random()}",
        title = "Redeemed: ${item.title}".take(60),
        emoji = item.emoji.ifBlank { "🎁" },
        deltaStars = -item.costStars,
        timestampMillis = nowMillis
    )
    val updated = state.copy(
        starBalance = (state.starBalance - item.costStars).coerceAtLeast(0),
        history = (listOf(entry) + state.history).take(40)
    )
    return updated to true
}

enum class TamperEventType(val label: String, val emoji: String) {
    CLOCK_JUMP("Phone Clock Changed", "🕒"),
    REBOOT_MANUAL_TIME("Restarted With Manual Time", "🔄"),
    DUPLICATE_VIDEO("Reused Water Clip Blocked", "🎬"),
    DUPLICATE_PHOTO("Reused Cup Photo Blocked", "📸"),
    QUICK_COOLDOWN("Quick Habit Cooldown", "⏳"),
    HABIT_LOCKDOWN("Habit Lockdown Triggered", "🔐"),
    EMAIL_PASSCODE_SENT("Unlock Code Emailed", "📧"),
    APP_GUARD_BYPASS_ATTEMPT("App Guard Bypass Attempt", "🛡️");

    companion object {
        fun fromRaw(raw: String?): TamperEventType =
            entries.firstOrNull { it.name == raw } ?: CLOCK_JUMP
    }
}

data class TamperEvent(
    val id: String,
    val type: TamperEventType,
    val message: String,
    val timestampMillis: Long
)

data class WeeklyWellnessReport(
    val daysLogged: Int,
    val totalWaterGlasses: Int,
    val totalMovementBreaks: Int,
    val totalRoutinesDone: Int,
    val sleepNightsCompleted: Int,
    val starsEarnedThisWeek: Int,
    val tamperAlertCount: Int,
    val consistencyPercent: Int
)

fun computeWeeklyWellnessReport(
    logs: List<DailyHabitLog>,
    routinesCompletedToday: Int,
    starHistory: List<StarHistoryEntry>,
    tamperEvents: List<TamperEvent>,
    nowMillis: Long = System.currentTimeMillis()
): WeeklyWellnessReport {
    val weekAgoMillis = nowMillis - 7L * 86_400_000L
    val recentLogs = logs.take(7)
    val activeDays = recentLogs.count {
        it.waterCompletedCount > 0L || it.movementCount > 0L || it.morningRoutineDone || it.bedtimeRoutineDone
    }
    val water = recentLogs.sumOf { it.waterCompletedCount.toInt() }
    val movement = recentLogs.sumOf { it.movementCount.toInt() }
    val routinesScore = recentLogs.sumOf {
        (if (it.morningRoutineDone) 1 else 0) + (if (it.bedtimeRoutineDone) 1 else 0)
    } + routinesCompletedToday
    val sleepNights = recentLogs.count { it.bedtimeRoutineDone }
    val weeklyStars = starHistory
        .filter { it.deltaStars > 0 && it.timestampMillis >= weekAgoMillis }
        .sumOf { it.deltaStars }
    val weeklyTampers = tamperEvents.count { it.timestampMillis >= weekAgoMillis }
    val consistency = ((activeDays / 7f) * 100f).toInt().coerceIn(0, 100)

    return WeeklyWellnessReport(
        daysLogged = activeDays,
        totalWaterGlasses = water,
        totalMovementBreaks = movement,
        totalRoutinesDone = routinesScore,
        sleepNightsCompleted = sleepNights,
        starsEarnedThisWeek = weeklyStars,
        tamperAlertCount = weeklyTampers,
        consistencyPercent = consistency
    )
}

enum class WidgetThemePreset(
    val title: String,
    val emoji: String,
    val startHex: Long,
    val endHex: Long,
    val accentHex: Long,
    val isDarkBackground: Boolean
) {
    PEACH_MALLOW("Peach Mallow", "🍑", 0xFFFFB5A7, 0xFFFCD5CE, 0xFF7D2E46, false),
    PASTEL_BERRY("Berry Milk", "🍓", 0xFFFFC2D1, 0xFFFFE5EC, 0xFF7A1D4B, false),
    WARM_TEAHOUSE("Cozy Matcha", "🍵", 0xFFD8E2DC, 0xFFFFE5D9, 0xFF2F5241, false),
    FOREST_GLADE("Forest Glade", "🌿", 0xFF154D30, 0xFF3DA672, 0xFFD8F3E3, true),
    STARRY_NIGHT("Starry Night", "🌙", 0xFF0E1538, 0xFF314188, 0xFFFDE68A, true),
    SUNSHINE_POP("Sunshine Pop", "☀️", 0xFFFF9666, 0xFFFFE5B4, 0xFF5A2A0C, false),
    OCEAN_BREEZE("Ocean Breeze", "🌊", 0xFF0D5D9D, 0xFF2BC2C6, 0xFFE0F7FA, true),
    LAVENDER_CLOUD("Lavender Cloud", "💜", 0xFF634BBF, 0xFFC695EE, 0xFFF5EEFF, true);

    companion object {
        fun fromRaw(raw: String?): WidgetThemePreset =
            entries.firstOrNull { it.name == raw } ?: FOREST_GLADE
    }
}

enum class WidgetCornerStyle(val label: String, val radiusDp: Int) {
    CRISP("Classic", 14),
    SOFT("Soft", 22),
    PILL("Bubbly", 28);

    companion object {
        fun fromRaw(raw: String?): WidgetCornerStyle =
            entries.firstOrNull { it.name == raw } ?: PILL
    }
}

data class WidgetStyleConfig(
    val preset: WidgetThemePreset = WidgetThemePreset.PEACH_MALLOW,
    val cornerStyle: WidgetCornerStyle = WidgetCornerStyle.PILL,
    val mascotBadgeEmoji: String = "🌳",
    val cozyStickerEmoji: String = "🌸",
    val customGreeting: String = "Sip water & stay cozy! 🌸",
    val showWater: Boolean = true,
    val showStars: Boolean = true,
    val showSleepStatus: Boolean = true,
    val showNextAlarm: Boolean = true,
    val showPetCompanion: Boolean = true
)

data class WidgetSnapshotData(
    val childName: String = "Buddy",
    val mascotName: String = "Sprout",
    val mascotEmoji: String = "🌳",
    val petPalEmoji: String = "",
    val petPalTitle: String = "",
    val streakDays: Int = 0,
    val waterCount: Int = 0,
    val waterTarget: Int = 2,
    val starBalance: Int = 0,
    val nextAlarmText: String = "6:00 AM",
    val sleepStatusText: String = "Lock 11:00 PM",
    val isSleepLocked: Boolean = false,
    val styleConfig: WidgetStyleConfig = WidgetStyleConfig()
)

// =====================================================================
// 1. Habit Streaks & Freeze Shields
// =====================================================================

const val FREEZE_SHIELD_COST_STARS = 40
const val MAX_FREEZE_SHIELDS = 3

data class StreakState(
    val currentStreakDays: Int = 0,
    val longestStreakDays: Int = 0,
    val lastCompletedDateKey: String = "",
    val lastEvaluatedDateKey: String = "",
    val freezeShieldCount: Int = 1,
    val autoProtectedDateKey: String = ""
)

fun evaluateDailyStreakRollover(
    state: StreakState,
    logs: List<DailyHabitLog>,
    todayKey: String,
    yesterdayKey: String
): StreakState {
    if (state.lastEvaluatedDateKey == todayKey || state.currentStreakDays <= 0) {
        return if (state.lastEvaluatedDateKey == todayKey) state else state.copy(lastEvaluatedDateKey = todayKey)
    }
    if (state.lastCompletedDateKey == todayKey || state.lastCompletedDateKey == yesterdayKey) {
        return state.copy(lastEvaluatedDateKey = todayKey)
    }
    val yesterdayLog = logs.firstOrNull { it.dateKey == yesterdayKey }
    val yesterdayMetGoal = yesterdayLog != null && (
        yesterdayLog.waterCompletedCount > 0L ||
            yesterdayLog.movementCount > 0L ||
            yesterdayLog.morningRoutineDone ||
            yesterdayLog.bedtimeRoutineDone
        )
    if (yesterdayMetGoal) {
        return state.copy(
            lastCompletedDateKey = yesterdayKey,
            lastEvaluatedDateKey = todayKey
        )
    }
    return if (state.freezeShieldCount > 0) {
        state.copy(
            freezeShieldCount = (state.freezeShieldCount - 1).coerceAtLeast(0),
            lastCompletedDateKey = yesterdayKey,
            lastEvaluatedDateKey = todayKey,
            autoProtectedDateKey = yesterdayKey
        )
    } else {
        state.copy(
            currentStreakDays = 0,
            lastEvaluatedDateKey = todayKey
        )
    }
}

fun recordStreakGoalMet(state: StreakState, todayKey: String): StreakState {
    if (state.lastCompletedDateKey == todayKey && state.currentStreakDays > 0) {
        return state
    }
    val nextStreak = state.currentStreakDays + 1
    val nextLongest = maxOf(state.longestStreakDays, nextStreak)
    val earnedMilestoneShield = nextStreak % 7 == 0 && state.freezeShieldCount < MAX_FREEZE_SHIELDS
    return state.copy(
        currentStreakDays = nextStreak,
        longestStreakDays = nextLongest,
        lastCompletedDateKey = todayKey,
        lastEvaluatedDateKey = todayKey,
        freezeShieldCount = if (earnedMilestoneShield) {
            (state.freezeShieldCount + 1).coerceAtMost(MAX_FREEZE_SHIELDS)
        } else {
            state.freezeShieldCount
        }
    )
}

fun purchaseFreezeShield(
    rewards: StarRewardsState,
    streak: StreakState,
    nowMillis: Long = System.currentTimeMillis()
): Triple<StarRewardsState, StreakState, Boolean> {
    if (streak.freezeShieldCount >= MAX_FREEZE_SHIELDS || rewards.starBalance < FREEZE_SHIELD_COST_STARS) {
        return Triple(rewards, streak, false)
    }
    val entry = StarHistoryEntry(
        id = "shield_${nowMillis}_${(100..999).random()}",
        title = "Bought Streak Freeze Shield",
        emoji = "🛡️",
        deltaStars = -FREEZE_SHIELD_COST_STARS,
        timestampMillis = nowMillis
    )
    val updatedRewards = rewards.copy(
        starBalance = (rewards.starBalance - FREEZE_SHIELD_COST_STARS).coerceAtLeast(0),
        history = (listOf(entry) + rewards.history).take(40)
    )
    val updatedStreak = streak.copy(
        freezeShieldCount = (streak.freezeShieldCount + 1).coerceAtMost(MAX_FREEZE_SHIELDS)
    )
    return Triple(updatedRewards, updatedStreak, true)
}

// =====================================================================
// 3. Unlockable Mascot Boutique & Cozy Room
// =====================================================================

data class MascotInventory(
    val unlockedAccessories: Set<String> = setOf(MascotAccessory.NONE.name, MascotAccessory.LEAF_CROWN.name),
    val unlockedDecor: Set<String> = setOf(MascotRoomDecor.NONE.name),
    val unlockedHabitats: Set<String> = setOf(MascotHabitat.SUNNY_MEADOW.name, MascotHabitat.COZY_TREEHOUSE.name),
    val unlockedOutfits: Set<String> = setOf(MascotOutfit.NONE.name),
    val unlockedPetPals: Set<String> = setOf(MascotPetPal.NONE.name),
    val unlockedRoomEffects: Set<String> = setOf(MascotRoomEffect.NONE.name)
) {
    fun ownsAccessory(acc: MascotAccessory): Boolean =
        accessoryStarPrice(acc) == 0 || acc.name in unlockedAccessories

    fun ownsDecor(decor: MascotRoomDecor): Boolean =
        decor.starCost == 0 || decor.name in unlockedDecor

    fun ownsHabitat(hab: MascotHabitat): Boolean =
        habitatStarPrice(hab) == 0 || hab.name in unlockedHabitats

    fun ownsOutfit(outfit: MascotOutfit): Boolean =
        outfit.starCost == 0 || outfit.name in unlockedOutfits

    fun ownsPetPal(petPal: MascotPetPal): Boolean =
        petPal.starCost == 0 || petPal.name in unlockedPetPals

    fun ownsRoomEffect(effect: MascotRoomEffect): Boolean =
        effect.starCost == 0 || effect.name in unlockedRoomEffects
}

fun purchaseAndEquipAccessory(
    accessory: MascotAccessory,
    mascot: MascotConfig,
    inventory: MascotInventory,
    rewards: StarRewardsState,
    nowMillis: Long = System.currentTimeMillis()
): Pair<Triple<MascotConfig, MascotInventory, StarRewardsState>, Boolean> {
    if (inventory.ownsAccessory(accessory)) {
        return Triple(mascot.copy(accessory = accessory), inventory, rewards) to true
    }
    val cost = accessoryStarPrice(accessory)
    if (rewards.starBalance < cost) {
        return Triple(mascot, inventory, rewards) to false
    }
    val entry = StarHistoryEntry(
        id = "boutique_acc_${nowMillis}_${(100..999).random()}",
        title = "Mascot Gear: ${accessory.title}",
        emoji = accessory.emoji,
        deltaStars = -cost,
        timestampMillis = nowMillis
    )
    return Triple(
        mascot.copy(accessory = accessory),
        inventory.copy(unlockedAccessories = inventory.unlockedAccessories + accessory.name),
        rewards.copy(
            starBalance = (rewards.starBalance - cost).coerceAtLeast(0),
            history = (listOf(entry) + rewards.history).take(40)
        )
    ) to true
}

fun purchaseAndEquipRoomDecor(
    decor: MascotRoomDecor,
    mascot: MascotConfig,
    inventory: MascotInventory,
    rewards: StarRewardsState,
    nowMillis: Long = System.currentTimeMillis()
): Pair<Triple<MascotConfig, MascotInventory, StarRewardsState>, Boolean> {
    if (inventory.ownsDecor(decor)) {
        return Triple(mascot.copy(roomDecor = decor), inventory, rewards) to true
    }
    val cost = decor.starCost
    if (rewards.starBalance < cost) {
        return Triple(mascot, inventory, rewards) to false
    }
    val entry = StarHistoryEntry(
        id = "boutique_dec_${nowMillis}_${(100..999).random()}",
        title = "Cozy Room: ${decor.title}",
        emoji = decor.emoji,
        deltaStars = -cost,
        timestampMillis = nowMillis
    )
    return Triple(
        mascot.copy(roomDecor = decor),
        inventory.copy(unlockedDecor = inventory.unlockedDecor + decor.name),
        rewards.copy(
            starBalance = (rewards.starBalance - cost).coerceAtLeast(0),
            history = (listOf(entry) + rewards.history).take(40)
        )
    ) to true
}

fun purchaseAndEquipHabitat(
    habitat: MascotHabitat,
    mascot: MascotConfig,
    inventory: MascotInventory,
    rewards: StarRewardsState,
    nowMillis: Long = System.currentTimeMillis()
): Pair<Triple<MascotConfig, MascotInventory, StarRewardsState>, Boolean> {
    if (inventory.ownsHabitat(habitat)) {
        return Triple(mascot.copy(habitat = habitat), inventory, rewards) to true
    }
    val cost = habitatStarPrice(habitat)
    if (rewards.starBalance < cost) {
        return Triple(mascot, inventory, rewards) to false
    }
    val entry = StarHistoryEntry(
        id = "boutique_hab_${nowMillis}_${(100..999).random()}",
        title = "Habitat: ${habitat.title}",
        emoji = habitat.emoji,
        deltaStars = -cost,
        timestampMillis = nowMillis
    )
    return Triple(
        mascot.copy(habitat = habitat),
        inventory.copy(unlockedHabitats = inventory.unlockedHabitats + habitat.name),
        rewards.copy(
            starBalance = (rewards.starBalance - cost).coerceAtLeast(0),
            history = (listOf(entry) + rewards.history).take(40)
        )
    ) to true
}

fun purchaseAndEquipOutfit(
    outfit: MascotOutfit,
    mascot: MascotConfig,
    inventory: MascotInventory,
    rewards: StarRewardsState,
    nowMillis: Long = System.currentTimeMillis()
): Pair<Triple<MascotConfig, MascotInventory, StarRewardsState>, Boolean> {
    if (inventory.ownsOutfit(outfit)) {
        return Triple(mascot.copy(outfit = outfit), inventory, rewards) to true
    }
    val cost = outfit.starCost
    if (rewards.starBalance < cost) {
        return Triple(mascot, inventory, rewards) to false
    }
    val entry = StarHistoryEntry(
        id = "boutique_out_${nowMillis}_${(100..999).random()}",
        title = "Mascot Outfit: ${outfit.title}",
        emoji = outfit.emoji,
        deltaStars = -cost,
        timestampMillis = nowMillis
    )
    return Triple(
        mascot.copy(outfit = outfit),
        inventory.copy(unlockedOutfits = inventory.unlockedOutfits + outfit.name),
        rewards.copy(
            starBalance = (rewards.starBalance - cost).coerceAtLeast(0),
            history = (listOf(entry) + rewards.history).take(40)
        )
    ) to true
}

fun purchaseAndEquipPetPal(
    petPal: MascotPetPal,
    mascot: MascotConfig,
    inventory: MascotInventory,
    rewards: StarRewardsState,
    nowMillis: Long = System.currentTimeMillis()
): Pair<Triple<MascotConfig, MascotInventory, StarRewardsState>, Boolean> {
    if (inventory.ownsPetPal(petPal)) {
        return Triple(mascot.copy(petPal = petPal), inventory, rewards) to true
    }
    val cost = petPal.starCost
    if (rewards.starBalance < cost) {
        return Triple(mascot, inventory, rewards) to false
    }
    val entry = StarHistoryEntry(
        id = "boutique_pet_${nowMillis}_${(100..999).random()}",
        title = "Pet Pal: ${petPal.title}",
        emoji = petPal.emoji,
        deltaStars = -cost,
        timestampMillis = nowMillis
    )
    return Triple(
        mascot.copy(petPal = petPal),
        inventory.copy(unlockedPetPals = inventory.unlockedPetPals + petPal.name),
        rewards.copy(
            starBalance = (rewards.starBalance - cost).coerceAtLeast(0),
            history = (listOf(entry) + rewards.history).take(40)
        )
    ) to true
}

fun purchaseAndEquipRoomEffect(
    effect: MascotRoomEffect,
    mascot: MascotConfig,
    inventory: MascotInventory,
    rewards: StarRewardsState,
    nowMillis: Long = System.currentTimeMillis()
): Pair<Triple<MascotConfig, MascotInventory, StarRewardsState>, Boolean> {
    if (inventory.ownsRoomEffect(effect)) {
        return Triple(mascot.copy(roomEffect = effect), inventory, rewards) to true
    }
    val cost = effect.starCost
    if (rewards.starBalance < cost) {
        return Triple(mascot, inventory, rewards) to false
    }
    val entry = StarHistoryEntry(
        id = "boutique_fx_${nowMillis}_${(100..999).random()}",
        title = "Room Effect: ${effect.title}",
        emoji = effect.emoji,
        deltaStars = -cost,
        timestampMillis = nowMillis
    )
    return Triple(
        mascot.copy(roomEffect = effect),
        inventory.copy(unlockedRoomEffects = inventory.unlockedRoomEffects + effect.name),
        rewards.copy(
            starBalance = (rewards.starBalance - cost).coerceAtLeast(0),
            history = (listOf(entry) + rewards.history).take(40)
        )
    ) to true
}

// =====================================================================
// 4. Daily Quests & Bonus Challenges
// =====================================================================

enum class QuestType {
    WATER_GLASSES,
    ROUTINE_STEPS,
    MOVEMENT_OR_RESET,
    BEDTIME_PREP;

    companion object {
        fun fromRaw(raw: String?): QuestType =
            entries.firstOrNull { it.name == raw } ?: WATER_GLASSES
    }
}

data class DailyQuest(
    val id: String,
    val dateKey: String,
    val title: String,
    val emoji: String,
    val type: QuestType,
    val targetCount: Int,
    val currentCount: Int = 0,
    val rewardStars: Int = 15,
    val claimed: Boolean = false
) {
    val isCompleted: Boolean get() = currentCount >= targetCount
    val canClaim: Boolean get() = isCompleted && !claimed
}

fun generateDailyQuests(kidId: String, dateKey: String): List<DailyQuest> {
    val seed = (kidId.hashCode() * 31 + dateKey.hashCode()).let { if (it == Int.MIN_VALUE) 0 else kotlin.math.abs(it) }
    val waterQuest = if (seed % 2 == 0) {
        DailyQuest(
            id = "${dateKey}_water",
            dateKey = dateKey,
            title = "Hydration Hero: Drink 2 cups of water",
            emoji = "💧",
            type = QuestType.WATER_GLASSES,
            targetCount = 2,
            rewardStars = 15
        )
    } else {
        DailyQuest(
            id = "${dateKey}_water",
            dateKey = dateKey,
            title = "Splash Squad: Drink 3 cups of water",
            emoji = "🚰",
            type = QuestType.WATER_GLASSES,
            targetCount = 3,
            rewardStars = 20
        )
    }

    val routineQuest = DailyQuest(
        id = "${dateKey}_routines",
        dateKey = dateKey,
        title = "Routine Champion: Finish 2 daily habits",
        emoji = "✅",
        type = QuestType.ROUTINE_STEPS,
        targetCount = 2,
        rewardStars = 15
    )

    val thirdQuest = if (seed % 3 == 0) {
        DailyQuest(
            id = "${dateKey}_bedtime",
            dateKey = dateKey,
            title = "Cozy Prep: Check off 2 bedtime items",
            emoji = "🌙",
            type = QuestType.BEDTIME_PREP,
            targetCount = 2,
            rewardStars = 15
        )
    } else {
        DailyQuest(
            id = "${dateKey}_move",
            dateKey = dateKey,
            title = "Active Spark: Log 1 stretch or screen break",
            emoji = "🏃",
            type = QuestType.MOVEMENT_OR_RESET,
            targetCount = 1,
            rewardStars = 20
        )
    }

    return listOf(waterQuest, routineQuest, thirdQuest)
}

fun syncDailyQuestsProgress(
    quests: List<DailyQuest>,
    todayLog: DailyHabitLog,
    routinesDoneToday: Int,
    screenResetsToday: Int
): List<DailyQuest> = quests.map { q ->
    val liveCount = when (q.type) {
        QuestType.WATER_GLASSES -> todayLog.waterCompletedCount.toInt()
        QuestType.ROUTINE_STEPS -> routinesDoneToday
        QuestType.MOVEMENT_OR_RESET -> todayLog.movementCount.toInt() + screenResetsToday
        QuestType.BEDTIME_PREP -> todayLog.sleepChecklistIds.size
    }
    q.copy(currentCount = maxOf(q.currentCount, liveCount).coerceAtLeast(0))
}

fun claimDailyQuestReward(
    quests: List<DailyQuest>,
    questId: String,
    rewards: StarRewardsState,
    nowMillis: Long = System.currentTimeMillis()
): Triple<List<DailyQuest>, StarRewardsState, Boolean> {
    val target = quests.firstOrNull { it.id == questId } ?: return Triple(quests, rewards, false)
    if (!target.canClaim) return Triple(quests, rewards, false)
    val updatedQuests = quests.map { if (it.id == questId) it.copy(claimed = true) else it }
    val updatedRewards = applyStarEarn(
        state = rewards,
        title = "Quest: ${target.title}",
        emoji = target.emoji,
        stars = target.rewardStars,
        nowMillis = nowMillis
    )
    return Triple(updatedQuests, updatedRewards, true)
}

// =====================================================================
// 5. Morning Summary & Dream Check-In
// =====================================================================

enum class MorningMood(val emoji: String, val label: String) {
    ENERGIZED("😄", "Energized"),
    COZY("😊", "Cozy"),
    SLEEPY("😴", "Sleepy"),
    EXCITED("🤩", "Excited");

    companion object {
        fun fromRaw(raw: String?): MorningMood =
            entries.firstOrNull { it.name == raw } ?: ENERGIZED
    }
}

data class DreamCheckInEntry(
    val id: String,
    val dateKey: String,
    val mood: MorningMood,
    val note: String,
    val timestampMillis: Long
)

data class MorningSummaryState(
    val dateKey: String = "",
    val sleepHoursLabel: String = "9h",
    val sleepStarsEarnedToday: Int = 0,
    val dismissed: Boolean = false,
    val checkInDone: Boolean = false
)

// =====================================================================
// 6. Multi-Kid Family Profiles
// =====================================================================

const val DEFAULT_KID_ID = "kid_primary"

data class FamilyKidProfile(
    val id: String,
    val name: String,
    val avatarEmoji: String = "🌿",
    val createdAtMillis: Long = 0L
)

data class FamilyRegistry(
    val activeKidId: String = DEFAULT_KID_ID,
    val kids: List<FamilyKidProfile> = listOf(
        FamilyKidProfile(id = DEFAULT_KID_ID, name = "Buddy", avatarEmoji = "🌿", createdAtMillis = 0L)
    )
)

data class FamilyLeaderboardEntry(
    val kidId: String,
    val name: String,
    val avatarEmoji: String,
    val weeklyStars: Int,
    val totalStars: Int,
    val currentStreakDays: Int,
    val waterToday: Int,
    val isCurrentKid: Boolean
)

// =====================================================================
// 7. Habit Lockdown & Guardian Email Passcode
// =====================================================================

const val DEFAULT_MISSED_LOCKDOWN_THRESHOLD = 2

enum class AutoDigestFrequency(val label: String, val intervalMillis: Long) {
    OFF("Off", Long.MAX_VALUE),
    DAILY("Daily", 20L * 3_600_000L),
    WEEKLY("Weekly", 6L * 86_400_000L);

    companion object {
        fun fromRaw(raw: String?): AutoDigestFrequency =
            entries.firstOrNull { it.name == raw } ?: WEEKLY
    }
}

fun isAutoDigestDue(
    frequency: AutoDigestFrequency,
    lastDigestSentMillis: Long,
    nowMillis: Long = System.currentTimeMillis()
): Boolean {
    if (frequency == AutoDigestFrequency.OFF) return false
    if (lastDigestSentMillis <= 0L) return true
    return (nowMillis - lastDigestSentMillis).coerceAtLeast(0L) >= frequency.intervalMillis
}

data class HabitLockdownConfig(
    val enabled: Boolean = true,
    val missedThreshold: Int = DEFAULT_MISSED_LOCKDOWN_THRESHOLD,
    val guardianEmail: String = DEFAULT_PARENT_GUARDIAN_EMAIL,
    val gmailConnected: Boolean = false,
    val autoDigestFrequency: AutoDigestFrequency = AutoDigestFrequency.WEEKLY,
    val lastDigestSentMillis: Long = 0L,
    val lastDigestStatus: String = ""
) {
    val clampedThreshold: Int get() = missedThreshold.coerceIn(1, 5)
}

data class HabitLockdownState(
    val dateKey: String = "",
    val missedCountToday: Int = 0,
    val isLocked: Boolean = false,
    val lockReason: String = "",
    val passcodeHash: String = "",
    val lastEmailSentTo: String = "",
    val lastEmailStatus: String = "",
    val lockedAtMillis: Long = 0L,
    val lastCodeSentMillis: Long = 0L
)

fun sha256Hex(raw: String): String {
    val bytes = java.security.MessageDigest.getInstance("SHA-256").digest(raw.toByteArray())
    return bytes.joinToString("") { "%02x".format(it) }
}

fun generateSixDigitLockdownCode(): String {
    val code = 100000 + java.security.SecureRandom().nextInt(900000)
    return code.toString()
}

fun isValidEmailFormat(email: String): Boolean {
    val trimmed = email.trim()
    return trimmed.contains('@') &&
        trimmed.indexOf('@') > 0 &&
        trimmed.substringAfter('@').contains('.') &&
        !trimmed.contains(' ') &&
        trimmed.length in 5..120
}

fun evaluateMissedCheckInLockdown(
    config: HabitLockdownConfig,
    current: HabitLockdownState,
    todayKey: String,
    reason: String,
    nowMillis: Long = System.currentTimeMillis(),
    generatedCode: String = generateSixDigitLockdownCode()
): Pair<HabitLockdownState, String?> {
    val normalized = if (current.dateKey == todayKey) {
        current
    } else {
        HabitLockdownState(dateKey = todayKey)
    }
    val nextMissed = normalized.missedCountToday + 1
    if (!config.enabled) {
        return normalized.copy(missedCountToday = nextMissed) to null
    }
    val shouldLock = nextMissed >= config.clampedThreshold
    return if (shouldLock && !normalized.isLocked) {
        normalized.copy(
            dateKey = todayKey,
            missedCountToday = nextMissed,
            isLocked = true,
            lockReason = reason.ifBlank { "Missed $nextMissed healthy check-ins today" },
            passcodeHash = sha256Hex(generatedCode),
            lockedAtMillis = nowMillis,
            lastEmailStatus = if (isValidEmailFormat(config.guardianEmail)) {
                "Preparing passcode email to ${config.guardianEmail.trim()}..."
            } else {
                "No guardian email set — use Parent 4-Digit PIN to unlock"
            }
        ) to generatedCode
    } else {
        normalized.copy(
            dateKey = todayKey,
            missedCountToday = nextMissed
        ) to null
    }
}

fun verifyLockdownPasscode(enteredCode: String, state: HabitLockdownState): Boolean {
    val trimmed = enteredCode.trim()
    if (trimmed.length != 6 || trimmed.any { !it.isDigit() }) return false
    if (state.passcodeHash.isBlank()) return false
    return sha256Hex(trimmed) == state.passcodeHash
}

// =====================================================================
// 8. Interactive Mascot Care, Weekly Sticker Calendar & Trophy Claims
// =====================================================================

const val DAILY_FREE_TREAT_TOKENS = 2
const val BOND_XP_PER_LEVEL = 15
const val MAX_BOND_LEVEL = 10
const val BOND_LEVEL_UP_BONUS_STARS = 10

enum class MascotTreat(
    val title: String,
    val emoji: String,
    val starCost: Int,
    val bondXp: Int,
    val reactionLine: String
) {
    DEWDROP_BERRY("Dewdrop Berry", "🫐", 5, 4, "Juicy & refreshing! {mascot} did a happy wiggle! 🫐✨"),
    CRISP_APPLE("Crisp Apple", "🍎", 6, 5, "Crunch-crunch! {mascot} feels super energized! 🍎💪"),
    PET_BISCUIT("Pet Pal Biscuit", "🦴", 8, 6, "Yum! {mascot} & your pet pal shared happy hearts! 🐾💕"),
    COZY_COCOA("Moonlight Cocoa", "☕", 10, 8, "So warm and cozy! Best snack ever, {child}! ☕🌟");

    companion object {
        fun fromRaw(raw: String?): MascotTreat =
            entries.firstOrNull { it.name == raw } ?: DEWDROP_BERRY
    }
}

data class MascotBondState(
    val bondXp: Int = 0,
    val freeTreatTokensRemaining: Int = DAILY_FREE_TREAT_TOKENS,
    val lastTokenRefreshDateKey: String = "",
    val totalPets: Int = 0,
    val totalTreatsFed: Int = 0,
    val storiesReadCount: Int = 0,
    val claimedTrophyIds: Set<String> = emptySet(),
    val lastReactionText: String = "",
    val lastInteractionAtMillis: Long = 0L
) {
    val bondLevel: Int
        get() = (1 + (bondXp.coerceAtLeast(0) / BOND_XP_PER_LEVEL)).coerceIn(1, MAX_BOND_LEVEL)

    val xpIntoLevel: Int
        get() = if (bondLevel >= MAX_BOND_LEVEL) BOND_XP_PER_LEVEL else bondXp.coerceAtLeast(0) % BOND_XP_PER_LEVEL

    val xpPerLevel: Int
        get() = BOND_XP_PER_LEVEL

    val bondTitle: String
        get() = when {
            bondLevel >= 9 -> "Cozy Soulmates 💖"
            bondLevel >= 6 -> "Super Besties 🌟"
            bondLevel >= 3 -> "Happy Sidekicks 🐾"
            else -> "Sprouting Pals 🌱"
        }
}

fun refreshDailyTreatTokensIfNeeded(state: MascotBondState, todayKey: String): MascotBondState {
    if (state.lastTokenRefreshDateKey == todayKey) return state
    return state.copy(
        freeTreatTokensRemaining = maxOf(state.freeTreatTokensRemaining, DAILY_FREE_TREAT_TOKENS),
        lastTokenRefreshDateKey = todayKey
    )
}

fun applyMascotPet(
    state: MascotBondState,
    mascotName: String,
    childName: String,
    petPal: MascotPetPal = MascotPetPal.NONE,
    todayKey: String = "",
    nowMillis: Long = System.currentTimeMillis(),
    isRubGesture: Boolean = false
): Pair<MascotBondState, Int> {
    val refreshed = if (todayKey.isNotBlank()) refreshDailyTreatTokensIfNeeded(state, todayKey) else state
    val cleanMascot = mascotName.trim().ifBlank { "Sprout" }
    val cleanChild = childName.trim().ifBlank { "Buddy" }
    val prevLevel = refreshed.bondLevel
    val petNote = if (petPal != MascotPetPal.NONE) {
        " and ${petPal.title} ${petPal.emoji}"
    } else {
        ""
    }
    val reactionPool = if (isRubGesture) {
        listOf(
            "Purr-fect cozy rubs, $cleanChild! $cleanMascot$petNote melted into happy squishies! 🥰💕",
            "Warm scritches! $cleanMascot$petNote is glowing with friendship hearts! ✨💖",
            "Ahhh, best belly rubs ever, $cleanChild! $cleanMascot$petNote feels super safe! 🐾💛",
            "So soft & cozy! $cleanMascot$petNote wiggled with pure joy! 🌟💕"
        )
    } else {
        listOf(
            "Hehe! That tickles, $cleanChild! $cleanMascot$petNote loves quick tap bounces! 💕",
            "$cleanMascot$petNote did a springy boing-boing hop for $cleanChild! 🌟",
            "Boop! Cozy friendship hearts popping everywhere! ✨💖",
            "Yay $cleanChild! $cleanMascot$petNote loves your cheerful high-fives! 🐾💛"
        )
    }
    val xpGain = if (isRubGesture) 3 else 2
    val reaction = reactionPool[(refreshed.totalPets) % reactionPool.size]
    val nextXp = refreshed.bondXp + xpGain
    val nextState = refreshed.copy(
        bondXp = nextXp,
        totalPets = refreshed.totalPets + 1,
        lastReactionText = reaction,
        lastInteractionAtMillis = nowMillis
    )
    val levelsGained = (nextState.bondLevel - prevLevel).coerceAtLeast(0)
    return nextState to (levelsGained * BOND_LEVEL_UP_BONUS_STARS)
}

fun applyMascotTreat(
    treat: MascotTreat,
    state: MascotBondState,
    rewards: StarRewardsState,
    mascotName: String,
    childName: String,
    todayKey: String,
    nowMillis: Long = System.currentTimeMillis()
): Pair<Triple<MascotBondState, StarRewardsState, Int>, Boolean> {
    val refreshed = refreshDailyTreatTokensIfNeeded(state, todayKey)
    val usedFreeToken = refreshed.freeTreatTokensRemaining > 0
    if (!usedFreeToken && rewards.starBalance < treat.starCost) {
        return Triple(refreshed, rewards, 0) to false
    }

    val prevLevel = refreshed.bondLevel
    val cleanMascot = mascotName.trim().ifBlank { "Sprout" }
    val cleanChild = childName.trim().ifBlank { "Buddy" }
    val reaction = treat.reactionLine
        .replace("{mascot}", cleanMascot)
        .replace("{child}", cleanChild)

    val updatedRewards = if (usedFreeToken) {
        rewards
    } else {
        val entry = StarHistoryEntry(
            id = "treat_${nowMillis}_${(100..999).random()}",
            title = "Mascot Treat: ${treat.title}",
            emoji = treat.emoji,
            deltaStars = -treat.starCost,
            timestampMillis = nowMillis
        )
        rewards.copy(
            starBalance = (rewards.starBalance - treat.starCost).coerceAtLeast(0),
            history = (listOf(entry) + rewards.history).take(40)
        )
    }

    val nextState = refreshed.copy(
        bondXp = refreshed.bondXp + treat.bondXp,
        freeTreatTokensRemaining = if (usedFreeToken) (refreshed.freeTreatTokensRemaining - 1).coerceAtLeast(0) else refreshed.freeTreatTokensRemaining,
        totalTreatsFed = refreshed.totalTreatsFed + 1,
        lastReactionText = reaction,
        lastInteractionAtMillis = nowMillis
    )
    val levelsGained = (nextState.bondLevel - prevLevel).coerceAtLeast(0)
    return Triple(nextState, updatedRewards, levelsGained * BOND_LEVEL_UP_BONUS_STARS) to true
}

data class WeeklyStickerDay(
    val dateKey: String,
    val dayShortLabel: String,
    val isToday: Boolean,
    val waterCount: Int,
    val movementCount: Int,
    val morningDone: Boolean,
    val bedtimeDone: Boolean,
    val stickers: List<String>,
    val cozyScore: Int
) {
    val isFullCozyDay: Boolean get() = cozyScore >= 4
}

fun buildWeeklyStickerDays(
    logs: List<DailyHabitLog>,
    todayMillis: Long = System.currentTimeMillis()
): List<WeeklyStickerDay> {
    val keyFmt = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
    val dayFmt = java.text.SimpleDateFormat("EEE", java.util.Locale.US)
    val logMap = logs.associateBy { it.dateKey }
    val todayKey = keyFmt.format(java.util.Date(todayMillis))

    return (6 downTo 0).map { daysAgo ->
        val cal = java.util.Calendar.getInstance().apply {
            timeInMillis = todayMillis
            add(java.util.Calendar.DAY_OF_YEAR, -daysAgo)
        }
        val key = keyFmt.format(cal.time)
        val label = dayFmt.format(cal.time)
        val log = logMap[key]
        val water = (log?.waterCompletedCount ?: 0L).toInt().coerceAtLeast(0)
        val move = (log?.movementCount ?: 0L).toInt().coerceAtLeast(0)
        val morning = log?.morningRoutineDone == true
        val bedtime = log?.bedtimeRoutineDone == true
        val stickers = buildList {
            if (water > 0) add("💧")
            if (morning) add("☀️")
            if (move > 0) add("🏃")
            if (bedtime) add("🌙")
        }
        val score = stickers.size
        val displayStickers = if (score >= 4) stickers + "🌟" else stickers
        WeeklyStickerDay(
            dateKey = key,
            dayShortLabel = label,
            isToday = key == todayKey,
            waterCount = water,
            movementCount = move,
            morningDone = morning,
            bedtimeDone = bedtime,
            stickers = displayStickers,
            cozyScore = score
        )
    }
}

// =====================================================================
// 9. Cozy Room Decorator Game (Offline Starter + Online Firestore Sync)
// =====================================================================

enum class RoomFurnitureCategory(val label: String, val emoji: String) {
    SEATING("Seating", "🛋️"),
    LIGHTING("Lights", "💡"),
    PLANTS("Plants", "🪴"),
    WALL_ART("Wall & Windows", "🪟"),
    COZY_EXTRAS("Cozy Toys", "🧸");

    companion object {
        fun fromRaw(raw: String?): RoomFurnitureCategory =
            entries.firstOrNull { it.name == raw } ?: COZY_EXTRAS
    }
}

data class RoomFurnitureItem(
    val id: String = "",
    val title: String = "Cozy Item",
    val emoji: String = "🛋️",
    val category: RoomFurnitureCategory = RoomFurnitureCategory.COZY_EXTRAS,
    val starCost: Int = 15,
    val tagline: String = "Makes your buddy's room extra cozy!",
    val accentHex: Long = 0xFFFFE0B2,
    val isOfflineStarter: Boolean = true,
    val recommendedXFraction: Float = 0.24f,
    val recommendedYFraction: Float = 0.72f
)

data class PlacedRoomItem(
    val instanceId: String = "",
    val itemId: String = "",
    val xFraction: Float = 0.5f,
    val yFraction: Float = 0.7f,
    val zOrder: Int = 1,
    val flipped: Boolean = false
) {
    fun clamped(): PlacedRoomItem = copy(
        xFraction = xFraction.coerceIn(0.08f, 0.92f),
        yFraction = yFraction.coerceIn(0.14f, 0.88f),
        zOrder = zOrder.coerceIn(0, 100)
    )
}

const val DEFAULT_STARTER_RUG_ID = "starter_cozy_rug"

enum class RoomViewMode(val label: String, val emoji: String) {
    VIEW_2D("2D Cozy", "📐"),
    VIEW_3D("3D Diorama", "🧊");

    companion object {
        fun fromRaw(raw: String?): RoomViewMode =
            entries.firstOrNull { it.name == raw } ?: VIEW_3D
    }
}

data class CozyRoomState(
    val ownedItemIds: Set<String> = setOf(DEFAULT_STARTER_RUG_ID),
    val placedItems: List<PlacedRoomItem> = listOf(
        PlacedRoomItem(
            instanceId = "placed_starter_rug",
            itemId = DEFAULT_STARTER_RUG_ID,
            xFraction = 0.50f,
            yFraction = 0.80f,
            zOrder = 0,
            flipped = false
        )
    ),
    val wallpaperId: String = "CREAM_PASTEL",
    val viewMode: RoomViewMode = RoomViewMode.VIEW_3D,
    val lastSyncedAtMillis: Long = 0L
) {
    fun owns(itemId: String): Boolean = itemId in ownedItemIds || itemId == DEFAULT_STARTER_RUG_ID
    fun isPlaced(itemId: String): Boolean = placedItems.any { it.itemId == itemId }
}

val offlineStarterRoomCatalog: List<RoomFurnitureItem> = listOf(
    RoomFurnitureItem(
        id = DEFAULT_STARTER_RUG_ID,
        title = "Pastel Heart Rug",
        emoji = "🧶",
        category = RoomFurnitureCategory.SEATING,
        starCost = 0,
        tagline = "Soft woven starter rug — free for every cozy room!",
        accentHex = 0xFFFFD8CC,
        isOfflineStarter = true,
        recommendedXFraction = 0.50f,
        recommendedYFraction = 0.80f
    ),
    RoomFurnitureItem(
        id = "starter_beanbag",
        title = "Cloud Beanbag",
        emoji = "🛋️",
        category = RoomFurnitureCategory.SEATING,
        starCost = 15,
        tagline = "Fluffy marshmallow chair for reading & naps",
        accentHex = 0xFFD9ECFF,
        isOfflineStarter = true,
        recommendedXFraction = 0.20f,
        recommendedYFraction = 0.74f
    ),
    RoomFurnitureItem(
        id = "starter_potted_sprout",
        title = "Sunny Fern Pot",
        emoji = "🪴",
        category = RoomFurnitureCategory.PLANTS,
        starCost = 12,
        tagline = "Cheerful leafy buddy plant for fresh air",
        accentHex = 0xFFD4F5DD,
        isOfflineStarter = true,
        recommendedXFraction = 0.82f,
        recommendedYFraction = 0.72f
    ),
    RoomFurnitureItem(
        id = "starter_paper_lantern",
        title = "Paper Glow Lamp",
        emoji = "🏮",
        category = RoomFurnitureCategory.LIGHTING,
        starCost = 15,
        tagline = "Warm honey-amber glow for cozy evenings",
        accentHex = 0xFFFFEAC2,
        isOfflineStarter = true,
        recommendedXFraction = 0.80f,
        recommendedYFraction = 0.24f
    ),
    RoomFurnitureItem(
        id = "starter_rainbow_window",
        title = "Sunny Window",
        emoji = "🪟",
        category = RoomFurnitureCategory.WALL_ART,
        starCost = 18,
        tagline = "Bright view of clouds & blue skies",
        accentHex = 0xFFCBEFFF,
        isOfflineStarter = true,
        recommendedXFraction = 0.24f,
        recommendedYFraction = 0.24f
    ),
    RoomFurnitureItem(
        id = "starter_teddy_plush",
        title = "Cuddle Bear Plush",
        emoji = "🧸",
        category = RoomFurnitureCategory.COZY_EXTRAS,
        starCost = 14,
        tagline = "Extra-huggable plushie friend",
        accentHex = 0xFFFFE0E8,
        isOfflineStarter = true,
        recommendedXFraction = 0.26f,
        recommendedYFraction = 0.80f
    ),
    RoomFurnitureItem(
        id = "starter_storybook_stack",
        title = "Storybook Stack",
        emoji = "📚",
        category = RoomFurnitureCategory.COZY_EXTRAS,
        starCost = 16,
        tagline = "Tower of bedtime adventures & sticker books",
        accentHex = 0xFFE8DDFF,
        isOfflineStarter = true,
        recommendedXFraction = 0.76f,
        recommendedYFraction = 0.80f
    ),
    RoomFurnitureItem(
        id = "starter_pet_pillow",
        title = "Pet Nap Cushion",
        emoji = "🛏️",
        category = RoomFurnitureCategory.SEATING,
        starCost = 10,
        tagline = "Comfy floor pillow for tiny pet pals",
        accentHex = 0xFFFFF1C9,
        isOfflineStarter = true,
        recommendedXFraction = 0.74f,
        recommendedYFraction = 0.76f
    )
)

val onlineCloudRoomCatalogDefaults: List<RoomFurnitureItem> = listOf(
    RoomFurnitureItem(
        id = "cloud_starry_canopy",
        title = "Starry Dream Tent",
        emoji = "⛺",
        category = RoomFurnitureCategory.SEATING,
        starCost = 30,
        tagline = "Cloud-exclusive cozy reading fort with tiny stars",
        accentHex = 0xFFDDD4FF,
        isOfflineStarter = false,
        recommendedXFraction = 0.20f,
        recommendedYFraction = 0.64f
    ),
    RoomFurnitureItem(
        id = "cloud_fairy_lights",
        title = "Twinkle Fairy Lights",
        emoji = "✨",
        category = RoomFurnitureCategory.LIGHTING,
        starCost = 22,
        tagline = "Sparkling garland synced from the Cloud Shop",
        accentHex = 0xFFFFF4B8,
        isOfflineStarter = false,
        recommendedXFraction = 0.50f,
        recommendedYFraction = 0.16f
    ),
    RoomFurnitureItem(
        id = "cloud_aquarium_bowl",
        title = "Bubble Fish Bowl",
        emoji = "🐠",
        category = RoomFurnitureCategory.COZY_EXTRAS,
        starCost = 28,
        tagline = "Playful pastel tank with tiny bubble friends",
        accentHex = 0xFFC5F2FF,
        isOfflineStarter = false,
        recommendedXFraction = 0.82f,
        recommendedYFraction = 0.56f
    ),
    RoomFurnitureItem(
        id = "cloud_blossom_bonsai",
        title = "Blossom Bonsai",
        emoji = "🌸",
        category = RoomFurnitureCategory.PLANTS,
        starCost = 25,
        tagline = "Pink cherry-blossom mini tree in a ceramic pot",
        accentHex = 0xFFFFDCE8,
        isOfflineStarter = false,
        recommendedXFraction = 0.16f,
        recommendedYFraction = 0.54f
    ),
    RoomFurnitureItem(
        id = "cloud_cozy_fireplace",
        title = "Warm Hearth Stove",
        emoji = "🪵",
        category = RoomFurnitureCategory.LIGHTING,
        starCost = 35,
        tagline = "Gentle glowing hearth for rainy story nights",
        accentHex = 0xFFFFD8BF,
        isOfflineStarter = false,
        recommendedXFraction = 0.82f,
        recommendedYFraction = 0.68f
    ),
    RoomFurnitureItem(
        id = "cloud_music_gramophone",
        title = "Lullaby Music Box",
        emoji = "🎵",
        category = RoomFurnitureCategory.WALL_ART,
        starCost = 24,
        tagline = "Plays dreamy notes beside your mascot's shelf",
        accentHex = 0xFFD9F7E8,
        isOfflineStarter = false,
        recommendedXFraction = 0.78f,
        recommendedYFraction = 0.28f
    )
)

fun mergeCozyRoomCatalog(
    isOnline: Boolean,
    cachedOnlineItems: List<RoomFurnitureItem>,
    ownedItemIds: Set<String>
): List<RoomFurnitureItem> {
    val onlinePool = if (cachedOnlineItems.isNotEmpty()) cachedOnlineItems else onlineCloudRoomCatalogDefaults
    val visibleOnline = if (isOnline) {
        onlinePool
    } else {
        onlinePool.filter { it.id in ownedItemIds || it in cachedOnlineItems }
    }
    return (offlineStarterRoomCatalog + visibleOnline).distinctBy { it.id }
}

fun buyOrPlaceRoomFurniture(
    item: RoomFurnitureItem,
    roomState: CozyRoomState,
    rewards: StarRewardsState,
    nowMillis: Long = System.currentTimeMillis()
): Pair<Pair<CozyRoomState, StarRewardsState>, Boolean> {
    val alreadyOwned = roomState.owns(item.id)
    val updatedRewards = if (alreadyOwned) {
        rewards
    } else {
        if (rewards.starBalance < item.starCost) {
            return (roomState to rewards) to false
        }
        val entry = StarHistoryEntry(
            id = "room_${item.id}_$nowMillis",
            title = "Cozy Room: ${item.title}",
            emoji = item.emoji,
            deltaStars = -item.starCost,
            timestampMillis = nowMillis
        )
        rewards.copy(
            starBalance = (rewards.starBalance - item.starCost).coerceAtLeast(0),
            history = (listOf(entry) + rewards.history).take(40)
        )
    }

    val nextOwned = roomState.ownedItemIds + item.id
    val nextPlaced = if (roomState.isPlaced(item.id)) {
        roomState.placedItems
    } else {
        val nextZ = (roomState.placedItems.maxOfOrNull { it.zOrder } ?: 0) + 1
        val newPlacement = PlacedRoomItem(
            instanceId = "placed_${item.id}_$nowMillis",
            itemId = item.id,
            xFraction = item.recommendedXFraction,
            yFraction = item.recommendedYFraction,
            zOrder = nextZ,
            flipped = false
        ).clamped()
        (roomState.placedItems + newPlacement).take(28)
    }

    return (roomState.copy(ownedItemIds = nextOwned, placedItems = nextPlaced) to updatedRewards) to true
}

fun movePlacedRoomFurniture(
    roomState: CozyRoomState,
    instanceId: String,
    xFraction: Float,
    yFraction: Float
): CozyRoomState {
    val updated = roomState.placedItems.map { item ->
        if (item.instanceId == instanceId) {
            item.copy(xFraction = xFraction, yFraction = yFraction).clamped()
        } else {
            item
        }
    }
    return roomState.copy(placedItems = updated)
}

fun bringPlacedFurnitureToFront(roomState: CozyRoomState, instanceId: String): CozyRoomState {
    val maxZ = roomState.placedItems.maxOfOrNull { it.zOrder } ?: 0
    val updated = roomState.placedItems.map { item ->
        if (item.instanceId == instanceId) item.copy(zOrder = (maxZ + 1).coerceAtMost(100)) else item
    }
    return roomState.copy(placedItems = updated)
}

fun togglePlacedFurnitureFlip(roomState: CozyRoomState, instanceId: String): CozyRoomState {
    val updated = roomState.placedItems.map { item ->
        if (item.instanceId == instanceId) item.copy(flipped = !item.flipped) else item
    }
    return roomState.copy(placedItems = updated)
}

fun stowPlacedFurniture(roomState: CozyRoomState, instanceId: String): CozyRoomState {
    return roomState.copy(
        placedItems = roomState.placedItems.filterNot { it.instanceId == instanceId }
    )
}

// =====================================================================
// 10. Balanced Anti-Cheat Engine (Monotonic Clock + Cooldown + Daily Cap)
// =====================================================================

const val QUICK_WATER_COOLDOWN_MS = 20L * 60_000L
const val QUICK_MOVE_COOLDOWN_MS = 20L * 60_000L
const val MAX_DAILY_QUICK_CLAIMS_PER_HABIT = 8
const val HABIT_CLOCK_TAMPER_COOLDOWN_MS = 10L * 60_000L

enum class QuickHabitKind(val label: String, val emoji: String, val cooldownMs: Long) {
    WATER("Quick Sip", "💧", QUICK_WATER_COOLDOWN_MS),
    MOVEMENT("Move Break", "🏃", QUICK_MOVE_COOLDOWN_MS)
}

data class HabitIntegrityState(
    val lastDateKey: String = "",
    val lastWallMillis: Long = 0L,
    val lastElapsedMs: Long = 0L,
    val clockTamperPauseUntilElapsedMs: Long = 0L,
    val clockTamperReason: String = "",
    val quickWaterLastElapsedMs: Long = -QUICK_WATER_COOLDOWN_MS,
    val quickWaterTodayCount: Int = 0,
    val quickMoveLastElapsedMs: Long = -QUICK_MOVE_COOLDOWN_MS,
    val quickMoveTodayCount: Int = 0
)

data class HabitClockIntegrityEval(
    val tamperDetectedNow: Boolean,
    val isPaused: Boolean,
    val remainingPauseMillis: Long,
    val reason: String,
    val updatedState: HabitIntegrityState
)

data class QuickHabitClaimResult(
    val allowed: Boolean,
    val cooldownRemainingMillis: Long,
    val dailyCapReached: Boolean,
    val clockTamperDetected: Boolean,
    val reason: String,
    val updatedState: HabitIntegrityState
)

private fun normalizeIntegrityDay(
    state: HabitIntegrityState,
    todayKey: String,
    nowElapsedMs: Long
): HabitIntegrityState {
    val resetReboots = if (nowElapsedMs < state.lastElapsedMs) {
        state.copy(
            clockTamperPauseUntilElapsedMs = 0L,
            quickWaterLastElapsedMs = -QUICK_WATER_COOLDOWN_MS,
            quickMoveLastElapsedMs = -QUICK_MOVE_COOLDOWN_MS
        )
    } else {
        state
    }
    return if (resetReboots.lastDateKey != todayKey) {
        resetReboots.copy(
            lastDateKey = todayKey,
            quickWaterTodayCount = 0,
            quickMoveTodayCount = 0
        )
    } else {
        resetReboots
    }
}

fun evaluateHabitClockIntegrity(
    state: HabitIntegrityState,
    nowWallMillis: Long,
    nowElapsedMs: Long,
    isAutoTimeEnabled: Boolean,
    todayKey: String
): HabitClockIntegrityEval {
    val dayNorm = normalizeIntegrityDay(state, todayKey, nowElapsedMs)
    var tamperDetectedNow = false
    var reason = ""

    if (state.lastWallMillis > 0L) {
        if (nowElapsedMs >= state.lastElapsedMs) {
            val wallDelta = nowWallMillis - state.lastWallMillis
            val elapsedDelta = nowElapsedMs - state.lastElapsedMs
            val driftMs = kotlin.math.abs(wallDelta - elapsedDelta)
            val toleranceMs = if (isAutoTimeEnabled) 15L * 60_000L else 120_000L
            if (driftMs > toleranceMs) {
                tamperDetectedNow = true
                reason = "Phone clock jumped unexpectedly while tracking habits. Pausing star rewards for 10 min."
            }
        } else if (nowWallMillis + 120_000L < state.lastWallMillis) {
            tamperDetectedNow = true
            reason = "Phone clock moved backward after restart. Pausing quick rewards for 10 min."
        }
    }

    val nextPauseUntil = if (tamperDetectedNow) {
        nowElapsedMs + HABIT_CLOCK_TAMPER_COOLDOWN_MS
    } else {
        dayNorm.clockTamperPauseUntilElapsedMs
    }
    val remainingPause = (nextPauseUntil - nowElapsedMs).coerceAtLeast(0L)
    val isPaused = remainingPause > 0L
    val activeReason = when {
        tamperDetectedNow -> reason
        isPaused && dayNorm.clockTamperReason.isNotBlank() -> dayNorm.clockTamperReason
        isPaused -> "Quick habit rewards paused briefly after a clock jump."
        else -> ""
    }

    val updated = dayNorm.copy(
        lastWallMillis = nowWallMillis,
        lastElapsedMs = nowElapsedMs,
        clockTamperPauseUntilElapsedMs = if (isPaused) nextPauseUntil else 0L,
        clockTamperReason = activeReason
    )

    return HabitClockIntegrityEval(
        tamperDetectedNow = tamperDetectedNow,
        isPaused = isPaused,
        remainingPauseMillis = remainingPause,
        reason = activeReason,
        updatedState = updated
    )
}

fun remainingQuickCooldownMillis(
    state: HabitIntegrityState,
    kind: QuickHabitKind,
    nowElapsedMs: Long,
    todayKey: String
): Long {
    val norm = normalizeIntegrityDay(state, todayKey, nowElapsedMs)
    val tamperPause = (norm.clockTamperPauseUntilElapsedMs - nowElapsedMs).coerceAtLeast(0L)
    val lastClaim = when (kind) {
        QuickHabitKind.WATER -> norm.quickWaterLastElapsedMs
        QuickHabitKind.MOVEMENT -> norm.quickMoveLastElapsedMs
    }
    val habitCooldown = if (lastClaim >= 0L) {
        (lastClaim + kind.cooldownMs - nowElapsedMs).coerceAtLeast(0L)
    } else {
        0L
    }
    return maxOf(tamperPause, habitCooldown)
}

fun formatShortCooldown(millis: Long): String {
    val totalSecs = ((millis + 999L) / 1000L).coerceAtLeast(0L)
    val mins = totalSecs / 60L
    val secs = totalSecs % 60L
    return if (mins > 0L) "${mins}m" else "${secs}s"
}

fun evaluateQuickHabitClaim(
    state: HabitIntegrityState,
    kind: QuickHabitKind,
    nowWallMillis: Long,
    nowElapsedMs: Long,
    isAutoTimeEnabled: Boolean,
    todayKey: String
): QuickHabitClaimResult {
    val integrity = evaluateHabitClockIntegrity(
        state = state,
        nowWallMillis = nowWallMillis,
        nowElapsedMs = nowElapsedMs,
        isAutoTimeEnabled = isAutoTimeEnabled,
        todayKey = todayKey
    )
    val checked = integrity.updatedState
    if (integrity.isPaused) {
        return QuickHabitClaimResult(
            allowed = false,
            cooldownRemainingMillis = integrity.remainingPauseMillis,
            dailyCapReached = false,
            clockTamperDetected = integrity.tamperDetectedNow,
            reason = integrity.reason,
            updatedState = checked
        )
    }

    val currentCount = when (kind) {
        QuickHabitKind.WATER -> checked.quickWaterTodayCount
        QuickHabitKind.MOVEMENT -> checked.quickMoveTodayCount
    }
    if (currentCount >= MAX_DAILY_QUICK_CLAIMS_PER_HABIT) {
        return QuickHabitClaimResult(
            allowed = false,
            cooldownRemainingMillis = 0L,
            dailyCapReached = true,
            clockTamperDetected = false,
            reason = "You already hit today's ${MAX_DAILY_QUICK_CLAIMS_PER_HABIT}x ${kind.label} bonus cap! Try routines or camera check-ins 🌟",
            updatedState = checked
        )
    }

    val cooldownLeft = remainingQuickCooldownMillis(checked, kind, nowElapsedMs, todayKey)
    if (cooldownLeft > 0L) {
        return QuickHabitClaimResult(
            allowed = false,
            cooldownRemainingMillis = cooldownLeft,
            dailyCapReached = false,
            clockTamperDetected = false,
            reason = "Wait ${formatShortCooldown(cooldownLeft)} before your next quick ${kind.label} ${kind.emoji} — healthy habits take steady spacing!",
            updatedState = checked
        )
    }

    val nextState = when (kind) {
        QuickHabitKind.WATER -> checked.copy(
            quickWaterLastElapsedMs = nowElapsedMs,
            quickWaterTodayCount = currentCount + 1
        )
        QuickHabitKind.MOVEMENT -> checked.copy(
            quickMoveLastElapsedMs = nowElapsedMs,
            quickMoveTodayCount = currentCount + 1
        )
    }
    return QuickHabitClaimResult(
        allowed = true,
        cooldownRemainingMillis = 0L,
        dailyCapReached = false,
        clockTamperDetected = false,
        reason = "",
        updatedState = nextState
    )
}








