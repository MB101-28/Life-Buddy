package com.example.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalWellnessPalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class BuddyLoadingKind {
    STORY_PAINTING,
    AI_THINKING,
    SCULPTING_3D,
    HEALTH_SYNC,
    VOICE_WAVE
}

@Composable
fun BuddyLoadingVisual(
    kind: BuddyLoadingKind,
    label: String,
    subtitle: String = "",
    progress: Float? = null,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val palette = LocalWellnessPalette.current
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.tertiary
    val accent = palette.sunAccent
    val containerColor = when (kind) {
        BuddyLoadingKind.STORY_PAINTING -> palette.creamSurface
        BuddyLoadingKind.SCULPTING_3D -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
        BuddyLoadingKind.HEALTH_SYNC -> palette.waterSoft
        BuddyLoadingKind.VOICE_WAVE -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
        BuddyLoadingKind.AI_THINKING -> palette.heroStart.copy(alpha = 0.38f)
    }

    val transition = rememberInfiniteTransition(label = "buddyLoadingTransition")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )
    val breath by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breath"
    )

    val orbSize = if (compact) 46.dp else 64.dp

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = containerColor,
        tonalElevation = 1.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(if (compact) 12.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Canvas(modifier = Modifier.size(orbSize)) {
                    val w = size.width
                    val h = size.height
                    val cx = w / 2f
                    val cy = h / 2f
                    val rad = minOf(w, h) * 0.42f

                    when (kind) {
                        BuddyLoadingKind.STORY_PAINTING -> {
                            // Cozy glowing canvas card + sweeping rainbow brush stroke + sparkles
                            drawRoundRect(
                                brush = Brush.linearGradient(
                                    listOf(
                                        primary.copy(alpha = 0.22f),
                                        accent.copy(alpha = 0.30f)
                                    )
                                ),
                                topLeft = Offset(w * 0.12f, h * 0.14f),
                                size = Size(w * 0.76f, h * 0.68f),
                                cornerRadius = CornerRadius(w * 0.14f, w * 0.14f)
                            )
                            val sweepX = w * (0.24f + 0.52f * ((sin(phase * 2f * PI.toFloat()) + 1f) * 0.5f))
                            val sweepY = h * (0.36f + 0.22f * cos(phase * 4f * PI.toFloat()))
                            val arcPath = Path().apply {
                                moveTo(w * 0.22f, h * 0.58f)
                                quadraticTo(sweepX, h * 0.24f, w * 0.78f, h * 0.52f)
                            }
                            drawPath(
                                path = arcPath,
                                brush = Brush.horizontalGradient(listOf(primary, accent, secondary)),
                                style = Stroke(width = w * 0.09f, cap = StrokeCap.Round)
                            )
                            // Moving brush tip glow
                            drawCircle(
                                color = accent,
                                radius = w * (0.09f + breath * 0.03f),
                                center = Offset(sweepX, sweepY)
                            )
                            drawCircle(
                                color = Color.White.copy(alpha = 0.85f),
                                radius = w * 0.045f,
                                center = Offset(sweepX, sweepY)
                            )
                        }

                        BuddyLoadingKind.AI_THINKING -> {
                            // Radiant breathing wellness orb + 3 orbiting stars
                            drawCircle(
                                brush = Brush.radialGradient(
                                    listOf(
                                        primary.copy(alpha = 0.42f + breath * 0.2f),
                                        primary.copy(alpha = 0.06f)
                                    )
                                ),
                                radius = rad * (0.88f + breath * 0.24f),
                                center = Offset(cx, cy)
                            )
                            drawCircle(
                                brush = Brush.linearGradient(listOf(primary, secondary)),
                                radius = rad * (0.46f + breath * 0.08f),
                                center = Offset(cx, cy)
                            )
                            for (i in 0 until 3) {
                                val ang = phase * 2f * PI.toFloat() + i * (2f * PI.toFloat() / 3f)
                                val ox = cx + cos(ang) * rad * 0.88f
                                val oy = cy + sin(ang) * rad * 0.88f
                                drawCircle(
                                    color = if (i == 0) accent else Color.White.copy(alpha = 0.9f),
                                    radius = w * (0.065f + (i % 2) * 0.02f),
                                    center = Offset(ox, oy)
                                )
                            }
                        }

                        BuddyLoadingKind.SCULPTING_3D -> {
                            // Rotating isometric crystal prism & orbital halo
                            val spin = phase * 2f * PI.toFloat()
                            val rx = rad * 0.78f
                            val ry = rad * 0.46f
                            drawOval(
                                color = primary.copy(alpha = 0.28f),
                                topLeft = Offset(cx - rx, cy - ry * 0.55f),
                                size = Size(rx * 2f, ry * 1.1f),
                                style = Stroke(width = w * 0.05f)
                            )
                            val pts = (0 until 6).map { idx ->
                                val a = spin + idx * (PI.toFloat() / 3f)
                                Offset(
                                    x = cx + cos(a) * rad * 0.68f,
                                    y = cy + sin(a) * rad * (0.34f + 0.14f * breath)
                                )
                            }
                            val topPeak = Offset(cx, cy - rad * 0.72f)
                            val botPeak = Offset(cx, cy + rad * 0.72f)
                            for (i in pts.indices) {
                                val next = pts[(i + 1) % pts.size]
                                drawLine(primary, pts[i], next, strokeWidth = w * 0.045f, cap = StrokeCap.Round)
                                drawLine(secondary.copy(alpha = 0.78f), topPeak, pts[i], strokeWidth = w * 0.038f, cap = StrokeCap.Round)
                                drawLine(accent.copy(alpha = 0.68f), botPeak, pts[i], strokeWidth = w * 0.032f, cap = StrokeCap.Round)
                            }
                            drawCircle(accent, radius = w * 0.07f, center = topPeak)
                        }

                        BuddyLoadingKind.HEALTH_SYNC -> {
                            // Liquid-filled droplet with animated rising wave
                            val dropPath = Path().apply {
                                moveTo(cx, cy - rad * 0.92f)
                                cubicTo(
                                    cx + rad * 0.95f, cy - rad * 0.05f,
                                    cx + rad * 0.85f, cy + rad * 0.88f,
                                    cx, cy + rad * 0.92f
                                )
                                cubicTo(
                                    cx - rad * 0.85f, cy + rad * 0.88f,
                                    cx - rad * 0.95f, cy - rad * 0.05f,
                                    cx, cy - rad * 0.92f
                                )
                                close()
                            }
                            drawPath(dropPath, color = primary.copy(alpha = 0.16f))
                            clipPath(dropPath) {
                                val waveBase = cy + rad * (0.25f - breath * 0.45f)
                                val wavePath = Path().apply {
                                    moveTo(0f, h)
                                    lineTo(0f, waveBase)
                                    val steps = 16
                                    for (s in 0..steps) {
                                        val px = w * (s.toFloat() / steps.toFloat())
                                        val py = waveBase + sin(phase * 2f * PI.toFloat() + s * 0.65f) * (h * 0.05f)
                                        lineTo(px, py)
                                    }
                                    lineTo(w, h)
                                    close()
                                }
                                drawPath(
                                    path = wavePath,
                                    brush = Brush.verticalGradient(listOf(primary, secondary))
                                )
                            }
                            drawPath(dropPath, color = primary, style = Stroke(width = w * 0.05f))
                        }

                        BuddyLoadingKind.VOICE_WAVE -> {
                            // Equalizer wave bars pulsing harmoniously
                            val bars = 5
                            val gap = w * 0.16f
                            val startX = cx - ((bars - 1) * gap) / 2f
                            for (i in 0 until bars) {
                                val amp = 0.30f + 0.58f * ((sin(phase * 2f * PI.toFloat() + i * 1.15f) + 1f) * 0.5f)
                                val barH = h * 0.68f * amp
                                val bx = startX + i * gap
                                drawLine(
                                    brush = Brush.verticalGradient(listOf(primary, accent)),
                                    start = Offset(bx, cy - barH / 2f),
                                    end = Offset(bx, cy + barH / 2f),
                                    strokeWidth = w * 0.095f,
                                    cap = StrokeCap.Round
                                )
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = label,
                        style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (subtitle.isNotBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (progress != null) {
                val safeProgress = progress.coerceIn(0f, 1f)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(50))
                ) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        drawRoundRect(
                            color = primary.copy(alpha = 0.16f),
                            cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                        )
                        val fillW = (size.width * safeProgress).coerceAtLeast(size.height)
                        if (safeProgress > 0f) {
                            drawRoundRect(
                                brush = Brush.horizontalGradient(listOf(primary, accent)),
                                size = Size(fillW, size.height),
                                cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BuddyInlineLoadingSpinner(
    tint: Color = MaterialTheme.colorScheme.primary,
    size: Dp = 20.dp,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "inlineSpinner")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spinAngle"
    )
    Canvas(modifier = modifier.size(size)) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val r = minOf(this.size.width, this.size.height) * 0.36f
        for (i in 0 until 4) {
            val rad = Math.toRadians((angle + i * 90f).toDouble())
            val alpha = (1f - i * 0.22f).coerceIn(0.25f, 1f)
            drawCircle(
                color = tint.copy(alpha = alpha),
                radius = this.size.minDimension * 0.12f,
                center = Offset(
                    x = cx + (cos(rad) * r).toFloat(),
                    y = cy + (sin(rad) * r).toFloat()
                )
            )
        }
    }
}
