package com.example.model

import kotlin.math.roundToInt

const val STRICT_DAILY_HEALTH_THRESHOLD = 55

enum class HealthPillar(
    val title: String,
    val emoji: String,
    val maxPoints: Int
) {
    HYDRATION("Hydration", "💧", 30),
    ROUTINES("Daily Routines", "📋", 25),
    MOVEMENT("Move & Stretch", "🏃", 25),
    SLEEP_SCREEN("Sleep & Screen", "🌙", 20)
}

enum class HealthQuickAction {
    LOG_WATER,
    OPEN_ROUTINES,
    LOG_MOVEMENT,
    OPEN_SLEEP_WELLNESS
}

data class HealthPillarBreakdown(
    val pillar: HealthPillar,
    val earnedPoints: Int,
    val maxPoints: Int,
    val progressLabel: String
) {
    val fraction: Float
        get() = if (maxPoints > 0) (earnedPoints.toFloat() / maxPoints.toFloat()).coerceIn(0f, 1f) else 0f
}

data class DailyHealthAssessment(
    val totalScore: Int,
    val statusLabel: String,
    val statusEmoji: String,
    val isStreakSafeToday: Boolean,
    val pointsNeededForStreak: Int,
    val reminderHeadline: String,
    val reminderDetail: String,
    val primaryAction: HealthQuickAction,
    val primaryActionLabel: String,
    val pillars: List<HealthPillarBreakdown>
)

fun evaluateDailyHealthAssessment(
    todayLog: DailyHabitLog?,
    waterTarget: Int,
    routinesDone: Int,
    routinesTotal: Int,
    screenState: DailyScreenTimeState,
    mascotName: String = "Sprout"
): DailyHealthAssessment {
    val cleanMascot = mascotName.trim().ifBlank { "Sprout" }
    val safeWaterTarget = waterTarget.coerceAtLeast(1)
    val waterDone = (todayLog?.waterCompletedCount ?: 0L).toInt().coerceAtLeast(0)
    val waterPts = ((waterDone.toFloat() / safeWaterTarget.toFloat()).coerceIn(0f, 1f) * HealthPillar.HYDRATION.maxPoints)
        .roundToInt()

    val routinePts = when {
        routinesTotal > 0 -> {
            ((routinesDone.toFloat() / routinesTotal.toFloat()).coerceIn(0f, 1f) * HealthPillar.ROUTINES.maxPoints)
                .roundToInt()
        }
        todayLog?.morningRoutineDone == true && todayLog.bedtimeRoutineDone -> HealthPillar.ROUTINES.maxPoints
        todayLog?.morningRoutineDone == true || todayLog?.bedtimeRoutineDone == true -> 14
        else -> 0
    }

    val moveCount = (todayLog?.movementCount ?: 0L).toInt().coerceAtLeast(0)
    val movePts = when {
        moveCount >= 2 -> HealthPillar.MOVEMENT.maxPoints
        moveCount == 1 -> 15
        else -> 0
    }

    val underScreenLimit = screenState.usedMinutes <= screenState.dailyLimitMinutes
    val screenBasePts = if (underScreenLimit) 10 else 4
    val sleepPrepCount = todayLog?.sleepChecklistIds?.size ?: 0
    val sleepWindDownPts = when {
        todayLog?.bedtimeRoutineDone == true || sleepPrepCount >= 2 -> 10
        sleepPrepCount == 1 -> 6
        screenState.resetsEarnedToday > 0 -> 5
        else -> 0
    }
    val sleepScreenPts = (screenBasePts + sleepWindDownPts).coerceIn(0, HealthPillar.SLEEP_SCREEN.maxPoints)

    val totalScore = (waterPts + routinePts + movePts + sleepScreenPts).coerceIn(0, 100)
    val isSafe = totalScore >= STRICT_DAILY_HEALTH_THRESHOLD
    val needed = (STRICT_DAILY_HEALTH_THRESHOLD - totalScore).coerceAtLeast(0)

    val pillars = listOf(
        HealthPillarBreakdown(
            pillar = HealthPillar.HYDRATION,
            earnedPoints = waterPts,
            maxPoints = HealthPillar.HYDRATION.maxPoints,
            progressLabel = "$waterDone/$safeWaterTarget cups"
        ),
        HealthPillarBreakdown(
            pillar = HealthPillar.ROUTINES,
            earnedPoints = routinePts,
            maxPoints = HealthPillar.ROUTINES.maxPoints,
            progressLabel = if (routinesTotal > 0) "$routinesDone/$routinesTotal tasks" else if (routinePts > 0) "Active" else "0 tasks"
        ),
        HealthPillarBreakdown(
            pillar = HealthPillar.MOVEMENT,
            earnedPoints = movePts,
            maxPoints = HealthPillar.MOVEMENT.maxPoints,
            progressLabel = "$moveCount/2 breaks"
        ),
        HealthPillarBreakdown(
            pillar = HealthPillar.SLEEP_SCREEN,
            earnedPoints = sleepScreenPts,
            maxPoints = HealthPillar.SLEEP_SCREEN.maxPoints,
            progressLabel = if (underScreenLimit) "Balanced" else "Take a break"
        )
    )

    val (statusLabel, statusEmoji) = when {
        totalScore >= 85 -> "Thriving Champion" to "🌟"
        totalScore >= 70 -> "Strong & Steady" to "💪"
        totalScore >= STRICT_DAILY_HEALTH_THRESHOLD -> "Streak Protected" to "🛡️"
        totalScore >= 30 -> "Warming Up" to "🌱"
        else -> "Needs Care Today" to "💧"
    }

    val lowestPillar = pillars.minByOrNull { it.fraction } ?: pillars.first()
    val (headline, detail, action, ctaLabel) = when {
        !isSafe && waterDone < safeWaterTarget && lowestPillar.pillar == HealthPillar.HYDRATION -> {
            val left = (safeWaterTarget - waterDone).coerceAtLeast(1)
            Quadruple(
                "$cleanMascot says: Time for fresh water! 💧",
                "Drink $left more glass${if (left > 1) "es" else ""} ($needed pts needed to protect your streak).",
                HealthQuickAction.LOG_WATER,
                "Log Water 💧"
            )
        }
        !isSafe && moveCount == 0 && lowestPillar.pillar == HealthPillar.MOVEMENT -> {
            Quadruple(
                "$cleanMascot is ready to stretch! 🏃",
                "Take one quick movement break to earn +15 health points ($needed pts to lock in today).",
                HealthQuickAction.LOG_MOVEMENT,
                "Move Break 🏃"
            )
        }
        !isSafe && lowestPillar.pillar == HealthPillar.ROUTINES -> {
            Quadruple(
                "$cleanMascot nudges your daily checklist 📋",
                "Finish a few routine steps to hit $STRICT_DAILY_HEALTH_THRESHOLD+ pts and keep your streak safe.",
                HealthQuickAction.OPEN_ROUTINES,
                "Open Routines 📋"
            )
        }
        !underScreenLimit -> {
            Quadruple(
                "$cleanMascot says: Eyes need a cozy rest! 🌿",
                "Screen limit reached — do a 10-minute reset activity to boost your score back up.",
                HealthQuickAction.OPEN_SLEEP_WELLNESS,
                "Screen Reset 🌿"
            )
        }
        !isSafe -> {
            Quadruple(
                "$needed pts left for today's streak! 🛡️",
                "Finish a water cup, routine step, or stretch so $cleanMascot stays energized.",
                HealthQuickAction.LOG_WATER,
                "Boost Score ⚡"
            )
        }
        totalScore < 85 -> {
            Quadruple(
                "$cleanMascot is cheering you on! 🎉",
                "Your streak is safe ($totalScore/100). Boost ${lowestPillar.pillar.title.lowercase()} to reach Champion tier!",
                when (lowestPillar.pillar) {
                    HealthPillar.HYDRATION -> HealthQuickAction.LOG_WATER
                    HealthPillar.ROUTINES -> HealthQuickAction.OPEN_ROUTINES
                    HealthPillar.MOVEMENT -> HealthQuickAction.LOG_MOVEMENT
                    HealthPillar.SLEEP_SCREEN -> HealthQuickAction.OPEN_SLEEP_WELLNESS
                },
                "Boost ${lowestPillar.pillar.emoji}"
            )
        }
        else -> {
            Quadruple(
                "$cleanMascot is glowing with pride! 🌟",
                "Amazing discipline today ($totalScore/100) — hydration, movement, and routines are balanced!",
                HealthQuickAction.OPEN_ROUTINES,
                "View Habits ✨"
            )
        }
    }

    return DailyHealthAssessment(
        totalScore = totalScore,
        statusLabel = statusLabel,
        statusEmoji = statusEmoji,
        isStreakSafeToday = isSafe,
        pointsNeededForStreak = needed,
        reminderHeadline = headline,
        reminderDetail = detail,
        primaryAction = action,
        primaryActionLabel = ctaLabel,
        pillars = pillars
    )
}

private data class Quadruple<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)

fun evaluateStrictDailyStreakRollover(
    state: StreakState,
    logs: List<DailyHabitLog>,
    todayKey: String,
    yesterdayKey: String,
    waterTarget: Int = 3,
    yesterdayHealthScore: Int? = null
): StreakState {
    if (state.lastEvaluatedDateKey == todayKey) return state
    val yesterdayLog = logs.firstOrNull { it.dateKey == yesterdayKey }
    val resolvedYesterdayScore = yesterdayHealthScore ?: run {
        if (yesterdayLog == null) {
            0
        } else {
            val doneFlags = (if (yesterdayLog.morningRoutineDone) 1 else 0) +
                (if (yesterdayLog.bedtimeRoutineDone) 1 else 0)
            evaluateDailyHealthAssessment(
                todayLog = yesterdayLog,
                waterTarget = waterTarget.coerceAtLeast(1),
                routinesDone = doneFlags,
                routinesTotal = 2,
                screenState = DailyScreenTimeState(dateKey = yesterdayKey)
            ).totalScore
        }
    }

    val yesterdayMetStrict = resolvedYesterdayScore >= STRICT_DAILY_HEALTH_THRESHOLD
    val protectedAlready = state.lastCompletedDateKey == todayKey || yesterdayMetStrict

    if (protectedAlready || state.currentStreakDays <= 0) {
        return state.copy(lastEvaluatedDateKey = todayKey)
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

enum class BuddyVoicePersona(
    val id: String,
    val title: String,
    val emoji: String,
    val ttsPitch: Float,
    val ttsRate: Float,
    val geminiLiveVoiceName: String,
    val description: String
) {
    SUNNY_STORYTELLER(
        id = "sunny_storyteller",
        title = "Sunny Storyteller",
        emoji = "☀️",
        ttsPitch = 1.05f,
        ttsRate = 0.95f,
        geminiLiveVoiceName = "AOEDE",
        description = "Warm, joyful friend for daily habits"
    ),
    CALM_MOONLIGHT(
        id = "calm_moonlight",
        title = "Calm Moonlight",
        emoji = "🌙",
        ttsPitch = 0.94f,
        ttsRate = 0.84f,
        geminiLiveVoiceName = "KORE",
        description = "Gentle, soothing bedtime & wind-down voice"
    ),
    BOUNCY_EXPLORER(
        id = "bouncy_explorer",
        title = "Bouncy Explorer",
        emoji = "🦊",
        ttsPitch = 1.14f,
        ttsRate = 1.04f,
        geminiLiveVoiceName = "PUCK",
        description = "Playful, upbeat adventure cheerleader"
    ),
    WISE_OAK(
        id = "wise_oak",
        title = "Wise Oak",
        emoji = "🦉",
        ttsPitch = 0.88f,
        ttsRate = 0.90f,
        geminiLiveVoiceName = "CHARON",
        description = "Calm, encouraging storyteller & guide"
    ),
    SPARK_COACH(
        id = "spark_coach",
        title = "Spark Coach",
        emoji = "⚡",
        ttsPitch = 1.02f,
        ttsRate = 1.02f,
        geminiLiveVoiceName = "FENRIR",
        description = "Peppy stretch & hydration motivator"
    );

    companion object {
        fun fromId(raw: String?): BuddyVoicePersona =
            entries.firstOrNull { it.id == raw || it.name == raw } ?: SUNNY_STORYTELLER
    }
}

enum class CustomVoiceSlot(
    val id: String,
    val title: String,
    val emoji: String,
    val promptHint: String
) {
    WATER_REMINDER(
        id = "water_reminder",
        title = "Water Cheer",
        emoji = "💧",
        promptHint = "Plays after you log a fresh cup of water!"
    ),
    MOVEMENT_CHEER(
        id = "movement_cheer",
        title = "Move Break Cheer",
        emoji = "🏃",
        promptHint = "Plays after movement & stretch breaks!"
    ),
    BEDTIME_NOTE(
        id = "bedtime_note",
        title = "Bedtime Note",
        emoji = "🌙",
        promptHint = "Plays gently when winding down for sleep."
    ),
    STORY_INTRO(
        id = "story_intro",
        title = "Story Intro",
        emoji = "📖",
        promptHint = "Plays right before your storybook starts reading!"
    );

    fun fileNameForKid(kidId: String): String {
        val safeKid = kidId.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { DEFAULT_KID_ID }
        return "custom_voice_${safeKid}_${id}.m4a"
    }

    companion object {
        fun fromId(raw: String?): CustomVoiceSlot? =
            entries.firstOrNull { it.id == raw || it.name == raw }
    }
}

data class CustomVoiceClip(
    val slot: CustomVoiceSlot,
    val filePath: String,
    val recordedAtMillis: Long = System.currentTimeMillis()
)

data class VoicePreferencesState(
    val selectedPersona: BuddyVoicePersona = BuddyVoicePersona.SUNNY_STORYTELLER,
    val preferCustomRecordings: Boolean = true,
    val customClips: Map<CustomVoiceSlot, CustomVoiceClip> = emptyMap()
) {
    fun clipFor(slot: CustomVoiceSlot): CustomVoiceClip? = customClips[slot]
}
