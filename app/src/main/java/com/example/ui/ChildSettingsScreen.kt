package com.example.ui

import android.net.Uri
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WarningAmber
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.ConnectivityStatus
import com.example.data.ConnectivityTier
import com.example.model.FontScaleLevel
import com.example.model.SystemHealthSnapshot
import com.example.model.ThemeId
import com.example.model.ThemeMode
import com.example.model.UserProfile
import com.example.ui.theme.LocalWellnessPalette
import com.example.ui.theme.lightSchemeFor
import com.example.viewmodel.GoogleSignInButton

@Composable
fun ChildSettingsScreen(
    profile: UserProfile,
    isGuestMode: Boolean,
    systemHealth: SystemHealthSnapshot,
    connectivityStatus: ConnectivityStatus = ConnectivityStatus(),
    voiceCheerEnabled: Boolean = true,
    onToggleVoiceCheer: (Boolean) -> Unit = {},
    onUpdateProfile: (UserProfile) -> Unit,
    onGoogleSyncSuccess: () -> Unit,
    onOpenBedtime: () -> Unit,
    onOpenWidgetStudio: () -> Unit = {},
    onOpenGuardianMode: () -> Unit,
    onRefreshHealth: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalWellnessPalette.current
    var syncError by remember { mutableStateOf<String?>(null) }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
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
                            .padding(18.dp),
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
                                text = "Weekly Goal: ${profile.weeklyGoalDays} active days 🌟",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item {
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
                            text = if (isGuestMode) "Guest Mode (Saved on Device) 📱" else "Cloud Synced with Google ☁️",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = if (isGuestMode) {
                                "You can use LifeBuddy freely without an account. Sign in with Google anytime if you'd like cloud sync!"
                            } else {
                                "Your schedules, routines, and progress are synced safely to your Google account."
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
            }

            item {
                val aiReady = connectivityStatus.isCloudAiAllowed
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (aiReady) palette.waterSoft else palette.creamSurface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("connectivity_ai_mode_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "${connectivityStatus.pillEmoji} ${connectivityStatus.pillLabel}",
                            style = MaterialTheme.typography.titleMedium
                        )
                        val bodyMsg = when {
                            connectivityStatus.isWifiConnected ->
                                "Wi-Fi is connected! Storybooks, Artwork Studio, Homework Doc Helper, Live Facts, and AI Voice are unlocked. All daily habits & 3D Cozy Room also work offline!"
                            connectivityStatus.tier == ConnectivityTier.CELLULAR_DATA && !connectivityStatus.allowMobileDataForAi ->
                                "On mobile data right now 📱. Core habits, timers, 3D Cozy Room, and saved books work offline, while heavy Cloud AI waits for Wi-Fi (a parent can enable cellular AI in Guardian Mode 🔒)."
                            connectivityStatus.tier == ConnectivityTier.CELLULAR_DATA ->
                                "Mobile data AI is allowed by Guardian Mode 📱. Connect to Wi-Fi anytime for fastest story & artwork generation."
                            else ->
                                "You are offline ✈️. Daily habits, 3D Cozy Room, saved storybooks, and buddy chat still work smoothly!"
                        }
                        Text(
                            text = bodyMsg,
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
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("My Colors & Style 🎨", style = MaterialTheme.typography.titleMedium)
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
                                            imageVector = Icons.Rounded.Lock,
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
                                            Text(tid.emoji)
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
                                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null)
                                    Text("Playful Sound Effects")
                                }
                                Switch(
                                    checked = profile.soundEffectsEnabled,
                                    onCheckedChange = { onUpdateProfile(profile.copy(soundEffectsEnabled = it)) }
                                )
                            }
                        } else {
                            Text(
                                text = "Your parent has locked theme settings for now. Ask them in Guardian Mode if you'd like to change colors!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = palette.waterSoft),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Home Screen Widget Studio 🎨", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Pick a colorful gradient theme, mascot badge, greeting, and stats for your Android home screen widget!",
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
                            Text("Customize & Pin Widget ✨")
                        }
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
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Routines & Alerts Status 🔔", style = MaterialTheme.typography.titleMedium)
                        StatusChipRow(
                            iconOk = systemHealth.notificationsGranted,
                            label = if (systemHealth.notificationsGranted) "Reminders & notifications enabled" else "Notifications need permission"
                        )
                        StatusChipRow(
                            iconOk = systemHealth.exactAlarmAllowed,
                            label = if (systemHealth.exactAlarmAllowed) "Exact morning alarms ready" else "Exact alarms need approval"
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null)
                                Column {
                                    Text("Buddy Voice Cheer 🔊", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = "Offline spoken cheers on water & move breaks (pauses at bedtime 🌙)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = voiceCheerEnabled,
                                onCheckedChange = onToggleVoiceCheer,
                                modifier = Modifier.testTag("voice_cheer_switch")
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            FilledTonalButton(
                                onClick = onOpenBedtime,
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Rounded.Bedtime, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Bedtime Prep")
                            }
                            FilledTonalButton(
                                onClick = onRefreshHealth,
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Check Status")
                            }
                        }
                    }
                }
            }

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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Parent & Guardian Mode 🛡️", style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            text = "Adjust hydration reminders, morning alarms, bedtime schedule, cup-photo rules, themes, and backup settings behind a parent PIN.",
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
                            Icon(Icons.Rounded.Lock, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Open Guardian Mode 🔒")
                        }
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("Privacy & Safety Promise 🌿", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "• Water cup photos stay strictly inside private device storage and are never uploaded or analyzed by AI.\n" +
                                "• Alarms follow your Android system volume & Do Not Disturb settings.\n" +
                                "• LifeBuddy supports positive routines without calorie counting, weight tracking, or harsh penalties.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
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
            imageVector = if (iconOk) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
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
