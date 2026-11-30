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
    STREAK("Weekly Streak");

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

data class MascotConfig(
    val name: String = "Sprout",
    val species: MascotSpecies = MascotSpecies.SPROUT_TREE,
    val palette: MascotPalette = MascotPalette.FOREST_MINT,
    val expression: MascotExpression = MascotExpression.HAPPY_GRIN,
    val accessory: MascotAccessory = MascotAccessory.LEAF_CROWN,
    val habitat: MascotHabitat = MascotHabitat.SUNNY_MEADOW,
    val latestUpdate: String = "Hi friend! Tap Refresh Update anytime and let's balance water, stretches, and screen time today! 🌱💧",
    val customImagePath: String = "",
    val useCustomImage: Boolean = true
)

const val DEFAULT_SLEEP_LOCK_START_HOUR = 23
const val DEFAULT_SLEEP_LOCK_START_MINUTE = 0
const val DEFAULT_SLEEP_LOCK_DURATION_HOURS = 9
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
    val overrideUntilMillis: Long = 0L
) {
    val clampedStartHour: Int get() = startHour.coerceIn(0, 23)
    val clampedStartMinute: Int get() = startMinute.coerceIn(0, 59)
    val clampedDurationHours: Int get() = durationHours.coerceIn(MIN_SLEEP_LOCK_DURATION_HOURS, MAX_SLEEP_LOCK_DURATION_HOURS)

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
    val tamperReason: String = ""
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

    val overriddenTonight = inWindow && config.overrideUntilMillis > nowMillis
    val lockedNow = inWindow && !overriddenTonight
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

    if (!config.enabled) {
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
                    tamperReason = resolvedReason
                ),
                updatedAnchor = nextAnchor
            )
        } else {
            // 9 real hours finished cleanly with zero tampering
            return SleepLockEvaluationResult(
                status = wallStatus.copy(
                    isLocked = false,
                    remainingMillis = 0L,
                    isTamperLocked = false,
                    tamperReason = ""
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



