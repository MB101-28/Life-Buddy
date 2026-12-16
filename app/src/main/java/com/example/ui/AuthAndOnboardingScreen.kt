package com.example.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import com.example.ui.theme.LucideIcons
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.SystemHealthSnapshot
import com.example.ui.motion.LocalMotionPolicy
import com.example.ui.motion.MotionSprings
import com.example.ui.motion.rememberHapticChoreographer
import com.example.ui.theme.LocalWellnessPalette
import com.example.viewmodel.GoogleSignInButton
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SimpleLaunchSplash(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalWellnessPalette.current
    val motionPolicy = LocalMotionPolicy.current
    val haptics = rememberHapticChoreographer()

    val mascotScaleX = remember { Animatable(if (motionPolicy.isReduced) 1f else 0.72f) }
    val mascotScaleY = remember { Animatable(if (motionPolicy.isReduced) 1f else 0.72f) }
    val mascotOffsetY = remember { Animatable(if (motionPolicy.isReduced) 0f else -42f) }
    val mascotAlpha = remember { Animatable(0f) }
    val haloScale = remember { Animatable(if (motionPolicy.isReduced) 1f else 0.45f) }
    val titleAlpha = remember { Animatable(0f) }
    val titleOffsetY = remember { Animatable(if (motionPolicy.isReduced) 0f else 22f) }
    val subtitleAlpha = remember { Animatable(0f) }

    val ambientOrbit = if (!motionPolicy.isReduced && motionPolicy.enableInfiniteAmbient) {
        val infinite = rememberInfiniteTransition(label = "splashFireflies")
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 4200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "splashOrbitAngle"
        ).value
    } else {
        0f
    }

    LaunchedEffect(motionPolicy.isReduced) {
        if (motionPolicy.isReduced) {
            launch { mascotAlpha.animateTo(1f, tween(150)) }
            launch { titleAlpha.animateTo(1f, tween(150)) }
            subtitleAlpha.animateTo(1f, tween(150))
            delay(500L)
            onFinished()
            return@LaunchedEffect
        }

        // Beat 1: Aurora bloom & mascot drop with anticipation
        launch { mascotAlpha.animateTo(1f, tween(220)) }
        launch { haloScale.animateTo(1.08f, MotionSprings.UiNavFloat) }
        launch { mascotOffsetY.animateTo(0f, MotionSprings.CharacterBounce) }
        launch { mascotScaleX.animateTo(1.16f, tween(150, easing = FastOutSlowInEasing)) }
        mascotScaleY.animateTo(0.84f, tween(150, easing = FastOutSlowInEasing))

        // Beat 2: Squash-and-stretch rebound + gentle tactile pop
        haptics.mascotSquish()
        launch { mascotScaleX.animateTo(1f, MotionSprings.PlayfulPop) }
        launch { mascotScaleY.animateTo(1f, MotionSprings.PlayfulPop) }
        launch { haloScale.animateTo(1f, MotionSprings.GentleSettle) }

        delay(110L)
        // Beat 3: Staggered brand title & tagline rise
        launch { titleAlpha.animateTo(1f, tween(260)) }
        launch { titleOffsetY.animateTo(0f, MotionSprings.UiNavFloat) }
        delay(120L)
        subtitleAlpha.animateTo(1f, tween(240))

        delay(680L)
        onFinished()
    }

    val fireflyCount = if (motionPolicy.isReduced) 0 else (motionPolicy.maxParticles / 4).coerceIn(4, 14)
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.tertiary

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        palette.heroStart.copy(alpha = 0.72f),
                        MaterialTheme.colorScheme.background,
                        palette.waterSoft
                    )
                )
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onFinished
            )
            .testTag("launch_splash_screen"),
        contentAlignment = Alignment.Center
    ) {
        if (fireflyCount > 0) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width * 0.5f, size.height * 0.44f)
                val baseRadius = size.minDimension * 0.24f * haloScale.value
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primaryColor.copy(alpha = 0.24f * mascotAlpha.value),
                            secondaryColor.copy(alpha = 0.12f * mascotAlpha.value),
                            Color.Transparent
                        ),
                        center = center,
                        radius = baseRadius * 1.9f
                    ),
                    radius = baseRadius * 1.9f,
                    center = center
                )
                for (i in 0 until fireflyCount) {
                    val phase = ambientOrbit + i * ((2f * PI.toFloat()) / fireflyCount)
                    val orbitDist = baseRadius * (1.05f + (i % 3) * 0.32f)
                    val fx = center.x + cos(phase) * orbitDist
                    val fy = center.y + sin(phase * 1.25f) * (orbitDist * 0.72f)
                    val twinkle = 0.45f + 0.55f * ((sin(ambientOrbit * 2f + i) + 1f) * 0.5f)
                    val dotColor = if (i % 2 == 0) Color(0xFFFFD54F) else primaryColor
                    drawCircle(
                        color = dotColor.copy(alpha = (0.65f * twinkle * mascotAlpha.value).coerceIn(0f, 1f)),
                        radius = (4.dp.toPx() + (i % 3) * 2.dp.toPx()),
                        center = Offset(fx, fy)
                    )
                }
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.padding(32.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 10.dp,
                modifier = Modifier
                    .size(152.dp)
                    .graphicsLayer {
                        scaleX = mascotScaleX.value
                        scaleY = mascotScaleY.value
                        translationY = mascotOffsetY.value.dp.toPx()
                        alpha = mascotAlpha.value
                    }
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_wellness_buddy),
                    contentDescription = "LifeBuddy launch mascot",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                )
            }
            Text(
                text = "LifeBuddy",
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.graphicsLayer {
                    alpha = titleAlpha.value
                    translationY = titleOffsetY.value.dp.toPx()
                }
            )
            Text(
                text = "Water • Stretches • Cozy Sleep",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.graphicsLayer {
                    alpha = subtitleAlpha.value
                }
            )
            WellnessShimmerProgressBar(
                progress = null,
                height = 8.dp,
                modifier = Modifier
                    .widthIn(max = 220.dp)
                    .alpha(subtitleAlpha.value)
            )
        }
    }
}

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    onContinueAsGuest: () -> Unit,
    isOnline: Boolean = true,
    modifier: Modifier = Modifier
) {
    val palette = LocalWellnessPalette.current
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            palette.heroStart.copy(alpha = 0.55f),
                            MaterialTheme.colorScheme.background,
                            palette.creamSurface
                        )
                    )
                )
                .padding(innerPadding),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 4.dp,
                    modifier = Modifier.size(136.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_wellness_buddy),
                        contentDescription = "LifeBuddy friendly mascot",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                    )
                }

                Text(
                    text = "Welcome to LifeBuddy",
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = "Gentle hydration breaks, sunny morning alarms, 5h screen balance, and your own customizable virtual mascot!",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        FeatureHighlightRow(LucideIcons.Droplet, "Hydration & Alarms", "Reliable on-device reminders that work even offline.")
                        FeatureHighlightRow(LucideIcons.Clock, "5h Screen Balance", "Reset screen time with a 10-minute healthy activity check.")
                        FeatureHighlightRow(LucideIcons.User, "Custom Mascot + Sync", "Start as Guest right away or sign in with Google to sync.")
                    }
                }

                if (!isOnline) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = palette.waterSoft),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_offline_banner")
                    ) {
                        Text(
                            text = "Offline mode active: tap Continue as Guest below to run alarms, routines, your custom mascot, and On-Device Cup Vision anytime.",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }

                if (!errorMessage.isNullOrBlank()) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMessage!!,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }

                FilledTonalButton(
                    onClick = onContinueAsGuest,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("continue_as_guest_button")
                ) {
                    Text(
                        text = "Continue as Guest (No Sign-In)",
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                GoogleSignInButton(
                    onAuthSuccess = {
                        errorMessage = null
                        onAuthSuccess()
                    },
                    onAuthError = { msg -> errorMessage = msg }
                )

                Text(
                    text = "Guest mode saves routines, mascot & screen time on this device. Sign in with Google anytime in Settings to sync.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun FeatureHighlightRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier.size(40.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Column {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun PermissionOnboardingBanner(
    health: SystemHealthSnapshot,
    onRefreshHealth: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (health.notificationsGranted && health.exactAlarmAllowed) return

    val context = LocalContext.current
    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { onRefreshHealth() }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
        modifier = modifier
            .fillMaxWidth()
            .testTag("permission_onboarding_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = LucideIcons.Shield,
                    contentDescription = "Permissions notice",
                    tint = MaterialTheme.colorScheme.onTertiaryContainer
                )
                Text(
                    text = "Keep Reminders Reliable",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                )
            }
            Text(
                text = "Allow notifications and exact alarms so morning wake-ups and water breaks arrive right on time—even when the screen is off.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onTertiaryContainer
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (!health.notificationsGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    FilledTonalButton(
                        onClick = { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("grant_notifications_button")
                    ) {
                        Icon(LucideIcons.Bell, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Allow Alerts")
                    }
                }
                if (!health.exactAlarmAllowed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    FilledTonalButton(
                        onClick = {
                            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                data = Uri.parse("package:${context.packageName}")
                            }
                            context.startActivity(intent)
                        },
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("grant_exact_alarm_button")
                    ) {
                        Icon(LucideIcons.AlarmClock, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Exact Alarms")
                    }
                }
            }
        }
    }
}
