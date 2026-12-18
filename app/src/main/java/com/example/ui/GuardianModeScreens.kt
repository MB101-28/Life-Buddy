package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.ui.theme.LucideIcons
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import com.example.guard.InstalledLaunchableApp
import com.example.model.AchievementBadge
import com.example.model.AppGuardConfig
import com.example.model.AppGuardPermissionStatus
import com.example.model.AutoDigestFrequency
import com.example.model.BuddyRewardItem
import com.example.model.CheckInPhotoRecord
import com.example.model.DEFAULT_SLEEP_LOCK_DURATION_HOURS
import com.example.model.DEFAULT_SLEEP_LOCK_START_HOUR
import com.example.model.DEFAULT_SLEEP_LOCK_START_MINUTE
import com.example.model.DailyHabitLog
import com.example.model.DailyScreenTimeState
import com.example.model.FamilyLeaderboardEntry
import com.example.model.FamilyRegistry
import com.example.model.GuardianPasscodeVaultRecord
import com.example.model.HabitLockdownConfig
import com.example.model.HabitLockdownState
import com.example.model.MAX_DAILY_SCREEN_TIME_MINUTES
import com.example.model.MAX_SLEEP_LOCK_DURATION_HOURS
import com.example.model.MIN_SLEEP_LOCK_DURATION_HOURS
import com.example.model.MetricType
import com.example.model.PasscodeVerifyResult
import com.example.model.RotatingPasscodeState
import com.example.model.RoutineCategory
import com.example.model.RoutineTask
import com.example.model.ScheduleItem
import com.example.model.ScheduleType
import com.example.model.SleepLockConfig
import com.example.model.SoundType
import com.example.model.StarRewardsState
import com.example.model.SystemHealthSnapshot
import com.example.model.TamperEvent
import com.example.model.UserProfile
import com.example.model.WeeklyWellnessReport
import com.example.model.evaluateSleepLockWindow
import com.example.model.formatClockTime
import com.example.model.formatMinutesAsHoursAndMinutes
import com.example.model.maskEmailAddress
import com.example.ui.theme.LocalWellnessPalette
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun GuardianPinDialog(
    rotatingPasscodeState: RotatingPasscodeState = RotatingPasscodeState(),
    canUnlockWithParentAccount: Boolean = false,
    onVerifyRotatingCode: (String) -> PasscodeVerifyResult = { PasscodeVerifyResult.Cooldown(15) },
    onResendRotateCode: () -> Unit = {},
    onUnlockWithParentAccount: () -> Unit = {},
    onUnlocked: () -> Unit,
    onDismiss: () -> Unit
) {
    var code by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var resendCooldownSec by remember { mutableIntStateOf(0) }
    val maskedEmail = maskEmailAddress(rotatingPasscodeState.resolvedRecipientEmail)

    androidx.compose.runtime.LaunchedEffect(resendCooldownSec) {
        if (resendCooldownSec > 0) {
            delay(1_000L)
            resendCooldownSec -= 1
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Guardian Mode") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Enter the 6-digit rotating parent passcode (#${rotatingPasscodeState.rotationSequence}) sent to $maskedEmail to manage schedules, App Guard, and privacy.",
                    style = MaterialTheme.typography.bodyMedium
                )
                OutlinedTextField(
                    value = code,
                    onValueChange = { input ->
                        if (input.length <= 6 && input.all { it.isDigit() }) {
                            code = input
                            error = null
                        }
                    },
                    label = { Text("6-Digit Rotating Passcode") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("guardian_pin_input")
                )
                if (!error.isNullOrBlank()) {
                    Text(
                        text = error!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
                OutlinedButton(
                    onClick = {
                        onResendRotateCode()
                        resendCooldownSec = 30
                        error = "New passcode rotated & sent to $maskedEmail."
                    },
                    enabled = resendCooldownSec == 0,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("guardian_dialog_resend_code_button")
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
                if (canUnlockWithParentAccount) {
                    TextButton(
                        onClick = {
                            onUnlockWithParentAccount()
                            onUnlocked()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("guardian_account_unlock_button")
                    ) {
                        Text("Continue with Signed-In Parent Account")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when (val res = onVerifyRotatingCode(code)) {
                        is PasscodeVerifyResult.Valid -> onUnlocked()
                        is PasscodeVerifyResult.Invalid -> {
                            code = ""
                            error = "Wrong code (${res.attemptsRemaining} tries left before auto-rotation)."
                        }
                        is PasscodeVerifyResult.Cooldown -> {
                            code = ""
                            error = "Cooldown active — wait ${res.remainingSeconds}s and check $maskedEmail."
                        }
                        is PasscodeVerifyResult.AutoRotatedAfterFailures -> {
                            code = ""
                            error = "Auto-rotated after 5 tries — check $maskedEmail."
                        }
                    }
                },
                enabled = code.length == 6,
                modifier = Modifier.testTag("guardian_pin_submit")
            ) {
                Text("Unlock")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GuardianDashboardScreen(
    profile: UserProfile,
    isGuestMode: Boolean,
    schedules: List<ScheduleItem>,
    routines: List<RoutineTask>,
    achievements: List<AchievementBadge>,
    localPhotos: List<CheckInPhotoRecord>,
    systemHealth: SystemHealthSnapshot,
    screenTime: DailyScreenTimeState,
    sleepLockConfig: SleepLockConfig = SleepLockConfig(),
    weeklyReport: WeeklyWellnessReport = WeeklyWellnessReport(0, 0, 0, 0, 0, 0, 0, 0),
    tamperEvents: List<TamperEvent> = emptyList(),
    starRewardsState: StarRewardsState = StarRewardsState(),
    familyRegistry: FamilyRegistry = FamilyRegistry(),
    familyLeaderboard: List<FamilyLeaderboardEntry> = emptyList(),
    habitLockdownConfig: HabitLockdownConfig = HabitLockdownConfig(),
    habitLockdownState: HabitLockdownState = HabitLockdownState(),
    appGuardConfig: AppGuardConfig = AppGuardConfig(),
    appGuardPermissions: AppGuardPermissionStatus = AppGuardPermissionStatus(),
    installedApps: List<InstalledLaunchableApp> = emptyList(),
    rotatingPasscodeState: RotatingPasscodeState = RotatingPasscodeState(),
    parentVaultRecord: GuardianPasscodeVaultRecord? = null,
    allowMobileDataForAi: Boolean = false,
    onSetAllowMobileDataForAi: (Boolean) -> Unit = {},
    onLivePreviewProfile: (UserProfile?) -> Unit,
    onSaveProfile: (UserProfile) -> Unit,
    onUpdateScreenTimeLimit: (Int) -> Unit,
    onUpdateSleepLockConfig: (SleepLockConfig) -> Unit = {},
    onStartManualSleepLockNow: () -> Unit = {},
    onRearmSleepLockTonight: () -> Unit = {},
    onSaveAppGuardConfig: (AppGuardConfig) -> Unit = {},
    onOpenOverlaySettings: () -> Unit = {},
    onOpenUsageSettings: () -> Unit = {},
    onOpenAccessibilitySettings: () -> Unit = {},
    onOpenNotificationSettings: () -> Unit = {},
    onOpenExactAlarmSettings: () -> Unit = {},
    onOpenBatterySettings: () -> Unit = {},
    onRefreshAppGuardPermissions: () -> Unit = {},
    onManualRotatePasscode: () -> Unit = {},
    onClearTamperEvents: () -> Unit = {},
    onSaveRewardItem: (BuddyRewardItem) -> Unit = {},
    onDeleteRewardItem: (String) -> Unit = {},
    onSwitchKid: (String) -> Unit = {},
    onAddKid: (String, String) -> Unit = { _, _ -> },
    onDeleteKid: (String) -> Unit = {},
    onSaveHabitLockdownConfig: (HabitLockdownConfig) -> Unit = {},
    onConnectGmailAutoSend: () -> Unit = {},
    onTriggerMissedHabitTest: () -> Unit = {},
    onUnlockHabitLockdown: () -> Unit = {},
    onSaveSchedule: (ScheduleItem) -> Unit,
    onDeleteSchedule: (String) -> Unit,
    onSaveRoutine: (RoutineTask) -> Unit,
    onDeleteRoutine: (String) -> Unit,
    onSaveAchievement: (AchievementBadge) -> Unit,
    onDeleteAchievement: (String) -> Unit,
    onApprovePhoto: (CheckInPhotoRecord) -> Unit,
    onDeletePhoto: (CheckInPhotoRecord) -> Unit,
    onDeleteAllPhotos: () -> Unit,
    onUpdatePin: (String) -> Unit,
    onRefreshHealth: () -> Unit,
    onBuildBackupJson: () -> String,
    onImportBackupJson: (String) -> Unit,
    onResetCategory: (String) -> Unit,
    onDeleteAllData: () -> Unit,
    onSignOut: () -> Unit,
    onBack: () -> Unit,
    habitLogs: List<DailyHabitLog> = emptyList(),
    onSendTestEmail: ((String, (Boolean, String) -> Unit) -> Unit)? = null,
    onSendDigestNow: ((Boolean, String) -> Unit) -> Unit = { _ -> },
    onUpdateAutoDigestFrequency: (AutoDigestFrequency) -> Unit = {}
) {
    BackHandler {
        onLivePreviewProfile(null)
        onBack()
    }

    var sectionTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Schedules", "Routines", "Customize", "Privacy", "Health", "Digest")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Guardian Mode") },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            onLivePreviewProfile(null)
                            onBack()
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(LucideIcons.ArrowLeft, contentDescription = "Exit Guardian Mode")
                    }
                }
            )
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            val contentMaxWidth = if (maxWidth >= 700.dp) 1040.dp else 680.dp
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (familyRegistry.kids.size > 1) {
                    LazyRow(
                        modifier = Modifier
                            .widthIn(max = contentMaxWidth)
                            .fillMaxWidth()
                            .testTag("guardian_quick_kid_switcher_row"),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(familyRegistry.kids, key = { it.id }) { kid ->
                            val isActive = kid.id == familyRegistry.activeKidId
                            FilterChip(
                                selected = isActive,
                                onClick = { if (!isActive) onSwitchKid(kid.id) },
                                label = { Text("${kid.avatarEmoji} ${kid.name}") },
                                modifier = Modifier.testTag("guardian_quick_kid_${kid.id}")
                            )
                        }
                    }
                }

                LazyRow(
                    modifier = Modifier
                        .widthIn(max = contentMaxWidth)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(tabs.size) { index ->
                        FilterChip(
                            selected = sectionTab == index,
                            onClick = {
                                if (index == 4) onRefreshHealth()
                                sectionTab = index
                            },
                            label = { Text(tabs[index]) },
                            modifier = Modifier.testTag("guardian_tab_$index")
                        )
                    }
                }

                when (sectionTab) {
                    0 -> GuardianSchedulesTab(
                        userId = profile.userId,
                        schedules = schedules,
                        sleepLockConfig = sleepLockConfig,
                        appGuardConfig = appGuardConfig,
                        appGuardPermissions = appGuardPermissions,
                        installedApps = installedApps,
                        onUpdateSleepLockConfig = onUpdateSleepLockConfig,
                        onStartManualSleepLockNow = onStartManualSleepLockNow,
                        onRearmSleepLockTonight = onRearmSleepLockTonight,
                        onSaveAppGuardConfig = onSaveAppGuardConfig,
                        onOpenOverlaySettings = onOpenOverlaySettings,
                        onOpenUsageSettings = onOpenUsageSettings,
                        onOpenAccessibilitySettings = onOpenAccessibilitySettings,
                        onOpenNotificationSettings = onOpenNotificationSettings,
                        onOpenExactAlarmSettings = onOpenExactAlarmSettings,
                        onOpenBatterySettings = onOpenBatterySettings,
                        onRefreshAppGuardPermissions = onRefreshAppGuardPermissions,
                        onSaveSchedule = onSaveSchedule,
                        onDeleteSchedule = onDeleteSchedule,
                        modifier = Modifier
                            .widthIn(max = contentMaxWidth)
                            .fillMaxSize()
                    )
                    1 -> GuardianRoutinesAndGoalsTab(
                        profile = profile,
                        routines = routines,
                        achievements = achievements,
                        screenTime = screenTime,
                        onSaveProfile = onSaveProfile,
                        onUpdateScreenTimeLimit = onUpdateScreenTimeLimit,
                        onSaveRoutine = onSaveRoutine,
                        onDeleteRoutine = onDeleteRoutine,
                        onSaveAchievement = onSaveAchievement,
                        onDeleteAchievement = onDeleteAchievement,
                        modifier = Modifier
                            .widthIn(max = contentMaxWidth)
                            .fillMaxSize()
                    )
                    2 -> GuardianCustomizationTab(
                        profile = profile,
                        onLivePreview = onLivePreviewProfile,
                        onSaveProfile = onSaveProfile,
                        onResetCategory = onResetCategory,
                        modifier = Modifier
                            .widthIn(max = contentMaxWidth)
                            .fillMaxSize()
                    )
                    3 -> GuardianPrivacyPhotosTab(
                        profile = profile,
                        photos = localPhotos,
                        allowMobileDataForAi = allowMobileDataForAi,
                        onSetAllowMobileDataForAi = onSetAllowMobileDataForAi,
                        onSaveProfile = onSaveProfile,
                        onApprovePhoto = onApprovePhoto,
                        onDeletePhoto = onDeletePhoto,
                        onDeleteAllPhotos = onDeleteAllPhotos,
                        onUpdatePin = onUpdatePin,
                        modifier = Modifier
                            .widthIn(max = contentMaxWidth)
                            .fillMaxSize()
                    )
                    4 -> GuardianHealthAndBackupTab(
                        health = systemHealth,
                        isGuestMode = isGuestMode,
                        onRefreshHealth = onRefreshHealth,
                        onBuildBackupJson = onBuildBackupJson,
                        onImportBackupJson = onImportBackupJson,
                        onResetCategory = onResetCategory,
                        onDeleteAllData = onDeleteAllData,
                        onSignOut = onSignOut,
                        modifier = Modifier
                            .widthIn(max = contentMaxWidth)
                            .fillMaxSize()
                    )
                    else -> GuardianReportsAndRewardsTab(
                        report = weeklyReport,
                        tamperEvents = tamperEvents,
                        starRewardsState = starRewardsState,
                        familyRegistry = familyRegistry,
                        familyLeaderboard = familyLeaderboard,
                        habitLockdownConfig = habitLockdownConfig,
                        habitLockdownState = habitLockdownState,
                        rotatingPasscodeState = rotatingPasscodeState,
                        parentVaultRecord = parentVaultRecord,
                        onClearTamperEvents = onClearTamperEvents,
                        onSaveRewardItem = onSaveRewardItem,
                        onDeleteRewardItem = onDeleteRewardItem,
                        onSwitchKid = onSwitchKid,
                        onAddKid = onAddKid,
                        onDeleteKid = onDeleteKid,
                        onSaveHabitLockdownConfig = onSaveHabitLockdownConfig,
                        onConnectGmailAutoSend = onConnectGmailAutoSend,
                        onManualRotatePasscode = onManualRotatePasscode,
                        onTriggerMissedHabitTest = onTriggerMissedHabitTest,
                        onUnlockHabitLockdown = onUnlockHabitLockdown,
                        habitLogs = habitLogs,
                        screenTime = screenTime,
                        onSendTestEmail = onSendTestEmail,
                        onSendDigestNow = onSendDigestNow,
                        onUpdateAutoDigestFrequency = onUpdateAutoDigestFrequency,
                        modifier = Modifier
                            .widthIn(max = contentMaxWidth)
                            .fillMaxSize()
                    )
                }
            }
        }
    }
}

@Composable
private fun GuardianSchedulesTab(
    userId: String,
    schedules: List<ScheduleItem>,
    sleepLockConfig: SleepLockConfig,
    appGuardConfig: AppGuardConfig,
    appGuardPermissions: AppGuardPermissionStatus,
    installedApps: List<InstalledLaunchableApp>,
    onUpdateSleepLockConfig: (SleepLockConfig) -> Unit,
    onStartManualSleepLockNow: () -> Unit,
    onRearmSleepLockTonight: () -> Unit,
    onSaveAppGuardConfig: (AppGuardConfig) -> Unit,
    onOpenOverlaySettings: () -> Unit,
    onOpenUsageSettings: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onRefreshAppGuardPermissions: () -> Unit,
    onSaveSchedule: (ScheduleItem) -> Unit,
    onDeleteSchedule: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalWellnessPalette.current
    var editingItem by remember { mutableStateOf<ScheduleItem?>(null) }
    var editingSleepLock by remember { mutableStateOf(false) }
    var showShieldGateDialog by remember { mutableStateOf(false) }
    val sleepLockStatus = remember(sleepLockConfig) {
        evaluateSleepLockWindow(sleepLockConfig, System.currentTimeMillis())
    }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = palette.sleepSoft),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("guardian_sleep_lock_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Night Sleep Lock",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = if (sleepLockConfig.enabled) {
                                    "Locks at ${sleepLockConfig.formattedStartTime()} • Auto-unlocks ${sleepLockConfig.formattedUnlockTime()} (${sleepLockConfig.clampedDurationHours}h)"
                                } else {
                                    "Paused — toggle on to auto-lock at bedtime"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = sleepLockConfig.enabled,
                            onCheckedChange = { enabled ->
                                onUpdateSleepLockConfig(sleepLockConfig.copy(enabled = enabled))
                            },
                            modifier = Modifier.testTag("sleep_lock_enabled_switch")
                        )
                    }

                    if (sleepLockStatus.isOverriddenTonight) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Unlocked early for tonight",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            OutlinedButton(
                                onClick = onRearmSleepLockTonight,
                                modifier = Modifier.height(44.dp)
                            ) {
                                Text("Re-lock Tonight")
                            }
                        }
                    }

                    Button(
                        onClick = {
                            onRefreshAppGuardPermissions()
                            if (appGuardPermissions.isAllShieldsLiveReady) {
                                onStartManualSleepLockNow()
                            } else {
                                showShieldGateDialog = true
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("start_8h_sleep_lock_now_button")
                    ) {
                        Icon(LucideIcons.Moon, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (sleepLockStatus.isManualLockActive) {
                                "🌙 Reset & Lock All Apps for 8 Hours Now"
                            } else {
                                "🌙 Start 8-Hour Sleep Lock Now"
                            }
                        )
                    }

                    OutlinedButton(
                        onClick = { editingSleepLock = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("edit_sleep_lock_button")
                    ) {
                        Icon(LucideIcons.Pencil, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Edit Sleep Lock Time & Duration")
                    }
                }
            }
        }

        item {
            GuardianAppGuardCard(
                appGuardConfig = appGuardConfig,
                permissions = appGuardPermissions,
                installedApps = installedApps,
                onUpdateConfig = onSaveAppGuardConfig,
                onOpenOverlaySettings = onOpenOverlaySettings,
                onOpenUsageSettings = onOpenUsageSettings,
                onOpenAccessibilitySettings = onOpenAccessibilitySettings,
                onOpenNotificationSettings = onOpenNotificationSettings,
                onOpenExactAlarmSettings = onOpenExactAlarmSettings,
                onOpenBatterySettings = onOpenBatterySettings,
                onRefreshPermissions = onRefreshAppGuardPermissions
            )
        }

        item {
            Button(
                onClick = {
                    editingItem = ScheduleItem(
                        id = "sched_${System.currentTimeMillis()}",
                        userId = userId,
                        type = ScheduleType.HYDRATION.name,
                        label = "Water Break",
                        message = "Time for a refreshing water break!",
                        hour = 13L,
                        minute = 0L
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("add_schedule_button")
            ) {
                Icon(LucideIcons.Plus, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Add Reminder / Alarm")
            }
        }

        items(schedules, key = { it.id }) { item ->
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "${item.formattedTime()} • ${item.resolvedSound().label} • Snooze ${item.snoozeInt()}m",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Switch(
                            checked = item.enabled,
                            onCheckedChange = { onSaveSchedule(item.copy(enabled = it)) }
                        )
                        IconButton(onClick = { editingItem = item }, modifier = Modifier.size(48.dp)) {
                            Icon(LucideIcons.Pencil, contentDescription = "Edit schedule", modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { onDeleteSchedule(item.id) }, modifier = Modifier.size(48.dp)) {
                            Icon(LucideIcons.Trash2, contentDescription = "Delete schedule", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }

    editingItem?.let { item ->
        ScheduleEditorDialog(
            initial = item,
            onSave = { updated ->
                onSaveSchedule(updated)
                editingItem = null
            },
            onDismiss = { editingItem = null }
        )
    }

    if (editingSleepLock) {
        SleepLockEditorDialog(
            initial = sleepLockConfig,
            onSave = { updated ->
                onUpdateSleepLockConfig(updated)
                editingSleepLock = false
            },
            onDismiss = { editingSleepLock = false }
        )
    }

    if (showShieldGateDialog) {
        val overlayOk = appGuardPermissions.overlayGranted
        val a11yOk = appGuardPermissions.accessibilityEnabled && appGuardPermissions.accessibilityBoundLive
        val usageOk = appGuardPermissions.usageStatsGranted
        val readyCount = (if (overlayOk) 1 else 0) + (if (a11yOk) 1 else 0) + (if (usageOk) 1 else 0)
        val allReady = appGuardPermissions.isAllShieldsLiveReady
        AlertDialog(
            onDismissRequest = { showShieldGateDialog = false },
            title = {
                Text(
                    if (allReady) {
                        "🛡️ All 3 Shields Ready (3/3)"
                    } else {
                        "🛡️ Enable All 3 Shields First ($readyCount/3)"
                    }
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.testTag("guardian_shield_gate_dialog")
                ) {
                    Text(
                        text = if (allReady) {
                            "All 3 Android shields are active! Home, Recents, and other apps will stay locked."
                        } else {
                            "All 3 shields must be ON before starting Sleep Lock so pressing Home or Recents cannot open other apps:"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (!overlayOk) {
                        OutlinedButton(
                            onClick = onOpenOverlaySettings,
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) { Text("1. Enable Display Over Other Apps") }
                    }
                    if (!a11yOk) {
                        OutlinedButton(
                            onClick = onOpenAccessibilitySettings,
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text(
                                if (appGuardPermissions.needsAccessibilityRebind) {
                                    "2. Re-enable Accessibility (Toggle OFF/ON)"
                                } else {
                                    "2. Enable App Guard Accessibility"
                                }
                            )
                        }
                    }
                    if (!usageOk) {
                        OutlinedButton(
                            onClick = onOpenUsageSettings,
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) { Text("3. Enable Usage Access Monitor") }
                    }
                    OutlinedButton(
                        onClick = onRefreshAppGuardPermissions,
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) { Text("🔄 Refresh Shield Check") }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showShieldGateDialog = false
                        onStartManualSleepLockNow()
                    },
                    enabled = allReady,
                    modifier = Modifier.testTag("guardian_shield_gate_confirm_button")
                ) {
                    Text(if (allReady) "Start 8h Sleep Lock" else "Waiting ($readyCount/3)")
                }
            },
            dismissButton = {
                TextButton(onClick = { showShieldGateDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SleepLockEditorDialog(
    initial: SleepLockConfig,
    onSave: (SleepLockConfig) -> Unit,
    onDismiss: () -> Unit
) {
    var startHour by remember { mutableIntStateOf(initial.clampedStartHour) }
    var startMinute by remember { mutableIntStateOf(initial.clampedStartMinute) }
    var durationHours by remember { mutableIntStateOf(initial.clampedDurationHours) }
    var enabled by remember { mutableStateOf(initial.enabled) }

    val unlockHour = (startHour + durationHours) % 24
    val previewStart = formatClockTime(startHour, startMinute)
    val previewEnd = formatClockTime(unlockHour, startMinute)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Configure Night Sleep Lock") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Automatic Sleep Lock", style = MaterialTheme.typography.titleSmall)
                    Switch(checked = enabled, onCheckedChange = { enabled = it })
                }

                Text(
                    text = "Locks at $previewStart → Unlocks at $previewEnd ($durationHours hours)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Start Hour", style = MaterialTheme.typography.labelMedium)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedButton(onClick = { startHour = (startHour + 23) % 24 }) { Text("-") }
                            Text(" %02d ".format(startHour), style = MaterialTheme.typography.titleLarge)
                            OutlinedButton(onClick = { startHour = (startHour + 1) % 24 }) { Text("+") }
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Min", style = MaterialTheme.typography.labelMedium)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedButton(onClick = { startMinute = (startMinute + 45) % 60 }) { Text("-") }
                            Text(" %02d ".format(startMinute), style = MaterialTheme.typography.titleLarge)
                            OutlinedButton(onClick = { startMinute = (startMinute + 15) % 60 }) { Text("+") }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Sleep Lock Duration: $durationHours hours", style = MaterialTheme.typography.labelLarge)
                    Slider(
                        value = durationHours.toFloat(),
                        onValueChange = {
                            durationHours = it.roundToInt().coerceIn(
                                MIN_SLEEP_LOCK_DURATION_HOURS,
                                MAX_SLEEP_LOCK_DURATION_HOURS
                            )
                        },
                        valueRange = MIN_SLEEP_LOCK_DURATION_HOURS.toFloat()..MAX_SLEEP_LOCK_DURATION_HOURS.toFloat(),
                        steps = MAX_SLEEP_LOCK_DURATION_HOURS - MIN_SLEEP_LOCK_DURATION_HOURS - 1
                    )
                }

                TextButton(
                    onClick = {
                        enabled = true
                        startHour = DEFAULT_SLEEP_LOCK_START_HOUR
                        startMinute = DEFAULT_SLEEP_LOCK_START_MINUTE
                        durationHours = DEFAULT_SLEEP_LOCK_DURATION_HOURS
                    }
                ) {
                    Text("Reset to Default (11:00 PM for 8 hours)")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        initial.copy(
                            enabled = enabled,
                            startHour = startHour,
                            startMinute = startMinute,
                            durationHours = durationHours
                        )
                    )
                },
                modifier = Modifier.testTag("save_sleep_lock_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun ScheduleEditorDialog(
    initial: ScheduleItem,
    onSave: (ScheduleItem) -> Unit,
    onDismiss: () -> Unit
) {
    var type by remember { mutableStateOf(initial.resolvedType()) }
    var label by remember { mutableStateOf(initial.label) }
    var message by remember { mutableStateOf(initial.message) }
    var hour by remember { mutableIntStateOf(initial.hourInt()) }
    var minute by remember { mutableIntStateOf(initial.minuteInt()) }
    var weekdays by remember { mutableStateOf(initial.weekdays.map { it.toInt() }.toSet()) }
    var sound by remember { mutableStateOf(initial.resolvedSound()) }
    var vibrate by remember { mutableStateOf(initial.vibrate) }
    var snooze by remember { mutableIntStateOf(initial.snoozeInt()) }

    val dayLabels = listOf(1 to "M", 2 to "T", 3 to "W", 4 to "T", 5 to "F", 6 to "S", 7 to "S")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Configure Reminder") },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(ScheduleType.entries) { st ->
                            FilterChip(
                                selected = type == st,
                                onClick = { type = st },
                                label = { Text(st.label) }
                            )
                        }
                    }
                }
                item {
                    OutlinedTextField(
                        value = label,
                        onValueChange = { label = it.take(60) },
                        label = { Text("Label") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        value = message,
                        onValueChange = { message = it.take(160) },
                        label = { Text("Reminder Message") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Hour", style = MaterialTheme.typography.labelMedium)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                OutlinedButton(onClick = { hour = (hour + 23) % 24 }) { Text("-") }
                                Text(" %02d ".format(hour), style = MaterialTheme.typography.titleLarge)
                                OutlinedButton(onClick = { hour = (hour + 1) % 24 }) { Text("+") }
                            }
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Min", style = MaterialTheme.typography.labelMedium)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                OutlinedButton(onClick = { minute = (minute + 55) % 60 }) { Text("-") }
                                Text(" %02d ".format(minute), style = MaterialTheme.typography.titleLarge)
                                OutlinedButton(onClick = { minute = (minute + 5) % 60 }) { Text("+") }
                            }
                        }
                    }
                }
                item {
                    Text("Repeat Days", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        items(dayLabels) { (dayNum, letter) ->
                            FilterChip(
                                selected = dayNum in weekdays,
                                onClick = {
                                    weekdays = if (dayNum in weekdays && weekdays.size > 1) {
                                        weekdays - dayNum
                                    } else {
                                        weekdays + dayNum
                                    }
                                },
                                label = { Text(letter) }
                            )
                        }
                    }
                }
                item {
                    Text("Sound", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(SoundType.entries) { st ->
                            FilterChip(
                                selected = sound == st,
                                onClick = { sound = st },
                                label = { Text(st.label) }
                            )
                        }
                    }
                }
                item {
                    Text("Snooze Duration: $snooze min", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = snooze.toFloat(),
                        onValueChange = { snooze = it.roundToInt().coerceIn(1, 30) },
                        valueRange = 1f..30f
                    )
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Gentle Vibration")
                        Switch(checked = vibrate, onCheckedChange = { vibrate = it })
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    initial.copy(
                        type = type.name,
                        label = label.ifBlank { type.label },
                        message = message,
                        hour = hour.toLong(),
                        minute = minute.toLong(),
                        weekdays = weekdays.sorted().map { it.toLong() },
                        soundType = sound.name,
                        vibrate = vibrate,
                        snoozeMinutes = snooze.toLong()
                    )
                )
            }) {
                Text("Save")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun GuardianRoutinesAndGoalsTab(
    profile: UserProfile,
    routines: List<RoutineTask>,
    achievements: List<AchievementBadge>,
    screenTime: DailyScreenTimeState,
    onSaveProfile: (UserProfile) -> Unit,
    onUpdateScreenTimeLimit: (Int) -> Unit,
    onSaveRoutine: (RoutineTask) -> Unit,
    onDeleteRoutine: (String) -> Unit,
    onSaveAchievement: (AchievementBadge) -> Unit,
    onDeleteAchievement: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalWellnessPalette.current
    var newTaskTitle by remember { mutableStateOf("") }
    var newTaskEmoji by remember { mutableStateOf("✨") }
    var newTaskCat by remember { mutableStateOf(RoutineCategory.MORNING) }
    var weeklyGoal by remember(profile.weeklyGoalDays) { mutableIntStateOf(profile.weeklyGoalDays.toInt()) }
    var screenLimitMinutes by remember(screenTime.clampedLimitMinutes) {
        mutableIntStateOf(screenTime.clampedLimitMinutes)
    }
    var positiveMsg by remember(profile.positiveMessage) { mutableStateOf(profile.positiveMessage) }
    var rewardText by remember(profile.familyRewardText) { mutableStateOf(profile.familyRewardText) }

    var newBadgeTitle by remember { mutableStateOf("") }
    var newBadgeReward by remember { mutableStateOf("") }

    val sortedRoutines = remember(routines) { routines.sortedBy { it.sortOrder } }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = palette.creamSurface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Add Custom Routine Task", style = MaterialTheme.typography.titleMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(RoutineCategory.entries) { cat ->
                            FilterChip(
                                selected = newTaskCat == cat,
                                onClick = { newTaskCat = cat },
                                label = { Text(cat.label) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = newTaskEmoji,
                            onValueChange = { newTaskEmoji = it.take(4) },
                            label = { Text("Emoji") },
                            singleLine = true,
                            modifier = Modifier.width(84.dp)
                        )
                        OutlinedTextField(
                            value = newTaskTitle,
                            onValueChange = { newTaskTitle = it.take(80) },
                            label = { Text("Task name") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Button(
                        onClick = {
                            if (newTaskTitle.isNotBlank()) {
                                val nextOrder = (sortedRoutines.maxOfOrNull { it.sortOrder } ?: 0L) + 1L
                                onSaveRoutine(
                                    RoutineTask(
                                        id = "routine_${System.currentTimeMillis()}",
                                        userId = profile.userId,
                                        category = newTaskCat.name,
                                        title = newTaskTitle.trim(),
                                        emoji = newTaskEmoji.ifBlank { "✨" },
                                        sortOrder = nextOrder
                                    )
                                )
                                newTaskTitle = ""
                            }
                        },
                        enabled = newTaskTitle.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Add Task")
                    }
                }
            }
        }

        items(sortedRoutines.size, key = { sortedRoutines[it].id }) { index ->
            val task = sortedRoutines[index]
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(task.title, style = MaterialTheme.typography.titleMedium)
                        Text(task.resolvedCategory().label, style = MaterialTheme.typography.labelMedium)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                if (index > 0) {
                                    val prev = sortedRoutines[index - 1]
                                    onSaveRoutine(task.copy(sortOrder = prev.sortOrder))
                                    onSaveRoutine(prev.copy(sortOrder = task.sortOrder))
                                }
                            },
                            enabled = index > 0
                        ) {
                            Icon(LucideIcons.ArrowUp, contentDescription = "Move up")
                        }
                        IconButton(
                            onClick = {
                                if (index < sortedRoutines.lastIndex) {
                                    val next = sortedRoutines[index + 1]
                                    onSaveRoutine(task.copy(sortOrder = next.sortOrder))
                                    onSaveRoutine(next.copy(sortOrder = task.sortOrder))
                                }
                            },
                            enabled = index < sortedRoutines.lastIndex
                        ) {
                            Icon(LucideIcons.ArrowDown, contentDescription = "Move down")
                        }
                        Switch(
                            checked = task.enabled,
                            onCheckedChange = { onSaveRoutine(task.copy(enabled = it)) }
                        )
                        IconButton(onClick = { onDeleteRoutine(task.id) }) {
                            Icon(LucideIcons.Trash2, contentDescription = "Delete task", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Goals, Encouragement & Family Rewards", style = MaterialTheme.typography.titleMedium)
                    Text("Weekly Goal: $weeklyGoal day(s)", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = weeklyGoal.toFloat(),
                        onValueChange = { weeklyGoal = it.roundToInt().coerceIn(1, 7) },
                        valueRange = 1f..7f
                    )
                    OutlinedTextField(
                        value = positiveMsg,
                        onValueChange = { positiveMsg = it.take(160) },
                        label = { Text("Motivational Dashboard Message") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = rewardText,
                        onValueChange = { rewardText = it.take(160) },
                        label = { Text("Optional Family Reward") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            onSaveProfile(
                                profile.copy(
                                    weeklyGoalDays = weeklyGoal.toLong(),
                                    positiveMessage = positiveMsg,
                                    familyRewardText = rewardText
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Save Goals & Messages")
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Daily Screen Time Cap (Max 5 Hours)", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Current cap: ${formatMinutesAsHoursAndMinutes(screenLimitMinutes)} / ${formatMinutesAsHoursAndMinutes(MAX_DAILY_SCREEN_TIME_MINUTES)} (5h max)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "LifeBuddy enforces a hard 5-hour daily ceiling. When reached, the child can clear today's counter with a 10-minute healthy activity + short Gemini check-in clip.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Slider(
                        value = screenLimitMinutes.toFloat(),
                        onValueChange = { raw ->
                            val snapped = ((raw / 15f).roundToInt() * 15).coerceIn(30, MAX_DAILY_SCREEN_TIME_MINUTES)
                            screenLimitMinutes = snapped
                        },
                        valueRange = 30f..MAX_DAILY_SCREEN_TIME_MINUTES.toFloat(),
                        steps = 17,
                        modifier = Modifier.testTag("guardian_screen_limit_slider")
                    )
                    Button(
                        onClick = { onUpdateScreenTimeLimit(screenLimitMinutes) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("save_screen_limit_button")
                    ) {
                        Text("Save Screen Time Cap")
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = palette.creamSurface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Add Achievement Badge", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = newBadgeTitle,
                        onValueChange = { newBadgeTitle = it.take(60) },
                        label = { Text("Badge Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newBadgeReward,
                        onValueChange = { newBadgeReward = it.take(120) },
                        label = { Text("Reward Note (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            if (newBadgeTitle.isNotBlank()) {
                                onSaveAchievement(
                                    AchievementBadge(
                                        id = "badge_${System.currentTimeMillis()}",
                                        userId = profile.userId,
                                        title = newBadgeTitle.trim(),
                                        description = "Reach 3 positive habit check-ins!",
                                        emoji = "🏅",
                                        targetCount = 3L,
                                        metricType = MetricType.WATER.name,
                                        rewardNote = newBadgeReward.trim()
                                    )
                                )
                                newBadgeTitle = ""
                                newBadgeReward = ""
                            }
                        },
                        enabled = newBadgeTitle.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Create Badge")
                    }
                }
            }
        }

        items(achievements, key = { it.id }) { badge ->
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${badge.emoji} ${badge.title}", style = MaterialTheme.typography.titleMedium)
                        Text(badge.rewardNote.ifBlank { badge.description }, style = MaterialTheme.typography.bodyMedium)
                    }
                    IconButton(onClick = { onDeleteAchievement(badge.id) }) {
                        Icon(LucideIcons.Trash2, contentDescription = "Delete badge", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}
