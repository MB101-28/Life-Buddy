package com.example.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.model.MascotAccessory
import com.example.model.MascotConfig
import com.example.model.MascotExpression
import com.example.model.MascotHabitat
import com.example.model.MascotMood
import com.example.model.MascotPalette
import com.example.model.MascotSpecies
import com.example.ui.theme.LocalWellnessPalette
import com.example.viewmodel.MascotImageGenState
import com.example.viewmodel.MascotUpdateState
import java.io.File

@Composable
fun MascotPortraitView(
    config: MascotConfig,
    mood: MascotMood,
    modifier: Modifier = Modifier
) {
    val customFile = remember(config.customImagePath) {
        if (config.customImagePath.isNotBlank()) File(config.customImagePath) else null
    }
    val showCustom = config.useCustomImage && customFile != null && customFile.exists()
    if (showCustom) {
        AsyncImage(
            model = customFile,
            contentDescription = "${config.name} custom AI mascot artwork",
            contentScale = ContentScale.Crop,
            modifier = modifier
                .clip(RoundedCornerShape(22.dp))
                .border(
                    width = 2.dp,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                    shape = RoundedCornerShape(22.dp)
                )
        )
    } else {
        VirtualMascotCanvas(
            config = config,
            mood = mood,
            modifier = modifier
        )
    }
}

@Composable
fun VirtualMascotCanvas(
    config: MascotConfig,
    mood: MascotMood,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "mascotIdle")
    val bob by transition.animateFloat(
        initialValue = -4f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bobOffset"
    )
    val twinkle by transition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100),
            repeatMode = RepeatMode.Reverse
        ),
        label = "twinkleAlpha"
    )

    val bodyColor = Color(config.palette.bodyHex)
    val accentColor = Color(config.palette.accentHex)
    val cheekColor = Color(config.palette.cheekHex)
    val skyColor = Color(config.habitat.skyTopHex)
    val groundColor = Color(config.habitat.groundHex)

    Canvas(modifier = modifier.clip(RoundedCornerShape(22.dp))) {
        val w = size.width
        val h = size.height

        // Habitat Sky Background
        drawRect(
            brush = Brush.verticalGradient(listOf(skyColor, skyColor.copy(alpha = 0.65f), groundColor.copy(alpha = 0.35f)))
        )

        // Habitat Specific Decor
        when (config.habitat) {
            MascotHabitat.SUNNY_MEADOW -> {
                drawCircle(Color(0xFFFFDE6B), radius = w * 0.13f, center = Offset(w * 0.82f, h * 0.19f))
                drawOval(groundColor, topLeft = Offset(-w * 0.1f, h * 0.68f), size = Size(w * 1.2f, h * 0.45f))
            }
            MascotHabitat.COZY_TREEHOUSE -> {
                drawRect(Color(0xFF7B5035), topLeft = Offset(0f, h * 0.72f), size = Size(w, h * 0.28f))
                drawCircle(Color(0xFF66B57A).copy(alpha = 0.75f), radius = w * 0.20f, center = Offset(w * 0.12f, h * 0.14f))
                drawCircle(Color(0xFF66B57A).copy(alpha = 0.75f), radius = w * 0.18f, center = Offset(w * 0.88f, h * 0.16f))
            }
            MascotHabitat.STARRY_CAMP -> {
                drawCircle(Color(0xFFFFF1A8), radius = w * 0.09f, center = Offset(w * 0.80f, h * 0.20f))
                drawCircle(Color(0xFF222E50), radius = w * 0.075f, center = Offset(w * 0.83f, h * 0.18f))
                listOf(
                    Offset(w * 0.18f, h * 0.18f),
                    Offset(w * 0.34f, h * 0.11f),
                    Offset(w * 0.62f, h * 0.15f),
                    Offset(w * 0.14f, h * 0.36f)
                ).forEach { star ->
                    drawCircle(Color.White.copy(alpha = twinkle), radius = w * 0.018f, center = star)
                }
                drawOval(groundColor, topLeft = Offset(-w * 0.1f, h * 0.70f), size = Size(w * 1.2f, h * 0.45f))
            }
            MascotHabitat.CORAL_COVE -> {
                drawCircle(Color(0xFF64B5F6).copy(alpha = 0.35f), radius = w * 0.05f, center = Offset(w * 0.20f, h * 0.25f - bob))
                drawCircle(Color(0xFF64B5F6).copy(alpha = 0.35f), radius = w * 0.035f, center = Offset(w * 0.82f, h * 0.30f + bob))
                drawOval(Color(0xFF4CA8D8).copy(alpha = 0.55f), topLeft = Offset(-w * 0.1f, h * 0.64f), size = Size(w * 1.2f, h * 0.24f))
                drawOval(groundColor, topLeft = Offset(-w * 0.1f, h * 0.74f), size = Size(w * 1.2f, h * 0.35f))
            }
            MascotHabitat.BLOSSOM_GARDEN -> {
                drawOval(groundColor, topLeft = Offset(-w * 0.1f, h * 0.69f), size = Size(w * 1.2f, h * 0.45f))
                listOf(
                    Offset(w * 0.17f, h * 0.80f),
                    Offset(w * 0.83f, h * 0.78f),
                    Offset(w * 0.25f, h * 0.22f)
                ).forEach { petal ->
                    drawCircle(Color(0xFFFFA8CC).copy(alpha = 0.9f), radius = w * 0.04f, center = petal)
                }
            }
        }

        // Soft Ground Shadow
        drawOval(
            color = Color.Black.copy(alpha = 0.12f),
            topLeft = Offset(w * 0.28f, h * 0.76f),
            size = Size(w * 0.44f, h * 0.09f)
        )

        val cx = w * 0.50f
        val cy = h * 0.52f + bob
        val bodyRadius = w * 0.23f

        // Species Silhouette
        when (config.species) {
            MascotSpecies.SPROUT_TREE -> {
                drawLine(
                    color = Color(0xFF7D5338),
                    start = Offset(cx, h * 0.78f),
                    end = Offset(cx, cy + bodyRadius * 0.5f),
                    strokeWidth = w * 0.11f,
                    cap = StrokeCap.Round
                )
                drawCircle(bodyColor, radius = bodyRadius, center = Offset(cx, cy))
                drawCircle(bodyColor.copy(alpha = 0.92f), radius = bodyRadius * 0.72f, center = Offset(cx - bodyRadius * 0.65f, cy + bodyRadius * 0.15f))
                drawCircle(bodyColor.copy(alpha = 0.92f), radius = bodyRadius * 0.72f, center = Offset(cx + bodyRadius * 0.65f, cy + bodyRadius * 0.15f))
            }
            MascotSpecies.SUNNY_BEAR -> {
                drawCircle(bodyColor, radius = bodyRadius * 0.38f, center = Offset(cx - bodyRadius * 0.72f, cy - bodyRadius * 0.68f))
                drawCircle(bodyColor, radius = bodyRadius * 0.38f, center = Offset(cx + bodyRadius * 0.72f, cy - bodyRadius * 0.68f))
                drawCircle(accentColor, radius = bodyRadius * 0.20f, center = Offset(cx - bodyRadius * 0.72f, cy - bodyRadius * 0.68f))
                drawCircle(accentColor, radius = bodyRadius * 0.20f, center = Offset(cx + bodyRadius * 0.72f, cy - bodyRadius * 0.68f))
                drawCircle(bodyColor, radius = bodyRadius, center = Offset(cx, cy))
                drawOval(accentColor, topLeft = Offset(cx - bodyRadius * 0.42f, cy + bodyRadius * 0.05f), size = Size(bodyRadius * 0.84f, bodyRadius * 0.56f))
            }
            MascotSpecies.DEWDROP_FOX -> {
                val leftEar = Path().apply {
                    moveTo(cx - bodyRadius * 0.85f, cy - bodyRadius * 0.35f)
                    lineTo(cx - bodyRadius * 0.65f, cy - bodyRadius * 1.15f)
                    lineTo(cx - bodyRadius * 0.15f, cy - bodyRadius * 0.75f)
                    close()
                }
                val rightEar = Path().apply {
                    moveTo(cx + bodyRadius * 0.85f, cy - bodyRadius * 0.35f)
                    lineTo(cx + bodyRadius * 0.65f, cy - bodyRadius * 1.15f)
                    lineTo(cx + bodyRadius * 0.15f, cy - bodyRadius * 0.75f)
                    close()
                }
                drawPath(leftEar, color = bodyColor)
                drawPath(rightEar, color = bodyColor)
                drawOval(bodyColor, topLeft = Offset(cx - bodyRadius * 1.05f, cy - bodyRadius * 0.85f), size = Size(bodyRadius * 2.1f, bodyRadius * 1.75f))
                drawOval(accentColor, topLeft = Offset(cx - bodyRadius * 0.62f, cy + bodyRadius * 0.08f), size = Size(bodyRadius * 1.24f, bodyRadius * 0.72f))
            }
            MascotSpecies.STARRY_BUNNY -> {
                drawOval(bodyColor, topLeft = Offset(cx - bodyRadius * 0.62f, cy - bodyRadius * 1.65f), size = Size(bodyRadius * 0.42f, bodyRadius * 1.05f))
                drawOval(bodyColor, topLeft = Offset(cx + bodyRadius * 0.20f, cy - bodyRadius * 1.65f), size = Size(bodyRadius * 0.42f, bodyRadius * 1.05f))
                drawOval(accentColor, topLeft = Offset(cx - bodyRadius * 0.52f, cy - bodyRadius * 1.48f), size = Size(bodyRadius * 0.22f, bodyRadius * 0.72f))
                drawOval(accentColor, topLeft = Offset(cx + bodyRadius * 0.30f, cy - bodyRadius * 1.48f), size = Size(bodyRadius * 0.22f, bodyRadius * 0.72f))
                drawCircle(bodyColor, radius = bodyRadius, center = Offset(cx, cy))
            }
            MascotSpecies.LEAFY_DINO -> {
                drawCircle(accentColor, radius = bodyRadius * 0.24f, center = Offset(cx - bodyRadius * 0.42f, cy - bodyRadius * 0.92f))
                drawCircle(accentColor, radius = bodyRadius * 0.28f, center = Offset(cx, cy - bodyRadius * 1.02f))
                drawCircle(accentColor, radius = bodyRadius * 0.24f, center = Offset(cx + bodyRadius * 0.42f, cy - bodyRadius * 0.92f))
                drawRoundRect(
                    color = bodyColor,
                    topLeft = Offset(cx - bodyRadius * 0.95f, cy - bodyRadius * 0.85f),
                    size = Size(bodyRadius * 1.9f, bodyRadius * 1.8f),
                    cornerRadius = CornerRadius(bodyRadius * 0.8f, bodyRadius * 0.8f)
                )
                drawOval(accentColor, topLeft = Offset(cx - bodyRadius * 0.55f, cy + bodyRadius * 0.22f), size = Size(bodyRadius * 1.1f, bodyRadius * 0.65f))
            }
        }

        // Cheeks
        val eyeY = cy - bodyRadius * 0.10f
        val eyeOffsetX = bodyRadius * 0.36f
        drawCircle(cheekColor.copy(alpha = 0.68f), radius = bodyRadius * 0.16f, center = Offset(cx - bodyRadius * 0.56f, cy + bodyRadius * 0.14f))
        drawCircle(cheekColor.copy(alpha = 0.68f), radius = bodyRadius * 0.16f, center = Offset(cx + bodyRadius * 0.56f, cy + bodyRadius * 0.14f))

        // Eyes & Expression
        val darkInk = Color(0xFF1E2923)
        when (config.expression) {
            MascotExpression.HAPPY_GRIN -> {
                drawCircle(Color.White, radius = bodyRadius * 0.16f, center = Offset(cx - eyeOffsetX, eyeY))
                drawCircle(Color.White, radius = bodyRadius * 0.16f, center = Offset(cx + eyeOffsetX, eyeY))
                drawCircle(darkInk, radius = bodyRadius * 0.09f, center = Offset(cx - eyeOffsetX, eyeY))
                drawCircle(darkInk, radius = bodyRadius * 0.09f, center = Offset(cx + eyeOffsetX, eyeY))
            }
            MascotExpression.STARRY_EYES -> {
                drawCircle(Color(0xFFFFD54F), radius = bodyRadius * 0.18f, center = Offset(cx - eyeOffsetX, eyeY))
                drawCircle(Color(0xFFFFD54F), radius = bodyRadius * 0.18f, center = Offset(cx + eyeOffsetX, eyeY))
                drawCircle(Color.White, radius = bodyRadius * 0.06f, center = Offset(cx - eyeOffsetX - 3f, eyeY - 3f))
                drawCircle(Color.White, radius = bodyRadius * 0.06f, center = Offset(cx + eyeOffsetX - 3f, eyeY - 3f))
            }
            MascotExpression.COZY_WINK -> {
                drawCircle(Color.White, radius = bodyRadius * 0.16f, center = Offset(cx - eyeOffsetX, eyeY))
                drawCircle(darkInk, radius = bodyRadius * 0.09f, center = Offset(cx - eyeOffsetX, eyeY))
                drawArc(
                    color = darkInk,
                    startAngle = 190f,
                    sweepAngle = 160f,
                    useCenter = false,
                    topLeft = Offset(cx + eyeOffsetX - bodyRadius * 0.14f, eyeY - bodyRadius * 0.08f),
                    size = Size(bodyRadius * 0.28f, bodyRadius * 0.18f),
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )
            }
            MascotExpression.CURIOUS_EXPLORER -> {
                drawCircle(Color.White, radius = bodyRadius * 0.18f, center = Offset(cx - eyeOffsetX, eyeY))
                drawCircle(Color.White, radius = bodyRadius * 0.13f, center = Offset(cx + eyeOffsetX, eyeY))
                drawCircle(darkInk, radius = bodyRadius * 0.09f, center = Offset(cx - eyeOffsetX + 3f, eyeY))
                drawCircle(darkInk, radius = bodyRadius * 0.07f, center = Offset(cx + eyeOffsetX + 3f, eyeY))
            }
        }

        // Smile
        drawArc(
            color = darkInk,
            startAngle = 20f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(cx - bodyRadius * 0.22f, cy + bodyRadius * 0.10f),
            size = Size(bodyRadius * 0.44f, bodyRadius * 0.24f),
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )

        // Accessory Layer
        when (config.accessory) {
            MascotAccessory.NONE -> Unit
            MascotAccessory.LEAF_CROWN -> {
                val topY = cy - bodyRadius * 0.92f
                drawOval(Color(0xFF4CAF50), topLeft = Offset(cx - bodyRadius * 0.36f, topY - bodyRadius * 0.18f), size = Size(bodyRadius * 0.38f, bodyRadius * 0.22f))
                drawOval(Color(0xFF66BB6A), topLeft = Offset(cx - bodyRadius * 0.02f, topY - bodyRadius * 0.24f), size = Size(bodyRadius * 0.40f, bodyRadius * 0.24f))
            }
            MascotAccessory.BASEBALL_CAP -> {
                val capTop = cy - bodyRadius * 1.18f
                drawArc(
                    color = Color(0xFF1E88E5),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(cx - bodyRadius * 0.65f, capTop),
                    size = Size(bodyRadius * 1.3f, bodyRadius * 0.85f)
                )
                drawRoundRect(
                    color = Color(0xFF1565C0),
                    topLeft = Offset(cx - bodyRadius * 0.15f, capTop + bodyRadius * 0.34f),
                    size = Size(bodyRadius * 1.05f, bodyRadius * 0.18f),
                    cornerRadius = CornerRadius(12f, 12f)
                )
            }
            MascotAccessory.COOL_SHADES -> {
                drawRoundRect(
                    color = Color(0xFF1E2226),
                    topLeft = Offset(cx - eyeOffsetX - bodyRadius * 0.22f, eyeY - bodyRadius * 0.16f),
                    size = Size(bodyRadius * 0.44f, bodyRadius * 0.30f),
                    cornerRadius = CornerRadius(8f, 8f)
                )
                drawRoundRect(
                    color = Color(0xFF1E2226),
                    topLeft = Offset(cx + eyeOffsetX - bodyRadius * 0.22f, eyeY - bodyRadius * 0.16f),
                    size = Size(bodyRadius * 0.44f, bodyRadius * 0.30f),
                    cornerRadius = CornerRadius(8f, 8f)
                )
                drawLine(
                    color = Color(0xFF1E2226),
                    start = Offset(cx - eyeOffsetX + bodyRadius * 0.20f, eyeY - bodyRadius * 0.04f),
                    end = Offset(cx + eyeOffsetX - bodyRadius * 0.20f, eyeY - bodyRadius * 0.04f),
                    strokeWidth = 3.dp.toPx()
                )
            }
            MascotAccessory.COZY_SCARF -> {
                drawRoundRect(
                    color = Color(0xFFE55365),
                    topLeft = Offset(cx - bodyRadius * 0.72f, cy + bodyRadius * 0.66f),
                    size = Size(bodyRadius * 1.44f, bodyRadius * 0.26f),
                    cornerRadius = CornerRadius(14f, 14f)
                )
                drawRoundRect(
                    color = Color(0xFFD63B4E),
                    topLeft = Offset(cx + bodyRadius * 0.22f, cy + bodyRadius * 0.80f),
                    size = Size(bodyRadius * 0.28f, bodyRadius * 0.48f),
                    cornerRadius = CornerRadius(10f, 10f)
                )
            }
            MascotAccessory.WIZARD_HAT -> {
                val hatPath = Path().apply {
                    moveTo(cx - bodyRadius * 0.68f, cy - bodyRadius * 0.78f)
                    lineTo(cx + bodyRadius * 0.05f, cy - bodyRadius * 1.68f)
                    lineTo(cx + bodyRadius * 0.68f, cy - bodyRadius * 0.78f)
                    close()
                }
                drawPath(hatPath, color = Color(0xFF5E45B5))
                drawOval(
                    color = Color(0xFF4B3596),
                    topLeft = Offset(cx - bodyRadius * 0.82f, cy - bodyRadius * 0.90f),
                    size = Size(bodyRadius * 1.64f, bodyRadius * 0.24f)
                )
                drawCircle(Color(0xFFFFD54F), radius = bodyRadius * 0.11f, center = Offset(cx, cy - bodyRadius * 1.15f))
            }
        }

        // Mood Badge Sparkle / Water Drop
        if (mood == MascotMood.THRIVING) {
            drawCircle(Color(0xFFFFE066).copy(alpha = twinkle), radius = w * 0.04f, center = Offset(w * 0.18f, h * 0.26f))
            drawCircle(Color(0xFFFFE066).copy(alpha = twinkle), radius = w * 0.03f, center = Offset(w * 0.84f, h * 0.46f))
        } else if (mood == MascotMood.NEEDS_BREAK) {
            drawCircle(Color(0xFF42A5F5).copy(alpha = twinkle), radius = w * 0.045f, center = Offset(w * 0.80f, h * 0.50f))
        }
    }
}

@Composable
fun HomeMascotUpdateCard(
    mascot: MascotConfig,
    mood: MascotMood,
    updateState: MascotUpdateState,
    onRefreshUpdate: () -> Unit,
    onOpenCustomizer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalWellnessPalette.current
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_mascot_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MascotPortraitView(
                    config = mascot,
                    mood = mood,
                    modifier = Modifier.size(104.dp)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "${mascot.name} ${mascot.species.emoji}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = palette.heroStart.copy(alpha = 0.45f)
                        ) {
                            Text(
                                text = mood.label,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = palette.creamSurface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = mascot.latestUpdate,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }

            if (updateState is MascotUpdateState.Error) {
                Text(
                    text = updateState.message,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = onRefreshUpdate,
                    enabled = updateState !is MascotUpdateState.Loading,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("mascot_refresh_update_button")
                ) {
                    if (updateState is MascotUpdateState.Loading) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(6.dp))
                    Text("New Update ✨")
                }
                OutlinedButton(
                    onClick = onOpenCustomizer,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("mascot_customize_button")
                ) {
                    Icon(Icons.Rounded.Brush, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Customize 🎨")
                }
            }
        }
    }
}

@Composable
fun MascotStudioContent(
    mascot: MascotConfig,
    mood: MascotMood,
    updateState: MascotUpdateState,
    mascotImageGenState: MascotImageGenState = MascotImageGenState.Idle,
    onSaveMascot: (MascotConfig) -> Unit,
    onRefreshUpdate: () -> Unit,
    onGenerateMascotFromImage: (Uri?, String) -> Unit = { _, _ -> },
    onResetMascotImageGen: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = LocalWellnessPalette.current
    var nameDraft by remember(mascot.name) { mutableStateOf(mascot.name) }
    var pickedPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var stylePrompt by remember { mutableStateOf("Cozy 3D storybook buddy") }
    val hasCustomArt = remember(mascot.customImagePath) {
        mascot.customImagePath.isNotBlank() && File(mascot.customImagePath).exists()
    }
    val stylePresets = listOf(
        "Cozy 3D Toy",
        "Watercolor Critter",
        "Sunny Pixel Hero",
        "Storybook Plushie",
        "Space Explorer"
    )

    val pickPhotoLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pickedPhotoUri = uri
            onResetMascotImageGen()
        }
    }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = palette.heroStart.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MascotPortraitView(
                        config = mascot,
                        mood = mood,
                        modifier = Modifier.size(186.dp)
                    )
                    if (hasCustomArt) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = mascot.useCustomImage,
                                onClick = { onSaveMascot(mascot.copy(useCustomImage = true)) },
                                label = { Text("AI Artwork 🖼️") },
                                modifier = Modifier.testTag("mascot_mode_ai")
                            )
                            FilterChip(
                                selected = !mascot.useCustomImage,
                                onClick = { onSaveMascot(mascot.copy(useCustomImage = false)) },
                                label = { Text("Classic Animated 🎨") },
                                modifier = Modifier.testTag("mascot_mode_classic")
                            )
                        }
                    }
                    Text(
                        text = "${mascot.name} • ${mascot.species.title} ${mascot.species.emoji}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = mascot.latestUpdate,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                    Button(
                        onClick = onRefreshUpdate,
                        enabled = updateState !is MascotUpdateState.Loading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("studio_refresh_mascot_update")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Ask ${mascot.name} for a Live Update ✨")
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = palette.creamSurface),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mascot_photo_generator_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Create Mascot from Photo 🎨✨", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Pick any photo (a pet, drawing, toy, or selfie) + style prompt to paint a custom AI mascot for Home & Mascot Studio!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (pickedPhotoUri != null) {
                            Box {
                                AsyncImage(
                                    model = pickedPhotoUri,
                                    contentDescription = "Selected inspiration photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                )
                                IconButton(
                                    onClick = { pickedPhotoUri = null },
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(28.dp)
                                ) {
                                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surface) {
                                        Icon(
                                            Icons.Rounded.Close,
                                            contentDescription = "Clear selected photo",
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                        FilledTonalButton(
                            onClick = {
                                pickPhotoLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            enabled = mascotImageGenState !is MascotImageGenState.Generating,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("mascot_pick_photo_button")
                        ) {
                            Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (pickedPhotoUri == null) "Pick Photo 🖼️" else "Change Photo 🖼️")
                        }
                    }

                    OutlinedTextField(
                        value = stylePrompt,
                        onValueChange = { stylePrompt = it.take(120) },
                        label = { Text("Mascot Art Style Prompt") },
                        placeholder = { Text("e.g., Cozy 3D storybook critter with leafy cape") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("mascot_style_prompt_input")
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(stylePresets) { preset ->
                            SuggestionChip(
                                onClick = { stylePrompt = preset },
                                label = { Text(preset) }
                            )
                        }
                    }

                    when (mascotImageGenState) {
                        is MascotImageGenState.Generating -> {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                                    Text(
                                        text = "Painting your custom AI mascot (30–60s)... ✨🎨",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }
                        }
                        is MascotImageGenState.Error -> {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = mascotImageGenState.message,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                    OutlinedButton(onClick = onResetMascotImageGen) {
                                        Text("Dismiss")
                                    }
                                }
                            }
                        }
                        is MascotImageGenState.Success -> {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "✅ Custom AI mascot saved! Now visible on Home & Mascot Studio! 🎉",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                        MascotImageGenState.Idle -> Unit
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onGenerateMascotFromImage(pickedPhotoUri, stylePrompt) },
                            enabled = mascotImageGenState !is MascotImageGenState.Generating &&
                                (pickedPhotoUri != null || stylePrompt.isNotBlank()),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("mascot_generate_ai_button")
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Generate AI Mascot ✨")
                        }
                        if (hasCustomArt) {
                            OutlinedButton(
                                onClick = {
                                    onSaveMascot(mascot.copy(customImagePath = "", useCustomImage = false))
                                    onResetMascotImageGen()
                                },
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("Clear AI Art")
                            }
                        }
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Mascot Name 🏷️", style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = nameDraft,
                            onValueChange = { nameDraft = it.take(24) },
                            label = { Text("Little Mascot Name") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("mascot_name_input")
                        )
                        Button(
                            onClick = { onSaveMascot(mascot.copy(name = nameDraft)) },
                            enabled = nameDraft.isNotBlank(),
                            modifier = Modifier.height(52.dp)
                        ) {
                            Text("Save")
                        }
                    }
                }
            }
        }

        item {
            StudioSelectorCard(title = "Choose Species 🐾") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(MascotSpecies.entries) { sp ->
                        FilterChip(
                            selected = mascot.species == sp,
                            onClick = { onSaveMascot(mascot.copy(species = sp)) },
                            label = { Text("${sp.emoji} ${sp.title}") },
                            modifier = Modifier.testTag("species_${sp.name}")
                        )
                    }
                }
            }
        }

        item {
            StudioSelectorCard(title = "Color Palette 🎨") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(MascotPalette.entries) { pal ->
                        val selected = mascot.palette == pal
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color(pal.accentHex),
                            modifier = Modifier
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onSaveMascot(mascot.copy(palette = pal)) }
                                .testTag("palette_${pal.name}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(Color(pal.bodyHex))
                                )
                                Text(
                                    text = pal.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color(0xFF1D2420)
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            StudioSelectorCard(title = "Expression 😊") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(MascotExpression.entries) { expr ->
                        FilterChip(
                            selected = mascot.expression == expr,
                            onClick = { onSaveMascot(mascot.copy(expression = expr)) },
                            label = { Text("${expr.emoji} ${expr.title}") }
                        )
                    }
                }
            }
        }

        item {
            StudioSelectorCard(title = "Wearable Accessory 🧢") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(MascotAccessory.entries) { acc ->
                        FilterChip(
                            selected = mascot.accessory == acc,
                            onClick = { onSaveMascot(mascot.copy(accessory = acc)) },
                            label = { Text("${acc.emoji} ${acc.title}") },
                            modifier = Modifier.testTag("accessory_${acc.name}")
                        )
                    }
                }
            }
        }

        item {
            StudioSelectorCard(title = "Habitat Backdrop 🌿") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(MascotHabitat.entries) { hab ->
                        FilterChip(
                            selected = mascot.habitat == hab,
                            onClick = { onSaveMascot(mascot.copy(habitat = hab)) },
                            label = { Text("${hab.emoji} ${hab.title}") },
                            modifier = Modifier.testTag("habitat_${hab.name}")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioSelectorCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}
