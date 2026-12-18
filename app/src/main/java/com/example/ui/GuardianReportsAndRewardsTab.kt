package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.ui.theme.LucideIcons
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.LifeBuddyRepository
import com.example.model.AutoDigestFrequency
import com.example.model.BuddyRewardItem
import com.example.model.DailyHabitLog
import com.example.model.DailyScreenTimeState
import com.example.model.FamilyLeaderboardEntry
import com.example.model.FamilyRegistry
import com.example.model.GuardianPasscodeVaultRecord
import com.example.model.HabitLockdownConfig
import com.example.model.HabitLockdownState
import com.example.model.RotatingPasscodeState
import com.example.model.StarRewardsState
import com.example.model.TamperEvent
import com.example.model.WeeklyWellnessReport
import com.example.model.isValidEmailFormat
import com.example.ui.theme.LocalWellnessPalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun GuardianReportsAndRewardsTab(
    report: WeeklyWellnessReport,
    tamperEvents: List<TamperEvent>,
    starRewardsState: StarRewardsState,
    familyRegistry: FamilyRegistry = FamilyRegistry(),
    familyLeaderboard: List<FamilyLeaderboardEntry> = emptyList(),
    habitLockdownConfig: HabitLockdownConfig = HabitLockdownConfig(),
    habitLockdownState: HabitLockdownState = HabitLockdownState(),
    rotatingPasscodeState: RotatingPasscodeState = RotatingPasscodeState(),
    parentVaultRecord: GuardianPasscodeVaultRecord? = null,
    onClearTamperEvents: () -> Unit,
    onSaveRewardItem: (BuddyRewardItem) -> Unit,
    onDeleteRewardItem: (String) -> Unit,
    onSwitchKid: (String) -> Unit = {},
    onAddKid: (String, String) -> Unit = { _, _ -> },
    onDeleteKid: (String) -> Unit = {},
    onSaveHabitLockdownConfig: (HabitLockdownConfig) -> Unit = {},
    onConnectGmailAutoSend: () -> Unit = {},
    onManualRotatePasscode: () -> Unit = {},
    onTriggerMissedHabitTest: () -> Unit = {},
    onUnlockHabitLockdown: () -> Unit = {},
    habitLogs: List<DailyHabitLog> = emptyList(),
    screenTime: DailyScreenTimeState = DailyScreenTimeState(),
    todayKey: String = LifeBuddyRepository.todayDateKey(),
    onSendTestEmail: ((String, (Boolean, String) -> Unit) -> Unit)? = null,
    onSendDigestNow: ((Boolean, String) -> Unit) -> Unit = { _ -> },
    onUpdateAutoDigestFrequency: (AutoDigestFrequency) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = LocalWellnessPalette.current
    var rewardTitle by remember { mutableStateOf("") }
    var rewardEmoji by remember { mutableStateOf("🎁") }
    var rewardDesc by remember { mutableStateOf("") }
    var rewardCost by remember { mutableIntStateOf(40) }

    var newKidName by remember { mutableStateOf("") }
    var newKidEmoji by remember { mutableStateOf("🦊") }
    val kidEmojiChoices = listOf("🌿", "🦊", "🐻", "🐰", "🦕", "🚀", "🌟", "🌈")

    var lockdownEnabled by remember(habitLockdownConfig.enabled) { mutableStateOf(habitLockdownConfig.enabled) }
    var lockdownThreshold by remember(habitLockdownConfig.missedThreshold) {
        mutableIntStateOf(habitLockdownConfig.clampedThreshold)
    }
    var guardianEmailDraft by remember(habitLockdownConfig.guardianEmail) {
        mutableStateOf(habitLockdownConfig.guardianEmail)
    }
    var isSendingDigestNow by remember { mutableStateOf(false) }
    var digestSendFeedback by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    LazyColumn(
        modifier = modifier.testTag("guardian_reports_lazy_column"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. 7-Day Weekly Wellness Digest
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = palette.heroStart.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("guardian_weekly_digest_card")
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("7-Day Wellness Digest", style = MaterialTheme.typography.titleLarge)
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "${report.consistencyPercent}% Week",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DigestMetricBox(LucideIcons.Droplet, "${report.totalWaterGlasses}", "Water", Modifier.weight(1f))
                        DigestMetricBox(LucideIcons.Activity, "${report.totalMovementBreaks}", "Moves", Modifier.weight(1f))
                        DigestMetricBox(LucideIcons.CheckSquare, "${report.totalRoutinesDone}", "Routines", Modifier.weight(1f))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DigestMetricBox(LucideIcons.Moon, "${report.sleepNightsCompleted}", "Bedtimes", Modifier.weight(1f))
                        DigestMetricBox(LucideIcons.Star, "${report.starsEarnedThisWeek}", "Stars/Wk", Modifier.weight(1f))
                        DigestMetricBox(LucideIcons.Shield, "${report.tamperAlertCount}", "Alerts/Wk", Modifier.weight(1f))
                    }

                    Text(
                        text = "📬 Auto-Digest Email Schedule",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(AutoDigestFrequency.entries) { freq ->
                            FilterChip(
                                selected = habitLockdownConfig.autoDigestFrequency == freq,
                                onClick = { onUpdateAutoDigestFrequency(freq) },
                                label = {
                                    Text(
                                        when (freq) {
                                            AutoDigestFrequency.OFF -> "Off"
                                            AutoDigestFrequency.DAILY -> "Daily"
                                            AutoDigestFrequency.WEEKLY -> "Weekly"
                                        }
                                    )
                                },
                                modifier = Modifier.testTag("digest_freq_${freq.name.lowercase()}")
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            if (!isSendingDigestNow) {
                                isSendingDigestNow = true
                                digestSendFeedback = null
                                onSendDigestNow { ok, msg ->
                                    isSendingDigestNow = false
                                    digestSendFeedback = ok to msg
                                }
                            }
                        },
                        enabled = !isSendingDigestNow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("guardian_send_digest_button")
                    ) {
                        if (isSendingDigestNow) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text("Sending Digest...")
                        } else {
                            Icon(LucideIcons.Mail, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("📊 Send Digest Now")
                        }
                    }

                    val feedback = digestSendFeedback
                    if (feedback != null) {
                        Text(
                            text = "${if (feedback.first) "✅" else "⚠️"} ${feedback.second}",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (feedback.first) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                            modifier = Modifier.testTag("guardian_digest_feedback")
                        )
                    } else if (habitLockdownConfig.lastDigestStatus.isNotBlank()) {
                        Text(
                            text = habitLockdownConfig.lastDigestStatus,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 1a-2. Interactive 7-Day Wellness Charts
        item {
            InteractiveWellnessChartCard(
                logs = habitLogs,
                screenTime = screenTime,
                todayKey = todayKey
            )
        }

        // 1b. Family Star Leaderboard
        if (familyLeaderboard.isNotEmpty()) {
            item {
                FamilyLeaderboardCard(entries = familyLeaderboard)
            }
        }

        // 1c. Multi-Kid Family Profiles Manager
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("guardian_family_profiles_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Multi-Kid Family Profiles", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    familyRegistry.kids.forEach { kid ->
                        val isActive = kid.id == familyRegistry.activeKidId
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f) else palette.creamSurface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(kid.avatarEmoji, style = MaterialTheme.typography.titleLarge)
                                    Text(kid.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    if (isActive) {
                                        Text("Active", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                    } else {
                                        OutlinedButton(onClick = { onSwitchKid(kid.id) }) {
                                            Text("Switch")
                                        }
                                    }
                                    if (familyRegistry.kids.size > 1) {
                                        IconButton(
                                            onClick = { onDeleteKid(kid.id) },
                                            modifier = Modifier.size(40.dp)
                                        ) {
                                            Icon(LucideIcons.Trash2, contentDescription = "Delete kid profile", modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newKidName,
                            onValueChange = { newKidName = it.take(24) },
                            label = { Text("New Child Name") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("guardian_new_kid_name")
                        )
                        Button(
                            onClick = {
                                if (newKidName.isNotBlank()) {
                                    onAddKid(newKidName.trim(), newKidEmoji)
                                    newKidName = ""
                                }
                            },
                            enabled = newKidName.isNotBlank(),
                            modifier = Modifier
                                .height(52.dp)
                                .testTag("guardian_add_kid_button")
                        ) {
                            Icon(LucideIcons.Plus, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add")
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(kidEmojiChoices) { em ->
                            FilterChip(
                                selected = newKidEmoji == em,
                                onClick = { newKidEmoji = em },
                                label = { Text(em) }
                            )
                        }
                    }
                }
            }
        }

        // 1c-2. Parent One-Time Passcode Vault & Auto-Email
        item {
            GuardianPasscodeVaultCard(
                rotatingPasscodeState = rotatingPasscodeState,
                parentVaultRecord = parentVaultRecord,
                guardianEmail = habitLockdownConfig.guardianEmail,
                gmailConnected = habitLockdownConfig.gmailConnected,
                onSaveRecipientEmail = { newEmail ->
                    guardianEmailDraft = newEmail
                    onSaveHabitLockdownConfig(
                        habitLockdownConfig.copy(guardianEmail = newEmail)
                    )
                },
                onConnectGmail = onConnectGmailAutoSend,
                onRotateAndEmailNow = onManualRotatePasscode,
                onSendTestEmail = onSendTestEmail
            )
        }

        // 1d. Habit Lockdown & Guardian Email Passcode
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = palette.waterSoft.copy(alpha = 0.7f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("guardian_habit_lockdown_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Habit Lockdown & Email Passcode", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                text = "Locks LifeBuddy and guarded apps after $lockdownThreshold missed water/habit check-ins until Parent enters the rotating 6-digit passcode emailed to your inbox.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = lockdownEnabled,
                            onCheckedChange = {
                                lockdownEnabled = it
                                onSaveHabitLockdownConfig(
                                    habitLockdownConfig.copy(
                                        enabled = it,
                                        missedThreshold = lockdownThreshold,
                                        guardianEmail = guardianEmailDraft.trim()
                                    )
                                )
                            },
                            modifier = Modifier.testTag("lockdown_enabled_switch")
                        )
                    }

                    Text("Trigger Lockdown After: $lockdownThreshold missed check-in(s)", style = MaterialTheme.typography.labelLarge)
                    Slider(
                        value = lockdownThreshold.toFloat(),
                        onValueChange = { lockdownThreshold = it.roundToInt().coerceIn(1, 5) },
                        valueRange = 1f..5f,
                        steps = 3
                    )

                    OutlinedTextField(
                        value = guardianEmailDraft,
                        onValueChange = { guardianEmailDraft = it.take(120) },
                        label = { Text("Guardian Passcode Email") },
                        placeholder = { Text("parent@example.com") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("guardian_lockdown_email_input")
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                onSaveHabitLockdownConfig(
                                    habitLockdownConfig.copy(
                                        enabled = lockdownEnabled,
                                        missedThreshold = lockdownThreshold,
                                        guardianEmail = guardianEmailDraft.trim()
                                    )
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("save_lockdown_config_button")
                        ) {
                            Text("Save Rules & Email")
                        }
                        FilledTonalButton(
                            onClick = onConnectGmailAutoSend,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("connect_gmail_autosend_button")
                        ) {
                            Icon(LucideIcons.Mail, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (habitLockdownConfig.gmailConnected) "Gmail Connected" else "Connect Gmail")
                        }
                    }

                    if (guardianEmailDraft.isNotBlank() && !isValidEmailFormat(guardianEmailDraft)) {
                        Text(
                            text = "Please enter a valid email address so passcodes can be delivered.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Today's Missed Count: ${habitLockdownState.missedCountToday} / $lockdownThreshold",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (habitLockdownState.lastEmailStatus.isNotBlank()) {
                                    Text(
                                        text = habitLockdownState.lastEmailStatus,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (habitLockdownState.isLocked) {
                                OutlinedButton(onClick = onUnlockHabitLockdown) {
                                    Icon(LucideIcons.Unlock, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Unlock")
                                }
                            } else {
                                OutlinedButton(
                                    onClick = onTriggerMissedHabitTest,
                                    modifier = Modifier.testTag("test_missed_lockdown_button")
                                ) {
                                    Icon(LucideIcons.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Test Miss")
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Security & Tamper Alerts Log
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("guardian_tamper_log_card")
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(LucideIcons.ShieldCheck, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Security & Tamper Alerts", style = MaterialTheme.typography.titleMedium)
                        }
                        if (tamperEvents.isNotEmpty()) {
                            OutlinedButton(
                                onClick = onClearTamperEvents,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("clear_tamper_log_button")
                            ) {
                                Text("Clear")
                            }
                        }
                    }
                    if (tamperEvents.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "All clear — no clock changes, manual-time reboots, or reused video clips detected.",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    } else {
                        tamperEvents.take(12).forEach { ev ->
                            val dateStr = remember(ev.timestampMillis) {
                                SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(ev.timestampMillis))
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = palette.sunSoft.copy(alpha = 0.7f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Text(ev.type.emoji, style = MaterialTheme.typography.titleLarge)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${ev.type.label} • $dateStr",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = ev.message,
                                            style = MaterialTheme.typography.bodySmall,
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

        // 3. Manage Buddy Rewards Shop
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = palette.creamSurface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Add Treat to Rewards Shop (Balance: ${starRewardsState.starBalance} Stars)",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = rewardEmoji,
                            onValueChange = { rewardEmoji = it.take(4) },
                            label = { Text("Emoji") },
                            singleLine = true,
                            modifier = Modifier.width(84.dp)
                        )
                        OutlinedTextField(
                            value = rewardTitle,
                            onValueChange = { rewardTitle = it.take(50) },
                            label = { Text("Treat Title") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = rewardDesc,
                        onValueChange = { rewardDesc = it.take(90) },
                        label = { Text("Short description (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Cost: $rewardCost Stars", style = MaterialTheme.typography.labelLarge)
                    Slider(
                        value = rewardCost.toFloat(),
                        onValueChange = { rewardCost = ((it / 5f).roundToInt() * 5).coerceIn(10, 200) },
                        valueRange = 10f..200f
                    )
                    Button(
                        onClick = {
                            if (rewardTitle.isNotBlank()) {
                                onSaveRewardItem(
                                    BuddyRewardItem(
                                        id = "rew_${System.currentTimeMillis()}",
                                        title = rewardTitle.trim(),
                                        emoji = rewardEmoji.ifBlank { "🎁" },
                                        costStars = rewardCost,
                                        description = rewardDesc.trim(),
                                        enabled = true
                                    )
                                )
                                rewardTitle = ""
                                rewardDesc = ""
                            }
                        },
                        enabled = rewardTitle.isNotBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("guardian_add_reward_button")
                    ) {
                        Icon(LucideIcons.Plus, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add to Rewards Shop")
                    }
                }
            }
        }

        items(starRewardsState.catalog, key = { it.id }) { item ->
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(item.emoji, style = MaterialTheme.typography.titleLarge)
                        Column {
                            Text(item.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text("${item.costStars} Stars", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Switch(
                            checked = item.enabled,
                            onCheckedChange = { onSaveRewardItem(item.copy(enabled = it)) }
                        )
                        IconButton(
                            onClick = { onDeleteRewardItem(item.id) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(LucideIcons.Trash2, contentDescription = "Delete reward", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DigestMetricBox(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
