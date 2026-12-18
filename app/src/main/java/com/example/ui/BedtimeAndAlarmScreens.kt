package com.example.ui

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.SleepAudioPlaybackState
import com.example.background.AlarmScheduler
import com.example.data.LifeBuddyRepository
import com.example.model.AppGuardPermissionStatus
import com.example.model.BedtimeStory
import com.example.model.DEFAULT_SLEEP_LOCK_DURATION_HOURS
import com.example.model.DailyHabitLog
import com.example.model.PasscodeVerifyResult
import com.example.model.RotatingPasscodeState
import com.example.model.ScheduleItem
import com.example.model.ScheduleType
import com.example.model.SleepAmbientTrack
import com.example.model.SleepLockConfig
import com.example.model.SleepLockStatus
import com.example.model.SleepTimerOption
import com.example.model.StoryVoiceCadence
import com.example.model.UserProfile
import com.example.model.calculateSleepWindow
import com.example.model.formatChildPasscodeStatusBadge
import com.example.model.formatClockTime
import com.example.model.formatCountdownHms
import com.example.model.maskEmailAddress
import com.example.performance.PerformanceRuntime
import com.example.ui.theme.LocalWellnessPalette
import com.example.ui.theme.LucideIcons
import kotlinx.coroutines.delay
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class StarSpec(
    val xFraction: Float,
    val yFraction: Float,
    val radiusDp: Float,
    val phaseOffset: Float,
    val isGold: Boolean = false
)

private val NIGHT_SKY_STARS = listOf(
    StarSpec(0.08f, 0.07f, 1.8f, 0.1f),
    StarSpec(0.18f, 0.14f, 2.5f, 1.3f, isGold = true),
    StarSpec(0.29f, 0.05f, 1.6f, 2.2f),
    StarSpec(0.41f, 0.11f, 2.0f, 3.1f),
    StarSpec(0.55f, 0.06f, 1.7f, 0.8f),
    StarSpec(0.68f, 0.13f, 2.6f, 2.7f, isGold = true),
    StarSpec(0.81f, 0.08f, 1.9f, 1.7f),
    StarSpec(0.92f, 0.15f, 2.2f, 4.1f),
    StarSpec(0.12f, 0.25f, 2.1f, 2.9f),
    StarSpec(0.25f, 0.22f, 1.5f, 0.4f),
    StarSpec(0.75f, 0.24f, 1.8f, 3.8f),
    StarSpec(0.88f, 0.28f, 2.3f, 1.1f, isGold = true),
    StarSpec(0.06f, 0.38f, 1.6f, 4.5f),
    StarSpec(0.94f, 0.41f, 1.7f, 2.0f),
    StarSpec(0.16f, 0.48f, 2.2f, 0.9f, isGold = true),
    StarSpec(0.84f, 0.52f, 1.6f, 3.4f),
    StarSpec(0.09f, 0.62f, 1.8f, 1.9f),
    StarSpec(0.91f, 0.66f, 2.0f, 5.0f),
    StarSpec(0.33f, 0.18f, 1.4f, 5.4f),
    StarSpec(0.62f, 0.21f, 1.5f, 3.9f),
    StarSpec(0.47f, 0.29f, 1.3f, 2.5f),
    StarSpec(0.21f, 0.58f, 1.4f, 4.7f),
    StarSpec(0.78f, 0.61f, 1.5f, 1.4f)
)

private data class CloudSpec(
    val baseXFraction: Float,
    val yFraction: Float,
    val scale: Float,
    val speed: Float,
    val alpha: Float
)

private val NIGHT_SKY_CLOUDS = listOf(
    CloudSpec(baseXFraction = 0.14f, yFraction = 0.24f, scale = 1.0f, speed = 0.35f, alpha = 0.08f),
    CloudSpec(baseXFraction = 0.72f, yFraction = 0.36f, scale = 1.18f, speed = -0.28f, alpha = 0.07f),
    CloudSpec(baseXFraction = 0.38f, yFraction = 0.78f, scale = 1.45f, speed = 0.22f, alpha = 0.11f),
    CloudSpec(baseXFraction = 0.85f, yFraction = 0.86f, scale = 1.25f, speed = -0.25f, alpha = 0.09f)
)

private data class ShootingStarSpec(
    val startX: Float,
    val startY: Float,
    val deltaX: Float,
    val deltaY: Float,
    val windowStart: Float,
    val windowEnd: Float
)

private val SHOOTING_STARS = listOf(
    ShootingStarSpec(startX = 0.86f, startY = 0.08f, deltaX = -0.44f, deltaY = 0.20f, windowStart = 0.10f, windowEnd = 0.24f),
    ShootingStarSpec(startX = 0.24f, startY = 0.13f, deltaX = 0.42f, deltaY = 0.18f, windowStart = 0.56f, windowEnd = 0.70f)
)

@Composable
fun StarryNightSkyBackdrop(
    modifier: Modifier = Modifier,
    isLowRam: Boolean = PerformanceRuntime.currentProfile.isLowRam
) {
    AuroraNightSkyBackdrop(
        modifier = modifier,
        isLowRam = isLowRam
    )
}

@Composable
fun AuroraNightSkyBackdrop(
    modifier: Modifier = Modifier,
    isLowRam: Boolean = PerformanceRuntime.currentProfile.isLowRam
) {
    val palette = LocalWellnessPalette.current
    val twinklePhase: Float
    val auroraPhase: Float
    val meteorCycle: Float
    val cloudCycle: Float

    if (isLowRam) {
        twinklePhase = 0.6f
        auroraPhase = 0.5f
        meteorCycle = 0.17f
        cloudCycle = 0.2f
    } else {
        val transition = rememberInfiniteTransition(label = "auroraNightSky")
        val twinkleAnim by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 5400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "starTwinklePhase"
        )
        val auroraAnim by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 14000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "auroraRibbonPhase"
        )
        val meteorAnim by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 7200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "shootingStarCycle"
        )
        val cloudAnim by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 26000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "cloudDriftCycle"
        )
        twinklePhase = twinkleAnim
        auroraPhase = auroraAnim
        meteorCycle = meteorAnim
        cloudCycle = cloudAnim
    }

    Canvas(modifier = modifier) {
        // 1. Deep Twilight Gradient
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    palette.nightSkyTop,
                    palette.nightCardSurface.copy(alpha = 0.94f),
                    palette.nightSkyBottom
                )
            )
        )

        // 2. Soft Upper Nebula Halo
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    palette.sleepAccent.copy(alpha = 0.24f),
                    palette.waterAccent.copy(alpha = 0.08f),
                    Color.Transparent
                ),
                center = Offset(size.width * 0.5f, size.height * 0.20f),
                radius = size.minDimension * 0.72f
            ),
            center = Offset(size.width * 0.5f, size.height * 0.20f),
            radius = size.minDimension * 0.72f
        )

        // 3. Flowing Aurora Borealis Ribbons
        val steps = 18
        val auroraBand1 = Path().apply {
            val baseTop = size.height * 0.09f
            val baseBottom = size.height * 0.30f
            moveTo(0f, baseTop)
            for (i in 0..steps) {
                val t = i / steps.toFloat()
                val x = size.width * t
                val wave = sin((t * 4.2f + auroraPhase).toDouble()).toFloat() * (size.height * 0.032f)
                lineTo(x, baseTop + wave)
            }
            for (i in steps downTo 0) {
                val t = i / steps.toFloat()
                val x = size.width * t
                val wave = cos((t * 3.6f + auroraPhase * 0.85f).toDouble()).toFloat() * (size.height * 0.036f)
                lineTo(x, baseBottom + wave)
            }
            close()
        }
        drawPath(
            path = auroraBand1,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    palette.waterAccent.copy(alpha = 0.22f),
                    palette.sleepAccent.copy(alpha = 0.26f),
                    palette.mintBadge.copy(alpha = 0.16f),
                    Color.Transparent
                )
            )
        )

        val auroraBand2 = Path().apply {
            val baseTop = size.height * 0.16f
            val baseBottom = size.height * 0.39f
            moveTo(0f, baseTop)
            for (i in 0..steps) {
                val t = i / steps.toFloat()
                val x = size.width * t
                val wave = cos((t * 3.4f - auroraPhase * 1.1f).toDouble()).toFloat() * (size.height * 0.028f)
                lineTo(x, baseTop + wave)
            }
            for (i in steps downTo 0) {
                val t = i / steps.toFloat()
                val x = size.width * t
                val wave = sin((t * 4.5f - auroraPhase * 0.75f).toDouble()).toFloat() * (size.height * 0.030f)
                lineTo(x, baseBottom + wave)
            }
            close()
        }
        drawPath(
            path = auroraBand2,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    palette.sleepAccent.copy(alpha = 0.18f),
                    palette.waterAccent.copy(alpha = 0.20f),
                    palette.nightMoonGold.copy(alpha = 0.09f),
                    Color.Transparent
                )
            )
        )

        // 4. Twinkling Starfield
        NIGHT_SKY_STARS.forEach { star ->
            val wave = if (isLowRam) {
                0.76f
            } else {
                0.42f + 0.58f * ((sin((twinklePhase + star.phaseOffset).toDouble()).toFloat() + 1f) * 0.5f)
            }
            val color = if (star.isGold) {
                palette.nightMoonGold.copy(alpha = (0.42f + 0.55f * wave).coerceIn(0f, 1f))
            } else {
                palette.nightTextPrimary.copy(alpha = (0.30f + 0.62f * wave).coerceIn(0f, 1f))
            }
            val cx = size.width * star.xFraction
            val cy = size.height * star.yFraction
            val r = star.radiusDp.dp.toPx()
            drawCircle(color = color, radius = r, center = Offset(cx, cy))
            if (star.isGold && wave > 0.72f) {
                val ray = r * 2.5f
                drawLine(
                    color = color.copy(alpha = color.alpha * 0.65f),
                    start = Offset(cx - ray, cy),
                    end = Offset(cx + ray, cy),
                    strokeWidth = 1.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = color.copy(alpha = color.alpha * 0.65f),
                    start = Offset(cx, cy - ray),
                    end = Offset(cx, cy + ray),
                    strokeWidth = 1.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }

        // 5. Shooting Stars with Luminous Tapered Tails
        SHOOTING_STARS.forEach { meteor ->
            if (meteorCycle in meteor.windowStart..meteor.windowEnd) {
                val localProgress = ((meteorCycle - meteor.windowStart) / (meteor.windowEnd - meteor.windowStart))
                    .coerceIn(0f, 1f)
                val fade = sin(localProgress * PI).toFloat().coerceIn(0f, 1f)
                val headX = size.width * (meteor.startX + meteor.deltaX * localProgress)
                val headY = size.height * (meteor.startY + meteor.deltaY * localProgress)
                val tailFraction = 0.28f
                val tailX = headX - size.width * meteor.deltaX * tailFraction
                val tailY = headY - size.height * meteor.deltaY * tailFraction
                drawLine(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            palette.waterAccent.copy(alpha = 0.45f * fade),
                            palette.nightMoonGold.copy(alpha = 0.92f * fade)
                        ),
                        start = Offset(tailX, tailY),
                        end = Offset(headX, headY)
                    ),
                    start = Offset(tailX, tailY),
                    end = Offset(headX, headY),
                    strokeWidth = 2.4.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawCircle(
                    color = palette.nightTextPrimary.copy(alpha = 0.95f * fade),
                    radius = 2.6.dp.toPx(),
                    center = Offset(headX, headY)
                )
            }
        }

        // 6. Soft Floating Dream Clouds
        NIGHT_SKY_CLOUDS.forEach { cloud ->
            val drift = sin((cloudCycle * 2f * PI) + cloud.baseXFraction * 5f).toFloat() * 0.08f * cloud.speed
            val cx = size.width * ((cloud.baseXFraction + drift).coerceIn(-0.15f, 1.15f))
            val cy = size.height * cloud.yFraction
            val baseRadius = 26.dp.toPx() * cloud.scale
            val cloudFill = palette.sleepAccent.copy(alpha = cloud.alpha)
            val rimFill = palette.nightTextPrimary.copy(alpha = cloud.alpha * 0.65f)
            drawCircle(color = cloudFill, radius = baseRadius * 1.15f, center = Offset(cx, cy))
            drawCircle(color = rimFill, radius = baseRadius * 0.85f, center = Offset(cx - baseRadius * 0.9f, cy + baseRadius * 0.18f))
            drawCircle(color = cloudFill, radius = baseRadius * 0.92f, center = Offset(cx + baseRadius * 0.95f, cy + baseRadius * 0.14f))
            drawCircle(color = rimFill, radius = baseRadius * 0.65f, center = Offset(cx + baseRadius * 0.35f, cy - baseRadius * 0.35f))
        }
    }
}

@Composable
fun AnimatedCrescentMoonOrb(
    size: Dp = 84.dp,
    isLowRam: Boolean = PerformanceRuntime.currentProfile.isLowRam,
    modifier: Modifier = Modifier
) {
    val palette = LocalWellnessPalette.current
    val pulseScale: Float
    val floatOffsetFraction: Float
    val orbitAngle: Float
    if (isLowRam) {
        pulseScale = 1f
        floatOffsetFraction = 0f
        orbitAngle = 0.4f
    } else {
        val transition = rememberInfiniteTransition(label = "moonHaloAndFloat")
        val animatedPulse by transition.animateFloat(
            initialValue = 0.92f,
            targetValue = 1.08f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "moonPulse"
        )
        val animatedFloat by transition.animateFloat(
            initialValue = -1f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 4200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "moonFloat"
        )
        val animatedOrbit by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 12000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "moonStarOrbit"
        )
        pulseScale = animatedPulse
        floatOffsetFraction = animatedFloat
        orbitAngle = animatedOrbit
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val floatY = floatOffsetFraction * 4.dp.toPx()
            val center = Offset(this.size.width / 2f, (this.size.height / 2f) + floatY)
            val outerGlow = (this.size.minDimension / 2f) * pulseScale
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.nightMoonGold.copy(alpha = 0.36f),
                        palette.waterAccent.copy(alpha = 0.14f),
                        palette.sleepAccent.copy(alpha = 0.12f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = outerGlow
                ),
                center = center,
                radius = outerGlow
            )

            val moonRadius = this.size.minDimension * 0.31f
            drawCircle(
                color = palette.nightMoonGold,
                radius = moonRadius,
                center = center
            )
            // Soft crater accent on sunlit rim
            drawCircle(
                color = palette.sunAccent.copy(alpha = 0.25f),
                radius = moonRadius * 0.14f,
                center = Offset(center.x - moonRadius * 0.38f, center.y + moonRadius * 0.24f)
            )
            // Crescent shadow cutout
            drawCircle(
                color = palette.nightSkyTop,
                radius = moonRadius * 0.85f,
                center = Offset(center.x + moonRadius * 0.42f, center.y - moonRadius * 0.24f)
            )
            // Orbiting tiny golden star companion
            val orbitRadius = moonRadius * 1.18f
            val starX = center.x + cos(orbitAngle.toDouble()).toFloat() * orbitRadius
            val starY = center.y + sin(orbitAngle.toDouble()).toFloat() * (orbitRadius * 0.55f)
            drawCircle(
                color = palette.nightTextPrimary.copy(alpha = 0.92f),
                radius = 2.4.dp.toPx(),
                center = Offset(starX, starY)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SleepShieldStatusBar(
    permissions: AppGuardPermissionStatus,
    compactNightStyle: Boolean,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalWellnessPalette.current
    val allCoreReady = permissions.isAllShieldsLiveReady
    val liveHealthy = allCoreReady
    val containerColor = if (compactNightStyle) {
        palette.nightCardSurface.copy(alpha = 0.72f)
    } else {
        MaterialTheme.colorScheme.surface
    }
    val borderColor = when {
        liveHealthy && permissions.batteryOptimizationIgnored -> palette.waterAccent.copy(alpha = 0.55f)
        liveHealthy || permissions.isLockTaskPinned -> palette.nightMoonGold.copy(alpha = 0.55f)
        else -> palette.sunAccent.copy(alpha = 0.7f)
    }
    val titleColor = if (compactNightStyle) palette.nightTextPrimary else MaterialTheme.colorScheme.onSurface
    val mutedColor = if (compactNightStyle) palette.nightTextMuted else MaterialTheme.colorScheme.onSurfaceVariant
    val statusHeadline = when {
        liveHealthy && permissions.batteryOptimizationIgnored ->
            "🛡️ Strict Sleep Shield (3/3) • Apps, Home & Recents Locked"
        liveHealthy ->
            "🛡️ 3/3 Core Shields Live • Ready to Lock Phone"
        permissions.needsAccessibilityRebind ->
            "⚠️ Accessibility Sleeping • Toggle Off/On to Rebind"
        permissions.isLockTaskPinned ->
            "📌 Screen Pinning Active • ${permissions.coreReadyCount}/3 Shields Ready"
        else ->
            "⚠️ ${permissions.coreReadyCount}/3 Shields Ready • Enable All 3 to Lock"
    }

    if (compactNightStyle) {
        Surface(
            shape = RoundedCornerShape(50),
            color = containerColor,
            border = BorderStroke(1.dp, borderColor),
            modifier = modifier
                .fillMaxWidth()
                .then(
                    if (onActionClick != null) {
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { onActionClick() }
                    } else {
                        Modifier
                    }
                )
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (liveHealthy || permissions.isLockTaskPinned) LucideIcons.ShieldCheck else LucideIcons.AlertTriangle,
                    contentDescription = null,
                    tint = if (liveHealthy) palette.waterAccent else palette.nightMoonGold,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = statusHeadline,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = titleColor,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${permissions.coreReadyCount}/3",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (liveHealthy) palette.waterAccent else palette.nightMoonGold
                )
            }
        }
        return
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onActionClick != null) {
                    Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { onActionClick() }
                } else {
                    Modifier
                }
            )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                        imageVector = if (liveHealthy) LucideIcons.ShieldCheck else LucideIcons.AlertTriangle,
                        contentDescription = null,
                        tint = if (liveHealthy) palette.waterAccent else palette.nightMoonGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = statusHeadline,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = titleColor
                    )
                }
                if (onActionClick != null) {
                    Text(
                        text = if (liveHealthy) "Manage" else "Fix",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ShieldDotChip(
                    label = "Overlay",
                    ok = permissions.overlayGranted,
                    nightMode = false,
                    mutedColor = mutedColor
                )
                ShieldDotChip(
                    label = if (permissions.needsAccessibilityRebind) "A11y Sleeping" else "Accessibility",
                    ok = permissions.accessibilityEnabled && permissions.accessibilityBoundLive,
                    nightMode = false,
                    mutedColor = mutedColor
                )
                ShieldDotChip(
                    label = "Usage",
                    ok = permissions.usageStatsGranted,
                    nightMode = false,
                    mutedColor = mutedColor
                )
                ShieldDotChip(
                    label = "Battery Safe",
                    ok = permissions.batteryOptimizationIgnored,
                    nightMode = false,
                    mutedColor = mutedColor
                )
            }
        }
    }
}

@Composable
private fun ShieldDotChip(
    label: String,
    ok: Boolean,
    nightMode: Boolean,
    mutedColor: Color
) {
    val palette = LocalWellnessPalette.current
    val bg = when {
        ok && nightMode -> palette.waterAccent.copy(alpha = 0.18f)
        ok -> MaterialTheme.colorScheme.secondaryContainer
        nightMode -> palette.sunAccent.copy(alpha = 0.2f)
        else -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
    }
    val fg = when {
        ok && nightMode -> palette.waterAccent
        ok -> MaterialTheme.colorScheme.onSecondaryContainer
        nightMode -> palette.nightMoonGold
        else -> MaterialTheme.colorScheme.onErrorContainer
    }
    Surface(
        shape = RoundedCornerShape(50),
        color = bg
    ) {
        Text(
            text = "${if (ok) "✅" else "⚠️"} $label",
            style = MaterialTheme.typography.labelSmall,
            color = if (ok || nightMode) fg else mutedColor,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun AlarmRingScreen(
    alarmSchedule: ScheduleItem,
    onStopAlarm: () -> Unit,
    onSnoozeAlarm: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val palette = LocalWellnessPalette.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(palette.sunSoft, MaterialTheme.colorScheme.background)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = palette.sunAccent.copy(alpha = 0.25f),
                modifier = Modifier.size(120.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = LucideIcons.Sun,
                        contentDescription = null,
                        tint = palette.sunAccent,
                        modifier = Modifier.size(56.dp)
                    )
                }
            }

            Text(
                text = alarmSchedule.formattedTime(),
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = alarmSchedule.label,
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center
            )

            Text(
                text = alarmSchedule.message.ifBlank { "Good morning! Time for a fresh start." },
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Button(
                onClick = onStopAlarm,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .testTag("stop_alarm_button")
            ) {
                Icon(LucideIcons.Square, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Stop Alarm", style = MaterialTheme.typography.titleMedium)
            }

            FilledTonalButton(
                onClick = onSnoozeAlarm,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("snooze_alarm_button")
            ) {
                Icon(LucideIcons.Clock, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Snooze ${alarmSchedule.snoozeInt()} minutes")
            }

            Text(
                text = "Alarm volume follows your Android system alarm & Do Not Disturb settings.",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

private val defaultSleepChecklist = listOf(
    "pajamas" to "Put on cozy pajamas 🧸",
    "teeth" to "Brush teeth carefully 🪥",
    "screens" to "Put screens away to rest eyes 👀",
    "story" to "Listen to a calm story 🌙"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BedtimeScreen(
    profile: UserProfile,
    schedules: List<ScheduleItem>,
    habitLogs: List<DailyHabitLog>,
    sleepLockConfig: SleepLockConfig = SleepLockConfig(),
    appGuardPermissions: AppGuardPermissionStatus = AppGuardPermissionStatus(),
    rotatingPasscodeState: RotatingPasscodeState = RotatingPasscodeState(),
    sleepAudioState: SleepAudioPlaybackState = SleepAudioPlaybackState(),
    onSaveParentEmail: (String, Boolean) -> Unit = { _, _ -> },
    onSendTestEmail: ((String, (Boolean, String) -> Unit) -> Unit)? = null,
    onStartSleepLockNow: () -> Unit = {},
    onSelectAmbientTrack: (SleepAmbientTrack) -> Unit = {},
    onToggleAmbientAudio: () -> Unit = {},
    onSelectBedtimeStory: (BedtimeStory) -> Unit = {},
    onToggleBedtimeStory: () -> Unit = {},
    onSelectStoryCadence: (StoryVoiceCadence) -> Unit = {},
    onJumpStoryParagraph: (Int) -> Unit = {},
    onSelectSleepTimer: (SleepTimerOption) -> Unit = {},
    onStopSleepAudio: () -> Unit = {},
    onToggleSleepItem: (String, List<String>) -> Unit,
    onOpenOverlaySettings: () -> Unit = {},
    onOpenAccessibilitySettings: () -> Unit = {},
    onOpenUsageSettings: () -> Unit = {},
    onOpenPinningSettings: () -> Unit = {},
    onRefreshPermissions: () -> Unit = {},
    onOpenGuardianMode: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val palette = LocalWellnessPalette.current
    val isLowRam = PerformanceRuntime.currentProfile.isLowRam
    var showStoryTheater by remember { mutableStateOf(false) }
    var showLockNowConfirm by remember { mutableStateOf(false) }
    var showShieldWizardDialog by remember { mutableStateOf(false) }
    var bedtimeTab by remember { mutableIntStateOf(0) } // 0 = Checklist, 1 = Sounds & Stories
    val todayKey = remember { LifeBuddyRepository.todayDateKey() }
    val todayLog = remember(habitLogs, todayKey) {
        habitLogs.firstOrNull { it.dateKey == todayKey } ?: DailyHabitLog(dateKey = todayKey)
    }

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    val bedtime = schedules.firstOrNull { it.resolvedType() == ScheduleType.BEDTIME }
    val windDown = schedules.firstOrNull { it.resolvedType() == ScheduleType.WIND_DOWN }
    val wakeAlarm = schedules.firstOrNull { it.resolvedType() == ScheduleType.ALARM }

    val bedMin = (bedtime?.hourInt() ?: 23) * 60 + (bedtime?.minuteInt() ?: 0)
    val wakeMin = (wakeAlarm?.hourInt() ?: 6) * 60 + (wakeAlarm?.minuteInt() ?: 0)
    val sleepWindow = remember(bedMin, wakeMin, profile.ageGroup) {
        calculateSleepWindow(bedMin, wakeMin, profile.resolvedAgeGroup())
    }

    val nextBedMillis = remember(bedtime, nowMillis) {
        bedtime?.let { AlarmScheduler.computeNextTriggerMillis(it, nowMillis) }
    }
    val countdownText = remember(nextBedMillis, nowMillis) {
        if (nextBedMillis == null) "Schedule paused"
        else {
            val mins = ((nextBedMillis - nowMillis) / 60_000L).coerceAtLeast(0L)
            val h = mins / 60L
            val m = mins % 60L
            "${h}h ${m}m"
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("🌙 Sleep & Bedtime") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(LucideIcons.ArrowLeft, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(palette.sleepSoft, MaterialTheme.colorScheme.background)
                    )
                )
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            val isWideTablet = maxWidth >= 700.dp
            if (isWideTablet) {
                Row(
                    modifier = Modifier
                        .widthIn(max = 1040.dp)
                        .fillMaxSize()
                        .padding(18.dp),
                    horizontalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Card(
                            shape = RoundedCornerShape(28.dp),
                            colors = CardDefaults.cardColors(containerColor = palette.nightSkyTop),
                            border = BorderStroke(1.dp, palette.sleepAccent.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                AuroraNightSkyBackdrop(
                                    isLowRam = isLowRam,
                                    modifier = Modifier.matchParentSize()
                                )
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    AnimatedCrescentMoonOrb(size = 86.dp, isLowRam = isLowRam)
                                    Text(
                                        text = if (nextBedMillis != null) "TIME UNTIL BEDTIME" else "SLEEP SCHEDULE",
                                        style = MaterialTheme.typography.labelMedium,
                                        letterSpacing = 1.3.sp,
                                        color = palette.nightTextMuted
                                    )
                                    Text(
                                        text = countdownText,
                                        style = MaterialTheme.typography.displayMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.nightMoonGold,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = "Wind-down ${windDown?.formattedTime() ?: "10:30 PM"} • Bedtime ${bedtime?.formattedTime() ?: "11:00 PM"} • Wake ${wakeAlarm?.formattedTime() ?: "6:00 AM"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.nightTextMuted,
                                        textAlign = TextAlign.Center
                                    )
                                    Button(
                                        onClick = {
                                            onRefreshPermissions()
                                            if (appGuardPermissions.isAllShieldsLiveReady) {
                                                showLockNowConfirm = true
                                            } else {
                                                showShieldWizardDialog = true
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = palette.nightMoonGold,
                                            contentColor = palette.nightSkyTop
                                        ),
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp)
                                            .testTag("bedtime_lock_now_button")
                                    ) {
                                        Icon(LucideIcons.Moon, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = "🌙 Lock Phone Now (${DEFAULT_SLEEP_LOCK_DURATION_HOURS}h)",
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                        SleepShieldStatusBar(
                            permissions = appGuardPermissions,
                            compactNightStyle = false,
                            onActionClick = {
                                onRefreshPermissions()
                                showShieldWizardDialog = true
                            },
                            modifier = Modifier.testTag("bedtime_shield_status_bar")
                        )
                        ParentPasscodeEmailCard(
                            currentEmail = rotatingPasscodeState.resolvedRecipientEmail,
                            isEmailDelivered = rotatingPasscodeState.isEmailDeliveredForCurrentCode,
                            lastEmailStatus = rotatingPasscodeState.lastEmailStatus,
                            testTagPrefix = "bedtime_parent_email",
                            subtitle = "Unlock codes and Sleep Lock alerts go to this email before locking.",
                            onSaveEmail = { newEmail -> onSaveParentEmail(newEmail, false) },
                            onSaveAndSendCode = { newEmail -> onSaveParentEmail(newEmail, true) },
                            onSendTestEmail = onSendTestEmail
                        )
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Card(
                            shape = RoundedCornerShape(24.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilterChip(
                                        selected = bedtimeTab == 0,
                                        onClick = { bedtimeTab = 0 },
                                        label = { Text("✅ Routine Checklist") },
                                        modifier = Modifier.weight(1f)
                                    )
                                    FilterChip(
                                        selected = bedtimeTab == 1,
                                        onClick = { bedtimeTab = 1 },
                                        label = { Text("🎵 Sounds & Stories") },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (bedtimeTab == 0) {
                                    Text("Cozy Wind-Down Steps", style = MaterialTheme.typography.titleMedium)
                                    defaultSleepChecklist.forEach { (id, label) ->
                                        val checked = id in todayLog.sleepChecklistIds
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = if (checked) MaterialTheme.colorScheme.secondaryContainer else palette.creamSurface,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(14.dp))
                                                .clickable { onToggleSleepItem(id, todayLog.sleepChecklistIds) }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(14.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(label, style = MaterialTheme.typography.bodyLarge)
                                                Icon(
                                                    imageVector = if (checked) LucideIcons.CircleCheck else LucideIcons.Circle,
                                                    contentDescription = if (checked) "Checked" else "Unchecked",
                                                    tint = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    SleepAudioPlayerCard(
                                        state = sleepAudioState,
                                        nightMode = false,
                                        onSelectTrack = onSelectAmbientTrack,
                                        onToggleAmbient = onToggleAmbientAudio,
                                        onSelectStory = onSelectBedtimeStory,
                                        onToggleStory = onToggleBedtimeStory,
                                        onSelectTimer = onSelectSleepTimer,
                                        onStopAll = onStopSleepAudio,
                                        onOpenStoryTheater = { showStoryTheater = true }
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Aurora Night Hero Card with Floating Moon, Big Countdown & Lock Now
                Card(
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(containerColor = palette.nightSkyTop),
                    border = BorderStroke(1.dp, palette.sleepAccent.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        AuroraNightSkyBackdrop(
                            isLowRam = isLowRam,
                            modifier = Modifier.matchParentSize()
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AnimatedCrescentMoonOrb(size = 86.dp, isLowRam = isLowRam)

                            Text(
                                text = if (nextBedMillis != null) "TIME UNTIL BEDTIME" else "SLEEP SCHEDULE",
                                style = MaterialTheme.typography.labelMedium,
                                letterSpacing = 1.3.sp,
                                color = palette.nightTextMuted
                            )
                            Text(
                                text = countdownText,
                                style = MaterialTheme.typography.displayMedium,
                                fontWeight = FontWeight.Bold,
                                color = palette.nightMoonGold,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Wind-down ${windDown?.formattedTime() ?: "10:30 PM"} • Bedtime ${bedtime?.formattedTime() ?: "11:00 PM"} • Wake ${wakeAlarm?.formattedTime() ?: "6:00 AM"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.nightTextMuted,
                                textAlign = TextAlign.Center
                            )

                            Surface(
                                shape = RoundedCornerShape(50),
                                color = palette.nightCardSurface.copy(alpha = 0.72f),
                                border = BorderStroke(1.dp, palette.sleepAccent.copy(alpha = 0.35f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = if (sleepLockConfig.enabled) LucideIcons.Lock else LucideIcons.Unlock,
                                        contentDescription = null,
                                        tint = palette.nightMoonGold,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = if (sleepLockConfig.enabled) {
                                            "Auto Lock ${sleepLockConfig.formattedStartTime()} → ${sleepLockConfig.formattedUnlockTime()} (${sleepLockConfig.clampedDurationHours}h)"
                                        } else {
                                            "Schedule paused — instant Lock Now ready"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.nightTextPrimary
                                    )
                                }
                            }

                            Button(
                                onClick = {
                                    onRefreshPermissions()
                                    if (appGuardPermissions.isAllShieldsLiveReady) {
                                        showLockNowConfirm = true
                                    } else {
                                        showShieldWizardDialog = true
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.nightMoonGold,
                                    contentColor = palette.nightSkyTop
                                ),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("bedtime_lock_now_button")
                            ) {
                                Icon(LucideIcons.Moon, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "🌙 Lock Phone Now (${DEFAULT_SLEEP_LOCK_DURATION_HOURS}h)",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // Live Shield Status Bar (tapping Fix opens Guided Shield Setup Wizard)
                SleepShieldStatusBar(
                    permissions = appGuardPermissions,
                    compactNightStyle = false,
                    onActionClick = {
                        onRefreshPermissions()
                        showShieldWizardDialog = true
                    },
                    modifier = Modifier.testTag("bedtime_shield_status_bar")
                )

                ParentPasscodeEmailCard(
                    currentEmail = rotatingPasscodeState.resolvedRecipientEmail,
                    isEmailDelivered = rotatingPasscodeState.isEmailDeliveredForCurrentCode,
                    lastEmailStatus = rotatingPasscodeState.lastEmailStatus,
                    testTagPrefix = "bedtime_parent_email",
                    subtitle = "Unlock codes and Sleep Lock alerts go to this email before locking.",
                    onSaveEmail = { newEmail -> onSaveParentEmail(newEmail, false) },
                    onSaveAndSendCode = { newEmail -> onSaveParentEmail(newEmail, true) },
                    onSendTestEmail = onSendTestEmail
                )

                // Consolidated Bedtime Sanctuary Card (Checklist + Sounds & Stories switcher)
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = bedtimeTab == 0,
                                onClick = { bedtimeTab = 0 },
                                label = { Text("✅ Routine Checklist") },
                                modifier = Modifier.weight(1f)
                            )
                            FilterChip(
                                selected = bedtimeTab == 1,
                                onClick = { bedtimeTab = 1 },
                                label = { Text("🎵 Sounds & Stories") },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (bedtimeTab == 0) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Cozy Wind-Down Steps", style = MaterialTheme.typography.titleMedium)
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (sleepWindow.isSufficient) {
                                        MaterialTheme.colorScheme.secondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.errorContainer
                                    }
                                ) {
                                    Text(
                                        text = "%.1fh Goal".format(sleepWindow.durationHours),
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            if (!sleepWindow.isSufficient) {
                                Text(
                                    text = sleepWindow.advisoryMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            defaultSleepChecklist.forEach { (id, label) ->
                                val checked = id in todayLog.sleepChecklistIds
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (checked) MaterialTheme.colorScheme.secondaryContainer else palette.creamSurface,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onToggleSleepItem(id, todayLog.sleepChecklistIds) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(label, style = MaterialTheme.typography.bodyLarge)
                                        Icon(
                                            imageVector = if (checked) LucideIcons.CircleCheck else LucideIcons.Circle,
                                            contentDescription = if (checked) "Checked" else "Unchecked",
                                            tint = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                        )
                                    }
                                }
                            }
                        } else {
                            SleepAudioPlayerCard(
                                state = sleepAudioState,
                                nightMode = false,
                                onSelectTrack = onSelectAmbientTrack,
                                onToggleAmbient = onToggleAmbientAudio,
                                onSelectStory = onSelectBedtimeStory,
                                onToggleStory = onToggleBedtimeStory,
                                onSelectTimer = onSelectSleepTimer,
                                onStopAll = onStopSleepAudio,
                                onOpenStoryTheater = { showStoryTheater = true }
                            )
                        }
                    }
                }
            }
            }
        }
    }

    if (showShieldWizardDialog) {
        val overlayOk = appGuardPermissions.overlayGranted
        val a11yOk = appGuardPermissions.accessibilityEnabled && appGuardPermissions.accessibilityBoundLive
        val usageOk = appGuardPermissions.usageStatsGranted
        val requiredCount = (if (overlayOk) 1 else 0) + (if (a11yOk) 1 else 0) + (if (usageOk) 1 else 0)
        val canLockPhone = appGuardPermissions.isAllShieldsLiveReady
        AlertDialog(
            onDismissRequest = { showShieldWizardDialog = false },
            title = {
                Text(
                    text = if (canLockPhone) {
                        "🛡️ All 3 Phone Shields Ready (3/3)"
                    } else {
                        "🛡️ Enable All 3 Shields First ($requiredCount/3)"
                    }
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .testTag("bedtime_shield_wizard_dialog")
                ) {
                    LinearProgressIndicator(
                        progress = { requiredCount / 3f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50))
                    )
                    Text(
                        text = if (canLockPhone) {
                            "All 3 shields are active! Home, Recents, Notifications, and other apps stay blocked until a parent enters the rotating passcode."
                        } else {
                            "All 3 shields below are required before Sleep Lock can start so Home, Recents, and other apps cannot open:"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    ShieldWizardStepRow(
                        stepNumber = "1",
                        title = "Display Over Other Apps (Required)",
                        subtitle = "Covers Home, Recents, and other apps with the Sleep Lock wall",
                        isGranted = overlayOk,
                        buttonLabel = "Enable",
                        buttonTag = "wizard_enable_overlay_button",
                        onClick = onOpenOverlaySettings
                    )

                    ShieldWizardStepRow(
                        stepNumber = "2",
                        title = if (appGuardPermissions.needsAccessibilityRebind) {
                            "App Guard Accessibility (Sleeping)"
                        } else {
                            "App Guard Accessibility (Required)"
                        },
                        subtitle = if (appGuardPermissions.needsAccessibilityRebind) {
                            "Open Accessibility → toggle LifeBuddy OFF then ON to wake it"
                        } else {
                            "Intercepts Home, Recents, Notifications & app switches instantly"
                        },
                        isGranted = a11yOk,
                        buttonLabel = if (appGuardPermissions.needsAccessibilityRebind) "Re-enable" else "Enable",
                        buttonTag = "wizard_enable_accessibility_button",
                        onClick = onOpenAccessibilitySettings
                    )

                    ShieldWizardStepRow(
                        stepNumber = "3",
                        title = "Usage Access Monitor (Required)",
                        subtitle = "Keeps continuous app detection active across 8 hours",
                        isGranted = usageOk,
                        buttonLabel = "Enable",
                        buttonTag = "wizard_enable_usage_button",
                        onClick = onOpenUsageSettings
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onRefreshPermissions,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("wizard_refresh_button")
                        ) {
                            Text("🔄 Refresh Check", style = MaterialTheme.typography.labelMedium)
                        }
                        OutlinedButton(
                            onClick = {
                                showShieldWizardDialog = false
                                onOpenGuardianMode()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("wizard_guardian_button")
                        ) {
                            Text("Guardian Mode", style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    Button(
                        onClick = {
                            showShieldWizardDialog = false
                            showLockNowConfirm = true
                        },
                        enabled = canLockPhone,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("wizard_activate_full_lock_button")
                    ) {
                        Text(
                            if (canLockPhone) {
                                "🌙 Activate Full ${DEFAULT_SLEEP_LOCK_DURATION_HOURS}h Sleep Lock"
                            } else {
                                "Enable All 3 Shields to Lock ($requiredCount/3)"
                            }
                        )
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(
                    onClick = { showShieldWizardDialog = false },
                    modifier = Modifier.testTag("wizard_cancel_button")
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showLockNowConfirm) {
        val unlockCal = Calendar.getInstance().apply {
            timeInMillis = System.currentTimeMillis() + DEFAULT_SLEEP_LOCK_DURATION_HOURS * 3_600_000L
        }
        val unlockPreview = formatClockTime(
            unlockCal.get(Calendar.HOUR_OF_DAY),
            unlockCal.get(Calendar.MINUTE)
        )
        AlertDialog(
            onDismissRequest = { showLockNowConfirm = false },
            title = {
                Text("🌙 Start ${DEFAULT_SLEEP_LOCK_DURATION_HOURS}-Hour Sleep Lock?")
            },
            text = {
                Text(
                    text = "All 3 shields are active! Other apps, Home, Recents, Notifications, and Settings stay locked until $unlockPreview. Unlock code will go to ${rotatingPasscodeState.resolvedRecipientEmail}.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLockNowConfirm = false
                        onStartSleepLockNow()
                    },
                    modifier = Modifier.testTag("bedtime_lock_now_confirm")
                ) {
                    Text("Lock Now (${DEFAULT_SLEEP_LOCK_DURATION_HOURS}h)")
                }
            },
            dismissButton = {
                TextButton(onClick = { showLockNowConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showStoryTheater) {
        BedtimeStoryTheaterDialog(
            state = sleepAudioState,
            onSelectStory = onSelectBedtimeStory,
            onToggleStory = onToggleBedtimeStory,
            onJumpParagraph = onJumpStoryParagraph,
            onSelectCadence = onSelectStoryCadence,
            onSelectAmbientTrack = onSelectAmbientTrack,
            onToggleAmbient = onToggleAmbientAudio,
            onStopAll = onStopSleepAudio,
            onDismiss = { showStoryTheater = false }
        )
    }
}

@Composable
private fun ShieldWizardStepRow(
    stepNumber: String,
    title: String,
    subtitle: String,
    isGranted: Boolean,
    buttonLabel: String,
    buttonTag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isGranted) {
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = if (isGranted) "✅" else "$stepNumber️⃣",
                style = MaterialTheme.typography.titleMedium
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (isGranted) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "Active",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            } else {
                FilledTonalButton(
                    onClick = onClick,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag(buttonTag)
                ) {
                    Text(buttonLabel)
                }
            }
        }
    }
}

@Composable
fun SleepLockScreen(
    childName: String,
    status: SleepLockStatus,
    morningAlarms: List<ScheduleItem>,
    sleepAudioState: SleepAudioPlaybackState = SleepAudioPlaybackState(),
    rotatingPasscodeState: RotatingPasscodeState = RotatingPasscodeState(),
    appGuardPermissions: AppGuardPermissionStatus = AppGuardPermissionStatus(),
    allowlistedApps: List<com.example.guard.InstalledLaunchableApp> = emptyList(),
    onLaunchAllowedApp: (String) -> Unit = {},
    onSelectAmbientTrack: (SleepAmbientTrack) -> Unit = {},
    onToggleAmbientAudio: () -> Unit = {},
    onSelectBedtimeStory: (BedtimeStory) -> Unit = {},
    onToggleBedtimeStory: () -> Unit = {},
    onSelectStoryCadence: (StoryVoiceCadence) -> Unit = {},
    onJumpStoryParagraph: (Int) -> Unit = {},
    onSelectSleepTimer: (SleepTimerOption) -> Unit = {},
    onStopSleepAudio: () -> Unit = {},
    onVerifyRotatingUnlock: (String) -> PasscodeVerifyResult = { PasscodeVerifyResult.Cooldown(15) },
    onResendRotateCode: () -> Unit = {},
    onEmergencyCall: () -> Unit = {}
) {
    val palette = LocalWellnessPalette.current
    val isLowRam = PerformanceRuntime.currentProfile.isLowRam
    var showParentUnlockDialog by remember { mutableStateOf(false) }
    var showStoryTheater by remember { mutableStateOf(false) }
    var showBackNotice by remember { mutableStateOf(false) }
    var breathingActive by remember { mutableStateOf(true) }
    var calmTab by remember { mutableIntStateOf(0) } // 0 = Calm Breathing, 1 = Sounds & Stories
    var breathCycleSecond by remember { mutableIntStateOf(0) }
    var resendCooldownSec by remember { mutableIntStateOf(0) }

    LaunchedEffect(resendCooldownSec) {
        if (resendCooldownSec > 0) {
            delay(1_000L)
            resendCooldownSec -= 1
        }
    }

    BackHandler {
        showBackNotice = true
        showParentUnlockDialog = true
    }

    LaunchedEffect(breathingActive, calmTab) {
        if (!breathingActive || calmTab != 0) {
            breathCycleSecond = 0
            return@LaunchedEffect
        }
        while (true) {
            delay(1000L)
            breathCycleSecond = (breathCycleSecond + 1) % 14
        }
    }

    // 4s inhale (0..3), 4s hold (4..7), 6s exhale (8..13)
    val (breathLabel, breathSub, targetScale) = when {
        !breathingActive -> Triple("Tap Start to Breathe", "Slow 4-4-6 breaths help your mind get sleepy", 0.88f)
        breathCycleSecond < 4 -> Triple("Breathe In Slowly…", "Fill your belly like a soft cloud (${4 - breathCycleSecond}s)", 1.18f)
        breathCycleSecond < 8 -> Triple("Hold Gently…", "Keep your shoulders cozy (${8 - breathCycleSecond}s)", 1.18f)
        else -> Triple("Breathe Out Softly…", "Let out a peaceful sigh (${14 - breathCycleSecond}s)", 0.82f)
    }

    val bubbleScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = tween(durationMillis = 950, easing = FastOutSlowInEasing),
        label = "sleepBreathingBubble"
    )

    val totalDurationMs = (status.durationHours * 3_600_000L).coerceAtLeast(1L)
    val elapsedFraction = ((totalDurationMs - status.remainingMillis).toFloat() / totalDurationMs.toFloat())
        .coerceIn(0f, 1f)

    val nextMorningAlarm = remember(morningAlarms) {
        morningAlarms
            .filter { it.enabled && it.resolvedType() == ScheduleType.ALARM }
            .minByOrNull { it.hourInt() * 60 + it.minuteInt() }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AuroraNightSkyBackdrop(
            isLowRam = isLowRam,
            modifier = Modifier
                .fillMaxSize()
                .testTag("sleep_lock_starry_sky")
        )

        Column(
            modifier = Modifier
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Sleek Compact Shield Status Pill
            SleepShieldStatusBar(
                permissions = appGuardPermissions,
                compactNightStyle = true,
                modifier = Modifier.testTag("sleep_lock_shield_status_bar")
            )

            if (!appGuardPermissions.isFullHardenedGuardReady || appGuardPermissions.needsAccessibilityRebind) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = palette.nightCardSurface.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, palette.sunAccent.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sleep_lock_permission_alert_card")
                ) {
                    Text(
                        text = when {
                            appGuardPermissions.needsAccessibilityRebind ->
                                "⚠️ Accessibility Service is sleeping on this device. Tap Parent Unlock → Guardian Mode → Accessibility, turn it OFF then ON to keep Home & Recents locked."
                            appGuardPermissions.isLockTaskPinned ->
                                "📌 Screen Pinning is holding this screen (${appGuardPermissions.coreReadyCount}/3 shields). Parents can enable all 3 shields in Guardian Mode for silent auto-blocking."
                            else ->
                                "⚠️ ${appGuardPermissions.coreReadyCount}/3 Android shields ready (System App Pinning is off). Parents can unlock → Guardian Mode → enable Overlay, Accessibility & Usage Access so Home & Recents cannot leave."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.nightTextPrimary,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            if (status.isTamperLocked) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = palette.sunAccent.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, palette.nightMoonGold.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sleep_lock_tamper_banner")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = "⏱️ Clock Change Detected — Cheat Protection Active",
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.nightMoonGold
                        )
                        Text(
                            text = status.tamperReason.ifBlank {
                                "Monotonic sleep timer stays active until a parent unlocks."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.nightTextPrimary
                        )
                    }
                }
            }

            if (showBackNotice) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.nightMoonGold.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, palette.nightMoonGold.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "🌙 Sleep Lock stays active until ${status.unlockTimeFormatted}. Ask a parent to enter the rotating code.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.nightMoonGold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            // Borderless Atmospheric Hero floating directly over Aurora Sky
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp)
                    .testTag("sleep_lock_countdown_card"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AnimatedCrescentMoonOrb(size = 90.dp, isLowRam = isLowRam)

                Text(
                    text = "Goodnight, ${childName.ifBlank { "Buddy" }} ✨",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = palette.nightTextPrimary,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = if (status.isTamperLocked) "TAMPER-PROOF SLEEP TIMER" else "SLEEP LOCK COUNTDOWN",
                    style = MaterialTheme.typography.labelMedium,
                    letterSpacing = 1.6.sp,
                    color = palette.nightTextMuted
                )

                Text(
                    text = if (status.isTamperLocked && status.remainingMillis == 0L) {
                        "Parent Code Needed"
                    } else {
                        formatCountdownHms(status.remainingMillis)
                    },
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontFamily = FontFamily.Monospace,
                        fontSize = if (status.isTamperLocked && status.remainingMillis == 0L) 30.sp else 50.sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = palette.nightMoonGold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("sleep_lock_countdown_text")
                )

                LinearProgressIndicator(
                    progress = { elapsedFraction },
                    color = palette.nightMoonGold,
                    trackColor = palette.nightCardSurface.copy(alpha = 0.8f),
                    modifier = Modifier
                        .fillMaxWidth(0.86f)
                        .height(8.dp)
                        .clip(RoundedCornerShape(50))
                )

                Text(
                    text = buildString {
                        append("${status.startTimeFormatted} → ${status.unlockTimeFormatted} (${status.durationHours}h)")
                        if (nextMorningAlarm != null) {
                            append("  •  ⏰ Wake ${nextMorningAlarm.formattedTime()}")
                        }
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.nightTextPrimary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = formatChildPasscodeStatusBadge(rotatingPasscodeState),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (rotatingPasscodeState.isEmailDeliveredForCurrentCode) {
                        palette.nightMoonGold
                    } else {
                        palette.sunAccent
                    },
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("sleep_lock_email_status_text")
                )
            }

            // Consolidated Calm Sanctuary Card (Multi-Ring Breathing Orb + Sleep Sounds)
            Card(
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = palette.nightCardSurface.copy(alpha = 0.78f)),
                border = BorderStroke(1.dp, palette.sleepAccent.copy(alpha = 0.36f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = calmTab == 0,
                            onClick = { calmTab = 0 },
                            label = { Text("🌬️ Calm Breathing") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = palette.sleepAccent.copy(alpha = 0.34f),
                                selectedLabelColor = palette.nightTextPrimary,
                                labelColor = palette.nightTextMuted
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = calmTab == 1,
                            onClick = { calmTab = 1 },
                            label = { Text("🎵 Sounds & Stories") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = palette.sleepAccent.copy(alpha = 0.34f),
                                selectedLabelColor = palette.nightTextPrimary,
                                labelColor = palette.nightTextMuted
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (calmTab == 0) {
                        Box(
                            modifier = Modifier.size(134.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            // Outer dreamy aurora ripple ring
                            Surface(
                                shape = CircleShape,
                                color = palette.waterAccent.copy(alpha = 0.08f),
                                border = BorderStroke(1.dp, palette.waterAccent.copy(alpha = 0.32f)),
                                modifier = Modifier
                                    .size(116.dp)
                                    .scale(0.92f + (bubbleScale - 0.82f) * 0.65f)
                            ) {}
                            // Middle lotus breathing ring
                            Surface(
                                shape = CircleShape,
                                color = palette.sleepAccent.copy(alpha = 0.14f),
                                border = BorderStroke(1.5.dp, palette.sleepAccent.copy(alpha = 0.50f)),
                                modifier = Modifier
                                    .size(98.dp)
                                    .scale(0.95f + (bubbleScale - 0.85f) * 0.85f)
                            ) {}
                            // Inner glowing core orb
                            Surface(
                                shape = CircleShape,
                                color = palette.sleepAccent.copy(alpha = 0.28f),
                                border = BorderStroke(2.dp, palette.nightMoonGold.copy(alpha = 0.72f)),
                                modifier = Modifier
                                    .size(76.dp)
                                    .scale(bubbleScale)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (!breathingActive) LucideIcons.Moon else LucideIcons.Sparkles,
                                        contentDescription = null,
                                        tint = palette.nightMoonGold,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = breathLabel,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.nightMoonGold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = breathSub,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.nightTextMuted,
                            textAlign = TextAlign.Center
                        )
                        FilledTonalButton(
                            onClick = { breathingActive = !breathingActive },
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = palette.sleepAccent.copy(alpha = 0.28f),
                                contentColor = palette.nightTextPrimary
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("sleep_lock_breathing_toggle")
                        ) {
                            Icon(
                                imageVector = if (breathingActive) LucideIcons.Pause else LucideIcons.Play,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(if (breathingActive) "Pause Breathing" else "Start Breathing Guide")
                        }
                    } else {
                        SleepAudioPlayerCard(
                            state = sleepAudioState,
                            nightMode = true,
                            onSelectTrack = onSelectAmbientTrack,
                            onToggleAmbient = onToggleAmbientAudio,
                            onSelectStory = onSelectBedtimeStory,
                            onToggleStory = onToggleBedtimeStory,
                            onSelectTimer = onSelectSleepTimer,
                            onStopAll = onStopSleepAudio,
                            onOpenStoryTheater = { showStoryTheater = true }
                        )
                    }
                }
            }

            if (allowlistedApps.isNotEmpty()) {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = palette.nightCardSurface.copy(alpha = 0.84f)),
                    border = BorderStroke(1.dp, palette.waterAccent.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sleep_lock_allowlisted_apps_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "✅ Parent-Picked Bedtime Apps",
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.nightTextPrimary
                        )
                        allowlistedApps.forEach { app ->
                            OutlinedButton(
                                onClick = { onLaunchAllowedApp(app.packageName) },
                                border = BorderStroke(1.dp, palette.sleepAccent.copy(alpha = 0.55f)),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = palette.nightTextPrimary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Text("Open ${app.label}")
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onEmergencyCall,
                    border = BorderStroke(1.dp, palette.nightTextMuted.copy(alpha = 0.45f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = palette.nightTextPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("sleep_lock_emergency_call_button")
                ) {
                    Icon(LucideIcons.Phone, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Emergency Call")
                }
                OutlinedButton(
                    onClick = { showParentUnlockDialog = true },
                    border = BorderStroke(1.dp, palette.nightMoonGold.copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = palette.nightMoonGold
                    ),
                    modifier = Modifier
                        .weight(1.15f)
                        .height(50.dp)
                        .testTag("sleep_lock_parent_unlock_button")
                ) {
                    Icon(LucideIcons.Unlock, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Parent Unlock")
                }
            }
        }
    }

    if (showParentUnlockDialog) {
        var code by remember { mutableStateOf("") }
        var pinError by remember { mutableStateOf<String?>(null) }
        val maskedEmail = maskEmailAddress(rotatingPasscodeState.resolvedRecipientEmail)
        val cooldownSec = remember(rotatingPasscodeState.cooldownUntilMillis, showParentUnlockDialog) {
            val rem = rotatingPasscodeState.cooldownUntilMillis - System.currentTimeMillis()
            if (rem > 0L) ((rem + 999L) / 1000L).toInt() else 0
        }

        AlertDialog(
            onDismissRequest = { showParentUnlockDialog = false },
            title = { Text("Parent Rotating Passcode") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (rotatingPasscodeState.isEmailDeliveredForCurrentCode) {
                            "Enter the 6-digit one-time passcode (#${rotatingPasscodeState.rotationSequence}) emailed to $maskedEmail. Once unlocked, this code retires immediately and a new code is emailed."
                        } else {
                            "Enter the 6-digit one-time passcode (#${rotatingPasscodeState.rotationSequence}) for $maskedEmail. Status: ${rotatingPasscodeState.lastEmailStatus.ifBlank { "Email setup pending — check Parent Cloud Vault or Guardian Mode" }}"
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedTextField(
                        value = code,
                        onValueChange = { input ->
                            if (input.length <= 6 && input.all { it.isDigit() }) {
                                code = input
                                pinError = null
                            }
                        },
                        label = { Text("6-Digit One-Time Passcode") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sleep_lock_pin_input")
                    )
                    if (!pinError.isNullOrBlank()) {
                        Text(
                            text = pinError!!,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.labelMedium
                        )
                    } else if (cooldownSec > 0) {
                        Text(
                            text = "Too many tries — wait ${cooldownSec}s before trying the new emailed code.",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            onResendRotateCode()
                            resendCooldownSec = 30
                            pinError = "Fresh code #${rotatingPasscodeState.rotationSequence + 1} requested for $maskedEmail — check status banner or inbox."
                        },
                        enabled = resendCooldownSec == 0,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("sleep_lock_resend_code_button")
                    ) {
                        Icon(LucideIcons.Mail, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (resendCooldownSec > 0) {
                                "Rotate & Email in ${resendCooldownSec}s"
                            } else {
                                "Rotate & Email New Code"
                            }
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        when (val res = onVerifyRotatingUnlock(code)) {
                            is PasscodeVerifyResult.Valid -> {
                                showParentUnlockDialog = false
                                showBackNotice = false
                            }
                            is PasscodeVerifyResult.Invalid -> {
                                code = ""
                                pinError = "Wrong code (${res.attemptsRemaining} tries left before auto-rotation)."
                            }
                            is PasscodeVerifyResult.Cooldown -> {
                                code = ""
                                pinError = "Cooldown active: try again in ${res.remainingSeconds}s."
                            }
                            is PasscodeVerifyResult.AutoRotatedAfterFailures -> {
                                code = ""
                                pinError = "5 wrong attempts! Code rotated and sent to $maskedEmail."
                            }
                        }
                    },
                    enabled = code.length == 6,
                    modifier = Modifier.testTag("sleep_lock_pin_submit")
                ) {
                    Text("Unlock Tonight")
                }
            },
            dismissButton = {
                TextButton(onClick = { showParentUnlockDialog = false }) {
                    Text("Keep Sleeping")
                }
            }
        )
    }

    if (showStoryTheater) {
        BedtimeStoryTheaterDialog(
            state = sleepAudioState,
            onSelectStory = onSelectBedtimeStory,
            onToggleStory = onToggleBedtimeStory,
            onJumpParagraph = onJumpStoryParagraph,
            onSelectCadence = onSelectStoryCadence,
            onSelectAmbientTrack = onSelectAmbientTrack,
            onToggleAmbient = onToggleAmbientAudio,
            onStopAll = onStopSleepAudio,
            onDismiss = { showStoryTheater = false }
        )
    }
}
