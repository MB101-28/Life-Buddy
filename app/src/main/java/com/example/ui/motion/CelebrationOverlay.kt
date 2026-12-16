package com.example.ui.motion

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

enum class CelebrationStyle {
    CONFETTI_SHOWER,
    STAR_FOUNTAIN,
    WATER_SPLASH,
    FIREWORK_MILESTONE
}

data class CelebrationEvent(
    val id: Long = System.nanoTime(),
    val style: CelebrationStyle,
    val badgeText: String,
    val accentHex: Long = 0xFFFFD54FL
)

object CelebrationEventBus {
    private val _events = MutableSharedFlow<CelebrationEvent>(extraBufferCapacity = 24)
    val events: SharedFlow<CelebrationEvent> = _events.asSharedFlow()

    fun emit(
        style: CelebrationStyle,
        badgeText: String,
        accentHex: Long = when (style) {
            CelebrationStyle.WATER_SPLASH -> 0xFF38BDF8L
            CelebrationStyle.STAR_FOUNTAIN -> 0xFFFFCA28L
            CelebrationStyle.CONFETTI_SHOWER -> 0xFF34D399L
            CelebrationStyle.FIREWORK_MILESTONE -> 0xFFF472B6L
        }
    ): CelebrationEvent {
        val event = CelebrationEvent(
            id = System.nanoTime(),
            style = style,
            badgeText = badgeText,
            accentHex = accentHex
        )
        _events.tryEmit(event)
        return event
    }
}

private enum class ParticleShape {
    RIBBON,
    STAR,
    DROPLET,
    SPARK
}

private data class CelebrationParticle(
    val shape: ParticleShape,
    val color: Color,
    val nx: Float,
    val ny: Float,
    val vx: Float,
    val vy: Float,
    val gravity: Float,
    val drag: Float,
    val sizeDp: Float,
    val rotationDeg: Float,
    val spinDegPerSec: Float,
    val shimmerPhase: Float
)

@Composable
fun CelebrationOverlayStage(modifier: Modifier = Modifier) {
    val policy = LocalMotionPolicy.current
    val haptics = rememberHapticChoreographer()
    var activeEvent by remember { mutableStateOf<CelebrationEvent?>(null) }
    var badgeVisible by remember { mutableStateOf(false) }
    var particles by remember { mutableStateOf<List<CelebrationParticle>>(emptyList()) }
    var elapsedSec by remember { mutableStateOf(0f) }
    var frameTick by remember { mutableLongStateOf(0L) }

    LaunchedEffect(Unit) {
        CelebrationEventBus.events.collect { event ->
            activeEvent = event
        }
    }

    LaunchedEffect(activeEvent?.id, policy.tier) {
        val event = activeEvent ?: return@LaunchedEffect
        haptics.celebrate()
        badgeVisible = true

        if (policy.isReduced || policy.maxParticles <= 0) {
            particles = emptyList()
            delay(1_350L)
            badgeVisible = false
            delay(180L)
            activeEvent = null
            return@LaunchedEffect
        }

        val targetCount = when (event.style) {
            CelebrationStyle.FIREWORK_MILESTONE -> policy.maxParticles
            CelebrationStyle.CONFETTI_SHOWER -> (policy.maxParticles * 0.85f).roundToInt().coerceAtLeast(10)
            CelebrationStyle.STAR_FOUNTAIN -> (policy.maxParticles * 0.80f).roundToInt().coerceAtLeast(10)
            CelebrationStyle.WATER_SPLASH -> (policy.maxParticles * 0.72f).roundToInt().coerceAtLeast(8)
        }
        val initial = buildParticles(event.style, targetCount, event.id)
        particles = initial
        elapsedSec = 0f

        val durationNanos = when (event.style) {
            CelebrationStyle.FIREWORK_MILESTONE -> 2_150_000_000L
            else -> 1_750_000_000L
        }
        val startNanos = withFrameNanos { it }
        var lastNanos = startNanos

        while (true) {
            val now = withFrameNanos { it }
            val dt = ((now - lastNanos).coerceIn(1_000_000L, 48_000_000L)) / 1_000_000_000f
            lastNanos = now
            val totalNanos = now - startNanos
            elapsedSec = totalNanos / 1_000_000_000f

            particles = particles.map { p ->
                val dragFactor = (1f - p.drag * dt).coerceIn(0.85f, 1f)
                val nextVx = p.vx * dragFactor
                val nextVy = p.vy * dragFactor + p.gravity * dt
                p.copy(
                    nx = p.nx + nextVx * dt,
                    ny = p.ny + nextVy * dt,
                    vx = nextVx,
                    vy = nextVy,
                    rotationDeg = p.rotationDeg + p.spinDegPerSec * dt
                )
            }
            frameTick++

            if (totalNanos >= durationNanos - 250_000_000L && badgeVisible) {
                badgeVisible = false
            }
            if (totalNanos >= durationNanos) {
                break
            }
        }
        particles = emptyList()
        badgeVisible = false
        activeEvent = null
    }

    val currentEvent = activeEvent
    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("celebration_overlay_stage")
    ) {
        if (currentEvent != null && particles.isNotEmpty()) {
            val maxTime = if (currentEvent.style == CelebrationStyle.FIREWORK_MILESTONE) 2.15f else 1.75f
            val alphaProgress = (1f - ((elapsedSec - (maxTime - 0.5f)).coerceAtLeast(0f) / 0.5f))
                .coerceIn(0f, 1f)
            Canvas(modifier = Modifier.fillMaxSize()) {
                @Suppress("UNUSED_EXPRESSION")
                frameTick
                particles.forEach { p ->
                    val px = p.nx * size.width
                    val py = p.ny * size.height
                    if (px < -80f || px > size.width + 80f || py < -80f || py > size.height + 120f) {
                        return@forEach
                    }
                    val shimmer = 0.72f + 0.28f * sin(elapsedSec * 9f + p.shimmerPhase)
                    val color = p.color.copy(alpha = (alphaProgress * shimmer).coerceIn(0f, 1f))
                    val pxSize = p.sizeDp.dp.toPx()
                    when (p.shape) {
                        ParticleShape.RIBBON -> {
                            val tumble = cos(Math.toRadians(p.rotationDeg.toDouble())).toFloat().coerceIn(-1f, 1f)
                            rotate(degrees = p.rotationDeg * 0.6f, pivot = Offset(px, py)) {
                                scale(
                                    scaleX = tumble.let { if (kotlin.math.abs(it) < 0.22f) 0.22f else kotlin.math.abs(it) },
                                    scaleY = 1f,
                                    pivot = Offset(px, py)
                                ) {
                                    drawRoundRect(
                                        color = color,
                                        topLeft = Offset(px - pxSize * 0.55f, py - pxSize * 0.28f),
                                        size = Size(pxSize * 1.1f, pxSize * 0.56f),
                                        cornerRadius = CornerRadius(pxSize * 0.2f, pxSize * 0.2f)
                                    )
                                }
                            }
                        }

                        ParticleShape.STAR -> {
                            rotate(degrees = p.rotationDeg, pivot = Offset(px, py)) {
                                if (policy.enableSecondaryGlows) {
                                    drawCircle(
                                        color = color.copy(alpha = color.alpha * 0.28f),
                                        radius = pxSize * 0.95f,
                                        center = Offset(px, py)
                                    )
                                }
                                drawFivePointStar(
                                    center = Offset(px, py),
                                    outerRadius = pxSize * 0.62f,
                                    innerRadius = pxSize * 0.28f,
                                    color = color
                                )
                            }
                        }

                        ParticleShape.DROPLET -> {
                            rotate(degrees = p.rotationDeg * 0.25f, pivot = Offset(px, py)) {
                                drawCircle(
                                    color = color.copy(alpha = color.alpha * 0.9f),
                                    radius = pxSize * 0.42f,
                                    center = Offset(px, py)
                                )
                                drawCircle(
                                    color = Color.White.copy(alpha = color.alpha * 0.7f),
                                    radius = pxSize * 0.14f,
                                    center = Offset(px - pxSize * 0.12f, py - pxSize * 0.12f)
                                )
                            }
                        }

                        ParticleShape.SPARK -> {
                            val tailX = px - p.vx * size.width * 0.025f
                            val tailY = py - p.vy * size.height * 0.025f
                            drawLine(
                                color = color.copy(alpha = color.alpha * 0.75f),
                                start = Offset(tailX, tailY),
                                end = Offset(px, py),
                                strokeWidth = (pxSize * 0.28f).coerceAtLeast(2f),
                                cap = StrokeCap.Round
                            )
                            drawCircle(
                                color = Color.White.copy(alpha = color.alpha),
                                radius = pxSize * 0.22f,
                                center = Offset(px, py)
                            )
                            if (policy.enableSecondaryGlows) {
                                drawCircle(
                                    color = color.copy(alpha = color.alpha * 0.3f),
                                    radius = pxSize * 0.65f,
                                    center = Offset(px, py)
                                )
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = currentEvent != null && badgeVisible,
            enter = if (policy.isReduced) {
                fadeIn(tween(150))
            } else {
                fadeIn(tween(180)) +
                    slideInVertically(initialOffsetY = { -it / 2 }) +
                    scaleIn(initialScale = 0.72f, animationSpec = MotionSprings.PlayfulPop)
            },
            exit = if (policy.isReduced) {
                fadeOut(tween(150))
            } else {
                fadeOut(tween(220)) +
                    slideOutVertically(targetOffsetY = { -it / 2 }) +
                    scaleOut(targetScale = 0.85f)
            },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 14.dp, start = 20.dp, end = 20.dp)
        ) {
            currentEvent?.let { event ->
                val accentColor = Color(event.accentHex)
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.inverseSurface.copy(alpha = 0.94f),
                    shadowElevation = 10.dp,
                    modifier = Modifier.testTag("celebration_badge_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = event.badgeText,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = accentColor
                        )
                    }
                }
            }
        }
    }
}

private fun buildParticles(
    style: CelebrationStyle,
    count: Int,
    seed: Long
): List<CelebrationParticle> {
    val rng = Random(seed)
    val festiveColors = listOf(
        Color(0xFFFFD54F),
        Color(0xFF34D399),
        Color(0xFF38BDF8),
        Color(0xFFF472B6),
        Color(0xFFA78BFA),
        Color(0xFFFB923C)
    )
    val waterColors = listOf(
        Color(0xFF38BDF8),
        Color(0xFF0EA5E9),
        Color(0xFF7DD3FC),
        Color(0xFF22D3EE),
        Color(0xFFE0F2FE)
    )
    val starColors = listOf(
        Color(0xFFFFD54F),
        Color(0xFFFFCA28),
        Color(0xFFFFE082),
        Color(0xFF4ADE80),
        Color(0xFF60A5FA)
    )

    return List(count) { idx ->
        when (style) {
            CelebrationStyle.CONFETTI_SHOWER -> CelebrationParticle(
                shape = if (idx % 4 == 0) ParticleShape.STAR else ParticleShape.RIBBON,
                color = festiveColors[idx % festiveColors.size],
                nx = rng.nextFloat() * 0.96f + 0.02f,
                ny = -0.05f - rng.nextFloat() * 0.25f,
                vx = (rng.nextFloat() - 0.5f) * 0.45f,
                vy = 0.25f + rng.nextFloat() * 0.35f,
                gravity = 0.65f,
                drag = 0.35f,
                sizeDp = 10f + rng.nextFloat() * 8f,
                rotationDeg = rng.nextFloat() * 360f,
                spinDegPerSec = (rng.nextFloat() - 0.5f) * 520f,
                shimmerPhase = rng.nextFloat() * (2f * PI.toFloat())
            )

            CelebrationStyle.STAR_FOUNTAIN -> {
                val angle = -PI / 2.0 + (rng.nextDouble() - 0.5) * 1.15
                val speed = 0.55f + rng.nextFloat() * 0.55f
                CelebrationParticle(
                    shape = ParticleShape.STAR,
                    color = starColors[idx % starColors.size],
                    nx = 0.5f + (rng.nextFloat() - 0.5f) * 0.14f,
                    ny = 0.88f,
                    vx = (cos(angle) * speed).toFloat(),
                    vy = (sin(angle) * speed * 1.15).toFloat(),
                    gravity = 0.92f,
                    drag = 0.22f,
                    sizeDp = 13f + rng.nextFloat() * 9f,
                    rotationDeg = rng.nextFloat() * 360f,
                    spinDegPerSec = (rng.nextFloat() - 0.5f) * 340f,
                    shimmerPhase = rng.nextFloat() * (2f * PI.toFloat())
                )
            }

            CelebrationStyle.WATER_SPLASH -> {
                val angle = -PI / 2.0 + (rng.nextDouble() - 0.5) * 1.65
                val speed = 0.42f + rng.nextFloat() * 0.55f
                CelebrationParticle(
                    shape = if (idx % 5 == 0) ParticleShape.STAR else ParticleShape.DROPLET,
                    color = waterColors[idx % waterColors.size],
                    nx = 0.5f + (rng.nextFloat() - 0.5f) * 0.22f,
                    ny = 0.62f + (rng.nextFloat() - 0.5f) * 0.1f,
                    vx = (cos(angle) * speed).toFloat(),
                    vy = (sin(angle) * speed).toFloat(),
                    gravity = 1.05f,
                    drag = 0.30f,
                    sizeDp = 10f + rng.nextFloat() * 8f,
                    rotationDeg = rng.nextFloat() * 180f,
                    spinDegPerSec = (rng.nextFloat() - 0.5f) * 200f,
                    shimmerPhase = rng.nextFloat() * (2f * PI.toFloat())
                )
            }

            CelebrationStyle.FIREWORK_MILESTONE -> {
                val cluster = idx % 3
                val originX = when (cluster) {
                    0 -> 0.28f
                    1 -> 0.50f
                    else -> 0.72f
                }
                val originY = when (cluster) {
                    0 -> 0.34f
                    1 -> 0.24f
                    else -> 0.36f
                }
                val angle = rng.nextDouble() * 2.0 * PI
                val speed = 0.24f + rng.nextFloat() * 0.62f
                CelebrationParticle(
                    shape = if (idx % 3 == 0) ParticleShape.STAR else ParticleShape.SPARK,
                    color = festiveColors[(idx + cluster) % festiveColors.size],
                    nx = originX,
                    ny = originY,
                    vx = (cos(angle) * speed).toFloat(),
                    vy = (sin(angle) * speed).toFloat(),
                    gravity = 0.48f,
                    drag = 0.85f,
                    sizeDp = 11f + rng.nextFloat() * 9f,
                    rotationDeg = rng.nextFloat() * 360f,
                    spinDegPerSec = (rng.nextFloat() - 0.5f) * 420f,
                    shimmerPhase = rng.nextFloat() * (2f * PI.toFloat())
                )
            }
        }
    }
}

private fun DrawScope.drawFivePointStar(
    center: Offset,
    outerRadius: Float,
    innerRadius: Float,
    color: Color
) {
    val path = Path()
    val startAngle = -PI / 2.0
    val step = PI / 5.0
    for (i in 0 until 10) {
        val radius = if (i % 2 == 0) outerRadius else innerRadius
        val angle = startAngle + i * step
        val x = center.x + (cos(angle) * radius).toFloat()
        val y = center.y + (sin(angle) * radius).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path = path, color = color)
}
