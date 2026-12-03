package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.audio.SleepAudioPlaybackState
import com.example.model.BedtimeStory
import com.example.model.SleepAmbientTrack
import com.example.model.StoryVoiceCadence
import com.example.model.builtInBedtimeStories
import com.example.model.personalizeStoryText
import com.example.ui.theme.LocalWellnessPalette

@Composable
fun BedtimeStoryTheaterDialog(
    state: SleepAudioPlaybackState,
    onSelectStory: (BedtimeStory) -> Unit,
    onToggleStory: () -> Unit,
    onJumpParagraph: (Int) -> Unit,
    onSelectCadence: (StoryVoiceCadence) -> Unit,
    onSelectAmbientTrack: (SleepAmbientTrack) -> Unit,
    onToggleAmbient: () -> Unit,
    onStopAll: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalWellnessPalette.current
    val resolvedTitle = state.resolvedStoryTitle()
    val paragraphs = state.selectedStory.paragraphs
    val progress = ((state.currentParagraphIndex + 1).toFloat() / paragraphs.size.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(palette.nightSkyTop, palette.nightSkyBottom)
                    )
                )
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .testTag("bedtime_story_theater_dialog"),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize()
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
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoStories,
                            contentDescription = null,
                            tint = palette.nightMoonGold
                        )
                        Column {
                            Text(
                                text = "Cozy Story Theater 🌙📖",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = palette.nightTextPrimary
                            )
                            Text(
                                text = "Starring ${state.childName} & ${state.mascotName}",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.nightMoonGold
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("story_theater_close")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close Story Theater",
                            tint = palette.nightTextPrimary
                        )
                    }
                }

                // Story Selector Chips
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(builtInBedtimeStories, key = { it.id }) { story ->
                        val title = personalizeStoryText(story.title, state.childName, state.mascotName)
                        val selected = state.selectedStory.id == story.id
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectStory(story) },
                            label = { Text("${story.emoji} $title") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = palette.sleepAccent.copy(alpha = 0.4f),
                                selectedLabelColor = palette.nightTextPrimary,
                                labelColor = palette.nightTextMuted
                            )
                        )
                    }
                }

                // Cadence & Ambient Mix Strip
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(StoryVoiceCadence.entries) { cadence ->
                        FilterChip(
                            selected = state.storyCadence == cadence,
                            onClick = { onSelectCadence(cadence) },
                            label = { Text("${cadence.emoji} ${cadence.label}") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = palette.nightMoonGold.copy(alpha = 0.25f),
                                selectedLabelColor = palette.nightMoonGold,
                                labelColor = palette.nightTextMuted
                            )
                        )
                    }
                    item {
                        FilterChip(
                            selected = state.isAmbientPlaying,
                            onClick = {
                                if (!state.isAmbientPlaying && state.selectedTrack != SleepAmbientTrack.SOFT_RAIN) {
                                    onSelectAmbientTrack(SleepAmbientTrack.SOFT_RAIN)
                                }
                                onToggleAmbient()
                            },
                            label = {
                                Text(
                                    if (state.isAmbientPlaying) {
                                        "${state.selectedTrack.emoji} Rain/Calm ON"
                                    } else {
                                        "🌧️ Mix Soft Rain"
                                    }
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.MusicNote,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = palette.sleepAccent.copy(alpha = 0.4f),
                                selectedLabelColor = palette.nightTextPrimary,
                                labelColor = palette.nightTextMuted
                            )
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${state.selectedStory.emoji} $resolvedTitle",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = palette.nightTextPrimary
                        )
                        Text(
                            text = "Part ${state.currentParagraphIndex + 1}/${paragraphs.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.nightMoonGold
                        )
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        color = palette.nightMoonGold,
                        trackColor = palette.nightCardSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50))
                    )
                }

                // Story Paragraphs List (Tap any paragraph to jump)
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    itemsIndexed(paragraphs) { idx, rawPara ->
                        val text = personalizeStoryText(rawPara, state.childName, state.mascotName)
                        val active = idx == state.currentParagraphIndex
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (active) palette.sleepAccent.copy(alpha = 0.28f) else palette.nightCardSurface,
                            border = if (active) BorderStroke(1.5.dp, palette.nightMoonGold.copy(alpha = 0.7f)) else null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .clickable(onClickLabel = "Jump to part ${idx + 1}") {
                                    onJumpParagraph(idx)
                                }
                                .testTag("story_paragraph_$idx")
                        ) {
                            Text(
                                text = text,
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (active) palette.nightTextPrimary else palette.nightTextMuted,
                                fontWeight = if (active) FontWeight.Medium else FontWeight.Normal,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }

                // Bottom Playback Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onToggleStory,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.nightMoonGold,
                            contentColor = palette.nightSkyTop
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("story_theater_play_pause")
                    ) {
                        Icon(
                            imageVector = if (state.isStoryPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = null
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (state.isStoryPlaying) "Pause Story" else "Read Aloud 🔊",
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (state.isAnythingPlaying) {
                        FilledTonalButton(
                            onClick = onStopAll,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = palette.nightCardSurface,
                                contentColor = palette.nightTextPrimary
                            ),
                            modifier = Modifier
                                .height(52.dp)
                                .testTag("story_theater_stop_all")
                        ) {
                            Icon(Icons.Rounded.Stop, contentDescription = "Stop All Audio")
                        }
                    }
                }
            }
        }
    }
}
