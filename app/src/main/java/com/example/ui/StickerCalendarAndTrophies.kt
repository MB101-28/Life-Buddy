package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AchievementBadge
import com.example.model.DailyHabitLog
import com.example.model.MascotBondState
import com.example.model.MetricType
import com.example.model.WeeklyStickerDay
import com.example.model.buildWeeklyStickerDays
import com.example.ui.theme.LocalWellnessPalette

@Composable
fun WeeklyStickerCalendarCard(
    habitLogs: List<DailyHabitLog>,
    modifier: Modifier = Modifier
) {
    val palette = LocalWellnessPalette.current
    val stickerDays = remember(habitLogs) { buildWeeklyStickerDays(habitLogs) }
    var selectedDateKey by remember(stickerDays) {
        mutableStateOf(stickerDays.lastOrNull()?.dateKey)
    }
    val selectedDay = stickerDays.firstOrNull { it.dateKey == selectedDateKey } ?: stickerDays.lastOrNull()
    val fullCozyDays = stickerDays.count { it.isFullCozyDay }

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("weekly_sticker_calendar_card")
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Weekly Habit Sticker Album 📅✨",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Tap any day to see the habit stickers you collected!",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (fullCozyDays > 0) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = palette.sunSoft
                    ) {
                        Text(
                            text = "🌟 $fullCozyDays Full Days",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                stickerDays.forEach { day ->
                    val isSelected = selectedDay?.dateKey == day.dateKey
                    val tileBg = when {
                        day.isFullCozyDay -> palette.sunSoft
                        day.cozyScore > 0 -> palette.waterSoft
                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = tileBg,
                        border = when {
                            isSelected -> BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                            day.isToday -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary)
                            else -> null
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(78.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(onClickLabel = "Inspect ${day.dayShortLabel} stickers") {
                                selectedDateKey = day.dateKey
                            }
                            .testTag("sticker_day_${day.dateKey}")
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 6.dp, horizontal = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (day.isToday) "Today" else day.dayShortLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (day.isToday || isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (day.isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = when {
                                    day.isFullCozyDay -> "🌟"
                                    day.stickers.isNotEmpty() -> day.stickers.first()
                                    else -> "🌱"
                                },
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "${day.cozyScore}/4",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = selectedDay != null,
                enter = fadeIn() + slideInVertically { -it / 4 },
                exit = fadeOut()
            ) {
                selectedDay?.let { day ->
                    StickerDayDetailPanel(day = day)
                }
            }
        }
    }
}

@Composable
private fun StickerDayDetailPanel(day: WeeklyStickerDay) {
    val palette = LocalWellnessPalette.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = palette.creamSurface,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("sticker_day_detail_panel")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${day.dayShortLabel} (${day.dateKey})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (day.stickers.isEmpty()) "No stickers yet" else day.stickers.joinToString(" "),
                    style = MaterialTheme.typography.titleMedium
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StickerLegendChip("💧 ${day.waterCount}", day.waterCount > 0, Modifier.weight(1f))
                StickerLegendChip("☀️ Morning", day.morningDone, Modifier.weight(1f))
                StickerLegendChip("🏃 ${day.movementCount}", day.movementCount > 0, Modifier.weight(1f))
                StickerLegendChip("🌙 Sleep", day.bedtimeDone, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun StickerLegendChip(label: String, earned: Boolean, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (earned) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        modifier = modifier
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (earned) FontWeight.SemiBold else FontWeight.Normal,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)
        )
    }
}

@Composable
fun TrophyShelfGridCard(
    achievements: List<AchievementBadge>,
    habitLogs: List<DailyHabitLog>,
    bondState: MascotBondState,
    onClaimTrophy: (AchievementBadge) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalWellnessPalette.current
    val totalWater = remember(habitLogs) { habitLogs.sumOf { it.waterCompletedCount } }
    val totalMove = remember(habitLogs) { habitLogs.sumOf { it.movementCount } }
    val totalSleep = remember(habitLogs) { habitLogs.count { it.bedtimeRoutineDone }.toLong() }
    val activeDays = remember(habitLogs) {
        habitLogs.count { it.waterCompletedCount > 0 || it.morningRoutineDone || it.bedtimeRoutineDone }.toLong()
    }
    val unlockedCount = achievements.count { it.unlocked }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Collectible Trophy Shelf 🏆", style = MaterialTheme.typography.titleLarge)
            Surface(
                shape = RoundedCornerShape(50),
                color = palette.sunSoft
            ) {
                Text(
                    text = "$unlockedCount / ${achievements.size} Unlocked",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }

        val rows = achievements.chunked(2)
        rows.forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                pair.forEach { badge ->
                    val currentValue = when (badge.resolvedMetric()) {
                        MetricType.WATER -> totalWater
                        MetricType.MOVEMENT -> totalMove
                        MetricType.SLEEP -> totalSleep
                        MetricType.STREAK -> activeDays
                        MetricType.BOND -> bondState.bondLevel.toLong()
                        MetricType.STORIES -> bondState.storiesReadCount.toLong()
                    }
                    val claimed = badge.id in bondState.claimedTrophyIds
                    TrophyTileCard(
                        badge = badge,
                        currentValue = currentValue,
                        claimed = claimed,
                        onClaim = { onClaimTrophy(badge) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (pair.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun TrophyTileCard(
    badge: AchievementBadge,
    currentValue: Long,
    claimed: Boolean,
    onClaim: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalWellnessPalette.current
    val progress = (currentValue.toFloat() / badge.targetCount.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (badge.unlocked) {
                palette.sunSoft.copy(alpha = 0.72f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        border = if (badge.unlocked && !claimed) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
        elevation = CardDefaults.cardElevation(defaultElevation = if (badge.unlocked) 3.dp else 1.dp),
        modifier = modifier.testTag("trophy_card_${badge.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = if (badge.unlocked) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.size(54.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(badge.emoji, style = MaterialTheme.typography.headlineSmall)
                }
            }
            Text(
                text = badge.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = badge.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                minLines = 2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            LinearProgressIndicator(
                progress = { if (badge.unlocked) 1f else progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(50))
            )
            when {
                badge.unlocked && !claimed -> {
                    Button(
                        onClick = onClaim,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("claim_trophy_${badge.id}")
                    ) {
                        Text("Claim +${badge.rewardStars} ⭐", maxLines = 1)
                    }
                }
                badge.unlocked && claimed -> {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Collected ✅",
                            style = MaterialTheme.typography.labelLarge,
                            textAlign = TextAlign.Center,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(vertical = 10.dp)
                        )
                    }
                }
                else -> {
                    Text(
                        text = "${currentValue.coerceAtMost(badge.targetCount)} / ${badge.targetCount} • +${badge.rewardStars} ⭐",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}
