package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.DailyHabitLog
import com.example.model.DailyScreenTimeState
import com.example.model.formatMinutesAsHoursAndMinutes
import com.example.ui.motion.LocalMotionPolicy
import com.example.ui.motion.MotionSprings
import com.example.ui.motion.rememberHapticChoreographer
import com.example.ui.theme.LocalWellnessPalette
import com.example.ui.theme.LucideIcons
import kotlin.math.roundToInt

enum class WellnessChartMetric(val label: String, val unit: String) {
    HYDRATION("💧 Water", "cups"),
    MOVEMENT("⚡ Move", "breaks"),
    SLEEP_CONSISTENCY("🌙 Habits", "done"),
    SCREEN_BALANCE("⭐ Focus", "pts")
}

data class WellnessChartPoint(
    val dateKey: String,
    val dayLabel: String,
    val value: Float,
    val maxValue: Float,
    val detailSummary: String,
    val isToday: Boolean
) {
    val ratio: Float
        get() = if (maxValue <= 0f) 0f else (value / maxValue).coerceIn(0f, 1f)
}

fun buildSevenDayChartPoints(
    logs: List<DailyHabitLog>,
    metric: WellnessChartMetric,
    waterTarget: Int = 4,
    todayKey: String = ""
): List<WellnessChartPoint> {
    val safeWaterTarget = waterTarget.coerceAtLeast(1)
    val recentChronological = logs
        .sortedBy { it.dateKey }
        .takeLast(7)

    val padded: List<DailyHabitLog?> = if (recentChronological.size >= 7) {
        recentChronological
    } else {
        List(7 - recentChronological.size) { null } + recentChronological
    }

    return padded.mapIndexed { index, log ->
        if (log == null) {
            WellnessChartPoint(
                dateKey = "empty_$index",
                dayLabel = "—",
                value = 0f,
                maxValue = when (metric) {
                    WellnessChartMetric.HYDRATION -> safeWaterTarget.toFloat()
                    WellnessChartMetric.MOVEMENT -> 4f
                    WellnessChartMetric.SLEEP_CONSISTENCY -> 3f
                    WellnessChartMetric.SCREEN_BALANCE -> 100f
                },
                detailSummary = "No habits logged on this day yet",
                isToday = false
            )
        } else {
            val water = log.waterCompletedCount.toInt().coerceAtLeast(0)
            val moves = log.movementCount.toInt().coerceAtLeast(0)
            val routineBits = (if (log.morningRoutineDone) 1 else 0) +
                (if (log.bedtimeRoutineDone) 1 else 0) +
                (if (water >= safeWaterTarget) 1 else 0)
            val focusScore = (
                ((water.toFloat() / safeWaterTarget.toFloat()).coerceIn(0f, 1f) * 40f) +
                    ((moves.toFloat() / 2f).coerceIn(0f, 1f) * 25f) +
                    (if (log.morningRoutineDone) 15f else 0f) +
                    (if (log.bedtimeRoutineDone) 20f else 0f)
                ).roundToInt().coerceIn(0, 100)

            val (value, maxVal) = when (metric) {
                WellnessChartMetric.HYDRATION -> water.toFloat() to safeWaterTarget.toFloat()
                WellnessChartMetric.MOVEMENT -> moves.toFloat() to 4f
                WellnessChartMetric.SLEEP_CONSISTENCY -> routineBits.toFloat() to 3f
                WellnessChartMetric.SCREEN_BALANCE -> focusScore.toFloat() to 100f
            }

            val morningEmoji = if (log.morningRoutineDone) "☀️ Morning" else "☀️ Pending"
            val bedtimeEmoji = if (log.bedtimeRoutineDone) "🌙 Bedtime" else "🌙 Pending"
            val summary = "${log.dateKey}: $water cups • $moves moves • $morningEmoji • $bedtimeEmoji ($focusScore pts)"

            WellnessChartPoint(
                dateKey = log.dateKey,
                dayLabel = log.dateKey.takeLast(2),
                value = value,
                maxValue = maxVal,
                detailSummary = summary,
                isToday = todayKey.isNotBlank() && log.dateKey == todayKey
            )
        }
    }
}

@Composable
fun InteractiveWellnessChartCard(
    logs: List<DailyHabitLog>,
    screenTime: DailyScreenTimeState = DailyScreenTimeState(),
    waterTarget: Int = 4,
    todayKey: String = "",
    modifier: Modifier = Modifier
) {
    val palette = LocalWellnessPalette.current
    val motionPolicy = LocalMotionPolicy.current
    val haptics = rememberHapticChoreographer()

    var selectedMetric by remember { mutableStateOf(WellnessChartMetric.HYDRATION) }
    val points = remember(logs, selectedMetric, waterTarget, todayKey) {
        buildSevenDayChartPoints(
            logs = logs,
            metric = selectedMetric,
            waterTarget = waterTarget,
            todayKey = todayKey
        )
    }
    var selectedDayIndex by remember(logs, todayKey) {
        mutableIntStateOf(
            points.indexOfLast { it.dateKey.startsWith("20") || it.value > 0f }
                .takeIf { it >= 0 } ?: 6
        )
    }
    val safeSelectedIndex = selectedDayIndex.coerceIn(0, (points.size - 1).coerceAtLeast(0))
    val activePoint = points.getOrNull(safeSelectedIndex)

    val metricColor = when (selectedMetric) {
        WellnessChartMetric.HYDRATION -> palette.waterAccent
        WellnessChartMetric.MOVEMENT -> palette.mintBadge
        WellnessChartMetric.SLEEP_CONSISTENCY -> palette.sleepAccent
        WellnessChartMetric.SCREEN_BALANCE -> MaterialTheme.colorScheme.primary
    }
    val trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("interactive_wellness_chart_card")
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
                        text = "📊 7-Day Wellness Chart",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = "Tap a pillar or bar to inspect any day",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = palette.sunSoft
                ) {
                    Text(
                        text = "📱 ${formatMinutesAsHoursAndMinutes(screenTime.usedMinutes)}/${formatMinutesAsHoursAndMinutes(screenTime.clampedLimitMinutes)}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WellnessChartMetric.entries.forEach { metric ->
                    FilterChip(
                        selected = selectedMetric == metric,
                        onClick = {
                            haptics.tick()
                            selectedMetric = metric
                        },
                        label = { Text(metric.label) },
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("chart_metric_${metric.name.lowercase()}")
                    )
                }
            }

            val animatedRatios = points.mapIndexed { idx, pt ->
                animateFloatAsState(
                    targetValue = if (pt.value <= 0f) 0.06f else pt.ratio.coerceAtLeast(0.14f),
                    animationSpec = if (motionPolicy.shouldSkipHeavyEffects) {
                        MotionSprings.ReducedFade
                    } else {
                        spring(dampingRatio = 0.72f, stiffness = 240f + idx * 12f)
                    },
                    label = "chartBar_$idx"
                ).value
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(136.dp)
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(136.dp)
                ) {
                    val slotWidth = size.width / 7f
                    val barWidth = (slotWidth * 0.50f).coerceAtMost(36.dp.toPx())
                    for (i in 0 until 7) {
                        val x = slotWidth * i + (slotWidth - barWidth) / 2f
                        val isSelected = i == safeSelectedIndex
                        drawRoundRect(
                            color = trackColor,
                            topLeft = Offset(x, 0f),
                            size = Size(barWidth, size.height),
                            cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
                        )
                        val ratio = animatedRatios.getOrElse(i) { 0.08f }
                        val bh = size.height * ratio
                        val topY = size.height - bh
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = if (isSelected) {
                                    listOf(metricColor, metricColor.copy(alpha = 0.78f))
                                } else {
                                    listOf(metricColor.copy(alpha = 0.65f), metricColor.copy(alpha = 0.42f))
                                }
                            ),
                            topLeft = Offset(x, topY),
                            size = Size(barWidth, bh),
                            cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
                        )
                        if (isSelected) {
                            drawCircle(
                                color = Color.White.copy(alpha = 0.85f),
                                radius = 3.5.dp.toPx(),
                                center = Offset(x + barWidth / 2f, (topY + 8.dp.toPx()).coerceAtMost(size.height - 6.dp.toPx()))
                            )
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
                    for (i in 0 until 7) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    haptics.tick()
                                    selectedDayIndex = i
                                }
                                .testTag("chart_bar_hit_$i")
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                points.forEachIndexed { i, point ->
                    val isSelected = i == safeSelectedIndex
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) {
                            metricColor.copy(alpha = 0.18f)
                        } else {
                            Color.Transparent
                        },
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                haptics.tick()
                                selectedDayIndex = i
                            }
                            .testTag("chart_day_chip_$i")
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "${point.value.roundToInt()}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                color = if (isSelected) metricColor else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (point.isToday) "Now" else point.dayLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) metricColor else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = activePoint != null) {
                if (activePoint != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = palette.creamSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("wellness_chart_detail_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = LucideIcons.Sparkles,
                                contentDescription = null,
                                tint = metricColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = activePoint.detailSummary,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TodayAdventurePathCard(
    waterCount: Int,
    waterTarget: Int,
    movementCount: Int,
    routinesDone: Int,
    routinesTotal: Int,
    bedtimeDone: Boolean,
    streakDays: Int,
    onWaterClick: () -> Unit,
    onMoveClick: () -> Unit,
    onRoutinesClick: () -> Unit,
    onBedtimeClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalWellnessPalette.current
    val haptics = rememberHapticChoreographer()
    val waterDone = waterCount >= waterTarget.coerceAtLeast(1)
    val moveDone = movementCount >= 1
    val habitsDone = routinesTotal > 0 && routinesDone >= routinesTotal
    val completedSteps = listOf(waterDone, moveDone, habitsDone, bedtimeDone).count { it }

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("today_adventure_path_card")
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
                        text = "🗺️ Today's Quest Path",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (completedSteps == 4) {
                            "All 4 quests cleared — hero streak at $streakDays days! 🌟"
                        } else {
                            "$completedSteps of 4 checkpoints cleared • tap any step to jump in"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (completedSteps == 4) MaterialTheme.colorScheme.primaryContainer else palette.sunSoft
                ) {
                    Text(
                        text = "$completedSteps/4 Done",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AdventureStepNode(
                    icon = LucideIcons.Droplet,
                    title = "Water",
                    subtitle = "$waterCount/${waterTarget.coerceAtLeast(1)}",
                    done = waterDone,
                    accent = palette.waterAccent,
                    onClick = {
                        haptics.tick()
                        onWaterClick()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("adventure_step_water")
                )
                AdventureStepNode(
                    icon = LucideIcons.Activity,
                    title = "Move",
                    subtitle = "${movementCount}x",
                    done = moveDone,
                    accent = palette.mintBadge,
                    onClick = {
                        haptics.tick()
                        onMoveClick()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("adventure_step_move")
                )
                AdventureStepNode(
                    icon = LucideIcons.CheckSquare,
                    title = "Habits",
                    subtitle = "$routinesDone/${routinesTotal.coerceAtLeast(1)}",
                    done = habitsDone,
                    accent = MaterialTheme.colorScheme.primary,
                    onClick = {
                        haptics.tick()
                        onRoutinesClick()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("adventure_step_habits")
                )
                AdventureStepNode(
                    icon = LucideIcons.Moon,
                    title = "Sleep",
                    subtitle = if (bedtimeDone) "Cozy" else "Prep",
                    done = bedtimeDone,
                    accent = palette.sleepAccent,
                    onClick = {
                        haptics.tick()
                        onBedtimeClick()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("adventure_step_sleep")
                )
            }
        }
    }
}

@Composable
private fun AdventureStepNode(
    icon: ImageVector,
    title: String,
    subtitle: String,
    done: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (done) accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(34.dp)
                    .background(
                        color = if (done) accent else MaterialTheme.colorScheme.surface,
                        shape = CircleShape
                    )
            ) {
                Icon(
                    imageVector = if (done) LucideIcons.Check else icon,
                    contentDescription = title,
                    tint = if (done) Color.White else accent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}
