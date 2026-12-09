package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.HydrationStreakState
import com.example.ui.theme.LocalWellnessPalette
import com.example.ui.theme.LucideIcons
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun HydrationStreakCard(
    streak: HydrationStreakState,
    onStartWaterCheckIn: () -> Unit,
    padding: Dp = 18.dp,
    modifier: Modifier = Modifier
) {
    val palette = LocalWellnessPalette.current
    var showWeekHistory by remember { mutableStateOf(false) }

    val targetRatio = (streak.todayCompletedCups.toFloat() / streak.todayTargetCups.coerceAtLeast(1).toFloat())
        .coerceIn(0f, 1f)
    val animatedFill by animateFloatAsState(
        targetValue = targetRatio,
        animationSpec = tween(durationMillis = 750, easing = FastOutSlowInEasing),
        label = "hydration_droplet_fill"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "hydration_streak_anim")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "water_wave_phase"
    )
    val flamePulse by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "flame_pulse"
    )

    val isStreakActive = streak.currentStreakDays > 0
    val waterAccent = palette.waterAccent
    val flameOuterColor = if (isStreakActive) palette.sunAccent else MaterialTheme.colorScheme.outline
    val flameInnerColor = if (isStreakActive) Color(0xFFFFE082) else MaterialTheme.colorScheme.surfaceVariant
    val surfaceBg = if (streak.goalMetToday) {
        Brush.linearGradient(
            listOf(
                palette.waterSoft.copy(alpha = 0.85f),
                palette.sunSoft.copy(alpha = 0.55f)
            )
        )
    } else {
        Brush.linearGradient(
            listOf(
                palette.waterSoft.copy(alpha = 0.72f),
                MaterialTheme.colorScheme.surface
            )
        )
    }

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        border = BorderStroke(
            width = 1.dp,
            color = if (streak.goalMetToday) palette.waterAccent.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("hydration_streak_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(surfaceBg)
                .padding(padding),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Animated Water Droplet Tank + Floating Flame Badge
                Box(
                    modifier = Modifier.size(width = 76.dp, height = 84.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val w = size.width
                        val h = size.height
                        val dropletPath = Path().apply {
                            moveTo(w * 0.50f, h * 0.08f)
                            cubicTo(
                                w * 0.78f, h * 0.36f,
                                w * 0.88f, h * 0.55f,
                                w * 0.86f, h * 0.69f
                            )
                            cubicTo(
                                w * 0.84f, h * 0.86f,
                                w * 0.69f, h * 0.94f,
                                w * 0.50f, h * 0.94f
                            )
                            cubicTo(
                                w * 0.31f, h * 0.94f,
                                w * 0.16f, h * 0.86f,
                                w * 0.14f, h * 0.69f
                            )
                            cubicTo(
                                w * 0.12f, h * 0.55f,
                                w * 0.22f, h * 0.36f,
                                w * 0.50f, h * 0.08f
                            )
                            close()
                        }

                        drawPath(
                            path = dropletPath,
                            color = waterAccent.copy(alpha = 0.14f)
                        )

                        if (animatedFill > 0.01f) {
                            clipPath(dropletPath) {
                                val topBound = h * 0.12f
                                val bottomBound = h * 0.95f
                                val baseY = bottomBound - (bottomBound - topBound) * animatedFill
                                val amp = 3.5f + 2f * (1f - animatedFill)

                                val wavePath = Path().apply {
                                    moveTo(0f, bottomBound)
                                    lineTo(0f, baseY)
                                    val steps = 18
                                    for (i in 0..steps) {
                                        val px = (i.toFloat() / steps) * w
                                        val py = baseY + sin((i.toFloat() / steps) * 2.2f * PI.toFloat() + wavePhase) * amp
                                        lineTo(px, py)
                                    }
                                    lineTo(w, bottomBound)
                                    close()
                                }
                                drawPath(
                                    path = wavePath,
                                    brush = Brush.verticalGradient(
                                        colors = listOf(
                                            waterAccent.copy(alpha = 0.78f),
                                            waterAccent
                                        ),
                                        startY = baseY,
                                        endY = bottomBound
                                    )
                                )

                                // Two subtle rising micro-bubbles inside the water fill
                                val bubbleOffset = (wavePhase / (2f * PI.toFloat()))
                                val bubble1Y = bottomBound - ((bottomBound - baseY) * ((0.2f + bubbleOffset) % 0.85f))
                                if (bubble1Y > baseY + 6f) {
                                    drawCircle(
                                        color = Color.White.copy(alpha = 0.42f),
                                        radius = 2.8f,
                                        center = Offset(w * 0.38f, bubble1Y)
                                    )
                                }
                                val bubble2Y = bottomBound - ((bottomBound - baseY) * ((0.6f + bubbleOffset) % 0.85f))
                                if (bubble2Y > baseY + 6f) {
                                    drawCircle(
                                        color = Color.White.copy(alpha = 0.34f),
                                        radius = 2.0f,
                                        center = Offset(w * 0.62f, bubble2Y)
                                    )
                                }
                            }
                        }

                        drawPath(
                            path = dropletPath,
                            color = waterAccent,
                            style = Stroke(width = 3.2f, cap = StrokeCap.Round)
                        )
                    }

                    // Animated Flame Crest at Top-Right of Droplet
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(30.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.matchParentSize()) {
                            val cx = size.width * 0.5f
                            val cy = size.height * 0.56f
                            val rOuter = size.minDimension * 0.44f * (if (isStreakActive) flamePulse else 0.9f)
                            if (isStreakActive) {
                                drawCircle(
                                    color = flameOuterColor.copy(alpha = 0.24f),
                                    radius = rOuter * 1.25f,
                                    center = Offset(cx, cy)
                                )
                            }
                            val outerFlame = Path().apply {
                                moveTo(cx, cy - rOuter * 1.15f)
                                cubicTo(
                                    cx + rOuter * 0.9f, cy - rOuter * 0.25f,
                                    cx + rOuter * 0.82f, cy + rOuter * 0.72f,
                                    cx, cy + rOuter * 0.85f
                                )
                                cubicTo(
                                    cx - rOuter * 0.82f, cy + rOuter * 0.72f,
                                    cx - rOuter * 0.9f, cy - rOuter * 0.25f,
                                    cx, cy - rOuter * 1.15f
                                )
                                close()
                            }
                            drawPath(outerFlame, color = flameOuterColor)

                            val rInner = rOuter * 0.52f
                            val innerFlame = Path().apply {
                                moveTo(cx, cy - rInner * 0.7f)
                                cubicTo(
                                    cx + rInner * 0.7f, cy,
                                    cx + rInner * 0.65f, cy + rInner * 0.7f,
                                    cx, cy + rInner * 0.82f
                                )
                                cubicTo(
                                    cx - rInner * 0.65f, cy + rInner * 0.7f,
                                    cx - rInner * 0.7f, cy,
                                    cx, cy - rInner * 0.7f
                                )
                                close()
                            }
                            drawPath(innerFlame, color = flameInnerColor)
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = LucideIcons.Flame,
                            contentDescription = null,
                            tint = if (isStreakActive) palette.sunAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Hydration Streak",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (streak.longestStreakDays > 0) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                            ) {
                                Text(
                                    text = "Best ${streak.longestStreakDays}d",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = when {
                            streak.currentStreakDays == 0 -> "Start today's goal!"
                            streak.currentStreakDays == 1 -> "1 day hydrated!"
                            else -> "${streak.currentStreakDays} days in a row!"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.testTag("hydration_streak_count_text")
                    )

                    Text(
                        text = if (streak.goalMetToday) {
                            "Today's goal met (${streak.todayCompletedCups}/${streak.todayTargetCups} cups) • Streak keeps glowing!"
                        } else {
                            val left = (streak.todayTargetCups - streak.todayCompletedCups).coerceAtLeast(1)
                            "${streak.todayCompletedCups}/${streak.todayTargetCups} cups today • $left more to light today's flame"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { showWeekHistory = !showWeekHistory }
                        .testTag("hydration_streak_expand_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = LucideIcons.Calendar,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (showWeekHistory) "Hide 7 days" else "7-day history",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Icon(
                            imageVector = if (showWeekHistory) LucideIcons.ChevronUp else LucideIcons.ChevronDown,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                FilledTonalButton(
                    onClick = onStartWaterCheckIn,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("hydration_streak_checkin_button")
                ) {
                    Icon(
                        imageVector = LucideIcons.Droplet,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (streak.goalMetToday) "Add Cup" else "Drink Cup")
                }
            }

            AnimatedVisibility(visible = showWeekHistory && streak.recentSevenDays.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("hydration_streak_7day_strip")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        streak.recentSevenDays.forEach { day ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (day.goalMet) {
                                        palette.waterAccent
                                    } else if (day.completedCups > 0) {
                                        palette.waterAccent.copy(alpha = 0.25f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (day.goalMet) LucideIcons.Check else LucideIcons.Droplet,
                                            contentDescription = "${day.shortDayLabel} ${day.completedCups}/${day.targetCups} cups",
                                            tint = if (day.goalMet) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = day.shortDayLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
