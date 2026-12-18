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
import com.example.R
import com.example.background.AlarmScheduler
import com.example.background.NotificationHelper
import com.example.compat.AndroidCompat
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
import java.lang.ref.WeakReference
import java.util.concurrent.atomic.AtomicBoolean

object AppGuardOverlayController {
    private const val TAG = "AppGuardOverlayCtrl"
    private val mainHandler = Handler(Looper.getMainLooper())
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private class LockOverlayFrameLayout(context: Context) : FrameLayout(context) {
        override fun dispatchKeyEvent(event: KeyEvent?): Boolean {
            val code = event?.keyCode
            if (code == KeyEvent.KEYCODE_BACK ||
                code == KeyEvent.KEYCODE_APP_SWITCH ||
                code == KeyEvent.KEYCODE_HOME ||
                code == KeyEvent.KEYCODE_MENU
            ) {
                return true
            }
            return super.dispatchKeyEvent(event)
        }
    }

    private class OverlayUiBinding(
        val root: View,
        val windowManager: WindowManager,
        val attachedViaAccessibility: Boolean,
        val titleView: TextView,
        val countdownView: TextView,
        val subtitleView: TextView,
        val emailHintView: TextView,
        val statusView: TextView,
        val passcodeInput: EditText,
        val allowedAppsContainer: LinearLayout
    ) {
        var renderedAllowedPackages: Set<String> = emptySet()
    }

    private var activeBindingRef: WeakReference<OverlayUiBinding>? = null
    private var currentBlockedPackage: String = ""
    private val desiredVisible = AtomicBoolean(false)

    @Volatile
    var lastAttachError: String = ""
        private set

    private var latestSnapshot: ActiveGuardSnapshot? = null

    private val countdownTickRunnable = object : Runnable {
        override fun run() {
            val binding = activeBindingRef?.get()
            if (!desiredVisible.get() || binding == null) return
            val snap = AppGuardManager.getCachedSnapshotFast(maxAgeMs = 60_000L) ?: latestSnapshot
            if (snap != null) {
                updateDynamicText(binding, snap, currentBlockedPackage)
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
        val canDrawAppOverlay = AndroidCompat.canDrawOverlays(appContext)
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
            val existingBinding = activeBindingRef?.get()
            val shouldUpgradeToA11y = activeA11y != null &&
                existingBinding != null &&
                !existingBinding.attachedViaAccessibility
            if (shouldUpgradeToA11y) {
                removeCurrentViewLocked(appContext)
            }

            val currentBinding = activeBindingRef?.get()
            if (currentBinding != null && currentBinding.root.isAttachedToWindow) {
                bindContent(appContext, currentBinding, snapshot, blockedPackage)
                return@post
            } else if (currentBinding != null) {
                removeCurrentViewLocked(appContext)
            }

            val newBinding = attachOverlayLocked(appContext, activeA11y, snapshot)
            if (newBinding != null) {
                activeBindingRef = WeakReference(newBinding)
                lastAttachError = ""
                bindContent(appContext, newBinding, snapshot, blockedPackage)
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
    ): OverlayUiBinding? {
        if (activeA11y != null) {
            val a11yCtx = resolveAccessibilityOverlayContext(activeA11y)
            val a11yWm = (a11yCtx.getSystemService(Context.WINDOW_SERVICE) as? WindowManager)
                ?: (activeA11y.getSystemService(Context.WINDOW_SERVICE) as? WindowManager)
            if (a11yWm != null) {
                val params = buildLayoutParams(WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY)
                val built = buildOverlayLayout(a11yCtx, a11yWm, attachedViaA11y = true, initialSnapshot = snapshot)
                val added = runCatching {
                    a11yWm.addView(built.root, params)
                    built.root.requestFocus()
                    built
                }.onFailure { err ->
                    lastAttachError = "A11y overlay failed: ${err.message}"
                    Log.w(TAG, "TYPE_ACCESSIBILITY_OVERLAY addView failed, trying fallback: ${err.message}")
                }.getOrNull()
                if (added != null) return added
            }
        }

        if (!AndroidCompat.canDrawOverlays(appContext)) {
            if (lastAttachError.isBlank()) {
                lastAttachError = "Display Over Other Apps permission off"
            }
            return null
        }

        val overlayCtx = resolveOverlayWindowContext(appContext)
        val wm = overlayCtx.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
            ?: appContext.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
            ?: return null

        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = buildLayoutParams(overlayType)
        val built = buildOverlayLayout(overlayCtx, wm, attachedViaA11y = false, initialSnapshot = snapshot)
        return runCatching {
            wm.addView(built.root, params)
            built.root.requestFocus()
            built
        }.onFailure { err ->
            lastAttachError = "App overlay failed: ${err.message}"
            Log.e(TAG, "TYPE_APPLICATION_OVERLAY addView failed: ${err.message}", err)
        }.getOrNull()
    }

    private fun resolveAccessibilityOverlayContext(service: AppGuardAccessibilityService): Context {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                val dm = service.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
                val defaultDisplay = dm?.getDisplay(Display.DEFAULT_DISPLAY)
                val displayCtx = if (defaultDisplay != null) {
                    service.createDisplayContext(defaultDisplay)
                } else {
                    service
                }
                return displayCtx.createWindowContext(
                    WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                    null
                )
            }
        }
        return service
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
        val ownPkg = context.packageName
        val a11y = AppGuardAccessibilityService.activeInstanceOrNull()
        val snap = AppGuardManager.getCachedSnapshotFast(maxAgeMs = 60_000L)
        if (a11y != null && snap != null && snap.isAnyLockActive) {
            val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? android.app.KeyguardManager
            val inspection = a11y.inspectVisibleWindows(ownPkg, snap, km?.isKeyguardLocked ?: false)
            val hasBlocked = inspection.firstBlockedMultiWindowPackage != null ||
                inspection.blockedSystemUiDescriptor != null
            val topVisible = inspection.topInteractivePackage
            if (!AppGuardManager.canSafelyDismissOverlay(ownPkg, topVisible, hasBlocked)) {
                return
            }
        } else if (!AppGuardManager.canSafelyDismissOverlay(ownPkg)) {
            return
        }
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
        val binding = activeBindingRef?.get()
        if (binding != null) {
            runCatching {
                if (binding.root.isAttachedToWindow) {
                    binding.windowManager.removeView(binding.root)
                } else {
                    binding.windowManager.removeViewImmediate(binding.root)
                }
            }
        }
        activeBindingRef = null
        currentBlockedPackage = ""
        latestSnapshot = null
    }

    fun isShowing(): Boolean = activeBindingRef?.get()?.root?.isAttachedToWindow == true && desiredVisible.get()

    private fun dp(context: Context, value: Int): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            context.resources.displayMetrics
        ).toInt()

    private fun updateDynamicText(
        binding: OverlayUiBinding,
        snapshot: ActiveGuardSnapshot,
        blockedPackage: String
    ) {
        binding.titleView.text = when {
            snapshot.isSleepLocked -> "🌙 Sleep Lock Active"
            snapshot.isHabitLocked -> "🛡️ Habit Lockdown Active"
            else -> "🔒 App Guard Protected"
        }
        if (snapshot.isSleepLocked && snapshot.sleepLockStatus.remainingMillis > 0L) {
            binding.countdownView.visibility = View.VISIBLE
            binding.countdownView.text = formatCountdownHms(snapshot.sleepLockStatus.remainingMillis)
        } else {
            binding.countdownView.visibility = View.GONE
        }
        val cleanPkg = when {
            blockedPackage == "com.android.systemui" -> "System Panel"
            blockedPackage.isBlank() -> "Other Apps"
            else -> blockedPackage.substringAfterLast('.').replaceFirstChar { it.uppercase() }
        }
        binding.subtitleView.text = when {
            snapshot.isSleepLocked ->
                "$cleanPkg stays locked during ${snapshot.sleepLockStatus.durationHours}h Sleep Lock until ${snapshot.sleepLockStatus.unlockTimeFormatted}."
            snapshot.isHabitLocked ->
                "$cleanPkg is paused until your wellness check-ins or parent unlock."
            else ->
                "$cleanPkg requires a rotating parent passcode."
        }
        binding.emailHintView.text = formatChildPasscodeStatusBadge(snapshot.passcodeState)
        binding.emailHintView.setTextColor(
            Color.parseColor(
                if (snapshot.passcodeState.isEmailDeliveredForCurrentCode) "#A7F3D0" else "#FDE68A"
            )
        )
    }

    private fun bindContent(
        context: Context,
        binding: OverlayUiBinding,
        snapshot: ActiveGuardSnapshot,
        blockedPackage: String
    ) {
        updateDynamicText(binding, snapshot, blockedPackage)
        refreshAllowedAppsButtons(context, binding, snapshot)
    }

    private fun refreshAllowedAppsButtons(
        context: Context,
        binding: OverlayUiBinding,
        snapshot: ActiveGuardSnapshot
    ) {
        val container = binding.allowedAppsContainer
        val allowedSet = if (snapshot.isSleepLocked) {
            snapshot.appGuardConfig.allowlistedPackages.take(3).toSet()
        } else {
            emptySet()
        }
        if (allowedSet == binding.renderedAllowedPackages) return
        binding.renderedAllowedPackages = allowedSet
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
                text = appContext.getString(R.string.guard_open_allowed_app, appLabel)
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

    private fun buildOverlayLayout(
        context: Context,
        windowManager: WindowManager,
        attachedViaA11y: Boolean,
        initialSnapshot: ActiveGuardSnapshot
    ): OverlayUiBinding {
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
            setText(R.string.guard_shield_badge)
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
        card.addView(title)

        val countdown = TextView(context).apply {
            setTextColor(Color.parseColor("#F4C46B"))
            textSize = 36f
            typeface = Typeface.MONOSPACE
            paint.isFakeBoldText = true
            gravity = Gravity.CENTER
            setPadding(0, dp(context, 2), 0, dp(context, 6))
        }
        card.addView(countdown)

        val subtitle = TextView(context).apply {
            setTextColor(Color.parseColor("#CBD5E1"))
            textSize = 14.5f
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(context, 12))
        }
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
            setOnFocusChangeListener { v, hasFocus ->
                if (hasFocus) {
                    v.postDelayed({ scrollRoot.smoothScrollTo(0, v.bottom + dp(context, 120)) }, 160L)
                }
            }
        }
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
        card.addView(status)

        val unlockBtn = Button(context).apply {
            setText(R.string.guard_unlock_button)
            setTextColor(Color.parseColor("#0D1120"))
            typeface = Typeface.DEFAULT_BOLD
            minimumHeight = dp(context, 50)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#F4C46B"))
                cornerRadius = dp(context, 14).toFloat()
            }
            setOnClickListener {
                val entered = input.text?.toString().orEmpty()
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
            setText(R.string.guard_return_sleep_button)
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
        card.addView(
            allowedContainer,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )

        val dialBtn = Button(context).apply {
            setText(R.string.guard_emergency_call_button)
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
        return OverlayUiBinding(
            root = wrapper,
            windowManager = windowManager,
            attachedViaAccessibility = attachedViaA11y,
            titleView = title,
            countdownView = countdown,
            subtitleView = subtitle,
            emailHintView = emailHint,
            statusView = status,
            passcodeInput = input,
            allowedAppsContainer = allowedContainer
        )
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
                        val binding = activeBindingRef?.get() ?: return@post
                        binding.passcodeInput.text?.clear()
                        binding.statusView.visibility = View.VISIBLE
                        binding.statusView.text = "Incorrect passcode (${result.attemptsRemaining} tries left before auto-rotation)"
                    }
                }
                is PasscodeVerifyResult.Cooldown -> {
                    mainHandler.post {
                        val binding = activeBindingRef?.get() ?: return@post
                        binding.statusView.visibility = View.VISIBLE
                        binding.statusView.text = "Too many attempts. Wait ${result.remainingSeconds}s and check ${maskEmailAddress(currentState.resolvedRecipientEmail)}."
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
                        val binding = activeBindingRef?.get() ?: return@post
                        binding.passcodeInput.text?.clear()
                        binding.statusView.visibility = View.VISIBLE
                        binding.statusView.text = if (finalized.isEmailDeliveredForCurrentCode) {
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
