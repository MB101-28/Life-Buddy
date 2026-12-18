package com.example.ui.motion

import android.os.Build
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntOffset
import com.example.performance.DevicePerformanceProfile
import com.example.performance.PerformanceRuntime

enum class MotionTier {
    REDUCED,
    ULTRA_LITE,
    LITE,
    AAA_FULL
}

@Immutable
data class MotionPolicy(
    val tier: MotionTier,
    val maxParticles: Int,
    val enableSecondaryGlows: Boolean,
    val enableParallaxWaves: Boolean,
    val enableInfiniteAmbient: Boolean,
    val systemAnimatorScale: Float
) {
    val isReduced: Boolean
        get() = tier == MotionTier.REDUCED

    val isUltraLite: Boolean
        get() = tier == MotionTier.ULTRA_LITE

    val shouldSkipHeavyEffects: Boolean
        get() = tier == MotionTier.REDUCED || tier == MotionTier.ULTRA_LITE

    val isFullAaa: Boolean
        get() = tier == MotionTier.AAA_FULL
}

fun computeMotionPolicy(
    reducedMotionEnabled: Boolean,
    performanceProfile: DevicePerformanceProfile,
    systemAnimatorScale: Float = 1f
): MotionPolicy {
    val safeScale = systemAnimatorScale.coerceAtLeast(0f)
    if (reducedMotionEnabled || safeScale <= 0f) {
        return MotionPolicy(
            tier = MotionTier.REDUCED,
            maxParticles = 0,
            enableSecondaryGlows = false,
            enableParallaxWaves = false,
            enableInfiniteAmbient = false,
            systemAnimatorScale = safeScale
        )
    }
    if (performanceProfile.isUltraLite) {
        return MotionPolicy(
            tier = MotionTier.ULTRA_LITE,
            maxParticles = 0,
            enableSecondaryGlows = false,
            enableParallaxWaves = false,
            enableInfiniteAmbient = false,
            systemAnimatorScale = safeScale
        )
    }
    if (performanceProfile.isLowRam) {
        return MotionPolicy(
            tier = MotionTier.LITE,
            maxParticles = 18,
            enableSecondaryGlows = false,
            enableParallaxWaves = true,
            enableInfiniteAmbient = true,
            systemAnimatorScale = safeScale
        )
    }
    return MotionPolicy(
        tier = MotionTier.AAA_FULL,
        maxParticles = 60,
        enableSecondaryGlows = true,
        enableParallaxWaves = true,
        enableInfiniteAmbient = true,
        systemAnimatorScale = safeScale
    )
}

object MotionSprings {
    val CharacterBounce: SpringSpec<Float> = spring(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMediumLow
    )

    val PlayfulPop: SpringSpec<Float> = spring(
        dampingRatio = 0.52f,
        stiffness = Spring.StiffnessMedium
    )

    val UiNavFloat: SpringSpec<Float> = spring(
        dampingRatio = Spring.DampingRatioLowBouncy,
        stiffness = Spring.StiffnessMediumLow
    )

    val UiNavIntOffset: SpringSpec<IntOffset> = spring(
        dampingRatio = Spring.DampingRatioLowBouncy,
        stiffness = Spring.StiffnessMedium
    )

    val GentleSettle: SpringSpec<Float> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessLow
    )

    val ReducedFade: TweenSpec<Float> = tween(durationMillis = 150)
}

val LocalMotionPolicy = staticCompositionLocalOf {
    computeMotionPolicy(
        reducedMotionEnabled = false,
        performanceProfile = PerformanceRuntime.currentProfile,
        systemAnimatorScale = 1f
    )
}

@Composable
fun rememberMotionPolicy(reducedMotionEnabled: Boolean): MotionPolicy {
    val context = LocalContext.current
    val animatorScale = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
        }.getOrDefault(1f)
    }
    val profile by PerformanceRuntime.profileFlow.collectAsState()
    return remember(reducedMotionEnabled, profile.tier, animatorScale) {
        computeMotionPolicy(
            reducedMotionEnabled = reducedMotionEnabled,
            performanceProfile = profile,
            systemAnimatorScale = animatorScale
        )
    }
}

class HapticChoreographer(
    private val haptic: HapticFeedback,
    private val view: View,
    private val reduced: Boolean
) {
    fun tick() {
        runCatching {
            if (!reduced) {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            } else {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
        }
    }

    fun confirm() {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
            } else {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        }
    }

    fun mascotSquish() {
        runCatching {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    fun celebrate() {
        runCatching {
            if (reduced) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
            } else {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        }
    }
}

@Composable
fun rememberHapticChoreographer(): HapticChoreographer {
    val haptic = LocalHapticFeedback.current
    val view = LocalView.current
    val policy = LocalMotionPolicy.current
    return remember(haptic, view, policy.isReduced) {
        HapticChoreographer(
            haptic = haptic,
            view = view,
            reduced = policy.isReduced
        )
    }
}
