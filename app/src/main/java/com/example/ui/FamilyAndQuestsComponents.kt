package com.example.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import com.example.ui.theme.LucideIcons
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.DailyQuest
import com.example.model.DreamCheckInEntry
import com.example.model.FREEZE_SHIELD_COST_STARS
import com.example.model.FamilyKidProfile
import com.example.model.FamilyLeaderboardEntry
import com.example.model.FamilyRegistry
import com.example.model.MAX_FREEZE_SHIELDS
import com.example.model.MorningMood
import com.example.model.MorningSummaryState
import com.example.model.StreakState
import com.example.ui.theme.LocalWellnessPalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun KidSwitcherPill(
    registry: FamilyRegistry,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeKid = registry.kids.firstOrNull { it.id == registry.activeKidId } ?: registry.kids.firstOrNull()
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .testTag("kid_switcher_pill")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(activeKid?.avatarEmoji ?: "🌿", style = MaterialTheme.typography.titleSmall)
            Text(
                text = if (registry.kids.size > 1) {
                    "${activeKid?.name ?: "Buddy"} (${registry.kids.size} kids)"
                } else {
                    "${activeKid?.name ?: "Buddy"} • Switch / Add Kid"
                },
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Icon(
                imageVector = LucideIcons.ChevronDown,
                contentDescription = "Switch kid profile",
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
fun FamilyKidSwitcherDialog(
    registry: FamilyRegistry,
    onSwitchWithPin: (kidId: String, pin: String) -> Boolean,
    onAddKidWithPin: (name: String, emoji: String, pin: String) -> Boolean,
    onDismiss: () -> Unit
) {
    var selectedTargetKid by remember { mutableStateOf<FamilyKidProfile?>(null) }
    var creatingNew by remember { mutableStateOf(false) }
    var newKidName by remember { mutableStateOf("") }
    var newKidEmoji by remember { mutableStateOf("🦊") }
    var pin by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf<String?>(null) }
    val avatarChoices = listOf("🌿", "🦊", "🐻", "🐰", "🦕", "🚀", "🌟", "🌈")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                when {
                    creatingNew -> "Add Family Kid Profile"
                    selectedTargetKid != null -> "Switch to ${selectedTargetKid?.name}"
                    else -> "Family Kid Profiles"
                }
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!creatingNew && selectedTargetKid == null) {
                    Text(
                        text = "Pick a child profile or add a sibling (protected by Parent 4-Digit PIN).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    registry.kids.forEach { kid ->
                        val isActive = kid.id == registry.activeKidId
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isActive) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(enabled = !isActive) {
                                    selectedTargetKid = kid
                                    pin = ""
                                    pinError = null
                                }
                                .testTag("switch_kid_row_${kid.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(kid.avatarEmoji, style = MaterialTheme.typography.headlineSmall)
                                    Text(
                                        text = kid.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Text(
                                    text = if (isActive) "Active" else "Switch",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            creatingNew = true
                            pin = ""
                            pinError = null
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("add_family_kid_start")
                    ) {
                        Icon(LucideIcons.Plus, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add New Child Profile")
                    }
                } else {
                    if (creatingNew) {
                        OutlinedTextField(
                            value = newKidName,
                            onValueChange = { newKidName = it.take(24) },
                            label = { Text("Child Name") },
                            placeholder = { Text("e.g., Leo") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("new_kid_name_input")
                        )
                        Text("Pick Avatar Emoji:", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(avatarChoices) { emoji ->
                                FilterChip(
                                    selected = newKidEmoji == emoji,
                                    onClick = { newKidEmoji = emoji },
                                    label = { Text(emoji, style = MaterialTheme.typography.titleMedium) }
                                )
                            }
                        }
                    } else {
                        Text(
                            text = "Enter Parent PIN to switch to ${selectedTargetKid?.avatarEmoji} ${selectedTargetKid?.name}.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    OutlinedTextField(
                        value = pin,
                        onValueChange = { raw ->
                            if (raw.length <= 4 && raw.all { it.isDigit() }) {
                                pin = raw
                                pinError = null
                            }
                        },
                        label = { Text("4-Digit Parent PIN (Default: 1234)") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("kid_switcher_pin_input")
                    )
                    if (!pinError.isNullOrBlank()) {
                        Text(
                            text = pinError!!,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (creatingNew || selectedTargetKid != null) {
                Button(
                    onClick = {
                        val ok = if (creatingNew) {
                            onAddKidWithPin(newKidName, newKidEmoji, pin)
                        } else {
                            onSwitchWithPin(selectedTargetKid!!.id, pin)
                        }
                        if (ok) {
                            onDismiss()
                        } else {
                            pinError = "Incorrect 4-digit Parent PIN."
                        }
                    },
                    enabled = pin.length == 4 && (!creatingNew || newKidName.isNotBlank()),
                    modifier = Modifier.testTag("kid_switcher_confirm_button")
                ) {
                    Text(if (creatingNew) "Create & Switch" else "Switch Profile")
                }
            } else {
                TextButton(onClick = onDismiss) { Text("Done") }
            }
        },
        dismissButton = {
            if (creatingNew || selectedTargetKid != null) {
                TextButton(
                    onClick = {
                        creatingNew = false
                        selectedTargetKid = null
                        pin = ""
                        pinError = null
                    }
                ) { Text("Back") }
            }
        }
    )
}

@Composable
fun StreakAndShieldBanner(
    streakState: StreakState,
    starBalance: Int,
    onBuyShieldClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalWellnessPalette.current
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = palette.sunSoft.copy(alpha = 0.72f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("streak_shield_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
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
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = LucideIcons.Flame,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = "${streakState.currentStreakDays}-Day Habit Streak",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Best: ${streakState.longestStreakDays}d • ${streakState.freezeShieldCount}/$MAX_FREEZE_SHIELDS Freeze Shields",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (streakState.freezeShieldCount < MAX_FREEZE_SHIELDS) {
                FilledTonalButton(
                    onClick = onBuyShieldClick,
                    enabled = starBalance >= FREEZE_SHIELD_COST_STARS,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .height(44.dp)
                        .testTag("buy_freeze_shield_quick")
                ) {
                    Icon(LucideIcons.Shield, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("${FREEZE_SHIELD_COST_STARS}")
                }
            }
        }
    }
}

@Composable
fun MorningSummaryAndDreamCard(
    summary: MorningSummaryState,
    childName: String,
    onSaveDreamCheckIn: (MorningMood, String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalWellnessPalette.current
    var selectedMood by remember { mutableStateOf(MorningMood.ENERGIZED) }
    var dreamNote by remember { mutableStateOf("") }

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = palette.heroStart.copy(alpha = 0.35f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("morning_summary_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Good Morning, $childName",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (summary.sleepStarsEarnedToday > 0) {
                            "Slept ${summary.sleepHoursLabel} safely • Earned +${summary.sleepStarsEarnedToday} Stars"
                        } else {
                            "How are you feeling this morning? (+5 Stars Dream Check-In)"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(40.dp)) {
                    Icon(LucideIcons.X, contentDescription = "Dismiss morning summary")
                }
            }

            if (!summary.checkInDone) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(MorningMood.entries) { mood ->
                        FilterChip(
                            selected = selectedMood == mood,
                            onClick = { selectedMood = mood },
                            label = { Text("${mood.emoji} ${mood.label}") }
                        )
                    }
                }
                OutlinedTextField(
                    value = dreamNote,
                    onValueChange = { dreamNote = it.take(140) },
                    label = { Text("Dream or morning thought (optional)") },
                    placeholder = { Text("e.g., I dreamed about riding a friendly cloud") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("morning_dream_input")
                )
                Button(
                    onClick = {
                        onSaveDreamCheckIn(selectedMood, dreamNote)
                        dreamNote = ""
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("save_morning_checkin_button")
                ) {
                    Text("Save Morning Check-In (+5 Stars)")
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = LucideIcons.CircleCheck,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Today's Morning & Dream Check-In is saved.",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
fun DailyQuestsCard(
    quests: List<DailyQuest>,
    onClaimQuest: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (quests.isEmpty()) return
    val palette = LocalWellnessPalette.current
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = palette.creamSurface),
        modifier = modifier
            .fillMaxWidth()
            .testTag("daily_quests_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(LucideIcons.Sparkles, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Text(
                    text = "Today's Bonus Quests",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            quests.forEach { quest ->
                val progress = (quest.currentCount.toFloat() / quest.targetCount.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(quest.emoji, style = MaterialTheme.typography.titleLarge)
                                Column {
                                    Text(
                                        text = quest.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "${quest.currentCount.coerceAtMost(quest.targetCount)} / ${quest.targetCount} • +${quest.rewardStars} Stars",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            when {
                                quest.claimed -> {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            LucideIcons.CircleCheck,
                                            contentDescription = "Quest claimed",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = "Done",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                quest.canClaim -> {
                                    Button(
                                        onClick = { onClaimQuest(quest.id) },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                        modifier = Modifier
                                            .height(42.dp)
                                            .testTag("claim_quest_${quest.id}")
                                    ) {
                                        Text("Claim +${quest.rewardStars}")
                                    }
                                }
                                else -> {
                                    Text(
                                        text = "In Progress",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(50))
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FamilyLeaderboardCard(
    entries: List<FamilyLeaderboardEntry>,
    modifier: Modifier = Modifier
) {
    if (entries.isEmpty()) return
    val palette = LocalWellnessPalette.current
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = palette.waterSoft.copy(alpha = 0.65f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("family_leaderboard_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(LucideIcons.Award, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Text(
                    text = "Family Star & Streak Leaderboard",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            entries.forEachIndexed { idx, entry ->
                val medal = when (idx) {
                    0 -> "🥇"
                    1 -> "🥈"
                    2 -> "🥉"
                    else -> "🌟"
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (entry.isCurrentKid) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(medal, style = MaterialTheme.typography.titleMedium)
                            Text(entry.avatarEmoji, style = MaterialTheme.typography.titleLarge)
                            Column {
                                Text(
                                    text = if (entry.isCurrentKid) "${entry.name} (Active)" else entry.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${entry.currentStreakDays}d streak • ${entry.waterToday} cups today",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Text(
                            text = "${entry.totalStars} Stars",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DreamJournalHistoryCard(
    entries: List<DreamCheckInEntry>,
    modifier: Modifier = Modifier
) {
    val palette = LocalWellnessPalette.current
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = palette.sleepSoft),
        modifier = modifier
            .fillMaxWidth()
            .testTag("dream_journal_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(LucideIcons.Sun, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Text("Morning & Dream Journal", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            if (entries.isEmpty()) {
                Text(
                    text = "Share your morning mood on Home to record your first dream note!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                entries.take(5).forEach { entry ->
                    val dateStr = remember(entry.timestampMillis) {
                        SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(entry.timestampMillis))
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(entry.mood.emoji, style = MaterialTheme.typography.titleLarge)
                            Column {
                                Text(
                                    text = "${entry.mood.label} • $dateStr",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (entry.note.isNotBlank()) {
                                    Text(entry.note, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
