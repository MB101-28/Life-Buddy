package com.example.ui

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.border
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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.ConnectivityStatus
import com.example.data.FamilyBackupPreview
import com.example.performance.LiteModeOverride
import com.example.performance.PerformanceRuntime
import androidx.compose.runtime.collectAsState
import com.example.model.BuddyVoicePersona
import com.example.model.CustomVoiceSlot
import com.example.model.DailyHealthAssessment
import com.example.model.FontScaleLevel
import com.example.model.RotatingPasscodeState
import com.example.model.STRICT_DAILY_HEALTH_THRESHOLD
import com.example.model.StreakState
import com.example.model.SystemHealthSnapshot
import com.example.model.ThemeId
import com.example.model.ThemeMode
import com.example.model.UserProfile
import com.example.model.VoicePreferencesState
import com.example.ui.theme.LocalWellnessPalette
import com.example.ui.theme.LucideIcons
import com.example.ui.theme.lightSchemeFor
import com.example.viewmodel.GoogleSignInButton
import java.io.File

@Composable
fun ChildSettingsScreen(
    profile: UserProfile,
    isGuestMode: Boolean,
    systemHealth: SystemHealthSnapshot,
    connectivityStatus: ConnectivityStatus = ConnectivityStatus(),
    voiceCheerEnabled: Boolean = true,
    voicePrefs: VoicePreferencesState = VoicePreferencesState(),
    streakState: StreakState = StreakState(),
    healthAssessment: DailyHealthAssessment? = null,
    reducedMotionEnabled: Boolean = false,
    liteModeOverride: LiteModeOverride = LiteModeOverride.AUTO,
    lastBackupExportMillis: Long = 0L,
    parentEmail: String = "",
    rotatingPasscodeState: RotatingPasscodeState = RotatingPasscodeState(),
    onSaveParentEmail: (String, Boolean) -> Unit = { _, _ -> },
    onSendTestEmail: ((String, (Boolean, String) -> Unit) -> Unit)? = null,
    onToggleReducedMotion: (Boolean) -> Unit = {},
    onSelectLiteModeOverride: (LiteModeOverride) -> Unit = {},
    onBuildBackupJson: (() -> String)? = null,
    onRestoreBackupPreview: ((FamilyBackupPreview) -> Unit)? = null,
    onToggleVoiceCheer: (Boolean) -> Unit = {},
    onSelectVoicePersona: (BuddyVoicePersona) -> Unit = {},
    onPreviewVoicePersona: (BuddyVoicePersona) -> Unit = {},
    onTogglePreferCustomVoice: (Boolean) -> Unit = {},
    onCreateVoiceTarget: (CustomVoiceSlot) -> File = { File("") },
    onSaveCustomVoiceClip: (CustomVoiceSlot, String) -> Unit = { _, _ -> },
    onPlayCustomVoiceClip: (CustomVoiceSlot) -> Unit = {},
    onDeleteCustomVoiceClip: (CustomVoiceSlot) -> Unit = {},
    onUpdateProfile: (UserProfile) -> Unit,
    onGoogleSyncSuccess: () -> Unit,
    onOpenBedtime: () -> Unit,
    onOpenWidgetStudio: () -> Unit = {},
    onOpenGuardianMode: () -> Unit,
    onRefreshHealth: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalWellnessPalette.current
    val perfProfile by PerformanceRuntime.profileFlow.collectAsState()
    var syncError by remember { mutableStateOf<String?>(null) }
    var showVoiceDrawer by remember { mutableStateOf(false) }
    var showExtrasDrawer by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize()
                .testTag("settings_lazy_column"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = palette.heroStart.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp)
                            .semantics(mergeDescendants = true) {},
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.size(62.dp)
                        ) {
                            if (profile.avatarPhotoUri.isNotBlank()) {
                                AsyncImage(
                                    model = Uri.parse(profile.avatarPhotoUri),
                                    contentDescription = "Child profile avatar",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                )
                            } else {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(profile.avatarEmoji, style = MaterialTheme.typography.headlineMedium)
                                }
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${profile.childName} • ${profile.resolvedAgeGroup().label}",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = "Weekly Goal: ${profile.weeklyGoalDays} active days",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item(key = "health_accountability_rules_card") {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = palette.waterSoft),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("health_accountability_rules_card")
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.semantics { heading() }
                        ) {
                            Icon(
                                imageVector = LucideIcons.ShieldCheck,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Daily Health Target ($STRICT_DAILY_HEALTH_THRESHOLD+ pts/day)",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        val scoreText = healthAssessment?.let {
                            "Today's Score: ${it.totalScore}/100 (${it.statusLabel}) • "
                        } ?: ""
                        Text(
                            text = "${scoreText}Active Streak: ${streakState.currentStreakDays}d • Freeze Shields: ${streakState.freezeShieldCount}\n" +
                                "Earn $STRICT_DAILY_HEALTH_THRESHOLD+ points across Hydration (30), Routines (25), Movement (25), and Sleep/Screen balance (20) each day.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = LucideIcons.Palette,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text("Colors & Style", style = MaterialTheme.typography.titleMedium)
                            }
                            if (!profile.allowChildThemeChange) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = LucideIcons.Lock,
                                            contentDescription = "Parent locked",
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text("Parent Locked", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }

                        if (profile.allowChildThemeChange) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(ThemeId.entries) { tid ->
                                    val scheme = lightSchemeFor(tid)
                                    val selected = profile.resolvedThemeId() == tid
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = scheme.primaryContainer,
                                        modifier = Modifier
                                            .border(
                                                width = if (selected) 2.5.dp else 1.dp,
                                                color = if (selected) scheme.primary else scheme.outline,
                                                shape = RoundedCornerShape(16.dp)
                                            )
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable {
                                                onUpdateProfile(profile.copy(themeId = tid.name))
                                            }
                                            .testTag("child_theme_${tid.name}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = tid.displayName,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = scheme.onPrimaryContainer
                                            )
                                        }
                                    }
                                }
                            }

                            Text("Screen Mode", style = MaterialTheme.typography.labelMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ThemeMode.entries.forEach { mode ->
                                    FilterChip(
                                        selected = profile.resolvedThemeMode() == mode,
                                        onClick = { onUpdateProfile(profile.copy(themeMode = mode.name)) },
                                        label = { Text(mode.displayName) }
                                    )
                                }
                            }

                            Text("Text Size", style = MaterialTheme.typography.labelMedium)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(FontScaleLevel.entries) { fsl ->
                                    FilterChip(
                                        selected = profile.resolvedFontScale() == fsl,
                                        onClick = { onUpdateProfile(profile.copy(fontScaleLevel = fsl.name)) },
                                        label = { Text(fsl.displayName) }
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = LucideIcons.Volume2,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text("Playful Sound Effects")
                                }
                                Switch(
                                    checked = profile.soundEffectsEnabled,
                                    onCheckedChange = { onUpdateProfile(profile.copy(soundEffectsEnabled = it)) }
                                )
                            }
                        } else {
                            Text(
                                text = "Theme settings are managed in Guardian Mode.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item(key = "settings_performance_mode_card") {
                PerformanceModeSettingsCard(
                    profile = perfProfile,
                    liteModeOverride = liteModeOverride,
                    reducedMotionEnabled = reducedMotionEnabled,
                    onSelectLiteModeOverride = onSelectLiteModeOverride,
                    onToggleReducedMotion = onToggleReducedMotion
                )
            }

            if (onBuildBackupJson != null && onRestoreBackupPreview != null) {
                item(key = "settings_offline_backup_card") {
                    OfflineFamilyBackupCard(
                        lastBackupExportMillis = lastBackupExportMillis,
                        onBuildBackupJson = onBuildBackupJson,
                        onRestoreBackupPreview = onRestoreBackupPreview,
                        testTagPrefix = "settings_offline_backup"
                    )
                }
            }

            item(key = "settings_parent_passcode_email_card") {
                ParentPasscodeEmailCard(
                    currentEmail = parentEmail.ifBlank { rotatingPasscodeState.resolvedRecipientEmail },
                    isEmailDelivered = rotatingPasscodeState.isEmailDeliveredForCurrentCode,
                    lastEmailStatus = rotatingPasscodeState.lastEmailStatus,
                    testTagPrefix = "settings_parent_email",
                    subtitle = "Choose the parent email where 6-digit unlock passcodes and bedtime alerts are delivered.",
                    onSaveEmail = { newEmail -> onSaveParentEmail(newEmail, false) },
                    onSaveAndSendCode = { newEmail -> onSaveParentEmail(newEmail, true) },
                    onSendTestEmail = onSendTestEmail
                )
            }

            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = palette.creamSurface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(LucideIcons.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Parent & Guardian Mode", style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            text = "Manage water schedules, morning alarms, bedtime locks, and family backups behind a parent PIN.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onOpenGuardianMode,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("settings_open_guardian_button")
                        ) {
                            Icon(LucideIcons.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Open Guardian Mode")
                        }
                    }
                }
            }

            item(key = "voice_studio_settings_drawer") {
                SettingsCollapsibleDrawerHeader(
                    icon = LucideIcons.Mic,
                    title = "Buddy Voice & Own Recordings",
                    subtitle = "${voicePrefs.selectedPersona.title} • ${voicePrefs.customClips.size} custom clip(s)",
                    expanded = showVoiceDrawer,
                    onClick = { showVoiceDrawer = !showVoiceDrawer },
                    testTag = "settings_voice_drawer_toggle"
                )
                AnimatedVisibility(visible = showVoiceDrawer) {
                    Spacer(Modifier.height(10.dp))
                    VoiceStudioCard(
                        voicePrefs = voicePrefs,
                        voiceCheerEnabled = voiceCheerEnabled,
                        onToggleVoiceCheer = onToggleVoiceCheer,
                        onSelectPersona = onSelectVoicePersona,
                        onPreviewPersona = onPreviewVoicePersona,
                        onTogglePreferCustom = onTogglePreferCustomVoice,
                        onCreateVoiceTarget = onCreateVoiceTarget,
                        onSaveCustomClip = onSaveCustomVoiceClip,
                        onPlayCustomClip = onPlayCustomVoiceClip,
                        onDeleteCustomClip = onDeleteCustomVoiceClip,
                        modifier = Modifier.padding(top = 10.dp)
                    )
                }
            }

            item(key = "settings_more_drawer") {
                SettingsCollapsibleDrawerHeader(
                    icon = LucideIcons.Sliders,
                    title = "Widgets, Alerts, Sync & Privacy",
                    subtitle = "Home widget, notification checks, account backup, privacy promise",
                    expanded = showExtrasDrawer,
                    onClick = { showExtrasDrawer = !showExtrasDrawer },
                    testTag = "settings_extras_drawer_toggle"
                )
                AnimatedVisibility(visible = showExtrasDrawer) {
                    Column(
                        modifier = Modifier.padding(top = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = palette.waterSoft),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("Home Screen Widget Studio", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "Customize gradient theme, mascot badge, greeting, and stats for your home screen widget.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = onOpenWidgetStudio,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("settings_open_widget_studio_button")
                                ) {
                                    Icon(LucideIcons.Sparkles, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Customize & Pin Widget")
                                }
                            }
                        }

                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("Routines & Alerts Status", style = MaterialTheme.typography.titleMedium)
                                StatusChipRow(
                                    iconOk = systemHealth.notificationsGranted,
                                    label = if (systemHealth.notificationsGranted) "Reminders & notifications enabled" else "Notifications need permission"
                                )
                                StatusChipRow(
                                    iconOk = systemHealth.exactAlarmAllowed,
                                    label = if (systemHealth.exactAlarmAllowed) "Exact morning alarms ready" else "Exact alarms need approval"
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    FilledTonalButton(
                                        onClick = onOpenBedtime,
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) {
                                        Icon(LucideIcons.Moon, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Bedtime Prep")
                                    }
                                    FilledTonalButton(
                                        onClick = onRefreshHealth,
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) {
                                        Icon(LucideIcons.Bell, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Check Status")
                                    }
                                }
                            }
                        }

                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("account_mode_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = if (isGuestMode) "Saved on This Device" else "Synced with Google",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = if (isGuestMode) {
                                        "Sign in with Google anytime to back up routines and stories."
                                    } else {
                                        "Your schedules, routines, and progress are backed up to your Google account."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (isGuestMode) {
                                    if (!syncError.isNullOrBlank()) {
                                        Text(
                                            text = syncError!!,
                                            color = MaterialTheme.colorScheme.error,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                    GoogleSignInButton(
                                        onAuthSuccess = {
                                            syncError = null
                                            onGoogleSyncSuccess()
                                        },
                                        onAuthError = { syncError = it }
                                    )
                                }
                            }
                        }

                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text("Privacy & Safety Promise", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "• Water cup photos stay strictly inside private device storage.\n" +
                                        "• Alarms follow your Android system volume & Do Not Disturb settings.\n" +
                                        "• LifeBuddy supports positive routines without calorie counting or harsh penalties.",
                                    style = MaterialTheme.typography.bodyMedium,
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

@Composable
private fun SettingsCollapsibleDrawerHeader(
    icon: ImageVector,
    title: String,
    subtitle: String,
    expanded: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.52f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = if (expanded) LucideIcons.ChevronUp else LucideIcons.ChevronDown,
                contentDescription = if (expanded) "Collapse" else "Expand"
            )
        }
    }
}

@Composable
private fun StatusChipRow(iconOk: Boolean, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = if (iconOk) LucideIcons.CircleCheck else LucideIcons.CircleAlert,
            contentDescription = null,
            tint = if (iconOk) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

