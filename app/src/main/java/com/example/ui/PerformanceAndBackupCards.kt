package com.example.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.compat.AndroidCompat
import com.example.data.BackupParseResult
import com.example.data.FamilyBackupCodec
import com.example.data.FamilyBackupPreview
import com.example.data.MAX_BACKUP_FILE_BYTES
import com.example.performance.BitmapMemoryHelper
import com.example.performance.DevicePerformanceProfile
import com.example.performance.LiteModeOverride
import com.example.performance.RamPerformanceTier
import com.example.ui.theme.LocalWellnessPalette
import com.example.ui.theme.LucideIcons
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PerformanceModeSettingsCard(
    profile: DevicePerformanceProfile,
    liteModeOverride: LiteModeOverride,
    reducedMotionEnabled: Boolean,
    onSelectLiteModeOverride: (LiteModeOverride) -> Unit,
    onToggleReducedMotion: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalWellnessPalette.current
    val tierLabel = when (profile.tier) {
        RamPerformanceTier.ULTRA_LITE -> "Ultra-Lite (2D & Battery Saver)"
        RamPerformanceTier.LITE_1GB -> "Lite Mode (1 GB RAM)"
        RamPerformanceTier.STANDARD -> "Full Experience"
    }
    val ramLabel = if (profile.totalRamMb > 0L) "${profile.totalRamMb} MB RAM" else "Auto RAM"
    val osLabel = AndroidCompat.androidVersionLabel(profile.sdkInt)
    val aiStatus = if (AndroidCompat.supportsCloudAi(profile.sdkInt)) {
        "☁️ Cloud AI + Offline Coach"
    } else {
        "🌿 Offline Coach Mode (Android 5–6)"
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier
            .fillMaxWidth()
            .testTag("settings_performance_mode_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.semantics { heading() }
            ) {
                Icon(
                    imageVector = LucideIcons.Gauge,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Old Hardware & Speed Mode",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.waterSoft,
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics(mergeDescendants = true) {
                        contentDescription = "Active mode $tierLabel on $osLabel with $ramLabel"
                    }
                    .testTag("settings_hardware_summary_badge")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Active: $tierLabel",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "$osLabel • $ramLabel • $aiStatus",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                LiteModeOverride.entries.forEach { option ->
                    val selected = liteModeOverride == option
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectLiteModeOverride(option) },
                        label = { Text("${option.emoji} ${option.label}") },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("lite_mode_option_${option.name.lowercase(Locale.US)}")
                    )
                }
            }

            Text(
                text = liteModeOverride.description +
                    if (profile.use2dCozyMascotOnly) " • Using fast 2D Cozy Mascot Stage and battery-saver App Guard polling." else "",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = "Reduced Motion",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        text = "Calm, gentle fades with fewer sparkles and particles",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = reducedMotionEnabled,
                    onCheckedChange = onToggleReducedMotion,
                    modifier = Modifier.testTag("settings_reduced_motion_toggle")
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OfflineFamilyBackupCard(
    lastBackupExportMillis: Long,
    onBuildBackupJson: () -> String,
    onRestoreBackupPreview: (FamilyBackupPreview) -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "offline_backup"
) {
    val context = LocalContext.current
    val palette = LocalWellnessPalette.current
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }
    var pendingPreview by remember { mutableStateOf<FamilyBackupPreview?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val payload = onBuildBackupJson()
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(payload.toByteArray(Charsets.UTF_8))
            } ?: error("Could not open file for writing.")
            isError = false
            statusMessage = "✅ Backup saved safely on device!"
        }.onFailure { err ->
            isError = true
            statusMessage = "⚠️ Could not save backup: ${err.message ?: "unknown error"}"
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val raw = runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapMemoryHelper.readStreamBounded(stream, MAX_BACKUP_FILE_BYTES)
            }?.toString(Charsets.UTF_8)
        }.getOrNull()
        if (raw == null) {
            isError = true
            statusMessage = "⚠️ Backup file could not be read or exceeded 2 MB."
            return@rememberLauncherForActivityResult
        }
        when (val result = FamilyBackupCodec.parseAndValidate(raw)) {
            is BackupParseResult.Valid -> {
                isError = false
                statusMessage = null
                pendingPreview = result.preview
            }
            is BackupParseResult.Invalid -> {
                isError = true
                statusMessage = "⚠️ ${result.reason}"
            }
        }
    }

    val lastExportLabel = remember(lastBackupExportMillis) {
        if (lastBackupExportMillis <= 0L) {
            "No offline backup saved yet"
        } else {
            val fmt = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())
            "Last backup: ${fmt.format(Date(lastBackupExportMillis))}"
        }
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = palette.creamSurface),
        modifier = modifier
            .fillMaxWidth()
            .testTag("${testTagPrefix}_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.semantics { heading() }
            ) {
                Icon(
                    imageVector = LucideIcons.Download,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Offline Family Backup & Restore",
                    style = MaterialTheme.typography.titleMedium
                )
            }
            Text(
                text = "Save or restore schedules, routines, water history, badges, and settings using a private JSON file. Works offline on Android 5+ with no storage permission needed.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = lastExportLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("${testTagPrefix}_last_export_label")
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = {
                        val stamp = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                        exportLauncher.launch("lifebuddy-backup-$stamp.json")
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("${testTagPrefix}_export_button")
                ) {
                    Icon(LucideIcons.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Export Backup")
                }
                OutlinedButton(
                    onClick = {
                        importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("${testTagPrefix}_restore_button")
                ) {
                    Icon(LucideIcons.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Restore File")
                }
            }

            if (!statusMessage.isNullOrBlank()) {
                Text(
                    text = statusMessage!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("${testTagPrefix}_status_text")
                )
            }
        }
    }

    pendingPreview?.let { preview ->
        BackupRestorePreviewDialog(
            preview = preview,
            onConfirm = {
                onRestoreBackupPreview(preview)
                pendingPreview = null
                isError = false
                statusMessage = "✅ Restored ${preview.schedulesCount} schedule(s), ${preview.routinesCount} routine(s), and ${preview.habitLogsCount} day(s) of logs!"
            },
            onDismiss = { pendingPreview = null }
        )
    }
}

@Composable
fun BackupRestorePreviewDialog(
    preview: FamilyBackupPreview,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val exportedText = remember(preview.exportedAtMillis) {
        if (preview.exportedAtMillis > 0L) {
            SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault())
                .format(Date(preview.exportedAtMillis))
        } else {
            "Unknown date"
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Restore Family Backup?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Backup for ${preview.childName} (v${preview.schemaVersion})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text("• Saved: $exportedText", style = MaterialTheme.typography.bodyMedium)
                Text("• ${preview.schedulesCount} schedule(s) & alarm(s)", style = MaterialTheme.typography.bodyMedium)
                Text("• ${preview.routinesCount} daily routine(s)", style = MaterialTheme.typography.bodyMedium)
                Text("• ${preview.achievementsCount} achievement badge(s)", style = MaterialTheme.typography.bodyMedium)
                Text("• ${preview.habitLogsCount} day(s) of wellness history", style = MaterialTheme.typography.bodyMedium)
                if (preview.hasScreenTimeLimit) {
                    Text("• Includes daily screen-time limit", style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            FilledTonalButton(
                onClick = onConfirm,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("backup_preview_confirm_button")
            ) {
                Text("Restore Now")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("backup_preview_cancel_button")
            ) {
                Text("Cancel")
            }
        }
    )
}
