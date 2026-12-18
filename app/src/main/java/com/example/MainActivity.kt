package com.example

import android.app.Activity
import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager
import com.example.compat.AndroidCompat
import com.example.performance.PerformanceRuntime
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import com.example.ui.theme.LucideIcons
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.background.AlarmScheduler
import com.example.data.LifeBuddyRepository
import com.example.data.LocalPreferencesStore
import com.example.data.NetworkMonitor
import com.example.data.PhotoPrivacyManager
import com.example.data.configureAppCheck
import com.example.guard.AppGuardManager
import com.example.guard.AppGuardOverlayController
import com.example.model.DailyHabitLog
import com.example.model.HabitLockdownConfig
import com.example.model.HealthQuickAction
import com.example.model.MascotMood
import com.example.model.ScheduleItem
import com.example.model.ScheduleType
import com.example.model.TamperEventType
import com.example.model.computeWeeklyWellnessReport
import com.example.model.evaluateSleepLockSecure
import com.example.model.formatClockTime
import com.example.model.isValidEmailFormat
import com.example.ui.AlarmRingScreen
import com.example.ui.AuthScreen
import com.example.ui.BedtimeScreen
import com.example.ui.BuddyLoadingKind
import com.example.ui.BuddyLoadingVisual
import com.example.ui.ChildSettingsScreen
import com.example.ui.FamilyKidSwitcherDialog
import com.example.ui.GuardianDashboardScreen
import com.example.ui.GuardianPinDialog
import com.example.ui.HabitLockdownScreen
import com.example.ui.HomeDashboardScreen
import com.example.ui.HydrationHubScreen
import com.example.ui.ProgressAndBuddyScreen
import com.example.ui.RoutinesAndMovementScreen
import com.example.ui.ScreenTimeResetScreen
import com.example.ui.SimpleLaunchSplash
import com.example.ui.motion.CelebrationOverlayStage
import com.example.ui.motion.LocalMotionPolicy
import com.example.ui.motion.MotionSprings
import com.example.ui.motion.rememberHapticChoreographer
import com.example.ui.motion.rememberMotionPolicy
import com.example.ui.SleepLockScreen
import com.example.ui.TreeBuddyPasscodeDialog
import com.example.ui.WaterCheckInScreen
import com.example.ui.WidgetStudioScreen
import com.example.ui.theme.LifeBuddyTheme
import com.example.viewmodel.ActivityVideoVerificationState
import com.example.viewmodel.BuddyAiViewModel
import com.example.viewmodel.LifeBuddyViewModel
import com.example.viewmodel.UiState
import com.example.viewmodel.WaterVideoVerificationState
import com.example.viewmodel.attemptAutoSignIn
import com.example.viewmodel.signOut
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private enum class MainTab(val label: String, val icon: ImageVector) {
    TODAY("Today", LucideIcons.Home),
    HABITS("Habits", LucideIcons.CheckSquare),
    STUDIO("Studio", LucideIcons.Sparkles),
    SETTINGS("Settings", LucideIcons.Settings)
}

private sealed interface FullScreenOverlay {
    data object None : FullScreenOverlay
    data object WaterCheckIn : FullScreenOverlay
    data object ScreenTimeReset : FullScreenOverlay
    data class AlarmRing(val scheduleId: String) : FullScreenOverlay
    data object Bedtime : FullScreenOverlay
    data object Guardian : FullScreenOverlay
    data object WidgetStudio : FullScreenOverlay
}

class MainActivity : ComponentActivity() {

    private var deepLinkRoute by mutableStateOf<String?>(null)
    private var deepLinkScheduleId by mutableStateOf<String?>(null)
    private var isWindowFocused by mutableStateOf(false)

    @Volatile
    private var isLockActiveNow: Boolean = false

    @Volatile
    private var activeLockRoute: String = "sleep_lock"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        consumeIntentExtras(intent)

        setContent {
            LifeBuddyRootApp(
                deepLinkRoute = deepLinkRoute,
                deepLinkScheduleId = deepLinkScheduleId,
                isWindowFocused = isWindowFocused,
                onSyncLockContainmentState = { locked, route ->
                    isLockActiveNow = locked
                    activeLockRoute = route
                },
                onSyncLockTaskPinning = { shouldPin -> syncLockTaskPinning(shouldPin) },
                onDeepLinkConsumed = {
                    deepLinkRoute = null
                    deepLinkScheduleId = null
                }
            )
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        triggerInstantDepartureContainment()
    }

    private fun triggerInstantDepartureContainment() {
        val snap = AppGuardManager.getCachedSnapshotFast(maxAgeMs = 60_000L)
        val locked = isLockActiveNow || (snap?.isAnyLockActive == true)
        if (!locked || AppGuardManager.isExternalLaunchGraceActive()) return
        AppGuardManager.recordLockEscapeAttempt()
        AppGuardManager.setOwnAppForegroundState(
            ownPackageName = applicationContext.packageName,
            resumed = false,
            focused = false
        )
        val route = snap?.let { if (it.isSleepLocked) "sleep_lock" else "habit_lockdown" } ?: activeLockRoute
        AppGuardManager.showLockOverlayImmediatelyFromApp(applicationContext)
        AppGuardManager.syncServiceState(applicationContext, shouldRun = true)
        AppGuardManager.bringLockScreenToFront(applicationContext, route = route)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        isWindowFocused = hasFocus
        AppGuardManager.setOwnAppForegroundState(
            ownPackageName = applicationContext.packageName,
            resumed = lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED),
            focused = hasFocus
        )
        if (hasFocus) {
            AppGuardOverlayController.dismissOnlyIfOwnAppFocused(applicationContext)
        } else {
            triggerInstantDepartureContainment()
        }
    }

    override fun onStop() {
        super.onStop()
        triggerInstantDepartureContainment()
    }

    private fun syncLockTaskPinning(shouldPin: Boolean): Boolean {
        val am = getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return false
        val isPinned = AndroidCompat.isLockTaskPinned(am)
        if (shouldPin && !isPinned) {
            runCatching { startLockTask() }
        } else if (!shouldPin && isPinned) {
            runCatching { stopLockTask() }
        }
        return AndroidCompat.isLockTaskPinned(am)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeIntentExtras(intent)
    }

    private fun consumeIntentExtras(intent: Intent?) {
        val route = intent?.getStringExtra(EXTRA_NAV_ROUTE)
        val schedId = intent?.getStringExtra(EXTRA_SCHEDULE_ID)
        if (!route.isNullOrBlank()) {
            deepLinkRoute = route
            deepLinkScheduleId = schedId
            if (route == "alarm_ring" || route == "sleep_lock") {
                enableLockScreenAlarmVisibility()
            }
        }
    }

    private fun enableLockScreenAlarmVisibility() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
    }

    companion object {
        const val EXTRA_NAV_ROUTE = "extra_nav_route"
        const val EXTRA_SCHEDULE_ID = "extra_schedule_id"
    }
}

@Composable
private fun LifeBuddyRootApp(
    deepLinkRoute: String?,
    deepLinkScheduleId: String?,
    isWindowFocused: Boolean,
    onSyncLockContainmentState: (Boolean, String) -> Unit,
    onSyncLockTaskPinning: (Boolean) -> Boolean,
    onDeepLinkConsumed: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val localStore = remember(context) { LocalPreferencesStore(context.applicationContext) }
    val networkMonitor = remember(context) { NetworkMonitor(context.applicationContext) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    val isGuestMode by localStore.isGuestModeFlow.collectAsStateWithLifecycle(initialValue = false)
    val reducedMotionPref by localStore.reducedMotionFlow.collectAsStateWithLifecycle(initialValue = false)
    val savedLiteOverride by localStore.liteModeOverrideFlow.collectAsStateWithLifecycle(
        initialValue = com.example.performance.LiteModeOverride.AUTO
    )
    LaunchedEffect(savedLiteOverride) {
        PerformanceRuntime.applyLiteModeOverride(savedLiteOverride)
    }
    val motionPolicy = rememberMotionPolicy(reducedMotionPref)
    val isOnline by networkMonitor.isOnlineFlow.collectAsStateWithLifecycle(initialValue = networkMonitor.isOnlineNow())
    var checkedAutoSignIn by remember { mutableStateOf(false) }
    var showLaunchSplash by remember { mutableStateOf(true) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        val savedGuest = localStore.isGuestModeFlow.first()
        if (Firebase.auth.currentUser == null && !savedGuest) {
            if (!networkMonitor.isOnlineNow()) {
                localStore.ensureGuestSeeded()
                localStore.setGuestMode(true)
                checkedAutoSignIn = true
            } else {
                attemptAutoSignIn(
                    context = context,
                    credentialManager = credentialManager,
                    onAuthSuccess = {
                        currentUser = Firebase.auth.currentUser
                        checkedAutoSignIn = true
                    },
                    onUnauthenticated = { checkedAutoSignIn = true },
                    scope = scope
                )
            }
        } else {
            checkedAutoSignIn = true
        }
    }

    CompositionLocalProvider(LocalMotionPolicy provides motionPolicy) {
        Crossfade(
            targetState = showLaunchSplash,
            animationSpec = tween(durationMillis = if (motionPolicy.shouldSkipHeavyEffects) 120 else 340),
            label = "launchSplashTransition"
        ) { showingSplash ->
            if (showingSplash) {
                LifeBuddyTheme {
                    SimpleLaunchSplash(onFinished = { showLaunchSplash = false })
                }
            } else {
            val user = currentUser
            if (user == null && !isGuestMode) {
                LifeBuddyTheme {
                    if (!checkedAutoSignIn) {
                        Box(
                            modifier = Modifier.fillMaxSize().padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            BuddyLoadingVisual(
                                kind = BuddyLoadingKind.HEALTH_SYNC,
                                label = "Waking up LifeBuddy... ✨",
                                compact = true,
                                modifier = Modifier.widthIn(max = 340.dp)
                            )
                        }
                    } else {
                        val savedHabitCfg by localStore.habitLockdownConfigFlow.collectAsStateWithLifecycle(
                            initialValue = HabitLockdownConfig()
                        )
                        AuthScreen(
                            onAuthSuccess = {
                                scope.launch {
                                    localStore.setGuestMode(false)
                                    currentUser = Firebase.auth.currentUser
                                }
                            },
                            onContinueAsGuest = {
                                scope.launch {
                                    localStore.ensureGuestSeeded()
                                    localStore.setGuestMode(true)
                                }
                            },
                            initialParentEmail = savedHabitCfg.guardianEmail.trim(),
                            onSaveParentEmail = { newEmail ->
                                val cleanEmail = newEmail.trim()
                                if (isValidEmailFormat(cleanEmail)) {
                                    scope.launch {
                                        val curCfg = localStore.getHabitLockdownConfig()
                                        localStore.saveHabitLockdownConfig(curCfg.copy(guardianEmail = cleanEmail))
                                        val curPass = localStore.getRotatingPasscodeState()
                                        localStore.saveRotatingPasscodeState(
                                            curPass.copy(
                                                recipientEmail = cleanEmail,
                                                lastEmailSentTo = cleanEmail
                                            )
                                        )
                                        AppGuardManager.invalidateCachedSnapshot()
                                    }
                                }
                            },
                            onCompleteOnboarding = { childName, avatarEmoji, ageGroup, parentEmail ->
                                scope.launch {
                                    localStore.applyOnboardingSetup(
                                        childName = childName,
                                        avatarEmoji = avatarEmoji,
                                        ageGroup = ageGroup,
                                        parentEmail = parentEmail
                                    )
                                    val appContext = context.applicationContext
                                    val scheduler = AlarmScheduler(appContext)
                                    scheduler.rescheduleAll(localStore.getCachedSchedules())
                                    scheduler.rescheduleSleepLock(localStore.getSleepLockConfig())
                                }
                            },
                            onSendTestEmail = { email, childName, onStatus ->
                                scope.launch {
                                    val res = com.example.email.GuardianEmailSender.sendDiagnosticTestEmail(
                                        context = context,
                                        recipientEmail = email,
                                        childName = childName
                                    )
                                    when (res) {
                                        is com.example.email.EmailSendResult.Sent ->
                                            onStatus(true, "Test email delivered via ${res.viaChannel}!")
                                        is com.example.email.EmailSendResult.NeedsConsent ->
                                            onStatus(false, res.message)
                                        is com.example.email.EmailSendResult.Failed ->
                                            onStatus(false, res.message)
                                    }
                                }
                            },
                            isOnline = isOnline
                        )
                    }
                }
            } else {
                val effectiveUid = user?.uid ?: LocalPreferencesStore.GUEST_UID
                val effectiveGuest = user == null
                key(effectiveUid) {
                    AuthenticatedLifeBuddyShell(
                        uid = effectiveUid,
                        displayName = user?.displayName ?: "Buddy",
                        signedInEmail = user?.email,
                        isGuestMode = effectiveGuest,
                        deepLinkRoute = deepLinkRoute,
                        deepLinkScheduleId = deepLinkScheduleId,
                        isWindowFocused = isWindowFocused,
                        onSyncLockContainmentState = onSyncLockContainmentState,
                        onSyncLockTaskPinning = onSyncLockTaskPinning,
                        onDeepLinkConsumed = onDeepLinkConsumed,
                        onDisableGuestMode = {
                            scope.launch { localStore.setGuestMode(false) }
                        },
                        onSignOutClick = {
                            if (user == null) {
                                scope.launch { localStore.setGuestMode(false) }
                            } else {
                                signOut(credentialManager = credentialManager, scope = scope) {
                                    currentUser = null
                                }
                            }
                        }
                    )
                }
            }
        }
        }
    }
}

@Composable
private fun AuthenticatedLifeBuddyShell(
    uid: String,
    displayName: String?,
    signedInEmail: String? = null,
    isGuestMode: Boolean,
    deepLinkRoute: String?,
    deepLinkScheduleId: String?,
    isWindowFocused: Boolean,
    onSyncLockContainmentState: (Boolean, String) -> Unit,
    onSyncLockTaskPinning: (Boolean) -> Boolean,
    onDeepLinkConsumed: () -> Unit,
    onDisableGuestMode: () -> Unit,
    onSignOutClick: () -> Unit
) {
    val context = LocalContext.current
    val appContext = context.applicationContext

    val lifeBuddyVm: LifeBuddyViewModel = viewModel(
        key = "lb_$uid",
        factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return LifeBuddyViewModel(
                    repository = LifeBuddyRepository(appContext),
                    localStore = LocalPreferencesStore(appContext),
                    alarmScheduler = AlarmScheduler(appContext),
                    photoManager = PhotoPrivacyManager(appContext),
                    appContext = appContext,
                    currentUserId = uid,
                    displayName = displayName,
                    isGuestMode = isGuestMode,
                    signedInEmail = signedInEmail
                ) as T
            }
        }
    )
    val buddyAiVm: BuddyAiViewModel = viewModel(key = "ai_$uid")

    val profileState by lifeBuddyVm.profileState.collectAsStateWithLifecycle()
    val schedulesState by lifeBuddyVm.schedulesState.collectAsStateWithLifecycle()
    val routinesState by lifeBuddyVm.routinesState.collectAsStateWithLifecycle()
    val habitLogsState by lifeBuddyVm.habitLogsState.collectAsStateWithLifecycle()
    val achievementsState by lifeBuddyVm.achievementsState.collectAsStateWithLifecycle()
    val previewProfile by lifeBuddyVm.previewProfile.collectAsStateWithLifecycle()
    val localPhotos by lifeBuddyVm.localPhotos.collectAsStateWithLifecycle()
    val systemHealth by lifeBuddyVm.systemHealth.collectAsStateWithLifecycle()
    val statusBanner by lifeBuddyVm.statusBanner.collectAsStateWithLifecycle()
    val activeRingingId by lifeBuddyVm.activeRingingScheduleId.collectAsStateWithLifecycle()
    val treeBuddyPending by lifeBuddyVm.treeBuddyPending.collectAsStateWithLifecycle()
    val activeWaterPasscode by lifeBuddyVm.activeWaterPasscode.collectAsStateWithLifecycle()
    val screenTimeState by lifeBuddyVm.screenTimeState.collectAsStateWithLifecycle()
    val mascotConfig by lifeBuddyVm.mascotConfig.collectAsStateWithLifecycle()
    val sleepLockConfig by lifeBuddyVm.sleepLockConfig.collectAsStateWithLifecycle()
    val sleepLockAnchor by lifeBuddyVm.sleepLockAnchor.collectAsStateWithLifecycle()
    val sleepAudioState by lifeBuddyVm.sleepAudioState.collectAsStateWithLifecycle()
    val starRewardsState by lifeBuddyVm.starRewardsState.collectAsStateWithLifecycle()
    val tamperEvents by lifeBuddyVm.tamperEvents.collectAsStateWithLifecycle()
    val widgetStyleConfig by lifeBuddyVm.widgetStyleConfig.collectAsStateWithLifecycle()
    val isOnline by lifeBuddyVm.isOnline.collectAsStateWithLifecycle()
    val connectivityStatus by lifeBuddyVm.connectivityStatus.collectAsStateWithLifecycle()
    val habitIntegrityState by lifeBuddyVm.habitIntegrityState.collectAsStateWithLifecycle()
    val familyRegistry by lifeBuddyVm.familyRegistry.collectAsStateWithLifecycle()
    val familyLeaderboard by lifeBuddyVm.familyLeaderboard.collectAsStateWithLifecycle()
    val streakState by lifeBuddyVm.streakState.collectAsStateWithLifecycle()
    val mascotInventory by lifeBuddyVm.mascotInventory.collectAsStateWithLifecycle()
    val mascotBondState by lifeBuddyVm.mascotBondState.collectAsStateWithLifecycle()
    val cozyRoomState by lifeBuddyVm.cozyRoomState.collectAsStateWithLifecycle()
    val roomCatalogItems by lifeBuddyVm.roomCatalogItems.collectAsStateWithLifecycle()
    val isRoomCatalogSyncing by lifeBuddyVm.isRoomCatalogSyncing.collectAsStateWithLifecycle()
    val storybooks by lifeBuddyVm.storybooks.collectAsStateWithLifecycle()
    val voiceCheerEnabled by lifeBuddyVm.voiceCheerEnabled.collectAsStateWithLifecycle()
    val voicePrefs by lifeBuddyVm.voicePrefs.collectAsStateWithLifecycle()
    val dailyHealthAssessment by lifeBuddyVm.dailyHealthAssessment.collectAsStateWithLifecycle()
    val dailyQuests by lifeBuddyVm.dailyQuests.collectAsStateWithLifecycle()
    val morningSummary by lifeBuddyVm.morningSummary.collectAsStateWithLifecycle()
    val dreamEntries by lifeBuddyVm.dreamEntries.collectAsStateWithLifecycle()
    val habitLockdownConfig by lifeBuddyVm.habitLockdownConfig.collectAsStateWithLifecycle()
    val habitLockdownState by lifeBuddyVm.habitLockdownState.collectAsStateWithLifecycle()
    val pendingEmailConsentIntent by lifeBuddyVm.pendingEmailConsentIntent.collectAsStateWithLifecycle()
    val hydrationStreakState by lifeBuddyVm.hydrationStreakState.collectAsStateWithLifecycle()
    val rotatingPasscodeState by lifeBuddyVm.rotatingPasscodeState.collectAsStateWithLifecycle()
    val appGuardConfig by lifeBuddyVm.appGuardConfig.collectAsStateWithLifecycle()
    val appGuardPermissions by lifeBuddyVm.appGuardPermissions.collectAsStateWithLifecycle()
    val parentVaultRecord by lifeBuddyVm.parentVaultRecord.collectAsStateWithLifecycle()
    val reducedMotionEnabled by lifeBuddyVm.reducedMotionEnabled.collectAsStateWithLifecycle()
    val liteModeOverride by lifeBuddyVm.liteModeOverride.collectAsStateWithLifecycle()
    val lastBackupExportMillis by lifeBuddyVm.lastBackupExportMillis.collectAsStateWithLifecycle()
    val motionPolicy = LocalMotionPolicy.current
    val haptics = rememberHapticChoreographer()

    val chatMessages by buddyAiVm.messages.collectAsStateWithLifecycle()
    val isChatSending by buddyAiVm.isSending.collectAsStateWithLifecycle()
    val chatError by buddyAiVm.chatError.collectAsStateWithLifecycle()
    val tipState by buddyAiVm.tipState.collectAsStateWithLifecycle()
    val waterVerificationState by buddyAiVm.waterVerificationState.collectAsStateWithLifecycle()
    val activityVerificationState by buddyAiVm.activityVerificationState.collectAsStateWithLifecycle()
    val mascotUpdateState by buddyAiVm.mascotUpdateState.collectAsStateWithLifecycle()
    val mascotImageGenState by buddyAiVm.mascotImageGenState.collectAsStateWithLifecycle()
    val liveVoiceState by buddyAiVm.liveVoiceState.collectAsStateWithLifecycle()
    val muscleCoachState by buddyAiVm.muscleCoachState.collectAsStateWithLifecycle()
    val storybookGenState by buddyAiVm.storybookGenState.collectAsStateWithLifecycle()
    val audioTranscribeState by buddyAiVm.audioTranscribeState.collectAsStateWithLifecycle()
    val artworkStudioState by buddyAiVm.artworkStudioState.collectAsStateWithLifecycle()
    val docHelperState by buddyAiVm.docHelperState.collectAsStateWithLifecycle()
    val aiSculptState by buddyAiVm.aiSculptState.collectAsStateWithLifecycle()
    val activeAi3dProp by buddyAiVm.activeAi3dProp.collectAsStateWithLifecycle()
    val selected3dFinish by buddyAiVm.selected3dFinish.collectAsStateWithLifecycle()

    LaunchedEffect(voicePrefs.selectedPersona) {
        buddyAiVm.setSelectedVoicePersona(voicePrefs.selectedPersona)
    }

    val gmailConsentLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        lifeBuddyVm.handleGmailConsentCompleted(result.resultCode == Activity.RESULT_OK)
    }

    LaunchedEffect(pendingEmailConsentIntent) {
        val pending = pendingEmailConsentIntent
        if (pending != null) {
            lifeBuddyVm.consumePendingEmailConsentIntent()
            runCatching {
                gmailConsentLauncher.launch(IntentSenderRequest.Builder(pending.intentSender).build())
            }.onFailure {
                lifeBuddyVm.handleGmailConsentCompleted(false)
            }
        }
    }

    val activeProfile = previewProfile
        ?: (profileState as? UiState.Success)?.data
        ?: LocalPreferencesStore.defaultProfile(uid, displayName ?: "Buddy")

    val schedules = (schedulesState as? UiState.Success)?.data ?: emptyList()
    val routines = (routinesState as? UiState.Success)?.data ?: emptyList()
    val habitLogs = (habitLogsState as? UiState.Success)?.data ?: emptyList()
    val achievements = (achievementsState as? UiState.Success)?.data ?: emptyList()

    var selectedTab by remember { mutableStateOf(MainTab.TODAY) }
    var habitsSubTab by remember { mutableIntStateOf(0) }
    var progressSubTab by remember { mutableIntStateOf(1) }
    var activeOverlay by remember { mutableStateOf<FullScreenOverlay>(FullScreenOverlay.None) }
    var showGuardianPinDialog by remember { mutableStateOf(false) }
    var showTreeBuddyPasscodeDialog by remember { mutableStateOf(false) }
    var showKidSwitcherDialog by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            lifeBuddyVm.clearStatusBanner()
        }
    }

    var sleepLockNowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var sleepLockElapsedMs by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    val isAutoTimeEnabled = remember(sleepLockNowMillis) {
        AlarmScheduler.isDeviceAutoTimeEnabled(appContext)
    }
    val sleepLockEval = remember(sleepLockConfig, sleepLockAnchor, sleepLockNowMillis, sleepLockElapsedMs, isAutoTimeEnabled) {
        evaluateSleepLockSecure(
            config = sleepLockConfig,
            anchor = sleepLockAnchor,
            nowWallMillis = sleepLockNowMillis,
            nowElapsedMs = sleepLockElapsedMs,
            isAutoTimeEnabled = isAutoTimeEnabled
        )
    }
    val sleepLockStatus = sleepLockEval.status

    LaunchedEffect(sleepLockEval.updatedAnchor) {
        lifeBuddyVm.syncSleepLockAnchorIfNeeded(sleepLockAnchor, sleepLockEval.updatedAnchor)
    }

    LaunchedEffect(waterVerificationState) {
        val st = waterVerificationState
        if (st is WaterVideoVerificationState.DuplicateClip) {
            lifeBuddyVm.recordTamperAlert(TamperEventType.DUPLICATE_VIDEO, st.message)
        }
    }

    LaunchedEffect(activityVerificationState) {
        val st = activityVerificationState
        if (st is ActivityVideoVerificationState.DuplicateClip) {
            lifeBuddyVm.recordTamperAlert(TamperEventType.DUPLICATE_VIDEO, st.message)
        }
    }

    LaunchedEffect(deepLinkRoute, deepLinkScheduleId) {
        when (deepLinkRoute) {
            "home" -> {
                selectedTab = MainTab.TODAY
                activeOverlay = FullScreenOverlay.None
                onDeepLinkConsumed()
            }
            "water_checkin" -> {
                activeOverlay = FullScreenOverlay.WaterCheckIn
                onDeepLinkConsumed()
            }
            "alarm_ring" -> {
                val sid = deepLinkScheduleId ?: schedules.firstOrNull { it.resolvedType() == ScheduleType.ALARM }?.id ?: "alarm_morning"
                activeOverlay = FullScreenOverlay.AlarmRing(sid)
                onDeepLinkConsumed()
            }
            "bedtime" -> {
                activeOverlay = FullScreenOverlay.Bedtime
                onDeepLinkConsumed()
            }
            "sleep_lock", "habit_lockdown" -> {
                sleepLockNowMillis = System.currentTimeMillis()
                sleepLockElapsedMs = SystemClock.elapsedRealtime()
                lifeBuddyVm.refreshAppGuardPermissions()
                onDeepLinkConsumed()
            }
            "routines" -> {
                habitsSubTab = 1
                selectedTab = MainTab.HABITS
                activeOverlay = FullScreenOverlay.None
                onDeepLinkConsumed()
            }
            "rewards" -> {
                progressSubTab = 6
                selectedTab = MainTab.STUDIO
                activeOverlay = FullScreenOverlay.None
                onDeepLinkConsumed()
            }
            "boutique" -> {
                progressSubTab = 4
                selectedTab = MainTab.STUDIO
                activeOverlay = FullScreenOverlay.None
                onDeepLinkConsumed()
            }
            "storybooks" -> {
                progressSubTab = 3
                selectedTab = MainTab.STUDIO
                activeOverlay = FullScreenOverlay.None
                onDeepLinkConsumed()
            }
            "cozy_room" -> {
                progressSubTab = 2
                selectedTab = MainTab.STUDIO
                activeOverlay = FullScreenOverlay.None
                onDeepLinkConsumed()
            }
            "widget_studio" -> {
                activeOverlay = FullScreenOverlay.WidgetStudio
                onDeepLinkConsumed()
            }
            "homework_art" -> {
                progressSubTab = 7
                selectedTab = MainTab.STUDIO
                activeOverlay = FullScreenOverlay.None
                onDeepLinkConsumed()
            }
        }
    }

    LaunchedEffect(activeRingingId) {
        val ringing = activeRingingId
        if (!ringing.isNullOrBlank() && activeOverlay !is FullScreenOverlay.AlarmRing) {
            activeOverlay = FullScreenOverlay.AlarmRing(ringing)
        }
    }

    val anyContainmentLockActive = activeOverlay !is FullScreenOverlay.AlarmRing &&
        (sleepLockStatus.isLocked || habitLockdownState.isLocked)

    LaunchedEffect(anyContainmentLockActive, sleepLockStatus.isLocked) {
        onSyncLockContainmentState(
            anyContainmentLockActive,
            if (sleepLockStatus.isLocked) "sleep_lock" else "habit_lockdown"
        )
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, isWindowFocused, sleepLockStatus.isLocked, habitLockdownState.isLocked) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    sleepLockNowMillis = System.currentTimeMillis()
                    sleepLockElapsedMs = SystemClock.elapsedRealtime()
                    AppGuardManager.setOwnAppForegroundState(
                        ownPackageName = appContext.packageName,
                        resumed = true,
                        focused = isWindowFocused
                    )
                    if (isWindowFocused) {
                        AppGuardOverlayController.dismissOnlyIfOwnAppFocused(appContext)
                    }
                    lifeBuddyVm.refreshAppGuardPermissions()
                }
                Lifecycle.Event.ON_PAUSE -> {
                    AppGuardManager.setOwnAppForegroundState(
                        ownPackageName = appContext.packageName,
                        resumed = false,
                        focused = false
                    )
                    if ((sleepLockStatus.isLocked || habitLockdownState.isLocked) &&
                        !AppGuardManager.isExternalLaunchGraceActive()
                    ) {
                        val targetRoute = if (sleepLockStatus.isLocked) "sleep_lock" else "habit_lockdown"
                        AppGuardManager.showLockOverlayImmediatelyFromApp(appContext)
                        AppGuardManager.syncServiceState(appContext, shouldRun = true)
                        AppGuardManager.bringLockScreenToFront(appContext, route = targetRoute)
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val needsFallbackPinning = anyContainmentLockActive && !appGuardPermissions.isAllShieldsLiveReady

    LaunchedEffect(needsFallbackPinning, isWindowFocused) {
        if (needsFallbackPinning && isWindowFocused && !AppGuardManager.isExternalLaunchGraceActive()) {
            onSyncLockTaskPinning(true)
            delay(350L)
            lifeBuddyVm.refreshAppGuardPermissions()
        } else if (!needsFallbackPinning) {
            onSyncLockTaskPinning(false)
            lifeBuddyVm.refreshAppGuardPermissions()
        }
    }

    LaunchedEffect(sleepLockStatus.isLocked) {
        if (!sleepLockStatus.isLocked) {
            lifeBuddyVm.clearSleepLockNotification()
        }
        while (isActive) {
            delay(if (sleepLockStatus.isLocked) 1_000L else 15_000L)
            sleepLockNowMillis = System.currentTimeMillis()
            sleepLockElapsedMs = SystemClock.elapsedRealtime()
        }
    }

    LaunchedEffect(lifecycleOwner) {
        while (isActive) {
            delay(60_000L)
            if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                lifeBuddyVm.recordForegroundScreenMinute()
            }
        }
    }

    val todayKey = LifeBuddyRepository.todayDateKey()
    val todayLog = habitLogs.firstOrNull { it.dateKey == todayKey } ?: DailyHabitLog(dateKey = todayKey)
    val routinesDoneCount = routines.count { it.enabled && it.isCompletedOn(todayKey) }
    val weeklyReport = remember(habitLogs, routinesDoneCount, starRewardsState.history, tamperEvents) {
        computeWeeklyWellnessReport(
            logs = habitLogs,
            routinesCompletedToday = routinesDoneCount,
            starHistory = starRewardsState.history,
            tamperEvents = tamperEvents
        )
    }
    val mascotMood = when {
        screenTimeState.isLimitReached || treeBuddyPending -> MascotMood.NEEDS_BREAK
        todayLog.waterCompletedCount > 0 && (todayLog.movementCount > 0 || routinesDoneCount >= 2) -> MascotMood.THRIVING
        else -> MascotMood.CHEERFUL
    }

    LaunchedEffect(todayLog, screenTimeState) {
        buddyAiVm.updateLiveStats(
            waterCount = todayLog.waterCompletedCount.toInt(),
            movementCount = todayLog.movementCount.toInt(),
            screenUsedMinutes = screenTimeState.usedMinutes,
            screenLimitMinutes = screenTimeState.clampedLimitMinutes
        )
    }

    LifeBuddyTheme(
        themeId = activeProfile.resolvedThemeId(),
        themeMode = activeProfile.resolvedThemeMode(),
        fontScaleLevel = activeProfile.resolvedFontScale()
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
        if (activeOverlay !is FullScreenOverlay.AlarmRing && sleepLockStatus.isLocked) {
            val allowlistedSleepApps = remember(appGuardConfig.allowlistedPackages) {
                if (appGuardConfig.allowlistedPackages.isEmpty()) {
                    emptyList()
                } else {
                    lifeBuddyVm.getInstalledLaunchableApps()
                        .filter { it.packageName in appGuardConfig.allowlistedPackages }
                }
            }
            SleepLockScreen(
                childName = activeProfile.childName,
                status = sleepLockStatus,
                morningAlarms = schedules,
                sleepAudioState = sleepAudioState,
                rotatingPasscodeState = rotatingPasscodeState,
                appGuardPermissions = appGuardPermissions,
                allowlistedApps = allowlistedSleepApps,
                onLaunchAllowedApp = { pkg ->
                    onSyncLockTaskPinning(false)
                    AppGuardManager.markApprovedExternalLaunch(pkg, graceMs = 2_500L)
                    AppGuardManager.launchAllowedPackage(appContext, pkg)
                },
                onSelectAmbientTrack = { lifeBuddyVm.selectAmbientTrack(it) },
                onToggleAmbientAudio = { lifeBuddyVm.toggleAmbientAudio() },
                onSelectBedtimeStory = { lifeBuddyVm.selectBedtimeStory(it) },
                onToggleBedtimeStory = { lifeBuddyVm.toggleBedtimeStory() },
                onSelectStoryCadence = { lifeBuddyVm.selectStoryCadence(it) },
                onJumpStoryParagraph = { lifeBuddyVm.jumpToStoryParagraph(it) },
                onSelectSleepTimer = { lifeBuddyVm.selectSleepTimer(it) },
                onStopSleepAudio = { lifeBuddyVm.stopSleepAudio() },
                onVerifyRotatingUnlock = { code ->
                    val res = lifeBuddyVm.verifySleepLockUnlock(code)
                    if (res is com.example.model.PasscodeVerifyResult.Valid) {
                        onSyncLockTaskPinning(false)
                        sleepLockNowMillis = System.currentTimeMillis()
                        sleepLockElapsedMs = SystemClock.elapsedRealtime()
                    }
                    res
                },
                onResendRotateCode = { lifeBuddyVm.manualRotateAndEmailPasscode() },
                onEmergencyCall = {
                    onSyncLockTaskPinning(false)
                    AppGuardManager.launchEmergencyDialer(appContext)
                }
            )
        } else if (activeOverlay !is FullScreenOverlay.AlarmRing && habitLockdownState.isLocked) {
            HabitLockdownScreen(
                childName = activeProfile.childName,
                lockdownConfig = habitLockdownConfig,
                lockdownState = habitLockdownState,
                rotatingPasscodeState = rotatingPasscodeState,
                onVerifyRotatingUnlock = { code ->
                    val res = lifeBuddyVm.verifyHabitLockdownUnlock(code)
                    if (res is com.example.model.PasscodeVerifyResult.Valid) {
                        onSyncLockTaskPinning(false)
                    }
                    res
                },
                onResendEmail = { lifeBuddyVm.resendLockdownPasscodeEmail() },
                onEmergencyCall = {
                    onSyncLockTaskPinning(false)
                    AppGuardManager.launchEmergencyDialer(appContext)
                }
            )
        } else {
            AnimatedContent(
                targetState = activeOverlay,
                transitionSpec = {
                    if (motionPolicy.isReduced) {
                        fadeIn(tween(150)) togetherWith fadeOut(tween(150))
                    } else if (targetState !is FullScreenOverlay.None) {
                        (slideInVertically(
                            animationSpec = MotionSprings.UiNavIntOffset,
                            initialOffsetY = { it / 8 }
                        ) + fadeIn(tween(220)) + scaleIn(initialScale = 0.96f)) togetherWith
                            fadeOut(tween(160))
                    } else {
                        fadeIn(tween(200)) togetherWith
                            (slideOutVertically(
                                animationSpec = tween(200),
                                targetOffsetY = { it / 10 }
                            ) + fadeOut(tween(180)))
                    }
                },
                label = "fullScreenOverlayTransition"
            ) { overlay ->
            when (overlay) {
            is FullScreenOverlay.WaterCheckIn -> {
                WaterCheckInScreen(
                    requireCupPhoto = activeProfile.requireWaterPhoto,
                    videoVerificationState = waterVerificationState,
                    isOnline = isOnline,
                    onCreatePhotoTarget = { lifeBuddyVm.createPhotoCaptureTarget() },
                    onCreateVideoTarget = { lifeBuddyVm.createVideoCaptureTarget() },
                    onDeleteTempVideo = { lifeBuddyVm.deleteTempVideo(it) },
                    onVerifyWaterVideoFile = { filePath ->
                        buddyAiVm.verifyWaterDrinkingVideoFromFile(
                            filePath = filePath,
                            mimeType = "video/mp4",
                            childName = activeProfile.childName,
                            onVerifiedPasscodeIssue = { lifeBuddyVm.issuePasscodeAfterFullGlass() }
                        )
                    },
                    onVerifyCupPhotoOffline = { filePath ->
                        buddyAiVm.verifyWaterCupPhotoOffline(
                            filePath = filePath,
                            onVerifiedPasscodeIssue = { lifeBuddyVm.issuePasscodeAfterFullGlass() }
                        )
                    },
                    onResetVideoVerification = { buddyAiVm.resetWaterVerificationState() },
                    onOpenPasscodeGate = {
                        activeOverlay = FullScreenOverlay.None
                        showTreeBuddyPasscodeDialog = true
                    },
                    onPhotoCaptured = { lifeBuddyVm.refreshLocalPhotos() },
                    onCompleteCheckIn = {
                        lifeBuddyVm.completeWaterCheckIn(missed = false)
                        buddyAiVm.resetWaterVerificationState()
                        activeOverlay = FullScreenOverlay.None
                    },
                    onLogMissed = {
                        lifeBuddyVm.completeWaterCheckIn(missed = true)
                        buddyAiVm.resetWaterVerificationState()
                        activeOverlay = FullScreenOverlay.None
                    },
                    onBack = { activeOverlay = FullScreenOverlay.None }
                )
            }

            is FullScreenOverlay.ScreenTimeReset -> {
                ScreenTimeResetScreen(
                    mascot = mascotConfig,
                    screenTime = screenTimeState,
                    verificationState = activityVerificationState,
                    isOnline = isOnline,
                    onCreateVideoTarget = { lifeBuddyVm.createVideoCaptureTarget() },
                    onDeleteTempVideo = { lifeBuddyVm.deleteTempVideo(it) },
                    onVerifyActivityVideoFile = { filePath, activity ->
                        buddyAiVm.verifyActivityVideoFromFile(
                            filePath = filePath,
                            mimeType = "video/mp4",
                            activity = activity,
                            childName = activeProfile.childName
                        )
                    },
                    onVerifyActivityVideoUri = { uri, mime, activity ->
                        buddyAiVm.verifyActivityVideoFromUri(
                            videoUri = uri,
                            mimeType = mime,
                            activity = activity,
                            childName = activeProfile.childName
                        )
                    },
                    onResetVerification = { buddyAiVm.resetActivityVerificationState() },
                    onCompleteReset = { activity ->
                        lifeBuddyVm.completeTenMinuteActivityReset(activity)
                        buddyAiVm.resetActivityVerificationState()
                        activeOverlay = FullScreenOverlay.None
                    },
                    onBack = {
                        buddyAiVm.resetActivityVerificationState()
                        activeOverlay = FullScreenOverlay.None
                    }
                )
            }

            is FullScreenOverlay.AlarmRing -> {
                val alarmSchedule = schedules.firstOrNull { it.id == overlay.scheduleId }
                    ?: schedules.firstOrNull { it.resolvedType() == ScheduleType.ALARM }
                    ?: ScheduleItem(
                        id = overlay.scheduleId,
                        userId = uid,
                        type = ScheduleType.ALARM.name,
                        label = "Morning Wake-Up",
                        message = "Good morning! Time for a fresh start ☀️",
                        hour = 6L,
                        minute = 0L
                    )
                AlarmRingScreen(
                    alarmSchedule = alarmSchedule,
                    onStopAlarm = {
                        lifeBuddyVm.stopRingingAlarm(alarmSchedule.id)
                        activeOverlay = FullScreenOverlay.None
                    },
                    onSnoozeAlarm = {
                        lifeBuddyVm.snoozeScheduleNow(alarmSchedule)
                        activeOverlay = FullScreenOverlay.None
                    },
                    onBack = {
                        lifeBuddyVm.stopRingingAlarm(alarmSchedule.id)
                        activeOverlay = FullScreenOverlay.None
                    }
                )
            }

            is FullScreenOverlay.Bedtime -> {
                BedtimeScreen(
                    profile = activeProfile,
                    schedules = schedules,
                    habitLogs = habitLogs,
                    sleepLockConfig = sleepLockConfig,
                    appGuardPermissions = appGuardPermissions,
                    rotatingPasscodeState = rotatingPasscodeState,
                    sleepAudioState = sleepAudioState,
                    onSaveParentEmail = { email, sendNow ->
                        lifeBuddyVm.updateParentPasscodeEmail(email, sendNow)
                    },
                    onSendTestEmail = { email, cb ->
                        lifeBuddyVm.sendParentTestEmail(email, cb)
                    },
                    onStartSleepLockNow = {
                        lifeBuddyVm.startManualSleepLockNow()
                        if (appGuardPermissions.isAllShieldsLiveReady) {
                            sleepLockNowMillis = System.currentTimeMillis()
                            sleepLockElapsedMs = SystemClock.elapsedRealtime()
                            activeOverlay = FullScreenOverlay.None
                        }
                    },
                    onSelectAmbientTrack = { lifeBuddyVm.selectAmbientTrack(it) },
                    onToggleAmbientAudio = { lifeBuddyVm.toggleAmbientAudio() },
                    onSelectBedtimeStory = { lifeBuddyVm.selectBedtimeStory(it) },
                    onToggleBedtimeStory = { lifeBuddyVm.toggleBedtimeStory() },
                    onSelectStoryCadence = { lifeBuddyVm.selectStoryCadence(it) },
                    onJumpStoryParagraph = { lifeBuddyVm.jumpToStoryParagraph(it) },
                    onSelectSleepTimer = { lifeBuddyVm.selectSleepTimer(it) },
                    onStopSleepAudio = { lifeBuddyVm.stopSleepAudio() },
                    onToggleSleepItem = { itemId, selectedIds ->
                        lifeBuddyVm.toggleSleepPrepItem(itemId, selectedIds)
                    },
                    onOpenOverlaySettings = { AppGuardManager.openOverlaySettings(appContext) },
                    onOpenAccessibilitySettings = { AppGuardManager.openAccessibilitySettings(appContext) },
                    onOpenUsageSettings = { AppGuardManager.openUsageAccessSettings(appContext) },
                    onOpenPinningSettings = { AppGuardManager.openAppPinningSettings(appContext) },
                    onRefreshPermissions = { lifeBuddyVm.refreshAppGuardPermissions() },
                    onOpenGuardianMode = { showGuardianPinDialog = true },
                    onBack = { activeOverlay = FullScreenOverlay.None }
                )
            }

            is FullScreenOverlay.WidgetStudio -> {
                val waterTarget = schedules.count { it.resolvedType() == ScheduleType.HYDRATION && it.enabled }.coerceAtLeast(2)
                val nextWakeAlarm = schedules
                    .filter { it.enabled && it.resolvedType() == ScheduleType.ALARM }
                    .minByOrNull { it.hourInt() * 60 + it.minuteInt() }
                val nextAlarmLabel = nextWakeAlarm?.let { formatClockTime(it.hourInt(), it.minuteInt()) } ?: "6:00 AM"
                val sleepStatusLabel = when {
                    sleepLockStatus.isLocked -> "Locked until ${sleepLockStatus.unlockTimeFormatted}"
                    sleepLockConfig.enabled -> "Lock ${sleepLockConfig.formattedStartTime()}"
                    else -> "Sleep Lock Paused"
                }
                WidgetStudioScreen(
                    childName = activeProfile.childName,
                    mascotName = mascotConfig.name,
                    petPalEmoji = if (mascotConfig.petPal == com.example.model.MascotPetPal.NONE) "" else mascotConfig.petPal.emoji,
                    streakDays = streakState.currentStreakDays,
                    waterCount = todayLog.waterCompletedCount.toInt(),
                    waterTarget = waterTarget,
                    starBalance = starRewardsState.starBalance,
                    nextAlarmText = nextAlarmLabel,
                    sleepStatusText = sleepStatusLabel,
                    isSleepLocked = sleepLockStatus.isLocked,
                    initialStyle = widgetStyleConfig,
                    onSaveStyle = { lifeBuddyVm.saveWidgetStyleConfig(it) },
                    onPinWidget = { cfg -> lifeBuddyVm.pinWidgetToHomeScreen(cfg) {} },
                    onBack = { activeOverlay = FullScreenOverlay.None }
                )
            }

            is FullScreenOverlay.Guardian -> {
                val installedLaunchableApps = remember(activeOverlay) {
                    lifeBuddyVm.getInstalledLaunchableApps()
                }
                GuardianDashboardScreen(
                    profile = activeProfile,
                    isGuestMode = isGuestMode,
                    schedules = schedules,
                    routines = routines,
                    achievements = achievements,
                    localPhotos = localPhotos,
                    systemHealth = systemHealth,
                    screenTime = screenTimeState,
                    sleepLockConfig = sleepLockConfig,
                    weeklyReport = weeklyReport,
                    tamperEvents = tamperEvents,
                    starRewardsState = starRewardsState,
                    familyRegistry = familyRegistry,
                    familyLeaderboard = familyLeaderboard,
                    habitLockdownConfig = habitLockdownConfig,
                    habitLockdownState = habitLockdownState,
                    appGuardConfig = appGuardConfig,
                    appGuardPermissions = appGuardPermissions,
                    installedApps = installedLaunchableApps,
                    rotatingPasscodeState = rotatingPasscodeState,
                    parentVaultRecord = parentVaultRecord,
                    allowMobileDataForAi = connectivityStatus.allowMobileDataForAi,
                    onSetAllowMobileDataForAi = { lifeBuddyVm.setAllowMobileDataForAi(it) },
                    onLivePreviewProfile = { lifeBuddyVm.setLivePreviewProfile(it) },
                    onSaveProfile = { lifeBuddyVm.saveProfile(it) },
                    onUpdateScreenTimeLimit = { lifeBuddyVm.updateScreenTimeLimit(it) },
                    onUpdateSleepLockConfig = { lifeBuddyVm.updateSleepLockConfig(it) },
                    onStartManualSleepLockNow = {
                        lifeBuddyVm.startManualSleepLockNow()
                        if (appGuardPermissions.isAllShieldsLiveReady) {
                            sleepLockNowMillis = System.currentTimeMillis()
                            sleepLockElapsedMs = SystemClock.elapsedRealtime()
                            activeOverlay = FullScreenOverlay.None
                        }
                    },
                    onRearmSleepLockTonight = { lifeBuddyVm.rearmSleepLockTonight() },
                    onSaveAppGuardConfig = { lifeBuddyVm.saveAppGuardConfig(it) },
                    onOpenOverlaySettings = { AppGuardManager.openOverlaySettings(appContext) },
                    onOpenUsageSettings = { AppGuardManager.openUsageAccessSettings(appContext) },
                    onOpenAccessibilitySettings = { AppGuardManager.openAccessibilitySettings(appContext) },
                    onOpenNotificationSettings = { AppGuardManager.openNotificationSettings(appContext) },
                    onOpenExactAlarmSettings = { AppGuardManager.openExactAlarmSettings(appContext) },
                    onOpenBatterySettings = { AppGuardManager.openBatteryOptimizationSettings(appContext) },
                    onRefreshAppGuardPermissions = { lifeBuddyVm.refreshAppGuardPermissions() },
                    onManualRotatePasscode = { lifeBuddyVm.manualRotateAndEmailPasscode() },
                    onClearTamperEvents = { lifeBuddyVm.clearTamperAlerts() },
                    onSaveRewardItem = { lifeBuddyVm.saveRewardItem(it) },
                    onDeleteRewardItem = { lifeBuddyVm.deleteRewardItem(it) },
                    onSwitchKid = { lifeBuddyVm.switchActiveKidFromGuardian(it) },
                    onAddKid = { name, emoji -> lifeBuddyVm.addFamilyKidFromGuardian(name, emoji) },
                    onDeleteKid = { lifeBuddyVm.deleteFamilyKid(it) },
                    onSaveHabitLockdownConfig = { lifeBuddyVm.saveHabitLockdownConfig(it) },
                    onConnectGmailAutoSend = { lifeBuddyVm.connectGmailAutoSend() },
                    onTriggerMissedHabitTest = {
                        lifeBuddyVm.reportMissedHabitCheckIn("Skipped required water or habit check-in")
                    },
                    onUnlockHabitLockdown = { lifeBuddyVm.unlockHabitLockdownFromGuardian() },
                    onSaveSchedule = { lifeBuddyVm.saveSchedule(it) },
                    onDeleteSchedule = { lifeBuddyVm.deleteSchedule(it) },
                    onSaveRoutine = { lifeBuddyVm.saveRoutineTask(it) },
                    onDeleteRoutine = { lifeBuddyVm.deleteRoutineTask(it) },
                    onSaveAchievement = { lifeBuddyVm.saveAchievement(it) },
                    onDeleteAchievement = { lifeBuddyVm.deleteAchievement(it) },
                    onApprovePhoto = { lifeBuddyVm.approvePhoto(it) },
                    onDeletePhoto = { lifeBuddyVm.deletePhoto(it) },
                    onDeleteAllPhotos = { lifeBuddyVm.deleteAllLocalPhotos() },
                    onUpdatePin = { lifeBuddyVm.updateGuardianPin(it) },
                    onRefreshHealth = { lifeBuddyVm.refreshSystemHealth() },
                    onBuildBackupJson = { lifeBuddyVm.buildBackupJson() },
                    onImportBackupJson = { lifeBuddyVm.importBackupJson(it) },
                    onResetCategory = { lifeBuddyVm.resetCategory(it) },
                    onDeleteAllData = {
                        lifeBuddyVm.deleteAllData {
                            activeOverlay = FullScreenOverlay.None
                            onSignOutClick()
                        }
                    },
                    onSignOut = {
                        activeOverlay = FullScreenOverlay.None
                        onSignOutClick()
                    },
                    onBack = { activeOverlay = FullScreenOverlay.None },
                    habitLogs = habitLogs,
                    onSendTestEmail = { email, cb -> lifeBuddyVm.sendParentTestEmail(email, cb) },
                    onSendDigestNow = { cb -> lifeBuddyVm.sendWellnessDigestNow(onResult = cb) },
                    onUpdateAutoDigestFrequency = { freq -> lifeBuddyVm.updateAutoDigestFrequency(freq) }
                )
            }

            FullScreenOverlay.None -> {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useRail = maxWidth >= 600.dp
                    Scaffold(
                        containerColor = MaterialTheme.colorScheme.background,
                        contentWindowInsets = WindowInsets.safeDrawing,
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        bottomBar = {
                            if (!useRail) {
                                NavigationBar {
                                    MainTab.entries.forEach { tab ->
                                        val isSelected = selectedTab == tab
                                        val iconScale by animateFloatAsState(
                                            targetValue = if (isSelected && !motionPolicy.shouldSkipHeavyEffects) 1.18f else 1f,
                                            animationSpec = if (motionPolicy.shouldSkipHeavyEffects) MotionSprings.ReducedFade else MotionSprings.CharacterBounce,
                                            label = "navIconScale_${tab.name}"
                                        )
                                        NavigationBarItem(
                                            selected = isSelected,
                                            onClick = {
                                                if (selectedTab != tab) {
                                                    haptics.tick()
                                                }
                                                if (tab == MainTab.STUDIO && selectedTab != MainTab.STUDIO) {
                                                    progressSubTab = 1
                                                }
                                                selectedTab = tab
                                            },
                                            icon = {
                                                Icon(
                                                    imageVector = tab.icon,
                                                    contentDescription = tab.label,
                                                    modifier = Modifier.graphicsLayer {
                                                        scaleX = iconScale
                                                        scaleY = iconScale
                                                    }
                                                )
                                            },
                                            label = { Text(tab.label) },
                                            modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                                        )
                                    }
                                }
                            }
                        }
                    ) { innerPadding ->
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            if (useRail) {
                                NavigationRail {
                                    MainTab.entries.forEach { tab ->
                                        val isSelected = selectedTab == tab
                                        val iconScale by animateFloatAsState(
                                            targetValue = if (isSelected && !motionPolicy.isReduced) 1.18f else 1f,
                                            animationSpec = if (motionPolicy.isReduced) MotionSprings.ReducedFade else MotionSprings.CharacterBounce,
                                            label = "railIconScale_${tab.name}"
                                        )
                                        NavigationRailItem(
                                            selected = isSelected,
                                            onClick = {
                                                if (selectedTab != tab) {
                                                    haptics.tick()
                                                }
                                                if (tab == MainTab.STUDIO && selectedTab != MainTab.STUDIO) {
                                                    progressSubTab = 1
                                                }
                                                selectedTab = tab
                                            },
                                            icon = {
                                                Icon(
                                                    imageVector = tab.icon,
                                                    contentDescription = tab.label,
                                                    modifier = Modifier.graphicsLayer {
                                                        scaleX = iconScale
                                                        scaleY = iconScale
                                                    }
                                                )
                                            },
                                            label = { Text(tab.label) },
                                            modifier = Modifier.testTag("rail_${tab.name.lowercase()}")
                                        )
                                    }
                                }
                            }

                            AnimatedContent(
                                targetState = selectedTab,
                                transitionSpec = {
                                    if (motionPolicy.isReduced) {
                                        fadeIn(tween(150)) togetherWith fadeOut(tween(150))
                                    } else {
                                        val forward = targetState.ordinal >= initialState.ordinal
                                        (slideInHorizontally(
                                            animationSpec = MotionSprings.UiNavIntOffset,
                                            initialOffsetX = { if (forward) it / 6 else -it / 6 }
                                        ) + fadeIn(tween(220))) togetherWith
                                            (slideOutHorizontally(
                                                animationSpec = tween(180),
                                                targetOffsetX = { if (forward) -it / 7 else it / 7 }
                                            ) + fadeOut(tween(160)))
                                    }
                                },
                                modifier = Modifier.weight(1f).fillMaxSize(),
                                label = "mainTabTransition"
                            ) { currentTab ->
                                when (currentTab) {
                                    MainTab.TODAY -> {
                                        HomeDashboardScreen(
                                            profile = activeProfile,
                                            schedules = schedules,
                                            routines = routines,
                                            habitLogs = habitLogs,
                                            systemHealth = systemHealth,
                                            tipState = tipState,
                                            treeBuddyPending = treeBuddyPending,
                                            earnedPasscode = activeWaterPasscode,
                                            mascot = mascotConfig,
                                            mascotUpdateState = mascotUpdateState,
                                            screenTime = screenTimeState,
                                            sleepLockConfig = sleepLockConfig,
                                            starBalance = starRewardsState.starBalance,
                                            isOnline = isOnline,
                                            connectivityStatus = connectivityStatus,
                                            habitIntegrityState = habitIntegrityState,
                                            familyRegistry = familyRegistry,
                                            streakState = streakState,
                                            dailyQuests = dailyQuests,
                                            morningSummary = morningSummary,
                                            habitLockdownConfig = habitLockdownConfig,
                                            habitLockdownState = habitLockdownState,
                                            mascotBondState = mascotBondState,
                                            hydrationStreak = hydrationStreakState,
                                            healthAssessment = dailyHealthAssessment,
                                            onHealthQuickAction = { action ->
                                                when (action) {
                                                    HealthQuickAction.LOG_WATER ->
                                                        activeOverlay = FullScreenOverlay.WaterCheckIn
                                                    HealthQuickAction.OPEN_ROUTINES -> {
                                                        habitsSubTab = 1
                                                        selectedTab = MainTab.HABITS
                                                    }
                                                    HealthQuickAction.LOG_MOVEMENT ->
                                                        lifeBuddyVm.quickLogMovementBreak()
                                                    HealthQuickAction.OPEN_SLEEP_WELLNESS ->
                                                        activeOverlay = FullScreenOverlay.Bedtime
                                                }
                                            },
                                            onPetMascot = { isRub -> lifeBuddyVm.petMascot(isRub) },
                                            onOpenKidSwitcher = { showKidSwitcherDialog = true },
                                            onBuyFreezeShield = { lifeBuddyVm.buyFreezeShield() },
                                            onClaimDailyQuest = { lifeBuddyVm.claimDailyQuest(it) },
                                            onSaveMorningDreamCheckIn = { mood, note ->
                                                lifeBuddyVm.saveMorningDreamCheckIn(mood, note)
                                            },
                                            onDismissMorningSummary = { lifeBuddyVm.dismissMorningSummary() },
                                            onRefreshHealth = { lifeBuddyVm.refreshSystemHealth() },
                                            onOpenWaterCheckIn = { activeOverlay = FullScreenOverlay.WaterCheckIn },
                                            onOpenPasscodeGate = { showTreeBuddyPasscodeDialog = true },
                                            onSummonTreeBuddy = { lifeBuddyVm.triggerTreeBuddyReminder() },
                                            onRefreshMascotUpdate = {
                                                buddyAiVm.generateMascotUpdate(
                                                    mascot = mascotConfig,
                                                    childName = activeProfile.childName,
                                                    waterCount = todayLog.waterCompletedCount.toInt(),
                                                    routinesDone = routinesDoneCount,
                                                    routinesTotal = routines.count { it.enabled },
                                                    screenUsedMinutes = screenTimeState.usedMinutes,
                                                    screenLimitMinutes = screenTimeState.clampedLimitMinutes,
                                                    onPersistMessage = { msg -> lifeBuddyVm.updateMascotStatusMessage(msg) }
                                                )
                                            },
                                            onOpenMascotStudio = {
                                                progressSubTab = 1
                                                selectedTab = MainTab.STUDIO
                                            },
                                            onOpenCozyRoom = {
                                                progressSubTab = 2
                                                selectedTab = MainTab.STUDIO
                                            },
                                            onOpenStorybooks = {
                                                progressSubTab = 3
                                                selectedTab = MainTab.STUDIO
                                            },
                                            onOpenDocsAndArt = {
                                                progressSubTab = 7
                                                selectedTab = MainTab.STUDIO
                                            },
                                            onOpenMascotBoutique = {
                                                progressSubTab = 4
                                                selectedTab = MainTab.STUDIO
                                            },
                                            onAddOutsideScreenMinutes = { mins ->
                                                lifeBuddyVm.logOutsideScreenMinutes(mins)
                                            },
                                            onOpenScreenReset = {
                                                buddyAiVm.resetActivityVerificationState()
                                                activeOverlay = FullScreenOverlay.ScreenTimeReset
                                            },
                                            onLogMovementBreak = { lifeBuddyVm.completeMovementBreak() },
                                            onQuickLogMovement = { lifeBuddyVm.quickLogMovementBreak() },
                                            onOpenBedtime = { activeOverlay = FullScreenOverlay.Bedtime },
                                            onOpenRewards = {
                                                progressSubTab = 6
                                                selectedTab = MainTab.STUDIO
                                            },
                                            onOpenWidgetStudio = {
                                                activeOverlay = FullScreenOverlay.WidgetStudio
                                            },
                                            onOpenBuddyChat = {
                                                progressSubTab = 5
                                                selectedTab = MainTab.STUDIO
                                            },
                                            onOpenRoutines = {
                                                habitsSubTab = 1
                                                selectedTab = MainTab.HABITS
                                            },
                                            onOpenGuardianPin = { showGuardianPinDialog = true },
                                            onRequestAiTip = {
                                                buddyAiVm.generateRoutineTip(
                                                    childName = activeProfile.childName,
                                                    waterCount = todayLog.waterCompletedCount.toInt(),
                                                    movementCount = todayLog.movementCount.toInt()
                                                )
                                            }
                                        )
                                    }

                                    MainTab.HABITS -> {
                                        Column(
                                            modifier = Modifier.fillMaxSize(),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .widthIn(max = 640.dp)
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                FilterChip(
                                                    selected = habitsSubTab == 0,
                                                    onClick = { habitsSubTab = 0 },
                                                    leadingIcon = {
                                                        Icon(
                                                            imageVector = LucideIcons.Droplet,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    },
                                                    label = { Text("Water & Hydration") },
                                                    modifier = Modifier.testTag("habits_subtab_water")
                                                )
                                                FilterChip(
                                                    selected = habitsSubTab == 1,
                                                    onClick = { habitsSubTab = 1 },
                                                    leadingIcon = {
                                                        Icon(
                                                            imageVector = LucideIcons.CheckSquare,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    },
                                                    label = { Text("Routines & Move") },
                                                    modifier = Modifier.testTag("habits_subtab_routines")
                                                )
                                            }
                                            AnimatedContent(
                                                targetState = habitsSubTab,
                                                transitionSpec = {
                                                    if (motionPolicy.isReduced) {
                                                        fadeIn(tween(150)) togetherWith fadeOut(tween(150))
                                                    } else {
                                                        val forward = targetState >= initialState
                                                        (slideInHorizontally(
                                                            animationSpec = MotionSprings.UiNavIntOffset,
                                                            initialOffsetX = { if (forward) it / 5 else -it / 5 }
                                                        ) + fadeIn(tween(200))) togetherWith
                                                            (slideOutHorizontally(
                                                                animationSpec = tween(160),
                                                                targetOffsetX = { if (forward) -it / 6 else it / 6 }
                                                            ) + fadeOut(tween(150)))
                                                    }
                                                },
                                                modifier = Modifier.weight(1f).fillMaxWidth(),
                                                label = "habitsSubTabTransition"
                                            ) { subTab ->
                                                if (subTab == 0) {
                                                    HydrationHubScreen(
                                                        profile = activeProfile,
                                                        schedules = schedules,
                                                        habitLogs = habitLogs,
                                                        treeBuddyPending = treeBuddyPending,
                                                        earnedPasscode = activeWaterPasscode,
                                                        onStartCheckIn = { activeOverlay = FullScreenOverlay.WaterCheckIn },
                                                        onOpenPasscodeGate = { showTreeBuddyPasscodeDialog = true },
                                                        onSummonTreeBuddy = { lifeBuddyVm.triggerTreeBuddyReminder() },
                                                        onSnoozeReminder = { lifeBuddyVm.snoozeScheduleNow(it) },
                                                        onLogMissedGently = { lifeBuddyVm.completeWaterCheckIn(missed = true) },
                                                        onOpenGuardianSchedules = { showGuardianPinDialog = true }
                                                    )
                                                } else {
                                                    RoutinesAndMovementScreen(
                                                        childName = activeProfile.childName,
                                                        routines = routines,
                                                        schedules = schedules,
                                                        habitLogs = habitLogs,
                                                        muscleCoachState = muscleCoachState,
                                                        onToggleRoutine = { task -> lifeBuddyVm.toggleRoutineTask(task, routines) },
                                                        onLogMovementBreak = { lifeBuddyVm.completeMovementBreak() },
                                                        onAskMuscleCoach = { mg, question ->
                                                            buddyAiVm.askMuscleCoach(mg, question, activeProfile.childName)
                                                        },
                                                        onOpenGuardianRoutines = { showGuardianPinDialog = true }
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    MainTab.STUDIO -> ProgressAndBuddyScreen(
                                        profile = activeProfile,
                                        habitLogs = habitLogs,
                                        screenTime = screenTimeState,
                                        achievements = achievements,
                                        mascot = mascotConfig,
                                        mascotMood = mascotMood,
                                        mascotUpdateState = mascotUpdateState,
                                        mascotImageGenState = mascotImageGenState,
                                        chatMessages = chatMessages,
                                        isChatSending = isChatSending,
                                        chatError = chatError,
                                        liveVoiceState = liveVoiceState,
                                        starRewardsState = starRewardsState,
                                        streakState = streakState,
                                        mascotInventory = mascotInventory,
                                        mascotBondState = mascotBondState,
                                        cozyRoomState = cozyRoomState,
                                        roomCatalogItems = roomCatalogItems,
                                        isRoomCatalogSyncing = isRoomCatalogSyncing,
                                        storybooks = storybooks,
                                        storybookGenState = storybookGenState,
                                        isStorybookAudioPlaying = sleepAudioState.isStoryPlaying,
                                        familyLeaderboard = familyLeaderboard,
                                        dreamEntries = dreamEntries,
                                        initialTab = progressSubTab,
                                        isOnline = isOnline,
                                        connectivityStatus = connectivityStatus,
                                        audioTranscribeState = audioTranscribeState,
                                        artworkStudioState = artworkStudioState,
                                        docHelperState = docHelperState,
                                        aiSculptState = aiSculptState,
                                        activeAi3dProp = activeAi3dProp,
                                        selected3dFinish = selected3dFinish,
                                        onSaveMascot = { updated -> lifeBuddyVm.saveMascotConfig(updated) },
                                        onRefreshMascotUpdate = {
                                            buddyAiVm.generateMascotUpdate(
                                                mascot = mascotConfig,
                                                childName = activeProfile.childName,
                                                waterCount = todayLog.waterCompletedCount.toInt(),
                                                routinesDone = routinesDoneCount,
                                                routinesTotal = routines.count { it.enabled },
                                                screenUsedMinutes = screenTimeState.usedMinutes,
                                                screenLimitMinutes = screenTimeState.clampedLimitMinutes,
                                                onPersistMessage = { msg -> lifeBuddyVm.updateMascotStatusMessage(msg) }
                                            )
                                        },
                                        onPetMascot = { isRub -> lifeBuddyVm.petMascot(isRub) },
                                        onFeedTreat = { lifeBuddyVm.feedMascotTreat(it) },
                                        onBuyOrPlaceFurniture = { lifeBuddyVm.buyOrPlaceRoomFurnitureItem(it) },
                                        onMoveFurniture = { instanceId, xf, yf ->
                                            lifeBuddyVm.moveRoomFurniture(instanceId, xf, yf)
                                        },
                                        onBringFurnitureFront = { lifeBuddyVm.bringRoomFurnitureFront(it) },
                                        onFlipFurniture = { lifeBuddyVm.flipRoomFurniture(it) },
                                        onStowFurniture = { lifeBuddyVm.stowRoomFurniture(it) },
                                        onChangeWallpaper = { lifeBuddyVm.changeRoomWallpaper(it) },
                                        onSetRoomViewMode = { lifeBuddyVm.setRoomViewMode(it) },
                                        onTidyRoom = { lifeBuddyVm.tidyCozyRoom() },
                                        onSyncRoomCatalog = { lifeBuddyVm.syncCozyRoomCatalog(true) },
                                        onCreateStorybook = { idea, pageCount, artStyle ->
                                            buddyAiVm.createIllustratedStorybook(
                                                ideaPrompt = idea,
                                                pageCount = pageCount,
                                                artStyle = artStyle,
                                                childName = activeProfile.childName,
                                                mascot = mascotConfig,
                                                onPersistBook = { lifeBuddyVm.upsertStorybookOffline(it) }
                                            )
                                        },
                                        onFinishRemainingStorybookPages = { book ->
                                            buddyAiVm.finishRemainingStorybookPages(
                                                book = book,
                                                mascot = mascotConfig,
                                                onPersistBook = { lifeBuddyVm.upsertStorybookOffline(it) }
                                            )
                                        },
                                        onRetryStorybookPage = { book, pageNum ->
                                            buddyAiVm.retryStorybookPage(
                                                book = book,
                                                pageNumber = pageNum,
                                                mascot = mascotConfig,
                                                onPersistBook = { lifeBuddyVm.upsertStorybookOffline(it) }
                                            )
                                        },
                                        onCancelStorybookGen = { buddyAiVm.cancelStorybookGeneration() },
                                        onResetStorybookGen = { buddyAiVm.resetStorybookGenState() },
                                        onDeleteStorybook = { lifeBuddyVm.deleteStorybookOffline(it) },
                                        onShareStorybookPdf = { lifeBuddyVm.shareStorybookPdf(it) },
                                        onDownloadStorybookPdf = { lifeBuddyVm.downloadStorybookPdf(it) },
                                        onReadStorybookAloud = { book, startIdx ->
                                            lifeBuddyVm.readStorybookAloud(book, startIdx)
                                        },
                                        onStopStorybookAloud = { lifeBuddyVm.stopStorybookAloud() },
                                        onClaimTrophy = { lifeBuddyVm.claimTrophyReward(it) },
                                        onBuyFreezeShield = { lifeBuddyVm.buyFreezeShield() },
                                        onBuyOrEquipAccessory = { lifeBuddyVm.buyOrEquipMascotAccessory(it) },
                                        onBuyOrEquipOutfit = { lifeBuddyVm.buyOrEquipMascotOutfit(it) },
                                        onBuyOrEquipPetPal = { lifeBuddyVm.buyOrEquipMascotPetPal(it) },
                                        onBuyOrEquipRoomEffect = { lifeBuddyVm.buyOrEquipMascotRoomEffect(it) },
                                        onBuyOrEquipDecor = { lifeBuddyVm.buyOrEquipMascotDecor(it) },
                                        onBuyOrEquipHabitat = { lifeBuddyVm.buyOrEquipMascotHabitat(it) },
                                        onGenerateMascotFromImage = { uri, prompt ->
                                            buddyAiVm.generateMascotFromImage(
                                                sourceImageUri = uri,
                                                stylePrompt = prompt,
                                                mascot = mascotConfig,
                                                onImageSaved = { path -> lifeBuddyVm.applyGeneratedMascotImage(path) }
                                            )
                                        },
                                        onResetMascotImageGen = { buddyAiVm.resetMascotImageGenState() },
                                        onSelect3dFinish = { buddyAiVm.setSelected3dFinish(it) },
                                        onSculpt3dProp = { prompt, finish, includeTex ->
                                            buddyAiVm.sculptAi3dPropAndTexture(prompt, finish, includeTex)
                                        },
                                        onClearAi3dProp = { buddyAiVm.clearActiveAi3dProp() },
                                        onResetAiSculptState = { buddyAiVm.resetAiSculptState() },
                                        onSendChat = { msg -> buddyAiVm.sendMessage(msg, activeProfile.childName) },
                                        onSendChatWithSearch = { msg, useSearch ->
                                            buddyAiVm.sendMessage(msg, activeProfile.childName, useGoogleSearch = useSearch)
                                        },
                                        onTranscribeAudio = { path, target ->
                                            buddyAiVm.transcribeRecordedAudio(path, target)
                                        },
                                        onResetAudioTranscribe = { buddyAiVm.resetAudioTranscribeState() },
                                        onGenerateOrEditArtwork = { uri, prompt, isEdit ->
                                            buddyAiVm.generateOrEditArtwork(uri, prompt, isEdit)
                                        },
                                        onResetArtworkStudio = { buddyAiVm.resetArtworkStudioState() },
                                        onShareArtwork = { path -> buddyAiVm.shareArtworkFile(path) },
                                        onApplyArtworkAsMascot = { path -> lifeBuddyVm.applyGeneratedMascotImage(path) },
                                        onAnalyzeDocument = { uri, mime, name, prompt, search ->
                                            buddyAiVm.analyzeHomeworkDocument(
                                                documentUri = uri,
                                                mimeType = mime,
                                                fileName = name,
                                                instructionPrompt = prompt,
                                                childName = activeProfile.childName,
                                                useLiveSearch = search
                                            )
                                        },
                                        onResetDocHelper = { buddyAiVm.resetDocHelperState() },
                                        onSpeakReply = { text -> buddyAiVm.speakMessageOffline(text) },
                                        onStartLiveVoice = { buddyAiVm.startLiveVoiceChat(activeProfile.childName) },
                                        onStopLiveVoice = { buddyAiVm.stopLiveVoiceChat() },
                                        onDismissLiveVoiceError = { buddyAiVm.dismissLiveVoiceError() },
                                        voicePrefs = voicePrefs,
                                        voiceCheerEnabled = voiceCheerEnabled,
                                        onToggleVoiceCheer = { lifeBuddyVm.setVoiceCheerEnabled(it) },
                                        onSelectVoicePersona = { lifeBuddyVm.selectVoicePersona(it) },
                                        onPreviewVoicePersona = { lifeBuddyVm.previewVoicePersona(it) },
                                        onTogglePreferCustomVoice = { lifeBuddyVm.setPreferCustomVoiceRecordings(it) },
                                        onCreateVoiceTarget = { slot -> lifeBuddyVm.createCustomVoiceTarget(slot) },
                                        onSaveCustomVoiceClip = { slot, path -> lifeBuddyVm.saveCustomVoiceClip(slot, path) },
                                        onPlayCustomVoiceClip = { slot -> lifeBuddyVm.playCustomVoiceClip(slot) },
                                        onDeleteCustomVoiceClip = { slot -> lifeBuddyVm.deleteCustomVoiceClip(slot) },
                                        onRedeemRewardWithPin = { item, pin ->
                                            lifeBuddyVm.redeemRewardWithParentPin(item, pin)
                                        }
                                    )

                                    MainTab.SETTINGS -> ChildSettingsScreen(
                                        profile = activeProfile,
                                        isGuestMode = isGuestMode,
                                        systemHealth = systemHealth,
                                        connectivityStatus = connectivityStatus,
                                        voiceCheerEnabled = voiceCheerEnabled,
                                        voicePrefs = voicePrefs,
                                        streakState = streakState,
                                        healthAssessment = dailyHealthAssessment,
                                        reducedMotionEnabled = reducedMotionEnabled,
                                        liteModeOverride = liteModeOverride,
                                        lastBackupExportMillis = lastBackupExportMillis,
                                        parentEmail = habitLockdownConfig.guardianEmail,
                                        rotatingPasscodeState = rotatingPasscodeState,
                                        onSaveParentEmail = { email, sendNow ->
                                            lifeBuddyVm.updateParentPasscodeEmail(email, sendNow)
                                        },
                                        onSendTestEmail = { email, cb ->
                                            lifeBuddyVm.sendParentTestEmail(email, cb)
                                        },
                                        onToggleReducedMotion = { lifeBuddyVm.setReducedMotionEnabled(it) },
                                        onSelectLiteModeOverride = { lifeBuddyVm.setLiteModeOverride(it) },
                                        onBuildBackupJson = { lifeBuddyVm.buildBackupJson() },
                                        onRestoreBackupPreview = { preview -> lifeBuddyVm.restoreBackupPreview(preview) },
                                        onToggleVoiceCheer = { lifeBuddyVm.setVoiceCheerEnabled(it) },
                                        onSelectVoicePersona = { lifeBuddyVm.selectVoicePersona(it) },
                                        onPreviewVoicePersona = { lifeBuddyVm.previewVoicePersona(it) },
                                        onTogglePreferCustomVoice = { lifeBuddyVm.setPreferCustomVoiceRecordings(it) },
                                        onCreateVoiceTarget = { slot -> lifeBuddyVm.createCustomVoiceTarget(slot) },
                                        onSaveCustomVoiceClip = { slot, path -> lifeBuddyVm.saveCustomVoiceClip(slot, path) },
                                        onPlayCustomVoiceClip = { slot -> lifeBuddyVm.playCustomVoiceClip(slot) },
                                        onDeleteCustomVoiceClip = { slot -> lifeBuddyVm.deleteCustomVoiceClip(slot) },
                                        onUpdateProfile = { lifeBuddyVm.saveProfile(it) },
                                        onGoogleSyncSuccess = onDisableGuestMode,
                                        onOpenBedtime = { activeOverlay = FullScreenOverlay.Bedtime },
                                        onOpenWidgetStudio = { activeOverlay = FullScreenOverlay.WidgetStudio },
                                        onOpenGuardianMode = { showGuardianPinDialog = true },
                                        onRefreshHealth = { lifeBuddyVm.refreshSystemHealth() }
                                    )
                                }
                            }
                        }
                    }
                }
            }
            }
            }
        }

        if (!sleepLockStatus.isLocked && !habitLockdownState.isLocked && showGuardianPinDialog) {
            GuardianPinDialog(
                rotatingPasscodeState = rotatingPasscodeState,
                canUnlockWithParentAccount = lifeBuddyVm.canUnlockGuardianWithParentAccount(),
                onVerifyRotatingCode = { code -> lifeBuddyVm.verifyGuardianModeAccess(code) },
                onResendRotateCode = { lifeBuddyVm.manualRotateAndEmailPasscode() },
                onUnlockWithParentAccount = {},
                onUnlocked = {
                    showGuardianPinDialog = false
                    lifeBuddyVm.refreshLocalPhotos()
                    lifeBuddyVm.refreshSystemHealth()
                    lifeBuddyVm.refreshAppGuardPermissions()
                    activeOverlay = FullScreenOverlay.Guardian
                },
                onDismiss = { showGuardianPinDialog = false }
            )
        }

        if (!sleepLockStatus.isLocked && !habitLockdownState.isLocked && showTreeBuddyPasscodeDialog) {
            TreeBuddyPasscodeDialog(
                earnedPasscode = activeWaterPasscode,
                onSubmitPasscode = { entered, onResult ->
                    lifeBuddyVm.unlockTreeBuddyWithPasscode(entered, onResult)
                },
                onGoDrinkWater = {
                    showTreeBuddyPasscodeDialog = false
                    activeOverlay = FullScreenOverlay.WaterCheckIn
                },
                onDismiss = { showTreeBuddyPasscodeDialog = false }
            )
        }

        if (!sleepLockStatus.isLocked && !habitLockdownState.isLocked && showKidSwitcherDialog) {
            FamilyKidSwitcherDialog(
                registry = familyRegistry,
                onSwitchWithPin = { kidId, pin -> lifeBuddyVm.switchActiveKidWithPin(kidId, pin) },
                onAddKidWithPin = { name, emoji, pin -> lifeBuddyVm.addFamilyKidWithPin(name, emoji, pin) },
                onDismiss = { showKidSwitcherDialog = false }
            )
        }

        CelebrationOverlayStage(modifier = Modifier.fillMaxSize())
        }
    }
}
