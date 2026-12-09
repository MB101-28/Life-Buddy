package com.example.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.ui.theme.LucideIcons
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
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
import androidx.compose.ui.unit.dp
import com.example.model.MuscleGroup
import com.example.model.beginnerMuscleCatalog
import com.example.ui.theme.LocalWellnessPalette
import com.example.viewmodel.MuscleCoachState

@Composable
fun MuscleWorkoutGuideSection(
    childName: String,
    coachState: MuscleCoachState,
    onAskCoach: (MuscleGroup, String) -> Unit,
    onLogMovementBreak: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalWellnessPalette.current
    var selectedMuscle by remember { mutableStateOf(MuscleGroup.ABDOMEN) }
    var customQuestion by remember { mutableStateOf("") }

    val exercises = remember(selectedMuscle) {
        beginnerMuscleCatalog.filter { it.muscleGroup == selectedMuscle }
    }

    val quickQuestions = remember(selectedMuscle) {
        when (selectedMuscle) {
            MuscleGroup.ABDOMEN -> listOf(
                "How do I protect my lower back?",
                "Give me an easier beginner tummy move!",
                "How should I breathe during core moves?"
            )
            MuscleGroup.BACK -> listOf(
                "Gentle back stretch after sitting at school?",
                "How do I sit tall without slouching?",
                "What if my shoulders feel tight?"
            )
            MuscleGroup.ARMS -> listOf(
                "Easy wall push-up form check!",
                "Fun arm stretch between homework?",
                "Make arm moves easier for beginners"
            )
            MuscleGroup.LEGS -> listOf(
                "How do I stay steady on one foot?",
                "Fun animal hop move for indoors?",
                "Easy stretch for tired legs"
            )
            MuscleGroup.FULL_BODY -> listOf(
                "Give me a 2-minute whole-body wake up!",
                "Calm stretch before bedtime",
                "Fun stretch I can do with family"
            )
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = palette.heroStart.copy(alpha = 0.30f)),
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
                    Icon(LucideIcons.Dumbbell, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Text("Beginner Muscle Workout Tips", style = MaterialTheme.typography.titleLarge)
                }
                Text(
                    text = "Tap any muscle area below for easy, kid-safe beginner moves and ask Gemini Coach for gentle form tips!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(MuscleGroup.entries) { mg ->
                        val selected = selectedMuscle == mg
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (selected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            modifier = Modifier
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                    shape = RoundedCornerShape(18.dp)
                                )
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { selectedMuscle = mg }
                                .testTag("muscle_card_${mg.name}")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(LucideIcons.Dumbbell, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                Text(
                                    text = mg.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                            }
                        }
                    }
                }
                Text(
                    text = "${selectedMuscle.title}: ${selectedMuscle.subtitle}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        exercises.forEach { ex ->
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("exercise_card_${ex.id}")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.size(46.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(LucideIcons.Activity, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ex.name, style = MaterialTheme.typography.titleMedium)
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = palette.creamSurface
                            ) {
                                Text(
                                    text = "Beginner Pace: ${ex.durationOrReps}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = ex.howTo,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.creamSurface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Form Tip: ${ex.beginnerTip}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        }

        Card(
            shape = RoundedCornerShape(24.dp),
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
                    Icon(LucideIcons.Sparkles, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        text = "Ask Gemini Beginner Coach (${selectedMuscle.title})",
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(quickQuestions) { q ->
                        SuggestionChip(
                            onClick = { onAskCoach(selectedMuscle, q) },
                            label = { Text(q) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = customQuestion,
                        onValueChange = { customQuestion = it },
                        placeholder = { Text("Ask $childName's beginner question...") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("muscle_coach_input")
                    )
                    FilledIconButton(
                        onClick = {
                            val toAsk = customQuestion
                            customQuestion = ""
                            onAskCoach(selectedMuscle, toAsk)
                        },
                        enabled = customQuestion.isNotBlank() && coachState !is MuscleCoachState.Loading,
                        modifier = Modifier
                            .size(50.dp)
                            .testTag("muscle_coach_send")
                    ) {
                        if (coachState is MuscleCoachState.Loading) {
                            BuddyInlineLoadingSpinner(
                                tint = MaterialTheme.colorScheme.onPrimary,
                                size = 20.dp
                            )
                        } else {
                            Icon(LucideIcons.Send, contentDescription = "Ask Gemini Coach")
                        }
                    }
                }

                when (coachState) {
                    is MuscleCoachState.Loading -> {
                        BuddyLoadingVisual(
                            kind = BuddyLoadingKind.AI_THINKING,
                            label = "Thinking of beginner ${coachState.muscleGroup.title} tips...",
                            compact = true
                        )
                    }
                    is MuscleCoachState.Streaming -> {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = coachState.answer,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                    is MuscleCoachState.Success -> {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = coachState.answer,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                    is MuscleCoachState.Error -> {
                        Text(
                            text = coachState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    MuscleCoachState.Idle -> Unit
                }

                Button(
                    onClick = onLogMovementBreak,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("muscle_guide_log_move_button")
                ) {
                    Icon(LucideIcons.Activity, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Completed Beginner Move")
                }
            }
        }
    }
}
