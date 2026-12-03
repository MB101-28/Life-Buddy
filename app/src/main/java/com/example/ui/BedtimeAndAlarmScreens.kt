package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AlarmOff
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.SleepAudioPlaybackState
import com.example.background.AlarmScheduler
import com.example.data.LifeBuddyRepository
import com.example.model.BedtimeStory
import com.example.model.DailyHabitLog
import com.example.model.ScheduleItem
import com.example.model.ScheduleType
import com.example.model.SleepAmbientTrack
import com.example.model.SleepLockConfig
import com.example.model.SleepLockStatus
import com.example.model.SleepTimerOption
import com.example.model.StoryVoiceCadence
import com.example.model.UserProfile
import com.example.model.calculateSleepWindow
import com.example.model.formatCountdownHms
import com.example.ui.theme.LocalWellnessPalette
import kotlinx.coroutines.delay

@Composable
fun AlarmRingScreen(
    alarmSchedule: ScheduleItem,
    onStopAlarm: () -> Unit,
    onSnoozeAlarm: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val palette = LocalWellnessPalette.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(palette.sunSoft, MaterialTheme.colorScheme.background)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = palette.sunAccent.copy(alpha = 0.25f),
                modifier = Modifier.size(120.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("☀️", style = MaterialTheme.typography.displaySmall)
                }
            }

            Text(
                text = alarmSchedule.formattedTime(),
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = alarmSchedule.label,
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center
            )

            Text(
                text = alarmSchedule.message.ifBlank { "Good morning! Time for a fresh start ☀️" },
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Button(
                onClick = onStopAlarm,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .testTag("stop_alarm_button")
            ) {
                Icon(Icons.Rounded.AlarmOff, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Stop Alarm", style = MaterialTheme.typography.titleMedium)
            }

            FilledTonalButton(
                onClick = onSnoozeAlarm,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("snooze_alarm_button")
            ) {
                Icon(Icons.Rounded.Snooze, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Snooze ${alarmSchedule.snoozeInt()} minutes")
            }

            Text(
                text = "Alarm volume follows your Android system alarm & Do Not Disturb settings.",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

private val defaultSleepChecklist = listOf(
    "pajamas" to "🛌 Put on cozy pajamas",
    "teeth" to "🪥 Brush teeth carefully",
    "screens" to "📵 Put screens away to rest eyes",
    "story" to "📖 Read or listen to a calm story"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BedtimeScreen(
    profile: UserProfile,
    schedules: List<ScheduleItem>,
    habitLogs: List<DailyHabitLog>,
    sleepLockConfig: SleepLockConfig = SleepLockConfig(),
    sleepAudioState: SleepAudioPlaybackState = SleepAudioPlaybackState(),
    onSelectAmbientTrack: (SleepAmbientTrack) -> Unit = {},
    onToggleAmbientAudio: () -> Unit = {},
    onSelectBedtimeStory: (BedtimeStory) -> Unit = {},
    onToggleBedtimeStory: () -> Unit = {},
    onSelectStoryCadence: (StoryVoiceCadence) -> Unit = {},
    onJumpStoryParagraph: (Int) -> Unit = {},
    onSelectSleepTimer: (SleepTimerOption) -> Unit = {},
    onStopSleepAudio: () -> Unit = {},
    onToggleSleepItem: (String, List<String>) -> Unit,
    onOpenGuardianMode: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val palette = LocalWellnessPalette.current
    var showStoryTheater by remember { mutableStateOf(false) }
    val todayKey = remember { LifeBuddyRepository.todayDateKey() }
    val todayLog = remember(habitLogs, todayKey) {
        habitLogs.firstOrNull { it.dateKey == todayKey } ?: DailyHabitLog(dateKey = todayKey)
    }

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    val bedtime = schedules.firstOrNull { it.resolvedType() == ScheduleType.BEDTIME }
    val windDown = schedules.firstOrNull { it.resolvedType() == ScheduleType.WIND_DOWN }
    val wakeAlarm = schedules.firstOrNull { it.resolvedType() == ScheduleType.ALARM }

    val bedMin = (bedtime?.hourInt() ?: 23) * 60 + (bedtime?.minuteInt() ?: 0)
    val wakeMin = (wakeAlarm?.hourInt() ?: 6) * 60 + (wakeAlarm?.minuteInt() ?: 0)
    val sleepWindow = remember(bedMin, wakeMin, profile.ageGroup) {
        calculateSleepWindow(bedMin, wakeMin, profile.resolvedAgeGroup())
    }

    val nextBedMillis = remember(bedtime, nowMillis) {
        bedtime?.let { AlarmScheduler.computeNextTriggerMillis(it, nowMillis) }
    }
    val countdownText = remember(nextBedMillis, nowMillis) {
        if (nextBedMillis == null) "Schedule paused"
        else {
            val mins = ((nextBedMillis - nowMillis) / 60_000L).coerceAtLeast(0L)
            val h = mins / 60L
            val m = mins % 60L
            "${h}h ${m}m until bedtime"
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Sleep & Bedtime Routine 🌙") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(palette.sleepSoft, MaterialTheme.colorScheme.background)
                    )
                )
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_sleep_moon),
                            contentDescription = "Peaceful bedtime moon illustration",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(165.dp)
                                .clip(RoundedCornerShape(18.dp))
                        )
                        Text(
                            text = countdownText,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Wind-down: ${windDown?.formattedTime() ?: "10:30 PM"} • Bedtime: ${bedtime?.formattedTime() ?: "11:00 PM"} • Wake: ${wakeAlarm?.formattedTime() ?: "6:00 AM"}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = palette.sleepSoft,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (sleepLockConfig.enabled) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                    contentDescription = null,
                                    tint = palette.sleepAccent
                                )
                                Text(
                                    text = if (sleepLockConfig.enabled) {
                                        "🌙 Night Sleep Lock: ${sleepLockConfig.formattedStartTime()} → ${sleepLockConfig.formattedUnlockTime()} (${sleepLockConfig.clampedDurationHours}h auto-unlock)"
                                    } else {
                                        "🔓 Night Sleep Lock is currently paused in Parent Mode"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (sleepWindow.isSufficient) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.errorContainer
                        }
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = if (sleepWindow.isSufficient) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = if (sleepWindow.isSufficient) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onErrorContainer
                            }
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Sleep Window: %.1f Hours".format(sleepWindow.durationHours),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = sleepWindow.advisoryMessage,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            FilledTonalButton(
                                onClick = onOpenGuardianMode,
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = MaterialTheme.colorScheme.surface
                                ),
                                modifier = Modifier.height(44.dp)
                            ) {
                                Text("Adjust Bedtime in Parent Mode")
                            }
                        }
                    }
                }

                SleepAudioPlayerCard(
                    state = sleepAudioState,
                    nightMode = false,
                    onSelectTrack = onSelectAmbientTrack,
                    onToggleAmbient = onToggleAmbientAudio,
                    onSelectStory = onSelectBedtimeStory,
                    onToggleStory = onToggleBedtimeStory,
                    onSelectTimer = onSelectSleepTimer,
                    onStopAll = onStopSleepAudio,
                    onOpenStoryTheater = { showStoryTheater = true }
                )

                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Bedtime Preparation Checklist 🌙", style = MaterialTheme.typography.titleMedium)
                        defaultSleepChecklist.forEach { (id, label) ->
                            val checked = id in todayLog.sleepChecklistIds
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (checked) MaterialTheme.colorScheme.secondaryContainer else palette.creamSurface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onToggleSleepItem(id, todayLog.sleepChecklistIds) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(label, style = MaterialTheme.typography.bodyLarge)
                                    Icon(
                                        imageVector = if (checked) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                        contentDescription = if (checked) "Checked" else "Unchecked",
                                        tint = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                    )
                                }
                            }
                        }
                    }
                }

                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = palette.creamSurface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.FamilyRestroom, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Google Family Link Downtime Guide", style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            text = "LifeBuddy respects Android safety and never uses invasive device-lock hacks or blocks emergency calls. " +
                                "To set real OS-level screen downtime and app limits at bedtime:\n" +
                                "1. Open Google Family Link on the parent's phone.\n" +
                                "2. Select your child's profile → Controls → Daily limits & Downtime.\n" +
                                "3. Match the Downtime start time to your LifeBuddy bedtime (${bedtime?.formattedTime() ?: "11:00 PM"}).\n" +
                                "4. Keep Phone / Emergency Calling and LifeBuddy allowed for morning alarms.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    if (showStoryTheater) {
        BedtimeStoryTheaterDialog(
            state = sleepAudioState,
            onSelectStory = onSelectBedtimeStory,
            onToggleStory = onToggleBedtimeStory,
            onJumpParagraph = onJumpStoryParagraph,
            onSelectCadence = onSelectStoryCadence,
            onSelectAmbientTrack = onSelectAmbientTrack,
            onToggleAmbient = onToggleAmbientAudio,
            onStopAll = onStopSleepAudio,
            onDismiss = { showStoryTheater = false }
        )
    }
}

@Composable
fun SleepLockScreen(
    childName: String,
    status: SleepLockStatus,
    morningAlarms: List<ScheduleItem>,
    sleepAudioState: SleepAudioPlaybackState = SleepAudioPlaybackState(),
    onSelectAmbientTrack: (SleepAmbientTrack) -> Unit = {},
    onToggleAmbientAudio: () -> Unit = {},
    onSelectBedtimeStory: (BedtimeStory) -> Unit = {},
    onToggleBedtimeStory: () -> Unit = {},
    onSelectStoryCadence: (StoryVoiceCadence) -> Unit = {},
    onJumpStoryParagraph: (Int) -> Unit = {},
    onSelectSleepTimer: (SleepTimerOption) -> Unit = {},
    onStopSleepAudio: () -> Unit = {},
    onUnlockWithParentPin: (String) -> Boolean
) {
    val palette = LocalWellnessPalette.current
    var showParentUnlockDialog by remember { mutableStateOf(false) }
    var showStoryTheater by remember { mutableStateOf(false) }
    var showBackNotice by remember { mutableStateOf(false) }
    var breathingActive by remember { mutableStateOf(true) }
    var breathCycleSecond by remember { mutableIntStateOf(0) }

    BackHandler {
        showBackNotice = true
        showParentUnlockDialog = true
    }

    LaunchedEffect(breathingActive) {
        if (!breathingActive) {
            breathCycleSecond = 0
            return@LaunchedEffect
        }
        while (true) {
            delay(1000L)
            breathCycleSecond = (breathCycleSecond + 1) % 14
        }
    }

    // 4s inhale (0..3), 4s hold (4..7), 6s exhale (8..13)
    val (breathLabel, breathSub, targetScale) = when {
        !breathingActive -> Triple("Tap Start to Breathe 🌬️", "Slow 4-4-6 belly breaths help your mind get sleepy", 0.88f)
        breathCycleSecond < 4 -> Triple("🌬️ Breathe In Slowly…", "Fill your belly like a soft balloon (${4 - breathCycleSecond}s)", 1.18f)
        breathCycleSecond < 8 -> Triple("✨ Hold Gently…", "Keep your shoulders cozy and relaxed (${8 - breathCycleSecond}s)", 1.18f)
        else -> Triple("😌 Breathe Out Softly…", "Let out a long, peaceful sigh (${14 - breathCycleSecond}s)", 0.82f)
    }

    val bubbleScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = tween(durationMillis = 950, easing = FastOutSlowInEasing),
        label = "sleepBreathingBubble"
    )

    val totalDurationMs = (status.durationHours * 3_600_000L).coerceAtLeast(1L)
    val elapsedFraction = ((totalDurationMs - status.remainingMillis).toFloat() / totalDurationMs.toFloat())
        .coerceIn(0f, 1f)

    val nextMorningAlarm = remember(morningAlarms) {
        morningAlarms
            .filter { it.enabled && it.resolvedType() == ScheduleType.ALARM }
            .minByOrNull { it.hourInt() * 60 + it.minuteInt() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(palette.nightSkyTop, palette.nightSkyBottom)
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = palette.nightCardSurface,
                border = BorderStroke(1.dp, palette.sleepAccent.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = palette.nightMoonGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "🌙 Sleep Lock Active • ${status.startTimeFormatted} to ${status.unlockTimeFormatted}",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.nightTextPrimary
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("🌙", style = MaterialTheme.typography.displayMedium)
                Text(
                    text = "Time to Rest, ${childName.ifBlank { "Buddy" }} ✨",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = palette.nightTextPrimary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "The app is resting for ${status.durationHours} hours so your brain and body can recharge overnight.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.nightTextMuted,
                    textAlign = TextAlign.Center
                )
            }

            if (status.isTamperLocked) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = palette.sunAccent.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, palette.nightMoonGold.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sleep_lock_tamper_banner")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "🛡️ Clock Change Detected — Cheat Protection Active",
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.nightMoonGold
                        )
                        Text(
                            text = status.tamperReason.ifBlank {
                                "Changing the phone's time cannot bypass Sleep Lock. Monotonic timer stays active until a parent enters the PIN."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.nightTextPrimary
                        )
                    }
                }
            }

            if (showBackNotice) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = palette.nightMoonGold.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, palette.nightMoonGold.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "🌙 Sleep Lock stays on until ${status.unlockTimeFormatted}. Ask a parent if you need an emergency PIN unlock.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.nightMoonGold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // Countdown Card
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = palette.nightCardSurface),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sleep_lock_countdown_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (status.isTamperLocked) "🛡️ Tamper-Proof Device Timer" else "⏳ Time Until Auto-Unlock",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.nightTextMuted
                    )
                    Text(
                        text = if (status.isTamperLocked && status.remainingMillis == 0L) {
                            "🔒 Parent PIN Required"
                        } else {
                            formatCountdownHms(status.remainingMillis)
                        },
                        style = if (status.isTamperLocked && status.remainingMillis == 0L) {
                            MaterialTheme.typography.headlineMedium
                        } else {
                            MaterialTheme.typography.displayMedium
                        },
                        fontWeight = FontWeight.Bold,
                        color = palette.nightMoonGold,
                        modifier = Modifier.testTag("sleep_lock_countdown_text")
                    )
                    LinearProgressIndicator(
                        progress = { elapsedFraction },
                        color = palette.sleepAccent,
                        trackColor = palette.nightSkyTop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(50))
                    )
                    Text(
                        text = if (status.isTamperLocked) {
                            "🔐 Keep Automatic Date & Time ON or unlock with Parent PIN"
                        } else {
                            "🔓 Automatically unlocks at ${status.unlockTimeFormatted}"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.nightTextPrimary,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Breathing Guide Card
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = palette.nightCardSurface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "🫧 Sleepy Breathing Guide",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.nightTextPrimary
                    )

                    Box(
                        modifier = Modifier.size(132.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = palette.sleepAccent.copy(alpha = 0.25f),
                            border = BorderStroke(2.dp, palette.sleepAccent.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .size(98.dp)
                                .scale(bubbleScale)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = if (!breathingActive) "😴" else if (breathCycleSecond < 4) "🌬️" else if (breathCycleSecond < 8) "✨" else "😌",
                                    style = MaterialTheme.typography.headlineMedium
                                )
                            }
                        }
                    }

                    Text(
                        text = breathLabel,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.nightMoonGold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = breathSub,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.nightTextMuted,
                        textAlign = TextAlign.Center
                    )

                    FilledTonalButton(
                        onClick = { breathingActive = !breathingActive },
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = palette.sleepAccent.copy(alpha = 0.28f),
                            contentColor = palette.nightTextPrimary
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("sleep_lock_breathing_toggle")
                    ) {
                        Icon(
                            imageVector = if (breathingActive) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = null
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(if (breathingActive) "Pause Breathing" else "Start Breathing Guide")
                    }
                }
            }

            SleepAudioPlayerCard(
                state = sleepAudioState,
                nightMode = true,
                onSelectTrack = onSelectAmbientTrack,
                onToggleAmbient = onToggleAmbientAudio,
                onSelectStory = onSelectBedtimeStory,
                onToggleStory = onToggleBedtimeStory,
                onSelectTimer = onSelectSleepTimer,
                onStopAll = onStopSleepAudio,
                onOpenStoryTheater = { showStoryTheater = true }
            )

            // Morning Alarm Info Card
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = palette.nightCardSurface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = palette.sunAccent.copy(alpha = 0.22f),
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Alarm,
                                contentDescription = null,
                                tint = palette.nightMoonGold
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = if (nextMorningAlarm != null) {
                                "☀️ Morning Alarm: ${nextMorningAlarm.formattedTime()}"
                            } else {
                                "☀️ Morning Auto-Unlock: ${status.unlockTimeFormatted}"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.nightTextPrimary
                        )
                        Text(
                            text = if (nextMorningAlarm != null) {
                                "${nextMorningAlarm.label} • Emergency phone calls always remain available."
                            } else {
                                "Sleep Lock lifts automatically in the morning. Emergency calls always work."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.nightTextMuted
                        )
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            OutlinedButton(
                onClick = { showParentUnlockDialog = true },
                border = BorderStroke(1.dp, palette.nightTextMuted.copy(alpha = 0.45f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = palette.nightTextPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("sleep_lock_parent_unlock_button")
            ) {
                Icon(Icons.Rounded.LockOpen, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("🔐 Parent PIN Emergency Unlock")
            }
        }
    }

    if (showParentUnlockDialog) {
        var pin by remember { mutableStateOf("") }
        var pinError by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showParentUnlockDialog = false },
            title = { Text("Parent Emergency Unlock 🔐") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Enter your 4-digit Parent PIN to unlock LifeBuddy for tonight. Sleep Lock will automatically resume tomorrow at ${status.startTimeFormatted}.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedTextField(
                        value = pin,
                        onValueChange = { input ->
                            if (input.length <= 4 && input.all { it.isDigit() }) {
                                pin = input
                                pinError = null
                            }
                        },
                        label = { Text("4-Digit Parent PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sleep_lock_pin_input")
                    )
                    if (!pinError.isNullOrBlank()) {
                        Text(
                            text = pinError!!,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (onUnlockWithParentPin(pin)) {
                            showParentUnlockDialog = false
                            showBackNotice = false
                        } else {
                            pinError = "Incorrect PIN. Try again."
                        }
                    },
                    enabled = pin.length == 4,
                    modifier = Modifier.testTag("sleep_lock_pin_submit")
                ) {
                    Text("Unlock Tonight")
                }
            },
            dismissButton = {
                TextButton(onClick = { showParentUnlockDialog = false }) {
                    Text("Keep Sleeping 🌙")
                }
            }
        )
    }

    if (showStoryTheater) {
        BedtimeStoryTheaterDialog(
            state = sleepAudioState,
            onSelectStory = onSelectBedtimeStory,
            onToggleStory = onToggleBedtimeStory,
            onJumpParagraph = onJumpStoryParagraph,
            onSelectCadence = onSelectStoryCadence,
            onSelectAmbientTrack = onSelectAmbientTrack,
            onToggleAmbient = onToggleAmbientAudio,
            onStopAll = onStopSleepAudio,
            onDismiss = { showStoryTheater = false }
        )
    }
}

