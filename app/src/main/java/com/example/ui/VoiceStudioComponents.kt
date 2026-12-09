package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.ui.theme.LucideIcons
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.audio.VoiceRecorderHelper
import com.example.model.BuddyVoicePersona
import com.example.model.CustomVoiceSlot
import com.example.model.VoicePreferencesState
import java.io.File

@Composable
fun VoiceStudioCard(
    voicePrefs: VoicePreferencesState,
    voiceCheerEnabled: Boolean,
    onToggleVoiceCheer: (Boolean) -> Unit,
    onSelectPersona: (BuddyVoicePersona) -> Unit,
    onPreviewPersona: (BuddyVoicePersona) -> Unit,
    onTogglePreferCustom: (Boolean) -> Unit,
    onCreateVoiceTarget: (CustomVoiceSlot) -> File,
    onSaveCustomClip: (CustomVoiceSlot, String) -> Unit,
    onPlayCustomClip: (CustomVoiceSlot) -> Unit,
    onDeleteCustomClip: (CustomVoiceSlot) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val recorder = remember(context) { VoiceRecorderHelper(context) }
    var activeRecordingSlot by remember { mutableStateOf<CustomVoiceSlot?>(null) }
    var voiceFeedback by remember { mutableStateOf<String?>(null) }

    val finishRecording = { slot: CustomVoiceSlot ->
        val recordedFile = recorder.stopAndReturnFile()
        activeRecordingSlot = null
        if (recordedFile != null) {
            onSaveCustomClip(slot, recordedFile.absolutePath)
            voiceFeedback = "${slot.emoji} Saved your custom voice for ${slot.title}!"
        } else {
            voiceFeedback = "Hold a moment longer while speaking so your voice saves clearly! 🎙️"
        }
    }

    var pendingRecordSlot by remember { mutableStateOf<CustomVoiceSlot?>(null) }
    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val slot = pendingRecordSlot
        pendingRecordSlot = null
        if (granted && slot != null) {
            val target = onCreateVoiceTarget(slot)
            if (recorder.startRecordingToFile(target) { finishRecording(slot) }) {
                activeRecordingSlot = slot
                voiceFeedback = null
            } else {
                voiceFeedback = "Microphone couldn't start on this device."
            }
        } else if (!granted) {
            voiceFeedback = "Microphone permission is needed to record your own voice! 🎙️"
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            recorder.cancelAndDelete()
        }
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("voice_studio_card"),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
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
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = LucideIcons.Mic,
                                contentDescription = "Voice Studio",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                    Column {
                        Text(
                            "Buddy Voice & Own Recordings",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Pick a companion voice or record your own reminders & story intros",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(
                    checked = voiceCheerEnabled,
                    onCheckedChange = onToggleVoiceCheer,
                    modifier = Modifier.testTag("voice_cheer_master_switch")
                )
            }

            Text(
                "Choose Buddy Voice",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BuddyVoicePersona.entries.forEach { persona ->
                    val selected = voicePrefs.selectedPersona == persona
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        border = BorderStroke(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            }
                        ),
                        modifier = Modifier
                            .width(176.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable {
                                onSelectPersona(persona)
                                onPreviewPersona(persona)
                            }
                            .testTag("voice_persona_${persona.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(LucideIcons.Volume2, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                if (selected) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(22.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = LucideIcons.Check,
                                                contentDescription = "Selected voice",
                                                tint = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                } else {
                                    Icon(
                                        imageVector = LucideIcons.Volume2,
                                        contentDescription = "Preview voice",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Text(
                                persona.title,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                persona.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.55f),
                        RoundedCornerShape(16.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Use My Own Recorded Voice First",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "Plays your saved voice clips for habits & story openings",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = voicePrefs.preferCustomRecordings,
                    onCheckedChange = onTogglePreferCustom,
                    modifier = Modifier.testTag("prefer_custom_voice_switch")
                )
            }

            AnimatedVisibility(visible = activeRecordingSlot != null) {
                activeRecordingSlot?.let { slot ->
                    BuddyLoadingVisual(
                        kind = BuddyLoadingKind.VOICE_WAVE,
                        label = "Recording ${slot.title}...",
                        subtitle = "Speak warmly into the mic, then tap Stop when done!"
                    )
                }
            }

            voiceFeedback?.let { msg ->
                Text(
                    msg,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CustomVoiceSlot.entries.forEach { slot ->
                    val savedClip = voicePrefs.clipFor(slot)
                    val hasFile = savedClip != null && File(savedClip.filePath).exists()
                    val isThisRecording = activeRecordingSlot == slot

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            if (isThisRecording) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("custom_voice_slot_${slot.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(LucideIcons.Mic, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        slot.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (hasFile) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.secondaryContainer
                                        ) {
                                            Text(
                                                "Recorded",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    slot.promptHint,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2
                                )
                            }

                            if (hasFile && !isThisRecording) {
                                IconButton(
                                    onClick = { onPlayCustomClip(slot) },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("play_voice_${slot.id}")
                                ) {
                                    Icon(
                                        imageVector = LucideIcons.Play,
                                        contentDescription = "Play ${slot.title}",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteCustomClip(slot) },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("delete_voice_${slot.id}")
                                ) {
                                    Icon(
                                        imageVector = LucideIcons.Trash2,
                                        contentDescription = "Delete ${slot.title}",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }

                            if (isThisRecording) {
                                Button(
                                    onClick = { finishRecording(slot) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.error
                                    ),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("stop_record_${slot.id}")
                                ) {
                                    Icon(
                                        imageVector = LucideIcons.Square,
                                        contentDescription = "Stop recording",
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text("Stop")
                                }
                            } else {
                                OutlinedButton(
                                    onClick = {
                                        if (activeRecordingSlot != null) {
                                            recorder.cancelAndDelete()
                                            activeRecordingSlot = null
                                        }
                                        val granted = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.RECORD_AUDIO
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (granted) {
                                            val target = onCreateVoiceTarget(slot)
                                            if (recorder.startRecordingToFile(target) { finishRecording(slot) }) {
                                                activeRecordingSlot = slot
                                                voiceFeedback = null
                                            } else {
                                                voiceFeedback = "Microphone couldn't start."
                                            }
                                        } else {
                                            pendingRecordSlot = slot
                                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    },
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("record_voice_${slot.id}")
                                ) {
                                    Icon(
                                        imageVector = if (hasFile) LucideIcons.Activity else LucideIcons.Mic,
                                        contentDescription = if (hasFile) "Re-record" else "Record",
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (hasFile) "Redo" else "Record")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
