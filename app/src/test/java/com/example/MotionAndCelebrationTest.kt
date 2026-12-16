package com.example

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.model.CozyRoomState
import com.example.model.MascotBondState
import com.example.model.MascotConfig
import com.example.model.MascotMood
import com.example.model.SystemHealthSnapshot
import com.example.model.UserProfile
import com.example.performance.computeDevicePerformanceProfile
import com.example.ui.ChildSettingsScreen
import com.example.ui.CozyRoomDecoratorSection
import com.example.ui.InteractiveMascot
import com.example.ui.SimpleLaunchSplash
import com.example.ui.motion.CelebrationEventBus
import com.example.ui.motion.CelebrationOverlayStage
import com.example.ui.motion.CelebrationStyle
import com.example.ui.motion.LocalMotionPolicy
import com.example.ui.motion.MotionTier
import com.example.ui.motion.computeMotionPolicy
import com.example.ui.theme.LifeBuddyTheme
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MotionAndCelebrationTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `computeMotionPolicy adapts particles and ambient loops by RAM tier and reduced motion`() {
        val liteProfile = computeDevicePerformanceProfile(isSystemLowRam = true, totalRamBytes = 1024L * 1024L * 1024L)
        val stdProfile = computeDevicePerformanceProfile(isSystemLowRam = false, totalRamBytes = 4L * 1024L * 1024L * 1024L)

        val fullPolicy = computeMotionPolicy(reducedMotionEnabled = false, performanceProfile = stdProfile, systemAnimatorScale = 1f)
        assertEquals(MotionTier.AAA_FULL, fullPolicy.tier)
        assertEquals(60, fullPolicy.maxParticles)
        assertTrue(fullPolicy.enableSecondaryGlows)
        assertTrue(fullPolicy.enableParallaxWaves)
        assertTrue(fullPolicy.enableInfiniteAmbient)

        val litePolicy = computeMotionPolicy(reducedMotionEnabled = false, performanceProfile = liteProfile, systemAnimatorScale = 1f)
        assertEquals(MotionTier.LITE, litePolicy.tier)
        assertEquals(18, litePolicy.maxParticles)
        assertFalse(litePolicy.enableSecondaryGlows)
        assertTrue(litePolicy.enableParallaxWaves)

        val reducedByUser = computeMotionPolicy(reducedMotionEnabled = true, performanceProfile = stdProfile, systemAnimatorScale = 1f)
        assertEquals(MotionTier.REDUCED, reducedByUser.tier)
        assertEquals(0, reducedByUser.maxParticles)
        assertFalse(reducedByUser.enableInfiniteAmbient)

        val reducedByOs = computeMotionPolicy(reducedMotionEnabled = false, performanceProfile = stdProfile, systemAnimatorScale = 0f)
        assertEquals(MotionTier.REDUCED, reducedByOs.tier)
        assertEquals(0, reducedByOs.maxParticles)
    }

    @Test
    fun `CelebrationEventBus delivers emitted milestone event to collectors`() = runBlocking {
        withTimeout(2_000L) {
            var collectedBadge: String? = null
            val job = launch(start = CoroutineStart.UNDISPATCHED) {
                val evt = CelebrationEventBus.events.first()
                collectedBadge = evt.badgeText
            }
            val emitted = CelebrationEventBus.emit(CelebrationStyle.FIREWORK_MILESTONE, "🎆 Routine Complete!")
            job.join()
            assertEquals("🎆 Routine Complete!", emitted.badgeText)
            assertEquals("🎆 Routine Complete!", collectedBadge)
        }
    }

    @Test
    fun `ChildSettingsScreen displays Reduced Motion toggle even when themes are parent locked`() {
        var toggledValue: Boolean? = null
        val lockedProfile = UserProfile(childName = "Leo", allowChildThemeChange = false)
        val health = SystemHealthSnapshot(
            notificationsGranted = true,
            exactAlarmAllowed = true,
            batteryOptimizationIgnored = true,
            activeSchedulesCount = 2,
            nextAlarmLabel = null,
            nextAlarmTimeMillis = null,
            lastNotificationMillis = null,
            lastBootRecoveryMillis = null,
            lastRecoveryReason = null
        )

        composeRule.setContent {
            LifeBuddyTheme {
                ChildSettingsScreen(
                    profile = lockedProfile,
                    isGuestMode = false,
                    systemHealth = health,
                    reducedMotionEnabled = false,
                    onToggleReducedMotion = { toggledValue = it },
                    onUpdateProfile = {},
                    onGoogleSyncSuccess = {},
                    onOpenBedtime = {},
                    onOpenGuardianMode = {},
                    onRefreshHealth = {}
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_reduced_motion_toggle").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("settings_reduced_motion_toggle").performClick()
        composeRule.waitForIdle()
        assertEquals(true, toggledValue)
    }

    @Test
    fun `CelebrationOverlayStage shows badge pill on event under reduced motion`() {
        val stdProfile = computeDevicePerformanceProfile(isSystemLowRam = false, totalRamBytes = 4L * 1024L * 1024L * 1024L)
        val reducedPolicy = computeMotionPolicy(reducedMotionEnabled = true, performanceProfile = stdProfile)

        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            CompositionLocalProvider(LocalMotionPolicy provides reducedPolicy) {
                LifeBuddyTheme {
                    Box(modifier = Modifier.fillMaxSize()) {
                        CelebrationOverlayStage(modifier = Modifier.fillMaxSize())
                    }
                }
            }
        }

        composeRule.mainClock.advanceTimeByFrame()
        CelebrationEventBus.emit(CelebrationStyle.WATER_SPLASH, "💧 Water Hero! +5⭐")
        composeRule.mainClock.advanceTimeBy(250L)
        composeRule.onNodeWithText("💧 Water Hero! +5⭐").assertIsDisplayed()
    }

    @Test
    fun `SimpleLaunchSplash renders and supports tap-to-skip under Reduced Motion`() {
        val stdProfile = computeDevicePerformanceProfile(isSystemLowRam = false, totalRamBytes = 4L * 1024L * 1024L * 1024L)
        val reducedPolicy = computeMotionPolicy(reducedMotionEnabled = true, performanceProfile = stdProfile)
        var splashFinished = false

        composeRule.setContent {
            CompositionLocalProvider(LocalMotionPolicy provides reducedPolicy) {
                LifeBuddyTheme {
                    SimpleLaunchSplash(onFinished = { splashFinished = true })
                }
            }
        }
        composeRule.onNodeWithTag("launch_splash_screen").assertIsDisplayed().performClick()
        assertTrue(splashFinished)
    }

    @Test
    fun `InteractiveMascot handles tap bounce cleanly under Reduced Motion`() {
        val stdProfile = computeDevicePerformanceProfile(isSystemLowRam = false, totalRamBytes = 4L * 1024L * 1024L * 1024L)
        val reducedPolicy = computeMotionPolicy(reducedMotionEnabled = true, performanceProfile = stdProfile)
        var petCount = 0

        composeRule.setContent {
            CompositionLocalProvider(LocalMotionPolicy provides reducedPolicy) {
                LifeBuddyTheme {
                    InteractiveMascot(
                        mascot = MascotConfig(),
                        mood = MascotMood.THRIVING,
                        bondState = MascotBondState(bondXp = 25),
                        onPetMascot = { petCount++ }
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("interactive_mascot_stage").assertIsDisplayed().performClick()
        assertEquals(1, petCount)
    }

    @Test
    fun `CozyRoomDecoratorSection renders cleanly with AAA_FULL policy`() {
        val stdProfile = computeDevicePerformanceProfile(isSystemLowRam = false, totalRamBytes = 4L * 1024L * 1024L * 1024L)
        val fullPolicy = computeMotionPolicy(reducedMotionEnabled = false, performanceProfile = stdProfile)

        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            CompositionLocalProvider(LocalMotionPolicy provides fullPolicy) {
                LifeBuddyTheme {
                    CozyRoomDecoratorSection(
                        mascot = MascotConfig(),
                        mood = MascotMood.CHEERFUL,
                        bondState = MascotBondState(),
                        starBalance = 40,
                        roomState = CozyRoomState(viewMode = com.example.model.RoomViewMode.VIEW_2D),
                        catalogItems = com.example.model.offlineStarterRoomCatalog,
                        isOnline = true,
                        isSyncingCatalog = false,
                        onPetMascot = {},
                        onBuyOrPlaceFurniture = {},
                        onMoveFurniture = { _, _, _ -> },
                        onBringFurnitureFront = {},
                        onFlipFurniture = {},
                        onStowFurniture = {},
                        onChangeWallpaper = {},
                        onTidyRoom = {},
                        onSyncCatalog = {}
                    )
                }
            }
        }
        composeRule.mainClock.advanceTimeBy(100L)
        composeRule.onNodeWithTag("cozy_room_stage_card").assertIsDisplayed()
    }
}
