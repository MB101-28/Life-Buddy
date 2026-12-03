package com.example.ui

import android.net.Uri
import android.os.SystemClock
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.ai.HomeNextStepPriority
import com.example.ai.OfflineBuddyIntelligence
import com.example.background.AlarmScheduler
import com.example.data.ConnectivityStatus
import com.example.data.ConnectivityTier
import com.example.data.LifeBuddyRepository
import com.example.model.DailyHabitLog
import com.example.model.DailyQuest
import com.example.model.DailyScreenTimeState
import com.example.model.DashboardCardId
import com.example.model.FamilyRegistry
import com.example.model.HabitIntegrityState
import com.example.model.HabitLockdownConfig
import com.example.model.HabitLockdownState
import com.example.model.LayoutDensity
import com.example.model.MascotBondState
import com.example.model.MascotConfig
import com.example.model.MascotMood
import com.example.model.MorningMood
import com.example.model.MorningSummaryState
import com.example.model.QuickHabitKind
import com.example.model.RoutineTask
import com.example.model.ScheduleItem
import com.example.model.ScheduleType
import com.example.model.SleepLockConfig
import com.example.model.StreakState
import com.example.model.SystemHealthSnapshot
import com.example.model.UserProfile
import com.example.model.calculateSleepWindow
import com.example.model.evaluateBedtimeWarningWindow
import com.example.model.formatMinutesAsHoursAndMinutes
import com.example.model.formatShortCooldown
import com.example.model.remainingQuickCooldownMillis
import com.example.ui.theme.LocalWellnessPalette
import com.example.viewmodel.BuddyTipState
import com.example.viewmodel.MascotUpdateState
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun HomeDashboardScreen(
    profile: UserProfile,
    schedules: List<ScheduleItem>,
    routines: List<RoutineTask>,
    habitLogs: List<DailyHabitLog>,
    systemHealth: SystemHealthSnapshot,
    tipState: BuddyTipState,
    treeBuddyPending: Boolean,
    earnedPasscode: String?,
    mascot: MascotConfig,
    mascotUpdateState: MascotUpdateState,
    screenTime: DailyScreenTimeState,
    sleepLockConfig: SleepLockConfig = SleepLockConfig(),
    starBalance: Int = 0,
    isOnline: Boolean = true,
    connectivityStatus: ConnectivityStatus = ConnectivityStatus(),
    habitIntegrityState: HabitIntegrityState = HabitIntegrityState(),
    familyRegistry: FamilyRegistry = FamilyRegistry(),
    streakState: StreakState = StreakState(),
    dailyQuests: List<DailyQuest> = emptyList(),
    morningSummary: MorningSummaryState = MorningSummaryState(),
    habitLockdownConfig: HabitLockdownConfig = HabitLockdownConfig(),
    habitLockdownState: HabitLockdownState = HabitLockdownState(),
    mascotBondState: MascotBondState = MascotBondState(),
    onPetMascot: (Boolean) -> Unit = {},
    onOpenKidSwitcher: () -> Unit = {},
    onBuyFreezeShield: () -> Unit = {},
    onClaimDailyQuest: (String) -> Unit = {},
    onSaveMorningDreamCheckIn: (MorningMood, String) -> Unit = { _, _ -> },
    onDismissMorningSummary: () -> Unit = {},
    onRefreshHealth: () -> Unit,
    onOpenWaterCheckIn: () -> Unit,
    onQuickLogWaterSip: () -> Unit = onOpenWaterCheckIn,
    onOpenPasscodeGate: () -> Unit,
    onSummonTreeBuddy: () -> Unit,
    onRefreshMascotUpdate: () -> Unit,
    onOpenMascotStudio: () -> Unit,
    onOpenMascotBoutique: () -> Unit = onOpenMascotStudio,
    onOpenCozyRoom: () -> Unit = onOpenMascotStudio,
    onOpenStorybooks: () -> Unit = onOpenMascotStudio,
    onOpenDocsAndArt: () -> Unit = onOpenMascotStudio,
    onAddOutsideScreenMinutes: (Int) -> Unit,
    onOpenScreenReset: () -> Unit,
    onLogMovementBreak: () -> Unit,
    onQuickLogMovement: () -> Unit = onLogMovementBreak,
    onOpenBedtime: () -> Unit,
    onOpenRewards: () -> Unit = {},
    onOpenWidgetStudio: () -> Unit = {},
    onOpenBuddyChat: () -> Unit,
    onOpenRoutines: () -> Unit,
    onOpenGuardianPin: () -> Unit,
    onRequestAiTip: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalWellnessPalette.current
    val isCompact = profile.resolvedDensity() == LayoutDensity.COMPACT
    val cardSpacing = if (isCompact) 10.dp else 16.dp
    val cardPadding = if (isCompact) 14.dp else 18.dp

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var nowElapsedMs by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            nowMillis = System.currentTimeMillis()
            nowElapsedMs = SystemClock.elapsedRealtime()
        }
    }

    val todayKey = remember(nowMillis) { LifeBuddyRepository.todayDateKey() }
    val todayLog = remember(habitLogs, todayKey) {
        habitLogs.firstOrNull { it.dateKey == todayKey } ?: DailyHabitLog(dateKey = todayKey)
    }
    val enabledRoutines = remember(routines) { routines.filter { it.enabled } }
    val completedTodayCount = remember(enabledRoutines, todayKey) {
        enabledRoutines.count { it.isCompletedOn(todayKey) }
    }
    val hydrationSchedules = remember(schedules) {
        schedules.filter { it.resolvedType() == ScheduleType.HYDRATION && it.enabled }
    }
    val nextHydration = remember(schedules, nowMillis) {
        AlarmScheduler.findNextAlarm(schedules, ScheduleType.HYDRATION)
    }
    val nextAlarm = remember(schedules, nowMillis) {
        AlarmScheduler.findNextAlarm(schedules, ScheduleType.ALARM)
    }
    val bedtimeSchedule = remember(schedules) {
        schedules.firstOrNull { it.resolvedType() == ScheduleType.BEDTIME }
    }
    val alarmSchedule = remember(schedules) {
        schedules.firstOrNull { it.resolvedType() == ScheduleType.ALARM }
    }

    val waterTarget = hydrationSchedules.size.coerceAtLeast(1)
    val waterRatio = (todayLog.waterCompletedCount.toFloat() / waterTarget.toFloat()).coerceIn(0f, 1f)
    val routineRatio = if (enabledRoutines.isEmpty()) 0f else completedTodayCount.toFloat() / enabledRoutines.size.toFloat()
    val movementRatio = (todayLog.movementCount.toFloat() / 2f).coerceIn(0f, 1f)
    val overallProgress = ((waterRatio + routineRatio + movementRatio) / 3f).coerceIn(0f, 1f)

    val orderedCards = remember(profile.cardOrder, profile.hiddenCards) {
        val allIds = DashboardCardId.entries.map { it.name }
        val ordered = (profile.cardOrder + allIds).distinct()
        ordered.filterNot { it in profile.hiddenCards }
    }

    var showAllStats by remember { mutableStateOf(false) }

    val dateLabel = remember(nowMillis) {
        SimpleDateFormat("EEEE, MMM d", Locale.getDefault()).format(Date(nowMillis))
    }
    val timeLabel = remember(nowMillis) {
        SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(nowMillis))
    }
    val hourOfDay = remember(nowMillis) {
        Calendar.getInstance().apply { timeInMillis = nowMillis }.get(Calendar.HOUR_OF_DAY)
    }
    val nextPriority = remember(
        treeBuddyPending,
        screenTime.isLimitReached,
        todayLog.waterCompletedCount,
        completedTodayCount,
        enabledRoutines.size,
        hourOfDay
    ) {
        OfflineBuddyIntelligence.pickHomeNextStepPriority(
            treeBuddyPending = treeBuddyPending,
            isScreenLimitReached = screenTime.isLimitReached,
            waterCount = todayLog.waterCompletedCount.toInt(),
            routinesDone = completedTodayCount,
            routinesTotal = enabledRoutines.size,
            hourOfDay = hourOfDay
        )
    }
    val bedtimeWarning = remember(sleepLockConfig, nowMillis) {
        evaluateBedtimeWarningWindow(sleepLockConfig, nowMillis)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        palette.heroStart.copy(alpha = 0.28f),
                        MaterialTheme.colorScheme.background
                    )
                )
            ),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(cardSpacing)
        ) {
            item(key = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(54.dp)
                        ) {
                            if (profile.avatarPhotoUri.isNotBlank()) {
                                AsyncImage(
                                    model = Uri.parse(profile.avatarPhotoUri),
                                    contentDescription = "Profile photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                )
                            } else {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = profile.avatarEmoji,
                                        style = MaterialTheme.typography.headlineMedium
                                    )
                                }
                            }
                        }
                        Column {
                            Text(
                                text = profile.dashboardTitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "${profile.greetingText}, ${profile.childName}! ${profile.avatarEmoji}",
                                style = MaterialTheme.typography.headlineSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "$dateLabel • $timeLabel",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        IconButton(
                            onClick = onOpenBuddyChat,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("header_buddy_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ChatBubbleOutline,
                                contentDescription = "Open LifeBuddy chat",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        FilledTonalButton(
                            onClick = onOpenGuardianPin,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("guardian_mode_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = "Guardian Mode",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("Parent", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            item(key = "kid_switcher_row") {
                KidSwitcherPill(
                    registry = familyRegistry,
                    onClick = onOpenKidSwitcher
                )
            }

            if (habitLockdownConfig.enabled && habitLockdownState.missedCountToday > 0 && !habitLockdownState.isLocked) {
                item(key = "lockdown_warning_pill") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.78f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_missed_warning_pill")
                    ) {
                        Text(
                            text = "⚠️ ${habitLockdownState.missedCountToday} / ${habitLockdownConfig.clampedThreshold} missed today — complete water & habits so LifeBuddy doesn't lock! 🔐",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }
            }

            if (!morningSummary.dismissed && (!morningSummary.checkInDone || morningSummary.sleepStarsEarnedToday > 0)) {
                item(key = "morning_summary_card") {
                    MorningSummaryAndDreamCard(
                        summary = morningSummary,
                        childName = profile.childName,
                        onSaveDreamCheckIn = onSaveMorningDreamCheckIn,
                        onDismiss = onDismissMorningSummary
                    )
                }
            }

            item(key = "connectivity_status_pill") {
                val bannerText = when {
                    !isOnline || connectivityStatus.tier == ConnectivityTier.OFFLINE ->
                        "✈️ Offline Mode • Water, 3D Cozy Room, Saved Books & Chat Ready"
                    connectivityStatus.tier == ConnectivityTier.CELLULAR_DATA && !connectivityStatus.allowMobileDataForAi ->
                        "📱 Mobile Data • Offline Habits Ready (Connect Wi-Fi for Heavy AI)"
                    else ->
                        "${connectivityStatus.pillEmoji} ${connectivityStatus.pillLabel} • Storybooks, Voice, Art & Live Facts Ready!"
                }
                val bannerColor = when {
                    !connectivityStatus.isCloudAiAllowed -> palette.sunSoft
                    else -> palette.waterSoft
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = bannerColor,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_connectivity_pill")
                ) {
                    Text(
                        text = bannerText,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }

            item(key = "quick_habit_action_bar") {
                val waterCooldownMs = remember(habitIntegrityState, nowElapsedMs, todayKey) {
                    remainingQuickCooldownMillis(habitIntegrityState, QuickHabitKind.WATER, nowElapsedMs, todayKey)
                }
                val moveCooldownMs = remember(habitIntegrityState, nowElapsedMs, todayKey) {
                    remainingQuickCooldownMillis(habitIntegrityState, QuickHabitKind.MOVEMENT, nowElapsedMs, todayKey)
                }
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_quick_habit_bar")
                ) {
                    item {
                        FilledTonalButton(
                            onClick = onQuickLogWaterSip,
                            contentPadding = PaddingValues(horizontal = 14.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("quick_sip_button")
                        ) {
                            Text(
                                text = if (waterCooldownMs > 0L) {
                                    "💧 ${formatShortCooldown(waterCooldownMs)}"
                                } else {
                                    "💧 Quick Sip"
                                },
                                maxLines = 1
                            )
                        }
                    }
                    item {
                        FilledTonalButton(
                            onClick = onQuickLogMovement,
                            contentPadding = PaddingValues(horizontal = 14.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("quick_move_button")
                        ) {
                            Text(
                                text = if (moveCooldownMs > 0L) {
                                    "🏃 ${formatShortCooldown(moveCooldownMs)}"
                                } else {
                                    "🏃 Quick Move"
                                },
                                maxLines = 1
                            )
                        }
                    }
                    item {
                        FilledTonalButton(
                            onClick = onOpenCozyRoom,
                            contentPadding = PaddingValues(horizontal = 14.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("quick_nav_3d_room")
                        ) {
                            Text("🧊 3D Room", maxLines = 1)
                        }
                    }
                    item {
                        FilledTonalButton(
                            onClick = onOpenStorybooks,
                            contentPadding = PaddingValues(horizontal = 14.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("quick_nav_books")
                        ) {
                            Text("📖 Books", maxLines = 1)
                        }
                    }
                    item {
                        FilledTonalButton(
                            onClick = onOpenDocsAndArt,
                            contentPadding = PaddingValues(horizontal = 14.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("quick_nav_docs_art")
                        ) {
                            Text("📄 Docs & Art", maxLines = 1)
                        }
                    }
                }
            }

            item(key = "permissions_banner") {
                PermissionOnboardingBanner(
                    health = systemHealth,
                    onRefreshHealth = onRefreshHealth
                )
            }

            if (bedtimeWarning.isActive) {
                item(key = "bedtime_warning_banner") {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = palette.sleepSoft),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_bedtime_warning_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "⏳ ${bedtimeWarning.minutesRemaining} min until Sleep Lock (${bedtimeWarning.lockStartFormatted})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Time to finish up, put on cozy pajamas, and listen to soft rain or a bedtime story! 🌙🎧",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FilledTonalButton(
                                onClick = onOpenBedtime,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("home_bedtime_warning_cta")
                            ) {
                                Text("🎧 Start Sleep Audio & Bedtime Prep")
                            }
                        }
                    }
                }
            }

            item(key = "tree_buddy_banner") {
                TreeBuddyReminderBanner(
                    isPending = treeBuddyPending,
                    earnedPasscode = earnedPasscode,
                    onOpenPasscodeGate = onOpenPasscodeGate,
                    onOpenWaterCheckIn = onOpenWaterCheckIn,
                    onSummonBreak = onSummonTreeBuddy
                )
            }

            item(key = "mascot_update_card") {
                val mascotMood = when {
                    screenTime.isLimitReached || treeBuddyPending -> MascotMood.NEEDS_BREAK
                    todayLog.waterCompletedCount > 0 && (todayLog.movementCount > 0 || completedTodayCount >= 2) -> MascotMood.THRIVING
                    else -> MascotMood.CHEERFUL
                }
                HomeMascotUpdateCard(
                    mascot = mascot,
                    mood = mascotMood,
                    updateState = mascotUpdateState,
                    bondState = mascotBondState,
                    onPetMascot = onPetMascot,
                    onRefreshUpdate = onRefreshMascotUpdate,
                    onOpenCustomizer = onOpenMascotStudio,
                    onOpenBoutique = onOpenMascotBoutique,
                    onOpenCozyRoom = onOpenCozyRoom
                )
            }

            item(key = "today_next_step_card") {
                TodayNextStepCard(
                    priority = nextPriority,
                    earnedPasscode = earnedPasscode,
                    waterCount = todayLog.waterCompletedCount.toInt(),
                    waterTarget = waterTarget,
                    routinesDone = completedTodayCount,
                    routinesTotal = enabledRoutines.size,
                    screenTime = screenTime,
                    onOpenWaterCheckIn = onOpenWaterCheckIn,
                    onOpenPasscodeGate = onOpenPasscodeGate,
                    onOpenScreenReset = onOpenScreenReset,
                    onOpenRoutines = onOpenRoutines,
                    onOpenBedtime = onOpenBedtime,
                    padding = cardPadding
                )
            }

            item(key = "big_kid_action_grid") {
                BigKidActionGrid(
                    waterCount = todayLog.waterCompletedCount.toInt(),
                    screenUsed = formatMinutesAsHoursAndMinutes(screenTime.usedMinutes),
                    nextAlarmLabel = nextAlarm?.first?.formattedTime() ?: "Set",
                    onWater = onOpenWaterCheckIn,
                    onScreenReset = onOpenScreenReset,
                    onBuddy = onOpenBuddyChat,
                    onBedtimeAndAlarms = onOpenBedtime
                )
            }

            item(key = "stars_and_widget_strip") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = onOpenRewards,
                        colors = ButtonDefaults.filledTonalButtonColors(containerColor = palette.sunSoft),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("home_rewards_pill")
                    ) {
                        Text("⭐ $starBalance", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    FilledTonalButton(
                        onClick = onOpenStorybooks,
                        colors = ButtonDefaults.filledTonalButtonColors(containerColor = palette.waterSoft),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier
                            .weight(1.25f)
                            .height(48.dp)
                            .testTag("home_storybooks_pill")
                    ) {
                        Text("📖 Storybooks", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    FilledTonalButton(
                        onClick = onOpenWidgetStudio,
                        colors = ButtonDefaults.filledTonalButtonColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier
                            .weight(1.1f)
                            .height(48.dp)
                            .testTag("home_widget_studio_pill")
                    ) {
                        Text("🎨 Widget", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            item(key = "streak_and_shield_card") {
                StreakAndShieldBanner(
                    streakState = streakState,
                    starBalance = starBalance,
                    onBuyShieldClick = onBuyFreezeShield
                )
            }

            if (dailyQuests.isNotEmpty()) {
                item(key = "daily_quests_section") {
                    DailyQuestsCard(
                        quests = dailyQuests,
                        onClaimQuest = onClaimDailyQuest
                    )
                }
            }

            item(key = "expand_stats_toggle") {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showAllStats = !showAllStats }
                        .testTag("toggle_all_stats_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Today's Full Rhythm & Stats 📊",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = if (showAllStats) "Tap to keep Home simple" else "Screen timer, wellness ring, alarms & weekly goals",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = if (showAllStats) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = if (showAllStats) "Hide full stats" else "Show full stats"
                        )
                    }
                }
            }

            if (showAllStats) {
                item(key = "screen_time_card") {
                    ScreenTimeDashboardCard(
                        screenTime = screenTime,
                        onAddOutsideMinutes = onAddOutsideScreenMinutes,
                        onOpenResetChallenge = onOpenScreenReset
                    )
                }

                items(orderedCards, key = { it }) { cardKey ->
                    when (cardKey) {
                        DashboardCardId.WELLNESS_RING.name -> WellnessProgressCard(
                            overallProgress = overallProgress,
                            waterDone = todayLog.waterCompletedCount.toInt(),
                            routinesDone = completedTodayCount,
                            routinesTotal = enabledRoutines.size,
                            movementDone = todayLog.movementCount.toInt(),
                            visibleStats = profile.visibleStats,
                            padding = cardPadding
                        )

                        DashboardCardId.HYDRATION.name -> HydrationSummaryCard(
                            waterCount = todayLog.waterCompletedCount.toInt(),
                            targetCount = waterTarget,
                            nextReminderText = nextHydration?.first?.formattedTime() ?: "No active reminders",
                            onCheckInClick = onOpenWaterCheckIn,
                            padding = cardPadding
                        )

                        DashboardCardId.QUICK_ACTIONS.name -> QuickActionsCard(
                            onWater = onOpenWaterCheckIn,
                            onMove = onLogMovementBreak,
                            onSleep = onOpenBedtime,
                            onBuddy = onOpenBuddyChat,
                            padding = cardPadding
                        )

                        DashboardCardId.ALARM.name -> NextAlarmCard(
                            nextAlarm = nextAlarm?.first,
                            nextTriggerMillis = nextAlarm?.second,
                            onManageAlarms = onOpenGuardianPin,
                            padding = cardPadding
                        )

                        DashboardCardId.SLEEP.name -> SleepScheduleCard(
                            bedtime = bedtimeSchedule,
                            wakeAlarm = alarmSchedule,
                            profile = profile,
                            onOpenBedtime = onOpenBedtime,
                            padding = cardPadding
                        )

                        DashboardCardId.ROUTINES.name -> TodayHabitsCard(
                            completedCount = completedTodayCount,
                            totalCount = enabledRoutines.size,
                            nextTasks = enabledRoutines.filterNot { it.isCompletedOn(todayKey) }.take(3),
                            onOpenRoutines = onOpenRoutines,
                            padding = cardPadding
                        )

                        DashboardCardId.WEEKLY.name -> WeeklyConsistencyCard(
                            logs = habitLogs,
                            weeklyGoalDays = profile.weeklyGoalDays.toInt(),
                            padding = cardPadding
                        )

                        DashboardCardId.MOTIVATION.name -> MotivationAndTipCard(
                            positiveMessage = profile.positiveMessage,
                            tipState = tipState,
                            onAskAiTip = onRequestAiTip,
                            padding = cardPadding
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun TodayNextStepCard(
    priority: HomeNextStepPriority,
    earnedPasscode: String?,
    waterCount: Int,
    waterTarget: Int,
    routinesDone: Int,
    routinesTotal: Int,
    screenTime: DailyScreenTimeState,
    onOpenWaterCheckIn: () -> Unit,
    onOpenPasscodeGate: () -> Unit,
    onOpenScreenReset: () -> Unit,
    onOpenRoutines: () -> Unit,
    onOpenBedtime: () -> Unit,
    padding: androidx.compose.ui.unit.Dp
) {
    val palette = LocalWellnessPalette.current
    val title: String
    val subtitle: String
    val ctaLabel: String
    val bgColor: Color
    val onAction: () -> Unit

    when (priority) {
        HomeNextStepPriority.TREE_BUDDY_WATER -> {
            bgColor = palette.waterSoft
            if (!earnedPasscode.isNullOrBlank()) {
                title = "Your Passcode Ready: $earnedPasscode 🔑🌱"
                subtitle = "Tap below to enter your 4-digit passcode and cheer up Little Tree Buddy!"
                ctaLabel = "Unlock Tree Buddy 🌳"
                onAction = onOpenPasscodeGate
            } else {
                title = "Next Step: Drink a Full Glass 💧"
                subtitle = "Little Tree Buddy wants water! Film a quick sip or snap a cup photo offline to unlock."
                ctaLabel = "Start Water Check-In 💧"
                onAction = onOpenWaterCheckIn
            }
        }
        HomeNextStepPriority.SCREEN_LIMIT_RESET -> {
            bgColor = palette.sunSoft
            title = "Time for a 10-Min Healthy Reset! 🎬"
            subtitle = "You reached ${formatMinutesAsHoursAndMinutes(screenTime.usedMinutes)} today. Stretch, draw, or play outdoors to clear it!"
            ctaLabel = "Start 10m Reset 🏃"
            onAction = onOpenScreenReset
        }
        HomeNextStepPriority.DRINK_WATER -> {
            bgColor = palette.waterSoft
            title = "Stay Refreshed Today 💧"
            subtitle = "$waterCount of $waterTarget water breaks done today. A cool sip keeps your brain super sharp!"
            ctaLabel = "Drink Water 💧"
            onAction = onOpenWaterCheckIn
        }
        HomeNextStepPriority.MORNING_ROUTINES -> {
            bgColor = palette.creamSurface
            title = "Next Up: Daily Habits ✅"
            subtitle = "$routinesDone of $routinesTotal active habits checked off today—pick one quick step!"
            ctaLabel = "Open Routines 📋"
            onAction = onOpenRoutines
        }
        HomeNextStepPriority.BEDTIME_WINDDOWN -> {
            bgColor = palette.sleepSoft
            title = "Evening Wind-Down Time 🌙"
            subtitle = "Dim bright screens, check your bedtime prep list, and rest up for tomorrow."
            ctaLabel = "Open Bedtime Prep 🌙"
            onAction = onOpenBedtime
        }
    }

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = bgColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_next_step_card")
    ) {
        Column(
            modifier = Modifier.padding(padding),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "WHAT'S NEXT",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = onAction,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("home_next_step_cta")
            ) {
                Text(ctaLabel, style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.width(6.dp))
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun BigKidActionGrid(
    waterCount: Int,
    screenUsed: String,
    nextAlarmLabel: String,
    onWater: () -> Unit,
    onScreenReset: () -> Unit,
    onBuddy: () -> Unit,
    onBedtimeAndAlarms: () -> Unit
) {
    val palette = LocalWellnessPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            BigKidActionTile(
                emoji = "💧",
                title = "Drink Water",
                subtitle = "$waterCount logged today",
                containerColor = palette.waterSoft,
                onClick = onWater,
                modifier = Modifier
                    .weight(1f)
                    .testTag("grid_water_tile")
            )
            BigKidActionTile(
                emoji = "🎬",
                title = "10m Reset",
                subtitle = "$screenUsed used",
                containerColor = palette.sunSoft,
                onClick = onScreenReset,
                modifier = Modifier
                    .weight(1f)
                    .testTag("grid_reset_tile")
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            BigKidActionTile(
                emoji = "🎙️",
                title = "Talk to Buddy",
                subtitle = "Voice & Chat",
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                onClick = onBuddy,
                modifier = Modifier
                    .weight(1f)
                    .testTag("grid_buddy_tile")
            )
            BigKidActionTile(
                emoji = "🌙",
                title = "Sleep & Alarms",
                subtitle = "Wake: $nextAlarmLabel",
                containerColor = palette.sleepSoft,
                onClick = onBedtimeAndAlarms,
                modifier = Modifier
                    .weight(1f)
                    .testTag("grid_sleep_tile")
            )
        }
    }
}

@Composable
private fun BigKidActionTile(
    emoji: String,
    title: String,
    subtitle: String,
    containerColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        modifier = modifier
            .height(98.dp)
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = emoji, style = MaterialTheme.typography.headlineMedium)
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun WellnessProgressCard(
    overallProgress: Float,
    waterDone: Int,
    routinesDone: Int,
    routinesTotal: Int,
    movementDone: Int,
    visibleStats: List<String>,
    padding: androidx.compose.ui.unit.Dp
) {
    val animatedProgress by animateFloatAsState(
        targetValue = overallProgress,
        animationSpec = spring(stiffness = 220f),
        label = "wellnessRing"
    )
    val ringColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("wellness_ring_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(padding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(104.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = 12.dp.toPx()
                    val inset = stroke / 2f
                    val arcSize = Size(size.width - stroke, size.height - stroke)
                    drawArc(
                        color = trackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = ringColor,
                        startAngle = -90f,
                        sweepAngle = 360f * animatedProgress,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${(animatedProgress * 100).toInt()}%",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Today 🌿",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Daily Wellness Rhythm",
                    style = MaterialTheme.typography.titleMedium
                )
                if ("WATER" in visibleStats) {
                    Text("💧 Water check-ins: $waterDone", style = MaterialTheme.typography.bodyMedium)
                }
                if ("ROUTINES" in visibleStats) {
                    Text("✅ Routines: $routinesDone / $routinesTotal", style = MaterialTheme.typography.bodyMedium)
                }
                if ("MOVEMENT" in visibleStats) {
                    Text("🏃 Movement breaks: $movementDone", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
private fun HydrationSummaryCard(
    waterCount: Int,
    targetCount: Int,
    nextReminderText: String,
    onCheckInClick: () -> Unit,
    padding: androidx.compose.ui.unit.Dp
) {
    val palette = LocalWellnessPalette.current
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = palette.waterSoft),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hydration_dashboard_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(padding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_hydration_hero),
                contentDescription = "Refreshing water illustration",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(78.dp)
                    .clip(RoundedCornerShape(18.dp))
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Hydration Check-In 💧",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "$waterCount of $targetCount scheduled breaks today • Next: $nextReminderText",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = onCheckInClick,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.waterAccent),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("dashboard_water_checkin_button")
                ) {
                    Icon(Icons.Rounded.WaterDrop, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Drink Water")
                }
            }
        }
    }
}

@Composable
private fun QuickActionsCard(
    onWater: () -> Unit,
    onMove: () -> Unit,
    onSleep: () -> Unit,
    onBuddy: () -> Unit,
    padding: androidx.compose.ui.unit.Dp
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(padding),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Quick Actions ⚡", style = MaterialTheme.typography.titleMedium)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionPill("💧", "Water", onWater, Modifier.weight(1f).testTag("qa_water"))
                QuickActionPill("🏃", "Move", onMove, Modifier.weight(1f).testTag("qa_move"))
                QuickActionPill("🌙", "Sleep", onSleep, Modifier.weight(1f).testTag("qa_sleep"))
                QuickActionPill("💬", "Buddy", onBuddy, Modifier.weight(1f).testTag("qa_buddy"))
            }
        }
    }
}

@Composable
private fun QuickActionPill(
    emoji: String,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = modifier
            .height(72.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(text = emoji, style = MaterialTheme.typography.titleLarge)
            Text(text = label, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun NextAlarmCard(
    nextAlarm: ScheduleItem?,
    nextTriggerMillis: Long?,
    onManageAlarms: () -> Unit,
    padding: androidx.compose.ui.unit.Dp
) {
    val palette = LocalWellnessPalette.current
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = palette.sunSoft),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(padding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = CircleShape,
                    color = palette.sunAccent.copy(alpha = 0.22f),
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Alarm,
                            contentDescription = "Next alarm",
                            tint = palette.sunAccent
                        )
                    }
                }
                Column {
                    Text("Next Morning Alarm ☀️", style = MaterialTheme.typography.titleMedium)
                    val timeStr = nextAlarm?.formattedTime() ?: "No alarm active"
                    val dayStr = nextTriggerMillis?.let {
                        SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date(it))
                    } ?: "Tap Parent to configure"
                    Text(
                        text = "$timeStr • $dayStr",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            FilledTonalButton(
                onClick = onManageAlarms,
                modifier = Modifier.height(48.dp)
            ) {
                Text("Edit")
            }
        }
    }
}

@Composable
private fun SleepScheduleCard(
    bedtime: ScheduleItem?,
    wakeAlarm: ScheduleItem?,
    profile: UserProfile,
    onOpenBedtime: () -> Unit,
    padding: androidx.compose.ui.unit.Dp
) {
    val palette = LocalWellnessPalette.current
    val bedMin = (bedtime?.hourInt() ?: 23) * 60 + (bedtime?.minuteInt() ?: 0)
    val wakeMin = (wakeAlarm?.hourInt() ?: 6) * 60 + (wakeAlarm?.minuteInt() ?: 0)
    val window = remember(bedMin, wakeMin, profile.ageGroup) {
        calculateSleepWindow(bedMin, wakeMin, profile.resolvedAgeGroup())
    }

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = palette.sleepSoft),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenBedtime)
            .testTag("sleep_schedule_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(padding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = palette.sleepAccent.copy(alpha = 0.2f),
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Bedtime,
                        contentDescription = "Sleep schedule",
                        tint = palette.sleepAccent
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Sleep Routine 🌙 (${bedtime?.formattedTime() ?: "11:00 PM"})",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "%.1f hr sleep window • Tap for bedtime prep".format(window.durationHours),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun TodayHabitsCard(
    completedCount: Int,
    totalCount: Int,
    nextTasks: List<RoutineTask>,
    onOpenRoutines: () -> Unit,
    padding: androidx.compose.ui.unit.Dp
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenRoutines)
    ) {
        Column(
            modifier = Modifier.padding(padding),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Today's Habits ✅", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "$completedCount / $totalCount done",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            if (nextTasks.isEmpty()) {
                Text(
                    text = "All active routine steps completed today! Way to go 🎉",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                nextTasks.forEach { task ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(task.emoji)
                        Text(task.title, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun WeeklyConsistencyCard(
    logs: List<DailyHabitLog>,
    weeklyGoalDays: Int,
    padding: androidx.compose.ui.unit.Dp
) {
    val activeDays = remember(logs) {
        logs.take(7).count { it.waterCompletedCount > 0 || it.morningRoutineDone || it.bedtimeRoutineDone || it.movementCount > 0 }
    }
    val dayNames = listOf("M", "T", "W", "T", "F", "S", "S")
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(padding),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Weekly Consistency 🌟", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "$activeDays / $weeklyGoalDays day goal",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                dayNames.forEachIndexed { index, letter ->
                    val completed = index < activeDays
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Surface(
                            shape = CircleShape,
                            color = if (completed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (completed) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Active day",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                } else {
                                    Text(
                                        text = letter,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MotivationAndTipCard(
    positiveMessage: String,
    tipState: BuddyTipState,
    onAskAiTip: () -> Unit,
    padding: androidx.compose.ui.unit.Dp
) {
    val palette = LocalWellnessPalette.current
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = palette.creamSurface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(padding),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = positiveMessage,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            when (tipState) {
                is BuddyTipState.Loading -> {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text("LifeBuddy is thinking of a cheerful tip...", style = MaterialTheme.typography.bodyMedium)
                    }
                }
                is BuddyTipState.Streaming -> {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        Text(
                            text = "${tipState.tip} ⚡",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
                is BuddyTipState.Success -> {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        Text(
                            text = tipState.tip,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
                is BuddyTipState.Error -> {
                    Text(
                        text = tipState.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                BuddyTipState.Idle -> Unit
            }
            FilledTonalButton(
                onClick = onAskAiTip,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("get_gemini_tip_button")
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Fresh Gemini Tip ✨")
            }
        }
    }
}
