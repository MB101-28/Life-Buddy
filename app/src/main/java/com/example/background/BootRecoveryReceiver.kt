package com.example.background

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import com.example.data.LocalPreferencesStore
import com.example.model.TamperEventType
import com.example.model.evaluateSleepLockSecure
import com.example.widget.LifeBuddyWidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootRecoveryReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val supported = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_LOCKED_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED
        )
        if (action !in supported) return

        val pendingResult = goAsync()
        val appContext = context.applicationContext

        CoroutineScope(Dispatchers.IO).launch {
            try {
                NotificationHelper.ensureChannels(appContext)
                val store = LocalPreferencesStore(appContext)
                val schedules = store.getCachedSchedules()
                val scheduler = AlarmScheduler(appContext)
                val count = scheduler.rescheduleAll(schedules)

                val sleepLockConfig = store.getSleepLockConfig()
                val sleepLockAnchor = store.getSleepLockAnchor()
                val nowWall = System.currentTimeMillis()
                val nowElapsed = SystemClock.elapsedRealtime()
                val autoTime = AlarmScheduler.isDeviceAutoTimeEnabled(appContext)

                val eval = evaluateSleepLockSecure(
                    config = sleepLockConfig,
                    anchor = sleepLockAnchor,
                    nowWallMillis = nowWall,
                    nowElapsedMs = nowElapsed,
                    isAutoTimeEnabled = autoTime
                )
                store.saveSleepLockAnchor(eval.updatedAnchor)
                if (eval.updatedAnchor.tamperDetected && !sleepLockAnchor.tamperDetected) {
                    val eventType = if (!autoTime) {
                        TamperEventType.REBOOT_MANUAL_TIME
                    } else {
                        TamperEventType.CLOCK_JUMP
                    }
                    store.recordTamperEvent(
                        type = eventType,
                        message = eval.updatedAnchor.tamperReason.ifBlank {
                            "Clock/time anomaly detected during $action"
                        },
                        nowMillis = nowWall
                    )
                }
                scheduler.rescheduleSleepLock(
                    config = sleepLockConfig,
                    nowMillis = nowWall,
                    resolvedStatus = eval.status
                )
                if (eval.status.isLocked) {
                    NotificationHelper.showSleepLockPopupNotification(
                        context = appContext,
                        config = sleepLockConfig,
                        status = eval.status
                    )
                    val passcodeState = store.getRotatingPasscodeState()
                    if (passcodeState.lockScope != com.example.model.LockScope.SLEEP_LOCK || passcodeState.activeCodeHash.isBlank()) {
                        com.example.guard.AppGuardManager.rotateAndDeliverFromBackground(
                            context = appContext,
                            store = store,
                            reason = com.example.model.PasscodeRotationReason.SLEEP_LOCK_START,
                            lockScope = com.example.model.LockScope.SLEEP_LOCK,
                            lockTitle = "Bedtime Sleep Lock",
                            details = "Whole-phone Sleep Lock restored after device event until ${eval.status.unlockTimeFormatted}."
                        )
                    }
                    com.example.guard.AppGuardManager.syncServiceState(appContext, shouldRun = true)
                    com.example.guard.AppGuardManager.bringLockScreenToFront(appContext, "sleep_lock")
                } else {
                    NotificationHelper.cancelSleepLockNotification(appContext)
                    val snap = com.example.guard.AppGuardManager.evaluateActiveSnapshot(appContext, store)
                    com.example.guard.AppGuardManager.syncServiceState(
                        context = appContext,
                        shouldRun = snap.isAnyLockActive || (snap.appGuardConfig.enabled && snap.appGuardConfig.lockedExtraPackages.isNotEmpty())
                    )
                }

                val existingSnap = store.getWidgetSnapshot()
                store.saveWidgetSnapshot(
                    existingSnap.copy(
                        isSleepLocked = eval.status.isLocked,
                        sleepStatusText = if (eval.status.isLocked) {
                            "Until ${eval.status.unlockTimeFormatted}"
                        } else {
                            "Lock ${sleepLockConfig.formattedStartTime()}"
                        }
                    )
                )
                LifeBuddyWidgetUpdater.refreshAll(appContext)

                val shortReason = action.substringAfterLast('.')
                store.recordBootRecovery(shortReason, count)
                MaintenanceWorker.enqueuePeriodic(appContext)
            } finally {
                pendingResult.finish()
            }
        }
    }
}

