package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.model.AchievementBadge
import com.example.model.DailyHabitLog
import com.example.model.MascotConfig
import com.example.model.MascotMood
import com.example.model.UserProfile
import com.example.ui.theme.LocalWellnessPalette
import com.example.viewmodel.BuddyChatMessage
import com.example.viewmodel.LiveVoiceState
import com.example.viewmodel.MascotImageGenState
import com.example.viewmodel.MascotUpdateState

@Composable
fun ProgressAndBuddyScreen(
    profile: UserProfile,
    habitLogs: List<DailyHabitLog>,
    achievements: List<AchievementBadge>,
    mascot: MascotConfig,
    mascotMood: MascotMood,
    mascotUpdateState: MascotUpdateState,
    mascotImageGenState: MascotImageGenState = MascotImageGenState.Idle,
    chatMessages: List<BuddyChatMessage>,
    isChatSending: Boolean,
    chatError: String?,
    liveVoiceState: LiveVoiceState = LiveVoiceState.Idle,
    initialTab: Int = 0,
    isOnline: Boolean = true,
    onSaveMascot: (MascotConfig) -> Unit,
    onRefreshMascotUpdate: () -> Unit,
    onGenerateMascotFromImage: (Uri?, String) -> Unit = { _, _ -> },
    onResetMascotImageGen: () -> Unit = {},
    onSendChat: (String) -> Unit,
    onSpeakReply: (String) -> Unit = {},
    onStartLiveVoice: () -> Unit = {},
    onStopLiveVoice: () -> Unit = {},
    onDismissLiveVoiceError: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }

    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        LazyRow(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                FilterChip(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    label = { Text("Progress 🌟") }
                )
            }
            item {
                FilterChip(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    label = { Text("Mascot Studio 🐾") },
                    modifier = Modifier.testTag("mascot_studio_tab")
                )
            }
            item {
                FilterChip(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    label = { Text("LifeBuddy Chat 💬") },
                    modifier = Modifier.testTag("buddy_chat_tab")
                )
            }
        }

        when (selectedTab) {
            0 -> ProgressOverviewContent(
                profile = profile,
                habitLogs = habitLogs,
                achievements = achievements,
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize()
            )
            1 -> MascotStudioContent(
                mascot = mascot,
                mood = mascotMood,
                updateState = mascotUpdateState,
                mascotImageGenState = mascotImageGenState,
                onSaveMascot = onSaveMascot,
                onRefreshUpdate = onRefreshMascotUpdate,
                onGenerateMascotFromImage = onGenerateMascotFromImage,
                onResetMascotImageGen = onResetMascotImageGen,
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize()
            )
            else -> BuddyChatContent(
                childName = profile.childName,
                messages = chatMessages,
                isSending = isChatSending,
                errorMessage = chatError,
                liveVoiceState = liveVoiceState,
                isOnline = isOnline,
                onSend = onSendChat,
                onSpeakReply = onSpeakReply,
                onStartLiveVoice = onStartLiveVoice,
                onStopLiveVoice = onStopLiveVoice,
                onDismissLiveVoiceError = onDismissLiveVoiceError,
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize()
            )
        }
    }
}

@Composable
private fun ProgressOverviewContent(
    profile: UserProfile,
    habitLogs: List<DailyHabitLog>,
    achievements: List<AchievementBadge>,
    modifier: Modifier = Modifier
) {
    val palette = LocalWellnessPalette.current
    val totalWater = habitLogs.sumOf { it.waterCompletedCount }
    val totalMovement = habitLogs.sumOf { it.movementCount }
    val totalMorning = habitLogs.count { it.morningRoutineDone }
    val totalBedtime = habitLogs.count { it.bedtimeRoutineDone }
    val recentLogs = remember(habitLogs) { habitLogs.take(7).reversed() }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = palette.heroStart.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Positive Habit Summary 🌿", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "Every healthy step counts—never worry if you miss a day!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatBadgeBox("💧", "$totalWater", "Water", Modifier.weight(1f))
                        StatBadgeBox("☀️", "$totalMorning", "Mornings", Modifier.weight(1f))
                        StatBadgeBox("🏃", "$totalMovement", "Moves", Modifier.weight(1f))
                        StatBadgeBox("🌙", "$totalBedtime", "Bedtimes", Modifier.weight(1f))
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("7-Day Hydration & Activity Rhythm 📊", style = MaterialTheme.typography.titleMedium)
                    val barColor = MaterialTheme.colorScheme.primary
                    val trackColor = MaterialTheme.colorScheme.surfaceVariant
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                    ) {
                        val bars = 7
                        val slotWidth = size.width / bars
                        val barWidth = (slotWidth * 0.48f).coerceAtMost(36.dp.toPx())
                        for (i in 0 until bars) {
                            val log = recentLogs.getOrNull(i)
                            val score = if (log == null) 0f else {
                                ((log.waterCompletedCount + log.movementCount + if (log.bedtimeRoutineDone) 1 else 0) / 6f)
                                    .coerceIn(0.15f, 1f)
                            }
                            val x = slotWidth * i + (slotWidth - barWidth) / 2f
                            drawRoundRect(
                                color = trackColor,
                                topLeft = Offset(x, 0f),
                                size = Size(barWidth, size.height),
                                cornerRadius = CornerRadius(14f, 14f)
                            )
                            if (score > 0f) {
                                val bh = size.height * score
                                drawRoundRect(
                                    color = barColor,
                                    topLeft = Offset(x, size.height - bh),
                                    size = Size(barWidth, bh),
                                    cornerRadius = CornerRadius(14f, 14f)
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        for (i in 0 until 7) {
                            val label = recentLogs.getOrNull(i)?.dateKey?.takeLast(2) ?: "—"
                            Text(label, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        if (profile.familyRewardText.isNotBlank()) {
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = palette.sunSoft),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("🎁", style = MaterialTheme.typography.headlineMedium)
                        Column {
                            Text("Family Goal Reward (${profile.weeklyGoalDays} days)", style = MaterialTheme.typography.titleMedium)
                            Text(profile.familyRewardText, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }

        item {
            Text("Achievement Badges 🏆", style = MaterialTheme.typography.titleLarge)
        }

        items(achievements, key = { it.id }) { badge ->
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (badge.unlocked) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.size(50.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(badge.emoji, style = MaterialTheme.typography.headlineSmall)
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = badge.title + if (badge.unlocked) " ✨" else "",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = badge.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (badge.rewardNote.isNotBlank()) {
                            Text(
                                text = "Reward: ${badge.rewardNote}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Text(
                        text = if (badge.unlocked) "Unlocked" else "Goal: ${badge.targetCount}",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (badge.unlocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun StatBadgeBox(emoji: String, value: String, label: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(emoji, style = MaterialTheme.typography.titleMedium)
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun BuddyChatContent(
    childName: String,
    messages: List<BuddyChatMessage>,
    isSending: Boolean,
    errorMessage: String?,
    liveVoiceState: LiveVoiceState,
    isOnline: Boolean,
    onSend: (String) -> Unit,
    onSpeakReply: (String) -> Unit,
    onStartLiveVoice: () -> Unit,
    onStopLiveVoice: () -> Unit,
    onDismissLiveVoiceError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val palette = LocalWellnessPalette.current
    var draft by remember { mutableStateOf("") }
    var micPermissionNotice by remember { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()
    val starterPrompts = listOf(
        "Give me a 1-minute stretch! 🙆",
        "Tell me a calm bedtime story 🌙",
        "Why does drinking water help? 💧",
        "Fun outdoor break idea 🌳"
    )

    DisposableEffect(Unit) {
        onDispose { onStopLiveVoice() }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            micPermissionNotice = null
            onStartLiveVoice()
        } else {
            micPermissionNotice = "Microphone permission is needed to talk live with LifeBuddy! 🎙️"
        }
    }

    val onVoiceToggleClick = {
        if (liveVoiceState is LiveVoiceState.Active || liveVoiceState is LiveVoiceState.Connecting) {
            onStopLiveVoice()
        } else {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                micPermissionNotice = null
                onStartLiveVoice()
            } else {
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Column(modifier = modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_wellness_buddy),
                    contentDescription = "LifeBuddy AI Mascot",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isOnline) "LifeBuddy Wellness Chat ✨" else "LifeBuddy Chat (Offline Buddy ✈️)",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = if (isOnline) {
                            "Friendly text & Live Voice buddy for $childName"
                        } else {
                            "Offline Text & Device Voice Buddy ready for $childName 🎙️"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                val isVoiceOn = liveVoiceState is LiveVoiceState.Active || liveVoiceState is LiveVoiceState.Connecting
                FilledTonalButton(
                    onClick = onVoiceToggleClick,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = if (isVoiceOn) {
                            MaterialTheme.colorScheme.errorContainer
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        }
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("buddy_live_voice_button")
                ) {
                    Icon(
                        imageVector = if (isVoiceOn) Icons.Rounded.Stop else Icons.Rounded.Mic,
                        contentDescription = if (isVoiceOn) "Stop Live Voice" else "Start Live Voice",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(if (isVoiceOn) "End" else "Voice 🎙️")
                }
            }
        }

        AnimatedVisibility(visible = liveVoiceState !is LiveVoiceState.Idle || !micPermissionNotice.isNullOrBlank()) {
            Spacer(Modifier.height(8.dp))
            when {
                !micPermissionNotice.isNullOrBlank() -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = palette.sunSoft,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                    ) {
                        Text(
                            text = micPermissionNotice!!,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
                liveVoiceState is LiveVoiceState.Connecting -> {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = palette.waterSoft,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                            .testTag("buddy_live_voice_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                            Text(
                                text = "Connecting Live Voice Buddy... 🎙️✨",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(onClick = onStopLiveVoice) {
                                Text("Cancel")
                            }
                        }
                    }
                }
                liveVoiceState is LiveVoiceState.Active -> {
                    val pulseTransition = rememberInfiniteTransition(label = "voicePulse")
                    val pulseAlpha by pulseTransition.animateFloat(
                        initialValue = 0.45f,
                        targetValue = 1f,
                        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
                        label = "pulseAlpha"
                    )
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                            .testTag("buddy_live_voice_banner")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.GraphicEq,
                                        contentDescription = "Live Voice Active",
                                        tint = MaterialTheme.colorScheme.primary.copy(alpha = pulseAlpha)
                                    )
                                    Text(
                                        text = if (liveVoiceState.isOfflineMode) {
                                            "Offline Voice Buddy Active ✈️🎙️"
                                        } else {
                                            "Live Voice Active 🎙️"
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                OutlinedButton(
                                    onClick = onStopLiveVoice,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("buddy_stop_live_voice_button")
                                ) {
                                    Text("End Voice")
                                }
                            }
                            if (liveVoiceState.userTranscript.isNotBlank()) {
                                Text(
                                    text = "You: ${liveVoiceState.userTranscript}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            if (liveVoiceState.buddyTranscript.isNotBlank()) {
                                Text(
                                    text = "LifeBuddy: ${liveVoiceState.buddyTranscript}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }
                liveVoiceState is LiveVoiceState.Error -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = liveVoiceState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(onClick = onDismissLiveVoiceError) {
                                Text("OK")
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(starterPrompts) { prompt ->
                SuggestionChip(
                    onClick = { if (!isSending) onSend(prompt) },
                    label = { Text(prompt) }
                )
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (msg.fromUser) Arrangement.End else Arrangement.Start
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (msg.fromUser) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        tonalElevation = 1.dp,
                        modifier = Modifier.widthIn(max = 300.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = msg.text.ifBlank { "..." },
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (msg.fromUser) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                            if (!msg.fromUser && !msg.isStreaming && msg.text.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    OutlinedButton(
                                        onClick = { onSpeakReply(msg.text) },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                        modifier = Modifier.height(34.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                            contentDescription = "Read reply aloud",
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text("Listen", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (!errorMessage.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            ) {
                Text(
                    text = errorMessage,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                placeholder = { Text("Ask LifeBuddy anything healthy...") },
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("buddy_chat_input")
            )
            FilledIconButton(
                onClick = {
                    val toSend = draft
                    draft = ""
                    onSend(toSend)
                },
                enabled = !isSending && draft.isNotBlank(),
                modifier = Modifier
                    .size(52.dp)
                    .testTag("buddy_chat_send")
            ) {
                if (isChatSendingOrLoading(isSending)) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send message")
                }
            }
        }
    }
}

private fun isChatSendingOrLoading(sending: Boolean): Boolean = sending
