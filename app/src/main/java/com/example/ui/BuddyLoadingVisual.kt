package com.example.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalWellnessPalette
import com.example.ui.theme.LucideIcons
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

private fun loadingTipsFor(kind: BuddyLoadingKind): List<String> = when (kind) {
    BuddyLoadingKind.STORY_PAINTING -> listOf(
        "Each illustrated page is saved locally so you can read offline anytime.",
        "Tap Read Aloud inside any book to hear your chosen narrator voice.",
        "You can export finished books to Downloads as a multi-page PDF."
    )
    BuddyLoadingKind.AI_THINKING -> listOf(
        "Small daily check-ins build strong, lasting wellness streaks.",
        "Drinking a glass of water refreshes focus faster than a snack.",
        "Gentle movement breaks help your eyes and posture reset."
    )
    BuddyLoadingKind.SCULPTING_3D -> listOf(
        "Drag across the 3D Cozy Room to orbit around your buddy and furniture.",
        "Tap your companion in the 3D scene to pet and cheer them up.",
        "Use flip orientation to view your companion from any angle."
    )
    BuddyLoadingKind.HEALTH_SYNC -> listOf(
        "Show a clear full glass first, then drink smoothly until empty.",
        "On-Device Cup Vision keeps photos private on your device.",
        "Hitting 70+ daily Health Points keeps your wellness streak safe."
    )
    BuddyLoadingKind.VOICE_WAVE -> listOf(
        "Choose a narrator tone or record your own custom story clip.",
        "Clear, calm pacing works best for bedtime stories and reminders.",
        "Your custom recordings are stored securely on this device."
    )
}

@Composable
fun WellnessShimmerProgressBar(
    progress: Float?,
    modifier: Modifier = Modifier,
    height: Dp = 10.dp,
    activeColor: Color = MaterialTheme.colorScheme.primary,
    accentColor: Color = LocalWellnessPalette.current.sunAccent,
    trackColor: Color = activeColor.copy(alpha = 0.14f)
) {
    val transition = rememberInfiniteTransition(label = "shimmerProgressTransition")
    val shimmerOffset by transition.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1550, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerOffset"
    )
    val animatedDeterminate by animateFloatAsState(
        targetValue = (progress ?: 0.35f).coerceIn(0f, 1f),
        animationSpec = spring(stiffness = 220f),
        label = "determinateProgress"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(50))
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val radius = CornerRadius(size.height / 2f, size.height / 2f)
            drawRoundRect(
                color = trackColor,
                cornerRadius = radius
            )

            if (progress != null) {
                val safe = animatedDeterminate
                if (safe > 0.005f) {
                    val fillW = (size.width * safe).coerceAtLeast(size.height)
                    clipRect(left = 0f, top = 0f, right = fillW, bottom = size.height) {
                        drawRoundRect(
                            brush = Brush.horizontalGradient(listOf(activeColor, accentColor)),
                            size = Size(fillW, size.height),
                            cornerRadius = radius
                        )
                        val bandStart = (shimmerOffset - 0.18f) * size.width
                        val bandEnd = (shimmerOffset + 0.18f) * size.width
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.42f),
                                    Color.Transparent
                                ),
                                start = Offset(bandStart, 0f),
                                end = Offset(bandEnd, size.height)
                            ),
                            size = Size(fillW, size.height)
                        )
                    }
                }
            } else {
                val segW = size.width * 0.36f
                val left = ((shimmerOffset.coerceIn(-0.35f, 1.35f)) * size.width) - segW * 0.35f
                clipRect(left = 0f, top = 0f, right = size.width, bottom = size.height) {
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                activeColor.copy(alpha = 0.4f),
                                activeColor,
                                accentColor,
                                activeColor.copy(alpha = 0.4f)
                            ),
                            startX = left,
                            endX = left + segW
                        ),
                        topLeft = Offset(left, 0f),
                        size = Size(segW, size.height),
                        cornerRadius = radius
                    )
                }
            }
        }
    }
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

    val stageMeta = when (kind) {
        BuddyLoadingKind.STORY_PAINTING -> LucideIcons.Palette to "Illustrating"
        BuddyLoadingKind.AI_THINKING -> LucideIcons.Sparkles to "Thinking"
        BuddyLoadingKind.SCULPTING_3D -> LucideIcons.Cube to "Sculpting 3D"
        BuddyLoadingKind.HEALTH_SYNC -> LucideIcons.Droplet to "Verifying"
        BuddyLoadingKind.VOICE_WAVE -> LucideIcons.Mic to "Processing Audio"
    }

    val tips = remember(kind) { loadingTipsFor(kind) }
    var tipIndex by remember(kind) { mutableIntStateOf(0) }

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

    val orbSize = if (compact) 48.dp else 66.dp

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = containerColor,
        tonalElevation = 1.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(if (compact) 14.dp else 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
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
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = stageMeta.first,
                                contentDescription = null,
                                tint = primary,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = stageMeta.second,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = primary
                            )
                        }
                    }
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

            WellnessShimmerProgressBar(
                progress = progress,
                height = if (compact) 8.dp else 10.dp
            )

            if (!compact) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { tipIndex = (tipIndex + 1) % tips.size }
                        .testTag("loading_interactive_tip_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = LucideIcons.Sparkles,
                            contentDescription = "Cycle tip",
                            tint = primary,
                            modifier = Modifier.size(16.dp)
                        )
                        AnimatedContent(
                            targetState = tips[tipIndex],
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            modifier = Modifier.weight(1f),
                            label = "loadingTip"
                        ) { currentTip ->
                            Text(
                                text = currentTip,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "${tipIndex + 1}/${tips.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = primary,
                            fontWeight = FontWeight.Bold
                        )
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
