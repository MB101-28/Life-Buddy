package com.example

import android.app.Activity
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.CircularProgressIndicator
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
import com.example.model.DailyHabitLog
import com.example.model.MascotMood
import com.example.model.ScheduleItem
import com.example.model.ScheduleType
import com.example.model.TamperEventType
import com.example.model.computeWeeklyWellnessReport
import com.example.model.evaluateSleepLockSecure
import com.example.model.formatClockTime
import com.example.ui.AlarmRingScreen
import com.example.ui.AuthScreen
import com.example.ui.BedtimeScreen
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
    HOME("Home", Icons.Rounded.Home),
    WATER("Water", Icons.Rounded.WaterDrop),
    ROUTINES("Routines", Icons.Rounded.Checklist),
    PROGRESS("Buddy", Icons.Rounded.EmojiEvents),
    SETTINGS("Settings", Icons.Rounded.Settings)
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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        consumeIntentExtras(intent)

        setContent {
            LifeBuddyRootApp(
                deepLinkRoute = deepLinkRoute,
                deepLinkScheduleId = deepLinkScheduleId,
                onDeepLinkConsumed = {
                    deepLinkRoute = null
                    deepLinkScheduleId = null
                }
            )
        }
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
    onDeepLinkConsumed: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val localStore = remember(context) { LocalPreferencesStore(context.applicationContext) }
    val networkMonitor = remember(context) { NetworkMonitor(context.applicationContext) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    val isGuestMode by localStore.isGuestModeFlow.collectAsStateWithLifecycle(initialValue = false)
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

    Crossfade(
        targetState = showLaunchSplash,
        animationSpec = tween(durationMillis = 320),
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
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    } else {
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

@Composable
private fun AuthenticatedLifeBuddyShell(
    uid: String,
    displayName: String?,
    signedInEmail: String? = null,
    isGuestMode: Boolean,
    deepLinkRoute: String?,
    deepLinkScheduleId: String?,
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
    val dailyQuests by lifeBuddyVm.dailyQuests.collectAsStateWithLifecycle()
    val morningSummary by lifeBuddyVm.morningSummary.collectAsStateWithLifecycle()
    val dreamEntries by lifeBuddyVm.dreamEntries.collectAsStateWithLifecycle()
    val habitLockdownConfig by lifeBuddyVm.habitLockdownConfig.collectAsStateWithLifecycle()
    val habitLockdownState by lifeBuddyVm.habitLockdownState.collectAsStateWithLifecycle()
    val pendingEmailConsentIntent by lifeBuddyVm.pendingEmailConsentIntent.collectAsStateWithLifecycle()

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
    val aiSculptState by buddyAiVm.aiSculptState.collectAsStateWithLifecycle()
    val activeAi3dProp by buddyAiVm.activeAi3dProp.collectAsStateWithLifecycle()
    val selected3dFinish by buddyAiVm.selected3dFinish.collectAsStateWithLifecycle()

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

    var selectedTab by remember { mutableStateOf(MainTab.HOME) }
    var progressSubTab by remember { mutableIntStateOf(0) }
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
                selectedTab = MainTab.HOME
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
            "sleep_lock" -> {
                sleepLockNowMillis = System.currentTimeMillis()
                sleepLockElapsedMs = SystemClock.elapsedRealtime()
                onDeepLinkConsumed()
            }
            "routines" -> {
                selectedTab = MainTab.ROUTINES
                activeOverlay = FullScreenOverlay.None
                onDeepLinkConsumed()
            }
            "rewards" -> {
                progressSubTab = 6
                selectedTab = MainTab.PROGRESS
                activeOverlay = FullScreenOverlay.None
                onDeepLinkConsumed()
            }
            "boutique" -> {
                progressSubTab = 4
                selectedTab = MainTab.PROGRESS
                activeOverlay = FullScreenOverlay.None
                onDeepLinkConsumed()
            }
            "storybooks" -> {
                progressSubTab = 3
                selectedTab = MainTab.PROGRESS
                activeOverlay = FullScreenOverlay.None
                onDeepLinkConsumed()
            }
            "cozy_room" -> {
                progressSubTab = 2
                selectedTab = MainTab.PROGRESS
                activeOverlay = FullScreenOverlay.None
                onDeepLinkConsumed()
            }
            "widget_studio" -> {
                activeOverlay = FullScreenOverlay.WidgetStudio
                onDeepLinkConsumed()
            }
            "homework_art" -> {
                progressSubTab = 7
                selectedTab = MainTab.PROGRESS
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

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                sleepLockNowMillis = System.currentTimeMillis()
                sleepLockElapsedMs = SystemClock.elapsedRealtime()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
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
        if (activeOverlay !is FullScreenOverlay.AlarmRing && sleepLockStatus.isLocked) {
            SleepLockScreen(
                childName = activeProfile.childName,
                status = sleepLockStatus,
                morningAlarms = schedules,
                sleepAudioState = sleepAudioState,
                onSelectAmbientTrack = { lifeBuddyVm.selectAmbientTrack(it) },
                onToggleAmbientAudio = { lifeBuddyVm.toggleAmbientAudio() },
                onSelectBedtimeStory = { lifeBuddyVm.selectBedtimeStory(it) },
                onToggleBedtimeStory = { lifeBuddyVm.toggleBedtimeStory() },
                onSelectStoryCadence = { lifeBuddyVm.selectStoryCadence(it) },
                onJumpStoryParagraph = { lifeBuddyVm.jumpToStoryParagraph(it) },
                onSelectSleepTimer = { lifeBuddyVm.selectSleepTimer(it) },
                onStopSleepAudio = { lifeBuddyVm.stopSleepAudio() },
                onUnlockWithParentPin = { pin ->
                    val ok = lifeBuddyVm.unlockSleepLockWithParentPin(pin)
                    if (ok) {
                        sleepLockNowMillis = System.currentTimeMillis()
                        sleepLockElapsedMs = SystemClock.elapsedRealtime()
                    }
                    ok
                }
            )
        } else if (activeOverlay !is FullScreenOverlay.AlarmRing && habitLockdownState.isLocked) {
            HabitLockdownScreen(
                childName = activeProfile.childName,
                lockdownConfig = habitLockdownConfig,
                lockdownState = habitLockdownState,
                onUnlockWithCode = { code -> lifeBuddyVm.unlockHabitLockdownWithCode(code) },
                onResendEmail = { lifeBuddyVm.resendLockdownPasscodeEmail() },
                onUnlockWithParentPin = { pin -> lifeBuddyVm.unlockHabitLockdownWithParentPin(pin) }
            )
        } else when (val overlay = activeOverlay) {
            is FullScreenOverlay.WaterCheckIn -> {
                WaterCheckInScreen(
                    requireCupPhoto = activeProfile.requireWaterPhoto,
                    videoVerificationState = waterVerificationState,
                    isOnline = isOnline,
                    onCreatePhotoTarget = { lifeBuddyVm.createPhotoCaptureTarget() },
                    onCreateVideoTarget = { lifeBuddyVm.createVideoCaptureTarget() },
                    onDeleteTempVideo = { lifeBuddyVm.deleteTempVideo(it) },
                    onVerifyWaterVideo = { bytes, mime ->
                        buddyAiVm.verifyWaterDrinkingVideo(
                            videoBytes = bytes,
                            mimeType = mime,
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
                    onVerifyActivityVideo = { bytes, mime, activity ->
                        buddyAiVm.verifyActivityVideo(
                            videoBytes = bytes,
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
                    sleepAudioState = sleepAudioState,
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
                    allowMobileDataForAi = connectivityStatus.allowMobileDataForAi,
                    onSetAllowMobileDataForAi = { lifeBuddyVm.setAllowMobileDataForAi(it) },
                    onLivePreviewProfile = { lifeBuddyVm.setLivePreviewProfile(it) },
                    onSaveProfile = { lifeBuddyVm.saveProfile(it) },
                    onUpdateScreenTimeLimit = { lifeBuddyVm.updateScreenTimeLimit(it) },
                    onUpdateSleepLockConfig = { lifeBuddyVm.updateSleepLockConfig(it) },
                    onRearmSleepLockTonight = { lifeBuddyVm.rearmSleepLockTonight() },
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
                    onBack = { activeOverlay = FullScreenOverlay.None }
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
                                        NavigationBarItem(
                                            selected = selectedTab == tab,
                                            onClick = {
                                                if (tab == MainTab.PROGRESS) progressSubTab = 0
                                                selectedTab = tab
                                            },
                                            icon = { Icon(tab.icon, contentDescription = tab.label) },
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
                                        NavigationRailItem(
                                            selected = selectedTab == tab,
                                            onClick = {
                                                if (tab == MainTab.PROGRESS) progressSubTab = 0
                                                selectedTab = tab
                                            },
                                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                                            label = { Text(tab.label) },
                                            modifier = Modifier.testTag("rail_${tab.name.lowercase()}")
                                        )
                                    }
                                }
                            }

                            Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                                when (selectedTab) {
                                    MainTab.HOME -> {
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
                                            onQuickLogWaterSip = { lifeBuddyVm.quickLogWaterSip() },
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
                                                selectedTab = MainTab.PROGRESS
                                            },
                                            onOpenCozyRoom = {
                                                progressSubTab = 2
                                                selectedTab = MainTab.PROGRESS
                                            },
                                            onOpenStorybooks = {
                                                progressSubTab = 3
                                                selectedTab = MainTab.PROGRESS
                                            },
                                            onOpenDocsAndArt = {
                                                progressSubTab = 7
                                                selectedTab = MainTab.PROGRESS
                                            },
                                            onOpenMascotBoutique = {
                                                progressSubTab = 4
                                                selectedTab = MainTab.PROGRESS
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
                                                selectedTab = MainTab.PROGRESS
                                            },
                                            onOpenWidgetStudio = {
                                                activeOverlay = FullScreenOverlay.WidgetStudio
                                            },
                                            onOpenBuddyChat = {
                                                progressSubTab = 5
                                                selectedTab = MainTab.PROGRESS
                                            },
                                            onOpenRoutines = { selectedTab = MainTab.ROUTINES },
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

                                    MainTab.WATER -> HydrationHubScreen(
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

                                    MainTab.ROUTINES -> RoutinesAndMovementScreen(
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

                                    MainTab.PROGRESS -> ProgressAndBuddyScreen(
                                        profile = activeProfile,
                                        habitLogs = habitLogs,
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
                                        onToggleVoiceCheer = { lifeBuddyVm.setVoiceCheerEnabled(it) },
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

        if (!sleepLockStatus.isLocked && !habitLockdownState.isLocked && showGuardianPinDialog) {
            GuardianPinDialog(
                onVerifyPin = { pin -> lifeBuddyVm.verifyGuardianPin(pin) },
                onUnlocked = {
                    showGuardianPinDialog = false
                    lifeBuddyVm.refreshLocalPhotos()
                    lifeBuddyVm.refreshSystemHealth()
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
    }
}
