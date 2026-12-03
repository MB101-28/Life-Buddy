package com.example.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.example.data.ConnectivityStatus
import com.example.data.ConnectivityTier
import com.example.gl3d.GlMascotStage
import com.example.model.AiGenerated3dProp
import com.example.model.Mascot3dMaterialFinish
import com.example.model.Mascot3dQualityTier
import com.example.model.MascotAccessory
import com.example.model.MascotBondState
import com.example.model.MascotConfig
import com.example.model.MascotExpression
import com.example.model.MascotHabitat
import com.example.model.MascotInventory
import com.example.model.MascotMood
import com.example.model.MascotOutfit
import com.example.model.MascotPalette
import com.example.model.MascotPetPal
import com.example.model.MascotRoomDecor
import com.example.model.MascotRoomEffect
import com.example.model.MascotSpecies
import com.example.model.MascotTreat
import com.example.model.accessoryStarPrice
import com.example.model.habitatStarPrice
import com.example.model.resolveMascot3dQualityTier
import com.example.ui.theme.LocalWellnessPalette
import com.example.viewmodel.AiSculptUiState
import com.example.viewmodel.AudioTranscribeTarget
import com.example.viewmodel.AudioTranscribeUiState
import com.example.viewmodel.MascotImageGenState
import com.example.viewmodel.MascotUpdateState
import java.io.File
import kotlin.math.PI
import kotlin.math.sin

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
    val floatPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(3800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "roomEffectPhase"
    )
    val petBob by transition.animateFloat(
        initialValue = -3.5f,
        targetValue = 3.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(1050),
            repeatMode = RepeatMode.Reverse
        ),
        label = "petPalBob"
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

        // Cozy Room Decor Layer
        when (config.roomDecor) {
            MascotRoomDecor.NONE -> Unit
            MascotRoomDecor.READING_RUG -> {
                drawOval(
                    color = Color(0xFFE97A6B),
                    topLeft = Offset(w * 0.18f, h * 0.74f),
                    size = Size(w * 0.64f, h * 0.16f)
                )
                drawOval(
                    color = Color(0xFFFFD88D),
                    topLeft = Offset(w * 0.26f, h * 0.77f),
                    size = Size(w * 0.48f, h * 0.10f)
                )
            }
            MascotRoomDecor.FAIRY_LIGHTS -> {
                drawArc(
                    color = Color(0xFF4F5D52),
                    startAngle = 15f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(w * 0.05f, -h * 0.12f),
                    size = Size(w * 0.90f, h * 0.30f),
                    style = Stroke(width = 2.dp.toPx())
                )
                listOf(0.18f, 0.34f, 0.50f, 0.66f, 0.82f).forEachIndexed { i, xFrac ->
                    val yFrac = if (i == 2) 0.17f else if (i == 1 || i == 3) 0.15f else 0.11f
                    drawCircle(
                        color = Color(0xFFFFE57F).copy(alpha = twinkle),
                        radius = w * 0.032f,
                        center = Offset(w * xFrac, h * yFrac)
                    )
                }
            }
            MascotRoomDecor.POTTED_FERN -> {
                drawRoundRect(
                    color = Color(0xFFD27248),
                    topLeft = Offset(w * 0.10f, h * 0.68f),
                    size = Size(w * 0.15f, h * 0.16f),
                    cornerRadius = CornerRadius(8f, 8f)
                )
                drawCircle(Color(0xFF3E9C5C), radius = w * 0.07f, center = Offset(w * 0.175f, h * 0.63f))
                drawCircle(Color(0xFF56B870), radius = w * 0.055f, center = Offset(w * 0.12f, h * 0.65f))
                drawCircle(Color(0xFF56B870), radius = w * 0.055f, center = Offset(w * 0.23f, h * 0.65f))
            }
            MascotRoomDecor.MINI_BOOKSHELF -> {
                drawRoundRect(
                    color = Color(0xFF8C5A3C),
                    topLeft = Offset(w * 0.72f, h * 0.52f),
                    size = Size(w * 0.20f, h * 0.30f),
                    cornerRadius = CornerRadius(8f, 8f)
                )
                drawRoundRect(Color(0xFFE55365), topLeft = Offset(w * 0.74f, h * 0.55f), size = Size(w * 0.04f, h * 0.10f), cornerRadius = CornerRadius(3f, 3f))
                drawRoundRect(Color(0xFF4CA8D8), topLeft = Offset(w * 0.79f, h * 0.54f), size = Size(w * 0.04f, h * 0.11f), cornerRadius = CornerRadius(3f, 3f))
                drawRoundRect(Color(0xFFFFD54F), topLeft = Offset(w * 0.84f, h * 0.56f), size = Size(w * 0.04f, h * 0.09f), cornerRadius = CornerRadius(3f, 3f))
            }
            MascotRoomDecor.STAR_TELESCOPE -> {
                drawLine(Color(0xFF4F5D52), Offset(w * 0.79f, h * 0.66f), Offset(w * 0.73f, h * 0.83f), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
                drawLine(Color(0xFF4F5D52), Offset(w * 0.79f, h * 0.66f), Offset(w * 0.86f, h * 0.83f), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
                drawLine(Color(0xFFFFC107), Offset(w * 0.72f, h * 0.66f), Offset(w * 0.88f, h * 0.54f), strokeWidth = 7.dp.toPx(), cap = StrokeCap.Round)
            }
        }

        val cx = w * 0.50f
        val cy = h * 0.52f + bob
        val bodyRadius = w * 0.23f

        // Cape behind mascot when Hero Cape is equipped
        if (config.outfit == MascotOutfit.HERO_CAPE) {
            val capePath = Path().apply {
                moveTo(cx - bodyRadius * 0.72f, cy + bodyRadius * 0.25f)
                lineTo(cx - bodyRadius * 1.38f, cy + bodyRadius * 1.24f)
                lineTo(cx + bodyRadius * 1.38f, cy + bodyRadius * 1.24f)
                lineTo(cx + bodyRadius * 0.72f, cy + bodyRadius * 0.25f)
                close()
            }
            drawPath(capePath, color = Color(0xFFE53935))
            drawLine(
                color = Color(0xFFFFCA28),
                start = Offset(cx - bodyRadius * 1.25f, cy + bodyRadius * 1.18f),
                end = Offset(cx + bodyRadius * 1.25f, cy + bodyRadius * 1.18f),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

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

        // Wearable Outfit Layer (torso below face, leaving face & smile crystal clear)
        when (config.outfit) {
            MascotOutfit.NONE -> Unit
            MascotOutfit.COZY_HOODIE -> {
                drawRoundRect(
                    color = Color(0xFFFF8A80),
                    topLeft = Offset(cx - bodyRadius * 0.74f, cy + bodyRadius * 0.42f),
                    size = Size(bodyRadius * 1.48f, bodyRadius * 0.62f),
                    cornerRadius = CornerRadius(bodyRadius * 0.28f, bodyRadius * 0.28f)
                )
                drawRoundRect(
                    color = Color(0xFFFFB2A8),
                    topLeft = Offset(cx - bodyRadius * 0.36f, cy + bodyRadius * 0.68f),
                    size = Size(bodyRadius * 0.72f, bodyRadius * 0.26f),
                    cornerRadius = CornerRadius(10f, 10f)
                )
                drawLine(Color.White, Offset(cx - bodyRadius * 0.16f, cy + bodyRadius * 0.46f), Offset(cx - bodyRadius * 0.16f, cy + bodyRadius * 0.65f), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                drawLine(Color.White, Offset(cx + bodyRadius * 0.16f, cy + bodyRadius * 0.46f), Offset(cx + bodyRadius * 0.16f, cy + bodyRadius * 0.65f), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
            }
            MascotOutfit.STARRY_PAJAMAS -> {
                drawRoundRect(
                    color = Color(0xFF3949AB),
                    topLeft = Offset(cx - bodyRadius * 0.72f, cy + bodyRadius * 0.42f),
                    size = Size(bodyRadius * 1.44f, bodyRadius * 0.62f),
                    cornerRadius = CornerRadius(bodyRadius * 0.26f, bodyRadius * 0.26f)
                )
                drawLine(Color(0xFFC5CAE9), Offset(cx - bodyRadius * 0.44f, cy + bodyRadius * 0.45f), Offset(cx + bodyRadius * 0.44f, cy + bodyRadius * 0.45f), strokeWidth = 2.5.dp.toPx(), cap = StrokeCap.Round)
                listOf(
                    Offset(cx - bodyRadius * 0.38f, cy + bodyRadius * 0.66f),
                    Offset(cx + bodyRadius * 0.04f, cy + bodyRadius * 0.80f),
                    Offset(cx + bodyRadius * 0.38f, cy + bodyRadius * 0.62f)
                ).forEach { starPos ->
                    drawCircle(Color(0xFFFFE082), radius = bodyRadius * 0.07f, center = starPos)
                }
            }
            MascotOutfit.HERO_CAPE -> {
                drawCircle(Color(0xFFFFCA28), radius = bodyRadius * 0.13f, center = Offset(cx, cy + bodyRadius * 0.56f))
                drawCircle(Color(0xFFFFF59D), radius = bodyRadius * 0.06f, center = Offset(cx, cy + bodyRadius * 0.56f))
            }
            MascotOutfit.EXPLORER_VEST -> {
                drawRoundRect(
                    color = Color(0xFFC8A165),
                    topLeft = Offset(cx - bodyRadius * 0.74f, cy + bodyRadius * 0.42f),
                    size = Size(bodyRadius * 1.48f, bodyRadius * 0.60f),
                    cornerRadius = CornerRadius(bodyRadius * 0.22f, bodyRadius * 0.22f)
                )
                drawRoundRect(
                    color = Color(0xFFA37E45),
                    topLeft = Offset(cx - bodyRadius * 0.56f, cy + bodyRadius * 0.62f),
                    size = Size(bodyRadius * 0.36f, bodyRadius * 0.28f),
                    cornerRadius = CornerRadius(6f, 6f)
                )
                drawRoundRect(
                    color = Color(0xFFA37E45),
                    topLeft = Offset(cx + bodyRadius * 0.20f, cy + bodyRadius * 0.62f),
                    size = Size(bodyRadius * 0.36f, bodyRadius * 0.28f),
                    cornerRadius = CornerRadius(6f, 6f)
                )
                drawCircle(Color(0xFF4CAF50), radius = bodyRadius * 0.08f, center = Offset(cx - bodyRadius * 0.36f, cy + bodyRadius * 0.52f))
            }
        }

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

        // Tiny Pet Pal Companion Layer
        when (config.petPal) {
            MascotPetPal.NONE -> Unit
            MascotPetPal.BABY_DUCKLING -> {
                val px = w * 0.79f
                val py = h * 0.73f + petBob * 0.9f
                val pr = w * 0.085f
                drawOval(Color(0xFFFFD54F), topLeft = Offset(px - pr * 1.05f, py - pr * 0.4f), size = Size(pr * 2.1f, pr * 1.5f))
                drawCircle(Color(0xFFFFE082), radius = pr * 0.82f, center = Offset(px - pr * 0.25f, py - pr * 0.65f))
                drawCircle(Color(0xFFFFB300), radius = pr * 0.34f, center = Offset(px + pr * 0.3f, py + pr * 0.35f))
                drawOval(Color(0xFFFF7043), topLeft = Offset(px - pr * 1.15f, py - pr * 0.72f), size = Size(pr * 0.55f, pr * 0.32f))
                drawCircle(darkInk, radius = pr * 0.14f, center = Offset(px - pr * 0.45f, py - pr * 0.78f))
            }
            MascotPetPal.GLOW_FIREFLY -> {
                val fx = w * 0.20f + sin(floatPhase * 2f * PI.toFloat()) * w * 0.03f
                val fy = h * 0.34f + petBob
                val fr = w * 0.045f
                drawCircle(Color(0xFFFFF176).copy(alpha = 0.28f * twinkle), radius = fr * 2.3f, center = Offset(fx, fy))
                drawOval(Color.White.copy(alpha = 0.78f), topLeft = Offset(fx - fr * 1.2f, fy - fr * 1.4f), size = Size(fr * 1.0f, fr * 1.4f))
                drawOval(Color.White.copy(alpha = 0.78f), topLeft = Offset(fx + fr * 0.2f, fy - fr * 1.4f), size = Size(fr * 1.0f, fr * 1.4f))
                drawCircle(Color(0xFFFFEA00), radius = fr * 0.85f, center = Offset(fx, fy + fr * 0.2f))
                drawCircle(Color(0xFF2E3A32), radius = fr * 0.65f, center = Offset(fx, fy - fr * 0.35f))
            }
            MascotPetPal.BOUNCY_FROG -> {
                val px = w * 0.79f
                val py = h * 0.74f + petBob
                val pr = w * 0.09f
                drawCircle(Color(0xFF66BB6A), radius = pr * 0.36f, center = Offset(px - pr * 0.48f, py - pr * 0.65f))
                drawCircle(Color(0xFF66BB6A), radius = pr * 0.36f, center = Offset(px + pr * 0.48f, py - pr * 0.65f))
                drawOval(Color(0xFF81C784), topLeft = Offset(px - pr, py - pr * 0.55f), size = Size(pr * 2f, pr * 1.45f))
                drawOval(Color(0xFFDCEDC8), topLeft = Offset(px - pr * 0.62f, py + pr * 0.1f), size = Size(pr * 1.24f, pr * 0.68f))
                drawCircle(Color.White, radius = pr * 0.22f, center = Offset(px - pr * 0.48f, py - pr * 0.65f))
                drawCircle(Color.White, radius = pr * 0.22f, center = Offset(px + pr * 0.48f, py - pr * 0.65f))
                drawCircle(darkInk, radius = pr * 0.11f, center = Offset(px - pr * 0.48f, py - pr * 0.65f))
                drawCircle(darkInk, radius = pr * 0.11f, center = Offset(px + pr * 0.48f, py - pr * 0.65f))
                drawCircle(Color(0xFFFF8A80).copy(alpha = 0.7f), radius = pr * 0.16f, center = Offset(px - pr * 0.56f, py - pr * 0.12f))
                drawCircle(Color(0xFFFF8A80).copy(alpha = 0.7f), radius = pr * 0.16f, center = Offset(px + pr * 0.56f, py - pr * 0.12f))
            }
            MascotPetPal.SLEEPY_KITTEN -> {
                val kx = w * 0.21f
                val ky = h * 0.73f + petBob * 0.4f
                val kr = w * 0.088f
                val earL = Path().apply {
                    moveTo(kx - kr * 0.78f, ky - kr * 0.35f)
                    lineTo(kx - kr * 0.56f, ky - kr * 1.05f)
                    lineTo(kx - kr * 0.12f, ky - kr * 0.68f)
                    close()
                }
                val earR = Path().apply {
                    moveTo(kx + kr * 0.78f, ky - kr * 0.35f)
                    lineTo(kx + kr * 0.56f, ky - kr * 1.05f)
                    lineTo(kx + kr * 0.12f, ky - kr * 0.68f)
                    close()
                }
                drawPath(earL, color = Color(0xFFFFCC80))
                drawPath(earR, color = Color(0xFFFFCC80))
                drawOval(Color(0xFFFFE0B2), topLeft = Offset(kx - kr * 0.95f, ky - kr * 0.72f), size = Size(kr * 1.9f, kr * 1.55f))
                drawArc(darkInk, 190f, 160f, false, Offset(kx - kr * 0.5f, ky - kr * 0.25f), Size(kr * 0.35f, kr * 0.2f), style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
                drawArc(darkInk, 190f, 160f, false, Offset(kx + kr * 0.15f, ky - kr * 0.25f), Size(kr * 0.35f, kr * 0.2f), style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
                drawCircle(Color(0xFFFF8A80), radius = kr * 0.11f, center = Offset(kx, ky - kr * 0.02f))
            }
        }

        // Animated Room Effects Overlay
        when (config.roomEffect) {
            MascotRoomEffect.NONE -> Unit
            MascotRoomEffect.FLOATING_SPARKLES -> {
                val points = listOf(0.16f to 0.22f, 0.34f to 0.14f, 0.68f to 0.18f, 0.86f to 0.34f, 0.14f to 0.56f, 0.84f to 0.62f)
                points.forEachIndexed { idx, (xf, yf) ->
                    val phaseOffset = (floatPhase + idx * 0.17f) % 1f
                    val driftY = sin(phaseOffset * 2f * PI.toFloat()) * h * 0.03f
                    val alpha = (0.35f + 0.65f * ((sin(phaseOffset * 2f * PI.toFloat()) + 1f) / 2f)).coerceIn(0.25f, 1f)
                    val center = Offset(w * xf, h * yf + driftY)
                    val color = if (idx % 2 == 0) Color(0xFFFFE066) else Color(0xFFFFFFFF)
                    drawCircle(color.copy(alpha = alpha * 0.35f), radius = w * 0.032f, center = center)
                    drawCircle(color.copy(alpha = alpha), radius = w * 0.015f, center = center)
                }
            }
            MascotRoomEffect.BUBBLE_FLOAT -> {
                val xFracs = listOf(0.14f, 0.28f, 0.72f, 0.86f, 0.22f, 0.78f)
                xFracs.forEachIndexed { idx, xf ->
                    val progress = (floatPhase + idx * 0.18f) % 1f
                    val by = h * (0.92f - progress * 0.84f)
                    val bx = w * xf + sin(progress * 4f * PI.toFloat()) * w * 0.025f
                    val br = w * (0.025f + (idx % 3) * 0.012f)
                    drawCircle(Color(0xFFB3E5FC).copy(alpha = 0.28f), radius = br, center = Offset(bx, by))
                    drawCircle(Color.White.copy(alpha = 0.68f), radius = br, center = Offset(bx, by), style = Stroke(1.5.dp.toPx()))
                    drawCircle(Color.White.copy(alpha = 0.9f), radius = br * 0.25f, center = Offset(bx - br * 0.32f, by - br * 0.32f))
                }
            }
            MascotRoomEffect.CHERRY_BLOSSOMS -> {
                val xFracs = listOf(0.15f, 0.32f, 0.55f, 0.74f, 0.88f, 0.24f)
                xFracs.forEachIndexed { idx, xf ->
                    val progress = (floatPhase + idx * 0.16f) % 1f
                    val py = h * (0.06f + progress * 0.86f)
                    val px = w * xf + sin(progress * 3f * PI.toFloat() + idx) * w * 0.045f
                    val color = if (idx % 2 == 0) Color(0xFFFFB3C6) else Color(0xFFFFD6E0)
                    drawOval(color.copy(alpha = 0.88f), topLeft = Offset(px, py), size = Size(w * 0.042f, w * 0.026f))
                }
            }
            MascotRoomEffect.FIREFLY_GLOW -> {
                val spots = listOf(0.15f to 0.42f, 0.27f to 0.25f, 0.75f to 0.24f, 0.86f to 0.46f, 0.35f to 0.78f, 0.68f to 0.80f)
                spots.forEachIndexed { idx, (xf, yf) ->
                    val phase = (floatPhase + idx * 0.21f) % 1f
                    val gx = w * xf + sin(phase * 2f * PI.toFloat()) * w * 0.03f
                    val gy = h * yf + sin(phase * 2f * PI.toFloat() + 1.2f) * h * 0.025f
                    val glowAlpha = 0.45f + 0.55f * ((sin(phase * 2f * PI.toFloat()) + 1f) / 2f)
                    drawCircle(Color(0xFFFFF59D).copy(alpha = 0.32f * glowAlpha), radius = w * 0.045f, center = Offset(gx, gy))
                    drawCircle(Color(0xFFFFEE58).copy(alpha = glowAlpha), radius = w * 0.017f, center = Offset(gx, gy))
                }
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
    bondState: MascotBondState = MascotBondState(),
    onPetMascot: (Boolean) -> Unit = {},
    onRefreshUpdate: () -> Unit,
    onOpenCustomizer: () -> Unit,
    onOpenBoutique: () -> Unit = onOpenCustomizer,
    onOpenCozyRoom: () -> Unit = onOpenCustomizer,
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
                InteractiveMascotStage(
                    mascot = mascot,
                    mood = mood,
                    portraitSizeDp = 104,
                    bondState = bondState,
                    showBondCounter = false,
                    onPetMascot = onPetMascot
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
                            text = buildString {
                                append("${mascot.name} ${mascot.species.emoji}")
                                if (mascot.petPal != MascotPetPal.NONE) {
                                    append(" + ${mascot.petPal.emoji}")
                                }
                            },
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
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = palette.sunSoft
                        ) {
                            Text(
                                text = "Bond Lv.${bondState.bondLevel} 💕",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = palette.creamSurface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val displayUpdate = when (updateState) {
                            is MascotUpdateState.Streaming -> "${updateState.message} ⚡"
                            else -> mascot.latestUpdate
                        }
                        Text(
                            text = displayUpdate,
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
                    Spacer(Modifier.width(4.dp))
                    Text("Update ✨", maxLines = 1)
                }
                FilledTonalButton(
                    onClick = onOpenCozyRoom,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("mascot_cozy_room_button")
                ) {
                    Text("🛋️ Room", maxLines = 1)
                }
                FilledTonalButton(
                    onClick = onOpenBoutique,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("mascot_boutique_button")
                ) {
                    Text("🛍️ Shop", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onOpenCustomizer,
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("mascot_customize_button")
                ) {
                    Icon(Icons.Rounded.Brush, contentDescription = "Customize Mascot", modifier = Modifier.size(18.dp))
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
    starBalance: Int = 0,
    inventory: MascotInventory = MascotInventory(),
    bondState: MascotBondState = MascotBondState(),
    connectivityStatus: ConnectivityStatus = ConnectivityStatus(),
    aiSculptState: AiSculptUiState = AiSculptUiState.Idle,
    activeAi3dProp: AiGenerated3dProp? = null,
    selected3dFinish: Mascot3dMaterialFinish = Mascot3dMaterialFinish.PLUSH_FUR,
    audioTranscribeState: AudioTranscribeUiState = AudioTranscribeUiState.Idle,
    onPetMascot: (Boolean) -> Unit = {},
    onFeedTreat: (MascotTreat) -> Unit = {},
    onSaveMascot: (MascotConfig) -> Unit,
    onRefreshUpdate: () -> Unit,
    onSelectAccessory: (MascotAccessory) -> Unit = { onSaveMascot(mascot.copy(accessory = it)) },
    onSelectOutfit: (MascotOutfit) -> Unit = { onSaveMascot(mascot.copy(outfit = it)) },
    onSelectPetPal: (MascotPetPal) -> Unit = { onSaveMascot(mascot.copy(petPal = it)) },
    onSelectRoomEffect: (MascotRoomEffect) -> Unit = { onSaveMascot(mascot.copy(roomEffect = it)) },
    onSelectDecor: (MascotRoomDecor) -> Unit = { onSaveMascot(mascot.copy(roomDecor = it)) },
    onSelectHabitat: (MascotHabitat) -> Unit = { onSaveMascot(mascot.copy(habitat = it)) },
    onOpenBoutique: () -> Unit = {},
    onOpenCozyRoom: () -> Unit = {},
    onGenerateMascotFromImage: (Uri?, String) -> Unit = { _, _ -> },
    onResetMascotImageGen: () -> Unit = {},
    onSelect3dFinish: (Mascot3dMaterialFinish) -> Unit = {},
    onSculpt3dProp: (prompt: String, finish: Mascot3dMaterialFinish, includeTexture: Boolean) -> Unit = { _, _, _ -> },
    onClearAi3dProp: () -> Unit = {},
    onResetAiSculptState: () -> Unit = {},
    onTranscribeAudio: (filePath: String, target: AudioTranscribeTarget) -> Unit = { _, _ -> },
    onResetAudioTranscribe: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = LocalWellnessPalette.current
    var nameDraft by remember(mascot.name) { mutableStateOf(mascot.name) }
    var pickedPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var stylePrompt by remember { mutableStateOf("Cozy 3D storybook buddy") }
    var sculptPrompt by remember { mutableStateOf("") }
    var includeTexture by remember { mutableStateOf(true) }
    val hasCustomArt = remember(mascot.customImagePath) {
        mascot.customImagePath.isNotBlank() && File(mascot.customImagePath).exists()
    }
    var show3DMascot by remember { mutableStateOf(!mascot.useCustomImage) }
    val qualityTier = resolveMascot3dQualityTier(connectivityStatus.tier)
    val isShowing3D = show3DMascot && !(hasCustomArt && mascot.useCustomImage)
    val stylePresets = listOf(
        "Cozy 3D Toy",
        "Watercolor Critter",
        "Sunny Pixel Hero",
        "Storybook Plushie",
        "Space Explorer"
    )
    val sculptPresets = listOf(
        "Glow Mushroom" to "Glow Mushroom 🍄",
        "Mini Rocket" to "Mini Rocket 🚀",
        "Star Trophy" to "Star Trophy 🏆",
        "Cozy Guitar" to "Cozy Guitar 🎸"
    )

    LaunchedEffect(audioTranscribeState) {
        if (audioTranscribeState is AudioTranscribeUiState.Success &&
            audioTranscribeState.target == AudioTranscribeTarget.SCULPT_3D
        ) {
            sculptPrompt = if (sculptPrompt.isBlank()) {
                audioTranscribeState.transcript
            } else {
                "${sculptPrompt.trim()} ${audioTranscribeState.transcript}"
            }.take(120)
            onResetAudioTranscribe()
        }
    }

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
                    if (isShowing3D) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            GlMascotStage(
                                mascot = mascot,
                                mascotMood = mood,
                                qualityTier = qualityTier,
                                materialFinish = selected3dFinish,
                                aiProp = activeAi3dProp,
                                onPetMascot = onPetMascot,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(236.dp)
                                    .clip(RoundedCornerShape(22.dp))
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
                            ) {
                                Text(
                                    text = "💕 Bond Lv.${bondState.bondLevel} (${bondState.xpIntoLevel}/${bondState.xpPerLevel} XP) • Drag to spin, tap to pet!",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    } else {
                        InteractiveMascotStage(
                            mascot = mascot,
                            mood = mood,
                            portraitSizeDp = 188,
                            bondState = bondState,
                            showBondCounter = true,
                            onPetMascot = onPetMascot
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = show3DMascot && !(hasCustomArt && mascot.useCustomImage),
                            onClick = {
                                show3DMascot = true
                                if (mascot.useCustomImage) onSaveMascot(mascot.copy(useCustomImage = false))
                            },
                            label = { Text("🧊 3D Model") },
                            modifier = Modifier.testTag("mascot_mode_3d")
                        )
                        FilterChip(
                            selected = !show3DMascot && !(hasCustomArt && mascot.useCustomImage),
                            onClick = {
                                show3DMascot = false
                                if (mascot.useCustomImage) onSaveMascot(mascot.copy(useCustomImage = false))
                            },
                            label = { Text("🎨 2D Cute") },
                            modifier = Modifier.testTag("mascot_mode_classic")
                        )
                        if (hasCustomArt) {
                            FilterChip(
                                selected = mascot.useCustomImage,
                                onClick = {
                                    show3DMascot = false
                                    onSaveMascot(mascot.copy(useCustomImage = true))
                                },
                                label = { Text("🖼️ AI Art") },
                                modifier = Modifier.testTag("mascot_mode_ai")
                            )
                        }
                    }
                    Text(
                        text = "${mascot.name} • ${mascot.species.title} ${mascot.species.emoji}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = onOpenCozyRoom,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("studio_open_cozy_room")
                        ) {
                            Text("🛋️ Cozy Room", maxLines = 1)
                        }
                        FilledTonalButton(
                            onClick = onOpenBoutique,
                            colors = ButtonDefaults.filledTonalButtonColors(containerColor = palette.sunSoft),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("mascot_boutique_star_pill")
                        ) {
                            Text("⭐ $starBalance • Shop 🛍️", maxLines = 1)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val displayStudioUpdate = when (updateState) {
                            is MascotUpdateState.Streaming -> "${updateState.message} ⚡"
                            else -> mascot.latestUpdate
                        }
                        Text(
                            text = displayStudioUpdate,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                    if (updateState is MascotUpdateState.Error) {
                        Text(
                            text = updateState.message,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.error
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
                        if (updateState is MascotUpdateState.Loading) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                        }
                        Spacer(Modifier.width(8.dp))
                        Text("Ask ${mascot.name} for a Live Update ✨")
                    }
                }
            }
        }

        if (isShowing3D) {
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (qualityTier == Mascot3dQualityTier.ULTRA_HD_CLOUD) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.34f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ultra_hd_3d_studio_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (qualityTier == Mascot3dQualityTier.ULTRA_HD_CLOUD) {
                            Text(
                                text = "Ultra-HD 3D Studio ✨ (Wi-Fi)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "High-poly sculpted limbs, animated blinking, PBR shaders, and AI-crafted 3D props & textures are active on Wi-Fi!",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Text(
                                text = "Surface Material Finish",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(Mascot3dMaterialFinish.entries) { finish ->
                                    FilterChip(
                                        selected = selected3dFinish == finish,
                                        onClick = { onSelect3dFinish(finish) },
                                        label = { Text("${finish.emoji} ${finish.title}") },
                                        modifier = Modifier.testTag("finish_${finish.name}")
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = sculptPrompt,
                                    onValueChange = { sculptPrompt = it.take(120) },
                                    label = { Text("AI 3D Prop Sculptor ✨") },
                                    placeholder = { Text("e.g., Glow Mushroom or Mini Rocket") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("sculpt_3d_prompt_input")
                                )
                                VoiceTranscribeMicButton(
                                    target = AudioTranscribeTarget.SCULPT_3D,
                                    isCloudAllowed = connectivityStatus.isWifiConnected,
                                    audioTranscribeState = audioTranscribeState,
                                    onRecordedAudio = onTranscribeAudio,
                                    modifier = Modifier.testTag("sculpt_3d_voice_btn")
                                )
                            }

                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(sculptPresets) { (promptVal, labelVal) ->
                                    SuggestionChip(
                                        onClick = { sculptPrompt = promptVal },
                                        label = { Text(labelVal) }
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Paint Seamless Pedestal & Prop Texture 🎨",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                Switch(
                                    checked = includeTexture,
                                    onCheckedChange = { includeTexture = it },
                                    modifier = Modifier.testTag("sculpt_3d_texture_switch")
                                )
                            }

                            when (aiSculptState) {
                                is AiSculptUiState.Generating -> {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                            Text(aiSculptState.stepLabel, style = MaterialTheme.typography.bodyMedium)
                                        }
                                    }
                                }
                                is AiSculptUiState.Error -> {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.errorContainer,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = aiSculptState.message,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onErrorContainer
                                            )
                                            OutlinedButton(onClick = onResetAiSculptState) {
                                                Text("Dismiss")
                                            }
                                        }
                                    }
                                }
                                is AiSculptUiState.Success -> {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "✨ Added \"${aiSculptState.prop.title}\" beside ${mascot.name}!",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                }
                                AiSculptUiState.Idle -> Unit
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { onSculpt3dProp(sculptPrompt, selected3dFinish, includeTexture) },
                                    enabled = aiSculptState !is AiSculptUiState.Generating && sculptPrompt.isNotBlank(),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("sculpt_3d_button")
                                ) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Sculpt 3D Prop ✨", maxLines = 1)
                                }
                                if (activeAi3dProp != null) {
                                    OutlinedButton(
                                        onClick = onClearAi3dProp,
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("clear_3d_prop_button")
                                    ) {
                                        Text("Clear Prop")
                                    }
                                }
                            }
                        } else {
                            Text(
                                text = "🧊 Offline Low-Poly 3D Active",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (connectivityStatus.tier == ConnectivityTier.CELLULAR_DATA) {
                                    "Mobile data keeps 3D in lightweight Low-Poly mode to save data. Connect to Wi-Fi to auto-upgrade to Ultra-HD sculpted models, PBR shaders & AI 3D props! ✨"
                                } else {
                                    "You're offline, so ${mascot.name} switched cleanly to lightweight Low-Poly 3D. Connect to Wi-Fi anytime to auto-enable Ultra-HD 3D & AI sculpting! ✨"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        if (isShowing3D) {
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (qualityTier == Mascot3dQualityTier.ULTRA_HD_CLOUD) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.34f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ultra_hd_3d_studio_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (qualityTier == Mascot3dQualityTier.ULTRA_HD_CLOUD) {
                            Text(
                                text = "Ultra-HD 3D Studio ✨ (Wi-Fi)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "High-poly sculpted limbs, animated blinking, PBR shaders, and AI-crafted 3D props & textures are active on Wi-Fi!",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Text(
                                text = "Surface Material Finish",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(Mascot3dMaterialFinish.entries) { finish ->
                                    FilterChip(
                                        selected = selected3dFinish == finish,
                                        onClick = { onSelect3dFinish(finish) },
                                        label = { Text("${finish.emoji} ${finish.title}") },
                                        modifier = Modifier.testTag("finish_${finish.name}")
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = sculptPrompt,
                                    onValueChange = { sculptPrompt = it.take(120) },
                                    label = { Text("AI 3D Prop Sculptor ✨") },
                                    placeholder = { Text("e.g., Glow Mushroom or Mini Rocket") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("sculpt_3d_prompt_input")
                                )
                                VoiceTranscribeMicButton(
                                    target = AudioTranscribeTarget.SCULPT_3D,
                                    isCloudAllowed = connectivityStatus.isWifiConnected,
                                    audioTranscribeState = audioTranscribeState,
                                    onRecordedAudio = onTranscribeAudio,
                                    modifier = Modifier.testTag("sculpt_3d_voice_btn")
                                )
                            }

                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(sculptPresets) { (promptVal, labelVal) ->
                                    SuggestionChip(
                                        onClick = { sculptPrompt = promptVal },
                                        label = { Text(labelVal) }
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Paint Seamless Pedestal & Prop Texture 🎨",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                Switch(
                                    checked = includeTexture,
                                    onCheckedChange = { includeTexture = it },
                                    modifier = Modifier.testTag("sculpt_3d_texture_switch")
                                )
                            }

                            when (aiSculptState) {
                                is AiSculptUiState.Generating -> {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                            Text(aiSculptState.stepLabel, style = MaterialTheme.typography.bodyMedium)
                                        }
                                    }
                                }
                                is AiSculptUiState.Error -> {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.errorContainer,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = aiSculptState.message,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onErrorContainer
                                            )
                                            OutlinedButton(onClick = onResetAiSculptState) {
                                                Text("Dismiss")
                                            }
                                        }
                                    }
                                }
                                is AiSculptUiState.Success -> {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "✨ Added \"${aiSculptState.prop.title}\" beside ${mascot.name}!",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                }
                                AiSculptUiState.Idle -> Unit
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { onSculpt3dProp(sculptPrompt, selected3dFinish, includeTexture) },
                                    enabled = aiSculptState !is AiSculptUiState.Generating && sculptPrompt.isNotBlank(),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("sculpt_3d_button")
                                ) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Sculpt 3D Prop ✨", maxLines = 1)
                                }
                                if (activeAi3dProp != null) {
                                    OutlinedButton(
                                        onClick = onClearAi3dProp,
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("clear_3d_prop_button")
                                    ) {
                                        Text("Clear Prop")
                                    }
                                }
                            }
                        } else {
                            Text(
                                text = "🧊 Offline Low-Poly 3D Active",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (connectivityStatus.tier == ConnectivityTier.CELLULAR_DATA) {
                                    "Mobile data keeps 3D in lightweight Low-Poly mode to save data. Connect to Wi-Fi to auto-upgrade to Ultra-HD sculpted models, PBR shaders & AI 3D props! ✨"
                                } else {
                                    "You're offline, so ${mascot.name} switched cleanly to lightweight Low-Poly 3D. Connect to Wi-Fi anytime to auto-enable Ultra-HD 3D & AI sculpting! ✨"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        item {
            MascotCarePlayCard(
                mascot = mascot,
                bondState = bondState,
                starBalance = starBalance,
                onPetMascot = onPetMascot,
                onFeedTreat = onFeedTreat
            )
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
            StudioSelectorCard(title = "Wearable Accessory Boutique 🧢⭐") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(MascotAccessory.entries) { acc ->
                        val owned = inventory.ownsAccessory(acc)
                        val cost = accessoryStarPrice(acc)
                        val label = when {
                            mascot.accessory == acc -> "${acc.emoji} ${acc.title} ✓"
                            owned -> "${acc.emoji} ${acc.title}"
                            else -> "${acc.emoji} ${acc.title} ($cost⭐)"
                        }
                        FilterChip(
                            selected = mascot.accessory == acc,
                            onClick = { onSelectAccessory(acc) },
                            label = { Text(label) },
                            modifier = Modifier.testTag("accessory_${acc.name}")
                        )
                    }
                }
            }
        }

        item {
            StudioSelectorCard(title = "Outfits & Hero Capes 🦸⭐") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(MascotOutfit.entries) { outfit ->
                        val owned = inventory.ownsOutfit(outfit)
                        val label = when {
                            mascot.outfit == outfit -> "${outfit.emoji} ${outfit.title} ✓"
                            owned -> "${outfit.emoji} ${outfit.title}"
                            else -> "${outfit.emoji} ${outfit.title} (${outfit.starCost}⭐)"
                        }
                        FilterChip(
                            selected = mascot.outfit == outfit,
                            onClick = { onSelectOutfit(outfit) },
                            label = { Text(label) },
                            modifier = Modifier.testTag("outfit_${outfit.name}")
                        )
                    }
                }
            }
        }

        item {
            StudioSelectorCard(title = "Tiny Pet Pals 🐾⭐") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(MascotPetPal.entries) { pet ->
                        val owned = inventory.ownsPetPal(pet)
                        val label = when {
                            mascot.petPal == pet -> "${pet.emoji} ${pet.title} ✓"
                            owned -> "${pet.emoji} ${pet.title}"
                            else -> "${pet.emoji} ${pet.title} (${pet.starCost}⭐)"
                        }
                        FilterChip(
                            selected = mascot.petPal == pet,
                            onClick = { onSelectPetPal(pet) },
                            label = { Text(label) },
                            modifier = Modifier.testTag("pet_${pet.name}")
                        )
                    }
                }
            }
        }

        item {
            StudioSelectorCard(title = "Animated Room Effects ✨⭐") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(MascotRoomEffect.entries) { effect ->
                        val owned = inventory.ownsRoomEffect(effect)
                        val label = when {
                            mascot.roomEffect == effect -> "${effect.emoji} ${effect.title} ✓"
                            owned -> "${effect.emoji} ${effect.title}"
                            else -> "${effect.emoji} ${effect.title} (${effect.starCost}⭐)"
                        }
                        FilterChip(
                            selected = mascot.roomEffect == effect,
                            onClick = { onSelectRoomEffect(effect) },
                            label = { Text(label) },
                            modifier = Modifier.testTag("effect_${effect.name}")
                        )
                    }
                }
            }
        }

        item {
            StudioSelectorCard(title = "Cozy Room Decor 🛋️⭐") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(MascotRoomDecor.entries) { decor ->
                        val owned = inventory.ownsDecor(decor)
                        val label = when {
                            mascot.roomDecor == decor -> "${decor.emoji} ${decor.title} ✓"
                            owned -> "${decor.emoji} ${decor.title}"
                            else -> "${decor.emoji} ${decor.title} (${decor.starCost}⭐)"
                        }
                        FilterChip(
                            selected = mascot.roomDecor == decor,
                            onClick = { onSelectDecor(decor) },
                            label = { Text(label) },
                            modifier = Modifier.testTag("decor_${decor.name}")
                        )
                    }
                }
            }
        }

        item {
            StudioSelectorCard(title = "Habitat Backdrop Boutique 🌿⭐") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(MascotHabitat.entries) { hab ->
                        val owned = inventory.ownsHabitat(hab)
                        val cost = habitatStarPrice(hab)
                        val label = when {
                            mascot.habitat == hab -> "${hab.emoji} ${hab.title} ✓"
                            owned -> "${hab.emoji} ${hab.title}"
                            else -> "${hab.emoji} ${hab.title} ($cost⭐)"
                        }
                        FilterChip(
                            selected = mascot.habitat == hab,
                            onClick = { onSelectHabitat(hab) },
                            label = { Text(label) },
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
