package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.MascotBondState
import com.example.model.MascotConfig
import com.example.model.MascotMood
import com.example.model.MascotTreat
import com.example.ui.theme.LocalWellnessPalette
import kotlinx.coroutines.launch

@Composable
fun InteractiveMascotStage(
    mascot: MascotConfig,
    mood: MascotMood,
    portraitSizeDp: Int = 188,
    bondState: MascotBondState = MascotBondState(),
    showBondCounter: Boolean = false,
    onPetMascot: (Boolean) -> Unit,
    lastBurstEmoji: String = "💕",
    burstTriggerCount: Int = 0,
    modifier: Modifier = Modifier
) {
    InteractiveMascot(
        mascot = mascot,
        mood = mood,
        bondState = bondState,
        portraitSizeDp = portraitSizeDp,
        showBondCounter = showBondCounter,
        onPetMascot = onPetMascot,
        lastBurstEmoji = lastBurstEmoji,
        burstTriggerCount = burstTriggerCount,
        modifier = modifier
    )
}

@Composable
fun MascotCarePlayCard(
    mascot: MascotConfig,
    bondState: MascotBondState,
    starBalance: Int,
    onPetMascot: (Boolean) -> Unit,
    onFeedTreat: (MascotTreat) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalWellnessPalette.current
    var treatBurstCount by remember { mutableIntStateOf(0) }
    var lastTreatEmoji by remember { mutableStateOf("🫐") }

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("mascot_care_play_card")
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Playroom & Treat Pantry 🍪💕",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Tap or rub ${mascot.name} to pet or share a healthy snack!",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = palette.sunSoft
                ) {
                    Text(
                        text = "Lv.${bondState.bondLevel} • ${bondState.bondTitle}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            // Bond Progress Bar
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Friendship Hearts (${bondState.xpIntoLevel}/${bondState.xpPerLevel} XP)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "🎁 ${bondState.freeTreatTokensRemaining} Free Treats Today",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                LinearProgressIndicator(
                    progress = { (bondState.xpIntoLevel.toFloat() / bondState.xpPerLevel.toFloat()).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(50))
                )
            }

            AnimatedVisibility(
                visible = bondState.lastReactionText.isNotBlank(),
                enter = fadeIn() + scaleIn(initialScale = 0.94f) + slideInVertically { -it / 4 },
                exit = fadeOut()
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = palette.heroStart.copy(alpha = 0.25f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = bondState.lastReactionText,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalButton(
                    onClick = {
                        lastTreatEmoji = "💕"
                        treatBurstCount += 1
                        onPetMascot(false)
                    },
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("mascot_pet_button")
                ) {
                    Text("Pet ${mascot.name} 💕 (+2 XP)", maxLines = 1)
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.waterSoft
                ) {
                    Text(
                        text = "⭐ $starBalance",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                    )
                }
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                items(MascotTreat.entries, key = { it.name }) { treat ->
                    val usesFree = bondState.freeTreatTokensRemaining > 0
                    val canAfford = usesFree || starBalance >= treat.starCost
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (canAfford) palette.creamSurface else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        tonalElevation = if (canAfford) 2.dp else 0.dp,
                        modifier = Modifier
                            .width(136.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable(
                                enabled = canAfford,
                                onClickLabel = "Feed ${treat.title}"
                            ) {
                                lastTreatEmoji = treat.emoji
                                treatBurstCount += 1
                                onFeedTreat(treat)
                            }
                            .testTag("treat_card_${treat.name.lowercase()}")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(treat.emoji, style = MaterialTheme.typography.headlineSmall)
                            Text(
                                text = treat.title,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                                maxLines = 1
                            )
                            Text(
                                text = "+${treat.bondXp} Bond XP",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.height(2.dp))
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (usesFree) palette.sunSoft else MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = if (usesFree) "Free Token 🎁" else "${treat.starCost} ⭐",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
