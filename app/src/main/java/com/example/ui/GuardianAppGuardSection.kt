package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.email.GuardianEmailSender
import com.example.guard.InstalledLaunchableApp
import com.example.model.AppGuardConfig
import com.example.model.AppGuardPermissionStatus
import com.example.model.DEFAULT_PARENT_GUARDIAN_EMAIL
import com.example.model.GuardianPasscodeVaultRecord
import com.example.model.RotatingPasscodeState
import com.example.model.isValidEmailFormat
import com.example.model.maskEmailAddress
import com.example.ui.theme.LocalWellnessPalette
import com.example.ui.theme.LucideIcons

@Composable
fun GuardianAppGuardCard(
    appGuardConfig: AppGuardConfig,
    permissions: AppGuardPermissionStatus,
    installedApps: List<InstalledLaunchableApp>,
    onUpdateConfig: (AppGuardConfig) -> Unit,
    onOpenOverlaySettings: () -> Unit,
    onOpenUsageSettings: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenNotificationSettings: () -> Unit = {},
    onOpenExactAlarmSettings: () -> Unit = {},
    onOpenBatterySettings: () -> Unit = {},
    onRefreshPermissions: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalWellnessPalette.current
    var showAllowedApps by remember { mutableStateOf(false) }
    var showExtraApps by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = 1.dp,
            color = if (permissions.isAllShieldsLiveReady && appGuardConfig.enabled) {
                palette.waterAccent.copy(alpha = 0.55f)
            } else if (permissions.isWholePhoneGuardReady && appGuardConfig.enabled) {
                palette.sunAccent.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
            }
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("guardian_app_guard_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (permissions.isAllShieldsLiveReady) {
                            LucideIcons.ShieldCheck
                        } else {
                            LucideIcons.AlertTriangle
                        },
                        contentDescription = null,
                        tint = when {
                            permissions.isAllShieldsLiveReady -> MaterialTheme.colorScheme.primary
                            permissions.isWholePhoneGuardReady -> palette.sunAccent
                            else -> MaterialTheme.colorScheme.error
                        },
                        modifier = Modifier.size(22.dp)
                    )
                    Column {
                        Text(
                            text = "🛡️ Whole-Phone 8h App Guard",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = when {
                                permissions.needsAccessibilityRebind ->
                                    "Accessibility is ON in Settings, but Android put it to sleep — toggle OFF then ON below ⚠️"
                                permissions.isAllShieldsLiveReady ->
                                    "All 3 core shields active — Settings & other apps stay blocked during Sleep Lock ✅"
                                permissions.isWholePhoneGuardReady ->
                                    "Partially active — enable remaining ${permissions.missingCoreCount} shield so apps cannot bypass lock"
                                else ->
                                    "Setup required (${permissions.missingCoreCount}/3 shields off) — follow checklist below"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (permissions.isAllShieldsLiveReady) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.error
                            }
                        )
                    }
                }
                Switch(
                    checked = appGuardConfig.enabled,
                    onCheckedChange = { enabled ->
                        onUpdateConfig(appGuardConfig.copy(enabled = enabled))
                    },
                    modifier = Modifier.testTag("app_guard_master_switch")
                )
            }

            if (appGuardConfig.enabled) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    GuardToggleRow(
                        label = "Lock all other apps during Sleep Lock",
                        checked = appGuardConfig.blockAllOtherAppsDuringSleep,
                        onCheckedChange = {
                            onUpdateConfig(appGuardConfig.copy(blockAllOtherAppsDuringSleep = it))
                        },
                        tag = "app_guard_sleep_toggle"
                    )
                    GuardToggleRow(
                        label = "Lock all other apps during Habit Lockdown",
                        checked = appGuardConfig.blockOtherAppsDuringHabitLockdown,
                        onCheckedChange = {
                            onUpdateConfig(appGuardConfig.copy(blockOtherAppsDuringHabitLockdown = it))
                        },
                        tag = "app_guard_habit_toggle"
                    )
                    GuardToggleRow(
                        label = "Block Device Settings & Uninstallers while locked",
                        checked = appGuardConfig.lockDeviceSettingsDuringLock,
                        onCheckedChange = {
                            onUpdateConfig(appGuardConfig.copy(lockDeviceSettingsDuringLock = it))
                        },
                        tag = "app_guard_settings_toggle"
                    )
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = palette.creamSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("app_guard_setup_checklist")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Guided Setup Checklist",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (permissions.isAllShieldsLiveReady) {
                                        "Phone-wide 8-hour blocking is fully armed 🔒"
                                    } else {
                                        "Tap Enable on each missing step so Sleep Lock blocks every app"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            OutlinedButton(
                                onClick = onRefreshPermissions,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .height(40.dp)
                                    .testTag("app_guard_refresh_permissions_button")
                            ) {
                                Icon(LucideIcons.RefreshCw, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Refresh", style = MaterialTheme.typography.labelSmall)
                            }
                        }

                        if (permissions.needsAccessibilityRebind) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("app_guard_a11y_rebind_banner")
                            ) {
                                Text(
                                    text = "⚠️ App Guard Accessibility is toggled ON in Settings, but Android killed or paused its service connection. Tap Re-enable below, turn LifeBuddy App Guard OFF and back ON, then allow Unrestricted Battery.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        if (permissions.lastOverlayAttachError.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("app_guard_overlay_error_banner")
                            ) {
                                Text(
                                    text = "⚠️ Overlay note: ${permissions.lastOverlayAttachError}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        GuardPermissionStepRow(
                            title = "1. Display Over Other Apps (Required)",
                            subtitle = "Draws the non-dismissible lock wall over every blocked app",
                            granted = permissions.overlayGranted,
                            onGrantClick = onOpenOverlaySettings,
                            tag = "app_guard_perm_overlay"
                        )
                        GuardPermissionStepRow(
                            title = if (permissions.needsAccessibilityRebind) {
                                "2. App Guard Accessibility (Sleeping — Toggle OFF/ON)"
                            } else {
                                "2. App Guard Accessibility (Required)"
                            },
                            subtitle = if (permissions.needsAccessibilityRebind) {
                                "Enabled in Settings, waiting to reconnect live"
                            } else {
                                "Instantly kicks out of blocked apps & Settings before opening"
                            },
                            granted = permissions.accessibilityEnabled && !permissions.needsAccessibilityRebind,
                            actionLabel = if (permissions.needsAccessibilityRebind) "Re-enable" else "Enable",
                            onGrantClick = onOpenAccessibilitySettings,
                            tag = "app_guard_perm_accessibility"
                        )
                        GuardPermissionStepRow(
                            title = "3. Usage Access Monitor (Required)",
                            subtitle = "Keeps continuous background detection active across hours",
                            granted = permissions.usageStatsGranted,
                            onGrantClick = onOpenUsageSettings,
                            tag = "app_guard_perm_usage"
                        )
                        GuardPermissionStepRow(
                            title = "4. Persistent Guard Notification",
                            subtitle = "Keeps the 8-hour lock service running smoothly overnight",
                            granted = permissions.notificationsGranted,
                            onGrantClick = onOpenNotificationSettings,
                            tag = "app_guard_perm_notifications"
                        )
                        GuardPermissionStepRow(
                            title = "5. Exact Bedtime Alarms",
                            subtitle = "Triggers Sleep Lock right on time every night",
                            granted = permissions.exactAlarmAllowed,
                            onGrantClick = onOpenExactAlarmSettings,
                            tag = "app_guard_perm_exact_alarms"
                        )
                        GuardPermissionStepRow(
                            title = "6. Unrestricted Battery (Recommended)",
                            subtitle = "Prevents phone battery saver from sleeping App Guard overnight",
                            granted = permissions.batteryOptimizationIgnored,
                            onGrantClick = onOpenBatterySettings,
                            tag = "app_guard_perm_battery"
                        )
                    }
                }

                // Parent-Picked Allowed Apps during 8-hour Sleep Lock
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = palette.waterSoft.copy(alpha = 0.55f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { showAllowedApps = !showAllowedApps }
                        .testTag("app_guard_allowlist_toggle")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "✅ Allowed During 8h Sleep Lock (${appGuardConfig.allowlistedPackages.size} picked)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "LifeBuddy & Emergency Calls always work; pick optional bedtime-safe apps",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = if (showAllowedApps) LucideIcons.ChevronUp else LucideIcons.ChevronDown,
                            contentDescription = if (showAllowedApps) "Hide allowed apps" else "Show allowed apps"
                        )
                    }
                }

                AnimatedVisibility(visible = showAllowedApps) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (installedApps.isEmpty()) {
                            Text(
                                text = "No other launchable user apps found on this device.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
                            )
                        } else {
                            installedApps.take(30).forEach { app ->
                                val isAllowed = app.packageName in appGuardConfig.allowlistedPackages
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            val updatedAllowed = if (isAllowed) {
                                                appGuardConfig.allowlistedPackages - app.packageName
                                            } else {
                                                appGuardConfig.allowlistedPackages + app.packageName
                                            }
                                            val updatedExtra = if (!isAllowed) {
                                                appGuardConfig.lockedExtraPackages - app.packageName
                                            } else {
                                                appGuardConfig.lockedExtraPackages
                                            }
                                            onUpdateConfig(
                                                appGuardConfig.copy(
                                                    allowlistedPackages = updatedAllowed,
                                                    lockedExtraPackages = updatedExtra
                                                )
                                            )
                                        }
                                        .padding(horizontal = 6.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = isAllowed,
                                        onCheckedChange = { checked ->
                                            val updatedAllowed = if (checked) {
                                                appGuardConfig.allowlistedPackages + app.packageName
                                            } else {
                                                appGuardConfig.allowlistedPackages - app.packageName
                                            }
                                            val updatedExtra = if (checked) {
                                                appGuardConfig.lockedExtraPackages - app.packageName
                                            } else {
                                                appGuardConfig.lockedExtraPackages
                                            }
                                            onUpdateConfig(
                                                appGuardConfig.copy(
                                                    allowlistedPackages = updatedAllowed,
                                                    lockedExtraPackages = updatedExtra
                                                )
                                            )
                                        }
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = app.label,
                                            style = MaterialTheme.typography.bodyMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = app.packageName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Always-Locked Extra Apps (Daytime + Nighttime)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { showExtraApps = !showExtraApps }
                        .testTag("app_guard_extra_apps_toggle")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Always-Locked Apps (${appGuardConfig.lockedExtraPackages.size} selected)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Optional apps requiring rotating parent passcode even during the day",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = if (showExtraApps) LucideIcons.ChevronUp else LucideIcons.ChevronDown,
                            contentDescription = if (showExtraApps) "Hide app list" else "Show app list"
                        )
                    }
                }

                AnimatedVisibility(visible = showExtraApps) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (installedApps.isEmpty()) {
                            Text(
                                text = "No other launchable user apps found on this device.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
                            )
                        } else {
                            installedApps.take(30).forEach { app ->
                                val isLocked = app.packageName in appGuardConfig.lockedExtraPackages
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            val updatedExtra = if (isLocked) {
                                                appGuardConfig.lockedExtraPackages - app.packageName
                                            } else {
                                                appGuardConfig.lockedExtraPackages + app.packageName
                                            }
                                            val updatedAllowed = if (!isLocked) {
                                                appGuardConfig.allowlistedPackages - app.packageName
                                            } else {
                                                appGuardConfig.allowlistedPackages
                                            }
                                            onUpdateConfig(
                                                appGuardConfig.copy(
                                                    lockedExtraPackages = updatedExtra,
                                                    allowlistedPackages = updatedAllowed
                                                )
                                            )
                                        }
                                        .padding(horizontal = 6.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = isLocked,
                                        onCheckedChange = { checked ->
                                            val updatedExtra = if (checked) {
                                                appGuardConfig.lockedExtraPackages + app.packageName
                                            } else {
                                                appGuardConfig.lockedExtraPackages - app.packageName
                                            }
                                            val updatedAllowed = if (checked) {
                                                appGuardConfig.allowlistedPackages - app.packageName
                                            } else {
                                                appGuardConfig.allowlistedPackages
                                            }
                                            onUpdateConfig(
                                                appGuardConfig.copy(
                                                    lockedExtraPackages = updatedExtra,
                                                    allowlistedPackages = updatedAllowed
                                                )
                                            )
                                        }
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = app.label,
                                            style = MaterialTheme.typography.bodyMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = app.packageName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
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
}

@Composable
private fun GuardToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(tag)
        )
    }
}

@Composable
private fun GuardPermissionStepRow(
    title: String,
    subtitle: String,
    granted: Boolean,
    onGrantClick: () -> Unit,
    tag: String,
    actionLabel: String = "Enable"
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = if (granted) LucideIcons.CircleCheck else LucideIcons.CircleAlert,
            contentDescription = null,
            tint = if (granted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
            modifier = Modifier.size(18.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (granted) {
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = "Active",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        } else {
            FilledTonalButton(
                onClick = onGrantClick,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag(tag)
            ) {
                Text(actionLabel)
            }
        }
    }
}

@Composable
fun GuardianPasscodeVaultCard(
    rotatingPasscodeState: RotatingPasscodeState,
    parentVaultRecord: GuardianPasscodeVaultRecord?,
    guardianEmail: String,
    gmailConnected: Boolean,
    onSaveRecipientEmail: (String) -> Unit,
    onConnectGmail: () -> Unit,
    onRotateAndEmailNow: () -> Unit,
    onSendTestEmail: ((String, (Boolean, String) -> Unit) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalWellnessPalette.current
    var revealCode by remember { mutableStateOf(false) }
    var testEmailFeedback by remember { mutableStateOf<String?>(null) }
    var isTestingEmail by remember { mutableStateOf(false) }
    var emailDraft by remember(guardianEmail, rotatingPasscodeState.recipientEmail) {
        mutableStateOf(
            guardianEmail.trim().takeIf { isValidEmailFormat(it) }
                ?: rotatingPasscodeState.resolvedRecipientEmail.ifBlank { DEFAULT_PARENT_GUARDIAN_EMAIL }
        )
    }

    val liveCode = parentVaultRecord?.activeCode?.takeIf { it.length == 6 }
        ?: rotatingPasscodeState.pendingEmailCode.takeIf { it.length == 6 }
        ?: ""
    val displayCode = when {
        !revealCode -> "••••••"
        liveCode.length == 6 -> liveCode
        else -> "Emailed (#${rotatingPasscodeState.rotationSequence})"
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = palette.waterSoft.copy(alpha = 0.78f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("guardian_passcode_vault_card")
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(LucideIcons.Key, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column {
                        Text(
                            text = "Parent One-Time Passcode Vault",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Rotates automatically after every unlock & every new lock",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "#${rotatingPasscodeState.rotationSequence}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            val apiReady = remember { GuardianEmailSender.isEmailApiConfigured() }
            val emailReadyToSend = apiReady || gmailConnected
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (emailReadyToSend) {
                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f)
                } else {
                    MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("vault_email_config_banner")
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = when {
                            apiReady -> "✅ Direct Email API Ready (Sends without Gmail sign-in)"
                            gmailConnected -> "✅ Gmail Auto-Send Connected"
                            else -> "⚠️ Email Delivery Setup Needed"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (emailReadyToSend) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.onErrorContainer
                        }
                    )
                    Text(
                        text = when {
                            apiReady ->
                                "6-digit codes email straight to ${rotatingPasscodeState.resolvedRecipientEmail} — even in Guest Mode or on emulators."
                            gmailConnected ->
                                "Gmail API will email ${rotatingPasscodeState.resolvedRecipientEmail} automatically."
                            else ->
                                "To email ${rotatingPasscodeState.resolvedRecipientEmail} without signing into Google on this device, add RESEND_API_KEY in AI Studio's Secrets panel (or tap Enable Auto-Email below)."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (emailReadyToSend) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.onErrorContainer
                        }
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Current Active Code (${rotatingPasscodeState.lastRotationReason.label})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = displayCode,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.testTag("vault_active_code_text")
                        )
                        Text(
                            text = rotatingPasscodeState.lastEmailStatus.ifBlank {
                                "Code #${rotatingPasscodeState.rotationSequence} pending delivery to ${maskEmailAddress(rotatingPasscodeState.resolvedRecipientEmail)}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (rotatingPasscodeState.isEmailDeliveredForCurrentCode) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.error
                            },
                            modifier = Modifier.testTag("vault_email_status_text")
                        )
                    }
                    IconButton(
                        onClick = { revealCode = !revealCode },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("vault_reveal_toggle")
                    ) {
                        Icon(
                            imageVector = if (revealCode) LucideIcons.EyeOff else LucideIcons.Eye,
                            contentDescription = if (revealCode) "Hide passcode" else "Reveal passcode"
                        )
                    }
                }
            }

            OutlinedTextField(
                value = emailDraft,
                onValueChange = { emailDraft = it.take(120) },
                label = { Text("Parent Email for Rotating Codes") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("vault_recipient_email_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onSaveRecipientEmail(emailDraft.trim()) },
                    enabled = isValidEmailFormat(emailDraft),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("vault_save_email_button")
                ) {
                    Text("Save Email")
                }
                FilledTonalButton(
                    onClick = onConnectGmail,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("vault_connect_gmail_button")
                ) {
                    Icon(LucideIcons.Mail, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (gmailConnected) "Gmail Ready" else "Enable Auto-Email")
                }
            }

            if (onSendTestEmail != null) {
                OutlinedButton(
                    onClick = {
                        val target = emailDraft.trim()
                        if (isValidEmailFormat(target)) {
                            isTestingEmail = true
                            testEmailFeedback = "Sending test email…"
                            onSendTestEmail(target) { _, msg ->
                                isTestingEmail = false
                                testEmailFeedback = msg
                            }
                        }
                    },
                    enabled = isValidEmailFormat(emailDraft) && !isTestingEmail,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("vault_test_email_button")
                ) {
                    Icon(LucideIcons.Sparkles, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isTestingEmail) "Sending Test Email…" else "Send Test Email to Verify Inbox")
                }
                if (!testEmailFeedback.isNullOrBlank()) {
                    Text(
                        text = testEmailFeedback!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag("vault_test_email_feedback")
                    )
                }
            }

            Button(
                onClick = onRotateAndEmailNow,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("vault_manual_rotate_button")
            ) {
                Icon(LucideIcons.RefreshCw, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Rotate & Email New Code Now")
            }
        }
    }
}
