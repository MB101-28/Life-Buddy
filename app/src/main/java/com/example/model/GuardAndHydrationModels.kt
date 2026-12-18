package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

const val DEFAULT_PARENT_GUARDIAN_EMAIL = "munezeroboncoeur4@gmail.com"
const val MAX_FAILED_PASSCODE_ATTEMPTS = 5
const val PASSCODE_COOLDOWN_MILLIS = 15_000L

// =====================================================================
// Hydration Streak Domain Models & Evaluator
// =====================================================================

data class HydrationStreakDay(
    val dateKey: String,
    val shortDayLabel: String,
    val completedCups: Int,
    val targetCups: Int,
    val goalMet: Boolean
)

data class HydrationStreakState(
    val currentStreakDays: Int = 0,
    val longestStreakDays: Int = 0,
    val todayCompletedCups: Int = 0,
    val todayTargetCups: Int = 3,
    val goalMetToday: Boolean = false,
    val recentSevenDays: List<HydrationStreakDay> = emptyList()
)

fun evaluateHydrationStreak(
    logs: List<DailyHabitLog>,
    todayKey: String,
    dailyTargetCups: Int
): HydrationStreakState {
    val target = dailyTargetCups.coerceAtLeast(1)
    val logByDate = logs.associateBy { it.dateKey }
    val todayCups = (logByDate[todayKey]?.waterCompletedCount ?: 0L).toInt().coerceAtLeast(0)
    val goalMetToday = todayCups >= target

    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
    val shortDayFmt = SimpleDateFormat("EEE", Locale.US)

    fun parseCalendar(dateKey: String): Calendar? = runCatching {
        val parsed = sdf.parse(dateKey) ?: return@runCatching null
        Calendar.getInstance().apply {
            time = parsed
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }.getOrNull()

    fun keyFor(cal: Calendar): String = sdf.format(cal.time)

    val todayCal = parseCalendar(todayKey)
    val recentSeven = if (todayCal != null) {
        (6 downTo 0).map { daysAgo ->
            val c = (todayCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -daysAgo) }
            val k = keyFor(c)
            val cups = (logByDate[k]?.waterCompletedCount ?: 0L).toInt().coerceAtLeast(0)
            HydrationStreakDay(
                dateKey = k,
                shortDayLabel = shortDayFmt.format(c.time).take(2),
                completedCups = cups,
                targetCups = target,
                goalMet = cups >= target
            )
        }
    } else {
        emptyList()
    }

    var currentStreak = 0
    if (todayCal != null) {
        val cursor = (todayCal.clone() as Calendar).apply {
            if (!goalMetToday) add(Calendar.DAY_OF_YEAR, -1)
        }
        var guard = 0
        while (guard < 400) {
            val key = keyFor(cursor)
            val cups = (logByDate[key]?.waterCompletedCount ?: 0L).toInt().coerceAtLeast(0)
            if (cups >= target) {
                currentStreak += 1
                cursor.add(Calendar.DAY_OF_YEAR, -1)
                guard += 1
            } else {
                break
            }
        }
    }

    val metCalendars = logs
        .filter { it.waterCompletedCount >= target.toLong() }
        .mapNotNull { log -> parseCalendar(log.dateKey)?.let { log.dateKey to it } }
        .distinctBy { it.first }
        .sortedBy { it.first }

    var longestStreak = currentStreak
    var runLength = 0
    var prevCal: Calendar? = null
    for ((_, cal) in metCalendars) {
        if (prevCal == null) {
            runLength = 1
        } else {
            val expectedNext = (prevCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
            runLength = if (keyFor(expectedNext) == keyFor(cal)) runLength + 1 else 1
        }
        if (runLength > longestStreak) longestStreak = runLength
        prevCal = cal
    }

    return HydrationStreakState(
        currentStreakDays = currentStreak,
        longestStreakDays = longestStreak.coerceAtLeast(currentStreak),
        todayCompletedCups = todayCups,
        todayTargetCups = target,
        goalMetToday = goalMetToday,
        recentSevenDays = recentSeven
    )
}

// =====================================================================
// Rotating One-Time Parent Passcode & Cloud Vault
// =====================================================================

enum class PasscodeRotationReason(val label: String) {
    INITIAL_SETUP("Initial Parent Setup"),
    SLEEP_LOCK_START("Sleep Lock Activated"),
    HABIT_LOCKDOWN_START("Habit Lockdown Triggered"),
    APP_GUARD_TRIGGER("App Guard Triggered"),
    POST_UNLOCK_ROTATION("Rotated After Unlock"),
    FAILED_ATTEMPTS_ROTATION("Auto-Rotated After Failed Attempts"),
    MANUAL_ROTATE("Parent Manual Rotation");

    companion object {
        fun fromRaw(raw: String?): PasscodeRotationReason =
            entries.firstOrNull { it.name == raw } ?: INITIAL_SETUP
    }
}

enum class LockScope(val label: String) {
    NONE("Unlocked"),
    SLEEP_LOCK("Bedtime Sleep Lock"),
    HABIT_LOCKDOWN("Habit Lockdown"),
    APP_GUARD("Device App Guard");

    companion object {
        fun fromRaw(raw: String?): LockScope =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

data class RotatingPasscodeState(
    val recipientEmail: String = DEFAULT_PARENT_GUARDIAN_EMAIL,
    val activeCodeHash: String = "",
    val previousCodeHashes: List<String> = emptyList(),
    val rotationSequence: Int = 0,
    val lastRotationReason: PasscodeRotationReason = PasscodeRotationReason.INITIAL_SETUP,
    val lockScope: LockScope = LockScope.NONE,
    val failedAttemptsSinceRotation: Int = 0,
    val cooldownUntilMillis: Long = 0L,
    val lastRotatedAtMillis: Long = 0L,
    val lastEmailSentTo: String = DEFAULT_PARENT_GUARDIAN_EMAIL,
    val lastEmailStatus: String = "",
    val lastEmailSentMillis: Long = 0L,
    val pendingEmailDelivery: Boolean = false,
    val pendingEmailCode: String = "",
    val vaultCodeSynced: Boolean = false
) {
    val resolvedRecipientEmail: String
        get() = recipientEmail.trim().takeIf { isValidEmailFormat(it) } ?: DEFAULT_PARENT_GUARDIAN_EMAIL

    val isEmailDeliveredForCurrentCode: Boolean
        get() = !pendingEmailDelivery && lastEmailSentMillis > 0L && activeCodeHash.isNotBlank()
}

fun formatChildPasscodeStatusBadge(state: RotatingPasscodeState): String {
    val seq = state.rotationSequence.coerceAtLeast(1)
    val masked = maskEmailAddress(state.resolvedRecipientEmail)
    return when {
        state.isEmailDeliveredForCurrentCode ->
            "🔑 Code #$seq emailed to $masked"
        state.vaultCodeSynced ->
            "⏳ Code #$seq email pending ($masked) • Saved in Parent Cloud Vault"
        else ->
            "⏳ Code #$seq delivery pending ($masked) — finish email setup in Guardian Mode"
    }
}

@Keep
@IgnoreExtraProperties
data class GuardianPasscodeVaultRecord(
    val userId: String = "",
    val recipientEmail: String = DEFAULT_PARENT_GUARDIAN_EMAIL,
    val activeCode: String = "",
    val activeCodeHash: String = "",
    val rotationSequence: Long = 0L,
    val lastRotationReason: String = PasscodeRotationReason.INITIAL_SETUP.name,
    val lockScope: String = LockScope.NONE.name,
    val emailDelivered: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

fun maskEmailAddress(email: String): String {
    val trimmed = email.trim().ifBlank { DEFAULT_PARENT_GUARDIAN_EMAIL }
    val atIdx = trimmed.indexOf('@')
    if (atIdx <= 1) return trimmed
    val prefix = trimmed.substring(0, 2)
    val domain = trimmed.substring(atIdx)
    return "$prefix•••$domain"
}

fun generateFreshRotatingCode(
    previousHashes: List<String>,
    existingActiveHash: String = ""
): String {
    val blocked = (previousHashes + existingActiveHash).filter { it.isNotBlank() }.toSet()
    repeat(32) {
        val candidate = generateSixDigitLockdownCode()
        if (sha256Hex(candidate) !in blocked) {
            return candidate
        }
    }
    return generateSixDigitLockdownCode()
}

fun rotatePasscodeState(
    current: RotatingPasscodeState,
    reason: PasscodeRotationReason,
    lockScope: LockScope,
    nowMillis: Long = System.currentTimeMillis(),
    explicitCode: String? = null
): Pair<RotatingPasscodeState, String> {
    val newCode = explicitCode
        ?.trim()
        ?.takeIf { it.length == 6 && it.all { ch -> ch.isDigit() } && sha256Hex(it) != current.activeCodeHash }
        ?: generateFreshRotatingCode(current.previousCodeHashes, current.activeCodeHash)
    val newHash = sha256Hex(newCode)
    val updatedHistory = buildList {
        if (current.activeCodeHash.isNotBlank()) add(current.activeCodeHash)
        addAll(current.previousCodeHashes)
    }.distinct().take(20)
    val recipient = current.resolvedRecipientEmail
    val nextState = current.copy(
        recipientEmail = recipient,
        activeCodeHash = newHash,
        previousCodeHashes = updatedHistory,
        rotationSequence = (current.rotationSequence + 1).coerceAtMost(999_999),
        lastRotationReason = reason,
        lockScope = lockScope,
        failedAttemptsSinceRotation = 0,
        cooldownUntilMillis = 0L,
        lastRotatedAtMillis = nowMillis,
        lastEmailSentTo = recipient,
        lastEmailStatus = "Rotating one-time code #${current.rotationSequence + 1} for ${maskEmailAddress(recipient)}...",
        pendingEmailDelivery = true,
        pendingEmailCode = newCode,
        vaultCodeSynced = false
    )
    return nextState to newCode
}

sealed interface PasscodeVerifyResult {
    data class Valid(
        val rotatedState: RotatingPasscodeState,
        val newStandbyCode: String
    ) : PasscodeVerifyResult

    data class Invalid(
        val updatedState: RotatingPasscodeState,
        val attemptsRemaining: Int
    ) : PasscodeVerifyResult

    data class Cooldown(
        val remainingSeconds: Int
    ) : PasscodeVerifyResult

    data class AutoRotatedAfterFailures(
        val rotatedState: RotatingPasscodeState,
        val newCode: String
    ) : PasscodeVerifyResult
}

fun verifyAndRotateOnAttempt(
    enteredCode: String,
    current: RotatingPasscodeState,
    reasonOnUnlock: PasscodeRotationReason = PasscodeRotationReason.POST_UNLOCK_ROTATION,
    nextScopeOnUnlock: LockScope = LockScope.NONE,
    nowMillis: Long = System.currentTimeMillis()
): PasscodeVerifyResult {
    if (nowMillis < current.cooldownUntilMillis) {
        val remSec = (((current.cooldownUntilMillis - nowMillis) + 999L) / 1000L).toInt().coerceAtLeast(1)
        return PasscodeVerifyResult.Cooldown(remSec)
    }
    val trimmed = enteredCode.trim()
    val validFormat = trimmed.length == 6 && trimmed.all { it.isDigit() }
    val matches = validFormat && current.activeCodeHash.isNotBlank() && sha256Hex(trimmed) == current.activeCodeHash
    if (matches) {
        val (rotated, newCode) = rotatePasscodeState(
            current = current,
            reason = reasonOnUnlock,
            lockScope = nextScopeOnUnlock,
            nowMillis = nowMillis
        )
        return PasscodeVerifyResult.Valid(rotatedState = rotated, newStandbyCode = newCode)
    }
    val nextFailures = current.failedAttemptsSinceRotation + 1
    return if (nextFailures >= MAX_FAILED_PASSCODE_ATTEMPTS) {
        val (rotated, newCode) = rotatePasscodeState(
            current = current.copy(cooldownUntilMillis = nowMillis + PASSCODE_COOLDOWN_MILLIS),
            reason = PasscodeRotationReason.FAILED_ATTEMPTS_ROTATION,
            lockScope = current.lockScope,
            nowMillis = nowMillis
        )
        val cooldownApplied = rotated.copy(
            cooldownUntilMillis = nowMillis + PASSCODE_COOLDOWN_MILLIS,
            lastEmailStatus = "5 wrong attempts — rotated to code #${rotated.rotationSequence}; delivering to ${maskEmailAddress(current.resolvedRecipientEmail)}..."
        )
        PasscodeVerifyResult.AutoRotatedAfterFailures(
            rotatedState = cooldownApplied,
            newCode = newCode
        )
    } else {
        val remaining = (MAX_FAILED_PASSCODE_ATTEMPTS - nextFailures).coerceAtLeast(1)
        PasscodeVerifyResult.Invalid(
            updatedState = current.copy(failedAttemptsSinceRotation = nextFailures),
            attemptsRemaining = remaining
        )
    }
}

// =====================================================================
// Whole-Phone App Guard Configuration & Package Policy
// =====================================================================

data class AppGuardConfig(
    val enabled: Boolean = true,
    val blockAllOtherAppsDuringSleep: Boolean = true,
    val blockOtherAppsDuringHabitLockdown: Boolean = true,
    val lockDeviceSettingsDuringLock: Boolean = true,
    val lockedExtraPackages: Set<String> = emptySet(),
    val allowlistedPackages: Set<String> = emptySet()
)

data class AppGuardPermissionStatus(
    val overlayGranted: Boolean = false,
    val usageStatsGranted: Boolean = false,
    val accessibilityEnabled: Boolean = false,
    val notificationsGranted: Boolean = false,
    val exactAlarmAllowed: Boolean = false,
    val accessibilityBoundLive: Boolean = false,
    val batteryOptimizationIgnored: Boolean = true,
    val isLockTaskPinned: Boolean = false,
    val lastOverlayAttachError: String = ""
) {
    val isWholePhoneGuardReady: Boolean
        get() = overlayGranted && (accessibilityEnabled || usageStatsGranted)

    val canBlockOtherAppsReliably: Boolean
        get() = overlayGranted && accessibilityEnabled && accessibilityBoundLive

    val isFullHardenedGuardReady: Boolean
        get() = overlayGranted && accessibilityEnabled && usageStatsGranted

    val isAllShieldsLiveReady: Boolean
        get() = overlayGranted && accessibilityEnabled && accessibilityBoundLive && usageStatsGranted

    val missingCoreCount: Int
        get() = listOf(overlayGranted, accessibilityEnabled, usageStatsGranted).count { !it }

    val coreReadyCount: Int
        get() = 3 - missingCoreCount

    val needsAccessibilityRebind: Boolean
        get() = accessibilityEnabled && !accessibilityBoundLive
}

private val ALWAYS_ALLOWLISTED_SYSTEM_PACKAGES = setOf(
    "android",
    "com.android.systemui",
    "com.android.phone",
    "com.android.server.telecom",
    "com.android.incallui",
    "com.android.dialer",
    "com.google.android.dialer",
    "com.samsung.android.dialer",
    "com.samsung.android.incallui",
    "com.android.emergency",
    "com.google.android.gms"
)

private val SETTINGS_AND_TAMPER_PACKAGES = setOf(
    "com.android.settings",
    "com.samsung.android.settings",
    "com.miui.securitycenter",
    "com.coloros.safecenter",
    "com.oplus.safecenter",
    "com.oneplus.security",
    "com.vivo.permissionmanager",
    "com.huawei.systemmanager",
    "com.google.android.permissioncontroller",
    "com.android.permissioncontroller",
    "com.android.packageinstaller",
    "com.google.android.packageinstaller",
    "com.samsung.android.packageinstaller",
    "com.android.vending"
)

fun isOverviewOrRecentsDescriptor(windowDescriptor: String): Boolean {
    val lower = windowDescriptor.trim().lowercase()
    if (lower.isBlank()) return false
    return "recents" in lower ||
        "overview" in lower ||
        "quickstep" in lower ||
        "recentapps" in lower ||
        "recent_apps" in lower ||
        "taskswitcher" in lower ||
        "task_switcher" in lower ||
        "task switcher" in lower ||
        "app switcher" in lower ||
        "app_switcher" in lower ||
        "recentspanel" in lower
}

fun shouldBlockSystemUiOverlay(
    isSleepLocked: Boolean,
    isHabitLocked: Boolean,
    appGuardEnabled: Boolean,
    isKeyguardLocked: Boolean,
    windowDescriptor: String
): Boolean {
    if (!appGuardEnabled || (!isSleepLocked && !isHabitLocked) || isKeyguardLocked) return false
    val lower = windowDescriptor.trim().lowercase()
    if (lower.isBlank()) return false
    if ("volume" in lower || "call" in lower || "emergency" in lower || "power" in lower) {
        return false
    }
    return isOverviewOrRecentsDescriptor(lower) ||
        "notification" in lower ||
        "shade" in lower ||
        "quick settings" in lower ||
        "quick_settings" in lower ||
        "status bar" in lower ||
        "task" in lower ||
        "split" in lower ||
        "edge" in lower
}

fun isExpandedSystemUiOverlay(
    isSleepLocked: Boolean,
    isHabitLocked: Boolean,
    appGuardEnabled: Boolean,
    isKeyguardLocked: Boolean,
    windowDescriptor: String,
    windowHeightPx: Int = 0,
    displayHeightPx: Int = 0
): Boolean {
    if (!appGuardEnabled || (!isSleepLocked && !isHabitLocked) || isKeyguardLocked) return false
    val lower = windowDescriptor.trim().lowercase()
    if ("volume" in lower || "call" in lower || "emergency" in lower || "power" in lower) {
        return false
    }
    if (shouldBlockSystemUiOverlay(
            isSleepLocked = isSleepLocked,
            isHabitLocked = isHabitLocked,
            appGuardEnabled = appGuardEnabled,
            isKeyguardLocked = isKeyguardLocked,
            windowDescriptor = windowDescriptor
        )
    ) {
        return true
    }
    return displayHeightPx > 0 && windowHeightPx > (displayHeightPx * 0.35f).toInt()
}

fun shouldAppGuardBlockPackage(
    packageName: String,
    ownPackageName: String,
    isSleepLocked: Boolean,
    isHabitLocked: Boolean,
    appGuardConfig: AppGuardConfig,
    activeDialerPackages: Set<String> = emptySet(),
    activeImePackages: Set<String> = emptySet(),
    isOwnUiOrOverlayVisible: Boolean = false
): Boolean {
    if (!appGuardConfig.enabled) return false
    val pkg = packageName.trim()
    if (pkg.isBlank() || pkg == ownPackageName) return false
    if (pkg in ALWAYS_ALLOWLISTED_SYSTEM_PACKAGES || pkg in activeDialerPackages) return false
    if (isOwnUiOrOverlayVisible && pkg in activeImePackages) return false

    if (pkg in SETTINGS_AND_TAMPER_PACKAGES) {
        return (isSleepLocked || isHabitLocked) && appGuardConfig.lockDeviceSettingsDuringLock
    }

    if (pkg in appGuardConfig.allowlistedPackages) return false

    if (isSleepLocked && appGuardConfig.blockAllOtherAppsDuringSleep) {
        return true
    }
    if (isHabitLocked && appGuardConfig.blockOtherAppsDuringHabitLockdown) {
        return true
    }
    return pkg in appGuardConfig.lockedExtraPackages
}
