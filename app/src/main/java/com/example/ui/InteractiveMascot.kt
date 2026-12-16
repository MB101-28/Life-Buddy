package com.example.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.constraintlayout.compose.Dimension
import androidx.constraintlayout.compose.ExperimentalMotionApi
import androidx.constraintlayout.compose.MotionLayout
import androidx.constraintlayout.compose.MotionScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.example.model.MascotBondState
import com.example.model.MascotConfig
import com.example.model.MascotMood
import com.example.ui.motion.LocalMotionPolicy
import com.example.ui.motion.rememberHapticChoreographer
import com.example.ui.theme.LocalWellnessPalette
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

@OptIn(ExperimentalMotionApi::class)
@Composable
fun InteractiveMascot(
    mascot: MascotConfig,
    mood: MascotMood,
    bondState: MascotBondState = MascotBondState(),
    portraitSizeDp: Int = 188,
    showBondCounter: Boolean = true,
    onPetMascot: (isRubGesture: Boolean) -> Unit,
    lastBurstEmoji: String = "💕",
    burstTriggerCount: Int = 0,
    modifier: Modifier = Modifier
) {
    val palette = LocalWellnessPalette.current
    val motionPolicy = LocalMotionPolicy.current
    val haptics = rememberHapticChoreographer()
    val scope = rememberCoroutineScope()

    var activeTransition by remember { mutableStateOf("to_squash") }
    var localBurstCount by remember { mutableIntStateOf(0) }
    var activeParticleEmoji by remember { mutableStateOf("💕") }
    var isRubbing by remember { mutableStateOf(false) }
    var dragDistanceAccum by remember { mutableFloatStateOf(0f) }

    val motionProgress = remember { Animatable(0f) }
    val particleProgress = remember { Animatable(0f) }

    val stageSizeDp = (portraitSizeDp * 1.18f).toInt().coerceAtLeast(portraitSizeDp + 24)
    val motionScene = remember(portraitSizeDp) {
        MotionScene {
            val mascotBody = createRefFor("mascot_body")
            val idleSet = constraintSet("idle") {
                constrain(mascotBody) {
                    width = Dimension.value(portraitSizeDp.dp)
                    height = Dimension.value(portraitSizeDp.dp)
                    centerHorizontallyTo(parent)
                    centerVerticallyTo(parent, bias = 0.54f)
                }
            }
            val squashSet = constraintSet("squash") {
                constrain(mascotBody) {
                    width = Dimension.value((portraitSizeDp * 1.15f).dp)
                    height = Dimension.value((portraitSizeDp * 0.84f).dp)
                    centerHorizontallyTo(parent)
                    centerVerticallyTo(parent, bias = 0.78f)
                }
            }
            val stretchSet = constraintSet("stretch") {
                constrain(mascotBody) {
                    width = Dimension.value((portraitSizeDp * 0.90f).dp)
                    height = Dimension.value((portraitSizeDp * 1.12f).dp)
                    centerHorizontallyTo(parent)
                    centerVerticallyTo(parent, bias = 0.22f)
                }
            }
            defaultTransition(idleSet, squashSet)
            transition(idleSet, squashSet, "to_squash") {}
            transition(idleSet, stretchSet, "to_stretch") {}
        }
    }

    fun launchSquashAndStretchBounce() {
        haptics.mascotSquish()
        if (motionPolicy.isReduced) {
            scope.launch {
                activeTransition = "to_squash"
                motionProgress.snapTo(0.25f)
                motionProgress.animateTo(0f, tween(150))
            }
            return
        }
        scope.launch {
            activeTransition = "to_squash"
            motionProgress.snapTo(0.15f)
            motionProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 85, easing = FastOutSlowInEasing)
            )
            motionProgress.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 70, easing = FastOutSlowInEasing)
            )
            activeTransition = "to_stretch"
            motionProgress.animateTo(
                targetValue = 0.95f,
                animationSpec = spring(
                    dampingRatio = 0.45f,
                    stiffness = Spring.StiffnessMedium
                )
            )
            motionProgress.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = 0.50f,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
            activeTransition = "to_squash"
        }
        scope.launch {
            particleProgress.snapTo(0f)
            particleProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing)
            )
        }
    }

    LaunchedEffect(burstTriggerCount) {
        if (burstTriggerCount > 0) {
            activeParticleEmoji = lastBurstEmoji
            launchSquashAndStretchBounce()
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(stageSizeDp.dp)
                .pointerInput(mascot.name) {
                    detectTapGestures {
                        activeParticleEmoji = "💕"
                        localBurstCount += 1
                        launchSquashAndStretchBounce()
                        onPetMascot(false)
                    }
                }
                .pointerInput(mascot.name) {
                    detectDragGestures(
                        onDragStart = {
                            isRubbing = true
                            dragDistanceAccum = 0f
                            activeTransition = "to_squash"
                            scope.launch {
                                motionProgress.animateTo(
                                    0.72f,
                                    animationSpec = tween(durationMillis = 90)
                                )
                            }
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            val stepDist = hypot(dragAmount.x, dragAmount.y)
                            dragDistanceAccum += stepDist
                            val wobble = ((dragDistanceAccum % 60f) / 60f)
                            val targetSquash = (0.45f + wobble * 0.50f).coerceIn(0.35f, 0.98f)
                            scope.launch {
                                activeTransition = "to_squash"
                                motionProgress.snapTo(targetSquash)
                            }
                            if (dragDistanceAccum >= 48f) {
                                dragDistanceAccum = 0f
                                activeParticleEmoji = "💖"
                                localBurstCount += 1
                                scope.launch {
                                    particleProgress.snapTo(0f)
                                    particleProgress.animateTo(1f, tween(800))
                                }
                                onPetMascot(true)
                            }
                        },
                        onDragEnd = {
                            isRubbing = false
                            scope.launch {
                                motionProgress.animateTo(0f, tween(70))
                                activeTransition = "to_stretch"
                                motionProgress.animateTo(
                                    0.80f,
                                    spring(dampingRatio = 0.46f, stiffness = Spring.StiffnessMedium)
                                )
                                motionProgress.animateTo(
                                    0f,
                                    spring(dampingRatio = 0.52f, stiffness = Spring.StiffnessMediumLow)
                                )
                                activeTransition = "to_squash"
                            }
                        },
                        onDragCancel = {
                            isRubbing = false
                            scope.launch {
                                motionProgress.animateTo(0f, spring())
                            }
                        }
                    )
                }
                .semantics {
                    role = Role.Button
                    contentDescription = "Pet ${mascot.name} with a tap or gentle rub. Friendship level ${bondState.bondLevel}."
                }
                .testTag("interactive_mascot_stage")
        ) {
            MotionLayout(
                motionScene = motionScene,
                transitionName = activeTransition,
                progress = motionProgress.value.coerceIn(0f, 1f),
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("interactive_mascot_motion")
            ) {
                Box(
                    modifier = Modifier
                        .layoutId("mascot_body")
                        .clip(RoundedCornerShape(22.dp))
                ) {
                    MascotPortraitView(
                        config = mascot,
                        mood = mood,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            if (!motionPolicy.isReduced && particleProgress.value > 0f && particleProgress.value < 0.99f) {
                val p = particleProgress.value
                val fade = (1f - p).coerceIn(0f, 1f)
                val sparkCount = (motionPolicy.maxParticles / 5).coerceIn(4, 12)
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width * 0.5f
                    val cy = size.height * 0.42f
                    val maxR = size.minDimension * 0.46f
                    for (i in 0 until sparkCount) {
                        val angle = -PI.toFloat() * 0.9f + i * (PI.toFloat() * 0.8f / (sparkCount - 1).coerceAtLeast(1))
                        val dist = maxR * (0.35f + p * 0.72f)
                        val sx = cx + cos(angle) * dist
                        val sy = cy + sin(angle) * dist - p * 18.dp.toPx()
                        val col = if (i % 2 == 0) Color(0xFFFFD54F) else Color(0xFFF472B6)
                        drawCircle(
                            color = col.copy(alpha = fade * 0.9f),
                            radius = (5.dp.toPx() * (1f - p * 0.4f)).coerceAtLeast(1.5f),
                            center = Offset(sx, sy)
                        )
                    }
                }
                Text(
                    text = activeParticleEmoji,
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier
                        .offset(x = (-34).dp, y = (-38 - p * 46).dp)
                        .alpha(fade)
                )
                Text(
                    text = "✨",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier
                        .offset(x = 36.dp, y = (-30 - p * 54).dp)
                        .alpha(fade)
                )
                Text(
                    text = activeParticleEmoji,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier
                        .offset(x = 4.dp, y = (-56 - p * 48).dp)
                        .alpha(fade)
                )
            }
        }

        if (showBondCounter) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = palette.sunSoft,
                modifier = Modifier
                    .widthIn(min = 190.dp, max = 280.dp)
                    .testTag("mascot_bond_counter")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Lv.${bondState.bondLevel} • ${bondState.bondTitle}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${bondState.xpIntoLevel}/${bondState.xpPerLevel} XP",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    LinearProgressIndicator(
                        progress = {
                            (bondState.xpIntoLevel.toFloat() / bondState.xpPerLevel.toFloat()).coerceIn(0f, 1f)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(50))
                    )
                    Text(
                        text = if (isRubbing) "Cozy rubs! +3 Bond XP 🥰" else "Tap bounce (+2 XP) or rub to pet (+3 XP) 💕",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
