package com.example.guard

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.text.InputFilter
import android.text.InputType
import android.util.Log
import android.util.TypedValue
import android.view.Display
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.example.background.AlarmScheduler
import com.example.background.NotificationHelper
import com.example.data.LocalPreferencesStore
import com.example.model.LockScope
import com.example.model.PasscodeRotationReason
import com.example.model.PasscodeVerifyResult
import com.example.model.TamperEventType
import com.example.model.evaluateSleepLockWindow
import com.example.model.formatChildPasscodeStatusBadge
import com.example.model.formatCountdownHms
import com.example.model.maskEmailAddress
import com.example.model.verifyAndRotateOnAttempt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

object AppGuardOverlayController {
    private const val TAG = "AppGuardOverlayCtrl"
    private val mainHandler = Handler(Looper.getMainLooper())
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private class LockOverlayFrameLayout(context: Context) : FrameLayout(context) {
        override fun dispatchKeyEvent(event: KeyEvent?): Boolean {
            val code = event?.keyCode
            if (code == KeyEvent.KEYCODE_BACK || code == KeyEvent.KEYCODE_APP_SWITCH) {
                return true
            }
            return super.dispatchKeyEvent(event)
        }
    }

    private var attachedWindowManager: WindowManager? = null
    private var attachedViaAccessibility: Boolean = false
    private var overlayView: View? = null
    private var currentBlockedPackage: String = ""
    private val desiredVisible = AtomicBoolean(false)

    @Volatile
    var lastAttachError: String = ""
        private set

    private var titleView: TextView? = null
    private var countdownView: TextView? = null
    private var subtitleView: TextView? = null
    private var emailHintView: TextView? = null
    private var statusView: TextView? = null
    private var passcodeInput: EditText? = null
    private var allowedAppsContainer: LinearLayout? = null
    private var renderedAllowedPackages: Set<String> = emptySet()
    private var latestSnapshot: ActiveGuardSnapshot? = null

    private val countdownTickRunnable = object : Runnable {
        override fun run() {
            if (!desiredVisible.get() || overlayView == null) return
            val snap = AppGuardManager.getCachedSnapshotFast(maxAgeMs = 60_000L) ?: latestSnapshot
            if (snap != null) {
                updateDynamicText(snap, currentBlockedPackage)
            }
            mainHandler.postDelayed(this, 1_000L)
        }
    }

    fun show(
        context: Context,
        blockedPackage: String,
        snapshot: ActiveGuardSnapshot
    ) {
        val appContext = context.applicationContext
        val a11yService = AppGuardAccessibilityService.activeInstanceOrNull()
        val canDrawAppOverlay = Settings.canDrawOverlays(appContext)
        if (a11yService == null && !canDrawAppOverlay) {
            lastAttachError = "Neither Accessibility Service live nor Display Over Apps granted."
            return
        }

        desiredVisible.set(true)
        latestSnapshot = snapshot

        mainHandler.post {
            if (!desiredVisible.get()) return@post
            currentBlockedPackage = blockedPackage
            latestSnapshot = snapshot

            val activeA11y = AppGuardAccessibilityService.activeInstanceOrNull()
            val shouldUpgradeToA11y = activeA11y != null && overlayView != null && !attachedViaAccessibility
            if (shouldUpgradeToA11y) {
                removeCurrentViewLocked(appContext)
            }

            if (overlayView != null && overlayView?.isAttachedToWindow == true) {
                bindContent(appContext, snapshot, blockedPackage)
                return@post
            } else if (overlayView != null) {
                removeCurrentViewLocked(appContext)
            }

            val attached = attachOverlayLocked(appContext, activeA11y, snapshot)
            if (attached) {
                lastAttachError = ""
                bindContent(appContext, snapshot, blockedPackage)
                mainHandler.removeCallbacks(countdownTickRunnable)
                mainHandler.postDelayed(countdownTickRunnable, 1_000L)
            }
        }
    }

    private fun buildLayoutParams(windowType: Int): WindowManager.LayoutParams {
        @Suppress("DEPRECATION")
        val flags = WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
            WindowManager.LayoutParams.FLAG_FULLSCREEN
        return WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            windowType,
            flags,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER
            @Suppress("DEPRECATION")
            softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                fitInsetsTypes = 0
            }
        }
    }

    private fun attachOverlayLocked(
        appContext: Context,
        activeA11y: AppGuardAccessibilityService?,
        snapshot: ActiveGuardSnapshot
    ): Boolean {
        if (activeA11y != null) {
            val a11yWm = activeA11y.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
            if (a11yWm != null) {
                val params = buildLayoutParams(WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY)
                val root = buildOverlayLayout(activeA11y, snapshot)
                val added = runCatching {
                    a11yWm.addView(root, params)
                    root.requestFocus()
                    attachedWindowManager = a11yWm
                    attachedViaAccessibility = true
                    overlayView = root
                    true
                }.onFailure { err ->
                    lastAttachError = "A11y overlay failed: ${err.message}"
                    Log.w(TAG, "TYPE_ACCESSIBILITY_OVERLAY addView failed, trying fallback: ${err.message}")
                }.getOrDefault(false)
                if (added) return true
            }
        }

        if (!Settings.canDrawOverlays(appContext)) {
            if (lastAttachError.isBlank()) {
                lastAttachError = "Display Over Other Apps permission off"
            }
            return false
        }

        val overlayCtx = resolveOverlayWindowContext(appContext)
        val wm = overlayCtx.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
            ?: appContext.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
            ?: return false

        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = buildLayoutParams(overlayType)
        val root = buildOverlayLayout(overlayCtx, snapshot)
        return runCatching {
            wm.addView(root, params)
            root.requestFocus()
            attachedWindowManager = wm
            attachedViaAccessibility = false
            overlayView = root
            true
        }.onFailure { err ->
            lastAttachError = "App overlay failed: ${err.message}"
            Log.e(TAG, "TYPE_APPLICATION_OVERLAY addView failed: ${err.message}", err)
        }.getOrDefault(false)
    }

    private fun resolveOverlayWindowContext(appContext: Context): Context {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching {
                val dm = appContext.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
                val defaultDisplay = dm?.getDisplay(Display.DEFAULT_DISPLAY)
                val displayCtx = if (defaultDisplay != null) {
                    appContext.createDisplayContext(defaultDisplay)
                } else {
                    appContext
                }
                return displayCtx.createWindowContext(
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                    null
                )
            }
        }
        return appContext
    }

    fun dismissOnlyIfOwnAppFocused(context: Context) {
        if (!AppGuardManager.isOwnAppFocusedInForeground()) return
        dismiss(context)
    }

    fun dismiss(context: Context) {
        val appContext = context.applicationContext
        desiredVisible.set(false)
        mainHandler.post {
            if (desiredVisible.get()) return@post
            removeCurrentViewLocked(appContext)
        }
    }

    private fun removeCurrentViewLocked(appContext: Context) {
        mainHandler.removeCallbacks(countdownTickRunnable)
        val wm = attachedWindowManager
            ?: (appContext.getSystemService(Context.WINDOW_SERVICE) as? WindowManager)
        val view = overlayView
        if (wm != null && view != null) {
            runCatching {
                if (view.isAttachedToWindow) {
                    wm.removeView(view)
                } else {
                    wm.removeViewImmediate(view)
                }
            }
        }
        attachedWindowManager = null
        attachedViaAccessibility = false
        overlayView = null
        titleView = null
        countdownView = null
        subtitleView = null
        emailHintView = null
        statusView = null
        passcodeInput = null
        allowedAppsContainer = null
        renderedAllowedPackages = emptySet()
        currentBlockedPackage = ""
        latestSnapshot = null
    }

    fun isShowing(): Boolean = overlayView != null && desiredVisible.get()

    private fun dp(context: Context, value: Int): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            context.resources.displayMetrics
        ).toInt()

    private fun updateDynamicText(snapshot: ActiveGuardSnapshot, blockedPackage: String) {
        val maskedEmail = maskEmailAddress(snapshot.passcodeState.resolvedRecipientEmail)
        val seq = snapshot.passcodeState.rotationSequence.coerceAtLeast(1)
        titleView?.text = when {
            snapshot.isSleepLocked -> "🌙 Sleep Lock Active"
            snapshot.isHabitLocked -> "🛡️ Habit Lockdown Active"
            else -> "🔒 App Guard Protected"
        }
        if (snapshot.isSleepLocked && snapshot.sleepLockStatus.remainingMillis > 0L) {
            countdownView?.visibility = View.VISIBLE
            countdownView?.text = formatCountdownHms(snapshot.sleepLockStatus.remainingMillis)
        } else {
            countdownView?.visibility = View.GONE
        }
        val cleanPkg = when {
            blockedPackage == "com.android.systemui" -> "System Panel"
            blockedPackage.isBlank() -> "Other Apps"
            else -> blockedPackage.substringAfterLast('.').replaceFirstChar { it.uppercase() }
        }
        subtitleView?.text = when {
            snapshot.isSleepLocked ->
                "$cleanPkg stays locked during ${snapshot.sleepLockStatus.durationHours}h Sleep Lock until ${snapshot.sleepLockStatus.unlockTimeFormatted}."
            snapshot.isHabitLocked ->
                "$cleanPkg is paused until your wellness check-ins or parent unlock."
            else ->
                "$cleanPkg requires a rotating parent passcode."
        }
        emailHintView?.text = formatChildPasscodeStatusBadge(snapshot.passcodeState)
        emailHintView?.setTextColor(
            Color.parseColor(
                if (snapshot.passcodeState.isEmailDeliveredForCurrentCode) "#A7F3D0" else "#FDE68A"
            )
        )
    }

    private fun bindContent(context: Context, snapshot: ActiveGuardSnapshot, blockedPackage: String) {
        updateDynamicText(snapshot, blockedPackage)
        refreshAllowedAppsButtons(context, snapshot)
    }

    private fun refreshAllowedAppsButtons(context: Context, snapshot: ActiveGuardSnapshot) {
        val container = allowedAppsContainer ?: return
        val allowedSet = if (snapshot.isSleepLocked) {
            snapshot.appGuardConfig.allowlistedPackages.take(3).toSet()
        } else {
            emptySet()
        }
        if (allowedSet == renderedAllowedPackages) return
        renderedAllowedPackages = allowedSet
        container.removeAllViews()
        if (allowedSet.isEmpty()) {
            container.visibility = View.GONE
            return
        }
        container.visibility = View.VISIBLE
        val pm = context.packageManager
        val appContext = context.applicationContext
        allowedSet.forEach { allowedPkg ->
            val appLabel = runCatching {
                val info = pm.getApplicationInfo(allowedPkg, 0)
                pm.getApplicationLabel(info).toString()
            }.getOrDefault(allowedPkg.substringAfterLast('.'))
            val allowedBtn = Button(context).apply {
                text = "✅ Open Allowed: $appLabel"
                setTextColor(Color.parseColor("#A7F3D0"))
                minimumHeight = dp(context, 48)
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#16312F"))
                    cornerRadius = dp(context, 14).toFloat()
                    setStroke(dp(context, 1), Color.parseColor("#34D399"))
                }
                setOnClickListener {
                    AppGuardManager.markApprovedExternalLaunch(allowedPkg, graceMs = 2_500L)
                    if (AppGuardManager.launchAllowedPackage(appContext, allowedPkg)) {
                        dismiss(appContext)
                    }
                }
            }
            val allowedParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(context, 8)
            }
            container.addView(allowedBtn, allowedParams)
        }
    }

    private fun buildOverlayLayout(context: Context, initialSnapshot: ActiveGuardSnapshot): View {
        val wrapper = LockOverlayFrameLayout(context).apply {
            isFocusableInTouchMode = true
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(
                    Color.parseColor("#F806091A"),
                    Color.parseColor("#F8101B3B"),
                    Color.parseColor("#F809122A")
                )
            )
        }

        val scrollRoot = ScrollView(context).apply {
            isFillViewport = true
            isFocusableInTouchMode = true
            setOnKeyListener { _, keyCode, _ ->
                keyCode == KeyEvent.KEYCODE_BACK || keyCode == KeyEvent.KEYCODE_APP_SWITCH
            }
        }

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            val pad = dp(context, 22)
            setPadding(pad, dp(context, 36), pad, dp(context, 28))
        }

        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            val pad = dp(context, 22)
            setPadding(pad, pad, pad, pad)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#EB141C3A"))
                cornerRadius = dp(context, 28).toFloat()
                setStroke(dp(context, 1), Color.parseColor("#77A5B4FC"))
            }
        }

        val badge = TextView(context).apply {
            text = "✨ AURORA SLEEP SHIELD ACTIVE"
            setTextColor(Color.parseColor("#FDE68A"))
            textSize = 11.5f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(context, 14), dp(context, 6), dp(context, 14), dp(context, 6))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#222E5A"))
                cornerRadius = dp(context, 50).toFloat()
                setStroke(dp(context, 1), Color.parseColor("#77FDE68A"))
            }
        }
        card.addView(badge)

        val title = TextView(context).apply {
            setTextColor(Color.WHITE)
            textSize = 22f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(0, dp(context, 14), 0, dp(context, 4))
        }
        titleView = title
        card.addView(title)

        val countdown = TextView(context).apply {
            setTextColor(Color.parseColor("#F4C46B"))
            textSize = 36f
            typeface = Typeface.MONOSPACE
            paint.isFakeBoldText = true
            gravity = Gravity.CENTER
            setPadding(0, dp(context, 2), 0, dp(context, 6))
        }
        countdownView = countdown
        card.addView(countdown)

        val subtitle = TextView(context).apply {
            setTextColor(Color.parseColor("#CBD5E1"))
            textSize = 14.5f
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(context, 12))
        }
        subtitleView = subtitle
        card.addView(subtitle)

        val emailHint = TextView(context).apply {
            setTextColor(Color.parseColor("#A7F3D0"))
            textSize = 12.5f
            gravity = Gravity.CENTER
            setPadding(dp(context, 12), dp(context, 8), dp(context, 12), dp(context, 8))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#132D2E"))
                cornerRadius = dp(context, 14).toFloat()
            }
        }
        emailHintView = emailHint
        card.addView(emailHint)

        val input = EditText(context).apply {
            hint = "Enter 6-digit parent passcode"
            setHintTextColor(Color.parseColor("#94A3B8"))
            setTextColor(Color.WHITE)
            textSize = 18f
            gravity = Gravity.CENTER
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
            filters = arrayOf(InputFilter.LengthFilter(6))
            setPadding(dp(context, 16), dp(context, 14), dp(context, 16), dp(context, 14))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#0B1024"))
                cornerRadius = dp(context, 14).toFloat()
                setStroke(dp(context, 1), Color.parseColor("#64748B"))
            }
        }
        passcodeInput = input
        val inputParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            topMargin = dp(context, 14)
        }
        card.addView(input, inputParams)

        val status = TextView(context).apply {
            setTextColor(Color.parseColor("#FCA5A5"))
            textSize = 13f
            gravity = Gravity.CENTER
            visibility = View.GONE
            setPadding(0, dp(context, 8), 0, 0)
        }
        statusView = status
        card.addView(status)

        val unlockBtn = Button(context).apply {
            text = "🔓 Unlock with Rotating Passcode"
            setTextColor(Color.parseColor("#0D1120"))
            typeface = Typeface.DEFAULT_BOLD
            minimumHeight = dp(context, 50)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#F4C46B"))
                cornerRadius = dp(context, 14).toFloat()
            }
            setOnClickListener {
                val entered = passcodeInput?.text?.toString().orEmpty()
                handlePasscodeSubmit(context, entered, initialSnapshot)
            }
        }
        val unlockParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            topMargin = dp(context, 14)
        }
        card.addView(unlockBtn, unlockParams)

        val backToAppBtn = Button(context).apply {
            text = "🌙 Return to LifeBuddy Sleep Screen"
            setTextColor(Color.WHITE)
            minimumHeight = dp(context, 48)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#2A3562"))
                cornerRadius = dp(context, 14).toFloat()
            }
            setOnClickListener {
                AppGuardManager.bringLockScreenToFront(
                    context.applicationContext,
                    if (initialSnapshot.isSleepLocked) "sleep_lock" else "habit_lockdown"
                )
            }
        }
        val backParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            topMargin = dp(context, 10)
        }
        card.addView(backToAppBtn, backParams)

        val allowedContainer = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
        }
        allowedAppsContainer = allowedContainer
        card.addView(
            allowedContainer,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )

        val dialBtn = Button(context).apply {
            text = "📞 Emergency Call"
            setTextColor(Color.parseColor("#FECACA"))
            minimumHeight = dp(context, 48)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#3F1D2B"))
                cornerRadius = dp(context, 14).toFloat()
            }
            setOnClickListener {
                val appCtx = context.applicationContext
                dismiss(appCtx)
                AppGuardManager.launchEmergencyDialer(appCtx)
            }
        }
        val dialParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            topMargin = dp(context, 10)
        }
        card.addView(dialBtn, dialParams)

        val cardParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        root.addView(card, cardParams)
        scrollRoot.addView(
            root,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )
        wrapper.addView(
            scrollRoot,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )
        return wrapper
    }

    private fun handlePasscodeSubmit(
        context: Context,
        enteredCode: String,
        fallbackSnapshot: ActiveGuardSnapshot
    ) {
        val appContext = context.applicationContext
        ioScope.launch {
            val store = LocalPreferencesStore(appContext)
            val snapshot = AppGuardManager.evaluateActiveSnapshot(appContext, store)
            val currentState = snapshot.passcodeState
            val nowWall = System.currentTimeMillis()
            val nowElapsed = SystemClock.elapsedRealtime()
            val result = verifyAndRotateOnAttempt(
                enteredCode = enteredCode,
                current = currentState,
                reasonOnUnlock = PasscodeRotationReason.POST_UNLOCK_ROTATION,
                nextScopeOnUnlock = LockScope.NONE,
                nowMillis = nowWall
            )
            when (result) {
                is PasscodeVerifyResult.Valid -> {
                    if (snapshot.isSleepLocked) {
                        store.clearManualSleepLock()
                        val scheduledOnly = evaluateSleepLockWindow(
                            snapshot.sleepLockConfig.copy(manualLockStartMillis = 0L, manualLockUntilMillis = 0L),
                            nowWall
                        )
                        if (scheduledOnly.isLocked || nowWall in scheduledOnly.activeWindowStartMillis until scheduledOnly.activeWindowEndMillis) {
                            store.setSleepLockOverrideUntil(scheduledOnly.activeWindowEndMillis)
                        }
                        store.resetSleepLockAnchor(nowWall, nowElapsed)
                        NotificationHelper.cancelSleepLockNotification(appContext)
                        AlarmScheduler(appContext).rescheduleSleepLock(
                            snapshot.sleepLockConfig.copy(manualLockStartMillis = 0L, manualLockUntilMillis = 0L),
                            nowWall
                        )
                    }
                    if (snapshot.isHabitLocked) {
                        val kidId = store.getActiveKidId()
                        val today = com.example.data.LifeBuddyRepository.todayDateKey()
                        store.saveKidHabitLockdownState(
                            kidId,
                            com.example.model.HabitLockdownState(
                                dateKey = today,
                                missedCountToday = 0,
                                isLocked = false
                            )
                        )
                    }
                    if (!snapshot.isSleepLocked && !snapshot.isHabitLocked && currentBlockedPackage.isNotBlank()) {
                        AppGuardManager.temporarilyAllowExtraPackage(currentBlockedPackage)
                    }

                    store.saveRotatingPasscodeState(result.rotatedState)
                    AppGuardManager.invalidateCachedSnapshot()
                    AppGuardManager.rotateAndDeliverFromBackground(
                        context = appContext,
                        store = store,
                        reason = PasscodeRotationReason.POST_UNLOCK_ROTATION,
                        lockScope = LockScope.NONE,
                        lockTitle = "Standby Parent Passcode",
                        details = "Previous code was used to unlock ${currentBlockedPackage.ifBlank { fallbackSnapshot.lockTitle }}. This new standby code is active for your next lock."
                    )

                    val stillLockedExtra = snapshot.appGuardConfig.lockedExtraPackages.isNotEmpty()
                    if (!stillLockedExtra) {
                        AppGuardManager.syncServiceState(appContext, shouldRun = false)
                    }
                    dismiss(appContext)
                }
                is PasscodeVerifyResult.Invalid -> {
                    store.saveRotatingPasscodeState(result.updatedState)
                    AppGuardManager.invalidateCachedSnapshot()
                    mainHandler.post {
                        passcodeInput?.text?.clear()
                        statusView?.visibility = View.VISIBLE
                        statusView?.text = "Incorrect passcode (${result.attemptsRemaining} tries left before auto-rotation)"
                    }
                }
                is PasscodeVerifyResult.Cooldown -> {
                    mainHandler.post {
                        statusView?.visibility = View.VISIBLE
                        statusView?.text = "Too many attempts. Wait ${result.remainingSeconds}s and check ${maskEmailAddress(currentState.resolvedRecipientEmail)}."
                    }
                }
                is PasscodeVerifyResult.AutoRotatedAfterFailures -> {
                    store.saveRotatingPasscodeState(result.rotatedState)
                    store.recordTamperEvent(
                        type = TamperEventType.APP_GUARD_BYPASS_ATTEMPT,
                        message = "5 wrong passcode attempts in App Guard — code rotated & sent"
                    )
                    AppGuardManager.invalidateCachedSnapshot()
                    val finalized = AppGuardManager.rotateAndDeliverFromBackground(
                        context = appContext,
                        store = store,
                        reason = PasscodeRotationReason.FAILED_ATTEMPTS_ROTATION,
                        lockScope = snapshot.lockScope,
                        lockTitle = snapshot.lockTitle,
                        details = "5 failed unlock attempts detected in App Guard. Code was rotated automatically."
                    )
                    mainHandler.post {
                        passcodeInput?.text?.clear()
                        statusView?.visibility = View.VISIBLE
                        statusView?.text = if (finalized.isEmailDeliveredForCurrentCode) {
                            "Code #${finalized.rotationSequence} auto-rotated & emailed to ${maskEmailAddress(finalized.resolvedRecipientEmail)}. Wait 15s."
                        } else {
                            "Code #${finalized.rotationSequence} auto-rotated (${finalized.lastEmailStatus}). Wait 15s."
                        }
                    }
                }
            }
        }
    }
}
