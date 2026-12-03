package com.example.ui

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.audio.SleepAudioPlaybackState
import com.example.model.BedtimeStory
import com.example.model.SleepAmbientTrack
import com.example.model.SleepTimerOption
import com.example.model.builtInBedtimeStories
import com.example.ui.theme.LocalWellnessPalette

@Composable
fun SleepAudioPlayerCard(
    state: SleepAudioPlaybackState,
    nightMode: Boolean,
    onSelectTrack: (SleepAmbientTrack) -> Unit,
    onToggleAmbient: () -> Unit,
    onSelectStory: (BedtimeStory) -> Unit,
    onToggleStory: () -> Unit,
    onSelectTimer: (SleepTimerOption) -> Unit,
    onStopAll: () -> Unit,
    onOpenStoryTheater: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = LocalWellnessPalette.current
    val cardBg = if (nightMode) palette.nightCardSurface else MaterialTheme.colorScheme.surface
    val titleColor = if (nightMode) palette.nightTextPrimary else MaterialTheme.colorScheme.onSurface
    val mutedColor = if (nightMode) palette.nightTextMuted else MaterialTheme.colorScheme.onSurfaceVariant
    val accentColor = if (nightMode) palette.nightMoonGold else MaterialTheme.colorScheme.primary
    val chipSelectedBg = if (nightMode) palette.sleepAccent.copy(alpha = 0.34f) else MaterialTheme.colorScheme.primaryContainer
    val chipSelectedText = if (nightMode) palette.nightTextPrimary else MaterialTheme.colorScheme.onPrimaryContainer

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = if (nightMode) BorderStroke(1.dp, palette.sleepAccent.copy(alpha = 0.35f)) else null,
        modifier = modifier
            .fillMaxWidth()
            .testTag("sleep_audio_player_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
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
                    Icon(
                        imageVector = if (state.isAnythingPlaying) Icons.Rounded.GraphicEq else Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = accentColor
                    )
                    Column {
                        Text(
                            text = "🎧 Offline Sleep Sounds & Stories",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = titleColor
                        )
                        Text(
                            text = state.statusNote,
                            style = MaterialTheme.typography.labelMedium,
                            color = mutedColor
                        )
                    }
                }
                if (state.isAnythingPlaying) {
                    OutlinedButton(
                        onClick = onStopAll,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.5f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = titleColor),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("sleep_audio_stop_all")
                    ) {
                        Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Stop")
                    }
                }
            }

            // 1. Ambient Sounds
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Calming Ambient Soundscapes (100% Offline)",
                    style = MaterialTheme.typography.labelLarge,
                    color = mutedColor
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(SleepAmbientTrack.entries) { track ->
                        val selected = state.selectedTrack == track
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectTrack(track) },
                            label = { Text("${track.emoji} ${track.title}") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = chipSelectedBg,
                                selectedLabelColor = chipSelectedText,
                                labelColor = titleColor
                            )
                        )
                    }
                }
                Button(
                    onClick = onToggleAmbient,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (nightMode) palette.sleepAccent else MaterialTheme.colorScheme.primary,
                        contentColor = if (nightMode) palette.nightTextPrimary else MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("sleep_audio_ambient_toggle")
                ) {
                    Icon(
                        imageVector = if (state.isAmbientPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (state.isAmbientPlaying) {
                            "Pause ${state.selectedTrack.emoji} ${state.selectedTrack.title}"
                        } else {
                            "Play ${state.selectedTrack.emoji} ${state.selectedTrack.title}"
                        }
                    )
                }
            }

            HorizontalDivider(color = mutedColor.copy(alpha = 0.22f))

            // 2. Spoken Bedtime Stories
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoStories,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Calm Spoken Bedtime Stories",
                        style = MaterialTheme.typography.labelLarge,
                        color = mutedColor
                    )
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(builtInBedtimeStories, key = { it.id }) { story ->
                        val selected = state.selectedStory.id == story.id
                        val personalizedLabel = com.example.model.personalizeStoryText(
                            story.title,
                            state.childName,
                            state.mascotName
                        )
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectStory(story) },
                            label = { Text("${story.emoji} $personalizedLabel") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = chipSelectedBg,
                                selectedLabelColor = chipSelectedText,
                                labelColor = titleColor
                            )
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (nightMode) palette.nightSkyTop.copy(alpha = 0.65f) else palette.sleepSoft,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val previewText = state.resolvedParagraph(state.currentParagraphIndex)
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "${state.selectedStory.emoji} ${state.resolvedStoryTitle()} • ${state.selectedStory.durationHint}",
                            style = MaterialTheme.typography.labelMedium,
                            color = accentColor,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = previewText,
                            style = MaterialTheme.typography.bodySmall,
                            color = titleColor
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = onToggleStory,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = chipSelectedBg,
                            contentColor = chipSelectedText
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("sleep_audio_story_toggle")
                    ) {
                        Icon(
                            imageVector = if (state.isStoryPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = null
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (state.isStoryPlaying) {
                                "Pause (${state.currentParagraphIndex + 1}/${state.selectedStory.paragraphs.size})"
                            } else {
                                "Read Aloud 🔊"
                            },
                            maxLines = 1
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenStoryTheater,
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.5f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = titleColor),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("open_story_theater_button")
                    ) {
                        Text("Theater 📖✨", maxLines = 1)
                    }
                }
            }

            // 3. Sleep Timer Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Timer,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (state.timerRemainingSeconds > 0) {
                            val m = state.timerRemainingSeconds / 60
                            val s = state.timerRemainingSeconds % 60
                            "Auto-Fade: %02d:%02d".format(m, s)
                        } else {
                            "Sleep Timer:"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = accentColor
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SleepTimerOption.entries.forEach { option ->
                        FilterChip(
                            selected = state.timerOption == option,
                            onClick = { onSelectTimer(option) },
                            label = { Text(option.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = chipSelectedBg,
                                selectedLabelColor = chipSelectedText,
                                labelColor = titleColor
                            )
                        )
                    }
                }
            }
        }
    }
}
