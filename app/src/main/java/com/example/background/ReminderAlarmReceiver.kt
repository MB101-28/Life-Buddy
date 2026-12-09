package com.example.background

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import com.example.data.LocalPreferencesStore
import com.example.model.ScheduleItem
import com.example.model.ScheduleType
import com.example.model.SoundType
import com.example.model.StarEarnReason
import com.example.model.TamperEventType
import com.example.model.evaluateSleepLockSecure
import com.example.widget.LifeBuddyWidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        val action = intent.action ?: ACTION_TRIGGER_REMINDER
        if (action == ACTION_BEDTIME_WARNING ||
            action == ACTION_TRIGGER_SLEEP_LOCK ||
            action == ACTION_SLEEP_LOCK_ENDED
        ) {
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val store = LocalPreferencesStore(appContext)
                    val scheduler = AlarmScheduler(appContext)
                    val config = store.getSleepLockConfig()
                    val anchor = store.getSleepLockAnchor()
                    val nowWall = System.currentTimeMillis()
                    val nowElapsed = SystemClock.elapsedRealtime()
                    val autoTime = AlarmScheduler.isDeviceAutoTimeEnabled(appContext)
                    val eval = evaluateSleepLockSecure(
                        config = config,
                        anchor = anchor,
                        nowWallMillis = nowWall,
                        nowElapsedMs = nowElapsed,
                        isAutoTimeEnabled = autoTime
                    )
                    store.saveSleepLockAnchor(eval.updatedAnchor)
                    if (eval.updatedAnchor.tamperDetected && !anchor.tamperDetected) {
                        store.recordTamperEvent(
                            type = TamperEventType.CLOCK_JUMP,
                            message = eval.updatedAnchor.tamperReason.ifBlank {
                                "Device time changed unexpectedly."
                            },
                            nowMillis = nowWall
                        )
                    }

                    when (action) {
                        ACTION_BEDTIME_WARNING -> {
                            if (config.enabled && !eval.status.isLocked && !eval.status.isOverriddenTonight) {
                                NotificationHelper.showBedtimeWarningNotification(appContext, config)
                            }
                        }
                        ACTION_SLEEP_LOCK_ENDED -> {
                            if (!eval.status.isLocked && !eval.status.isTamperLocked) {
                                store.clearManualSleepLock()
                                NotificationHelper.cancelSleepLockNotification(appContext)
                                NotificationHelper.cancelBedtimeWarningNotification(appContext)
                                com.example.guard.AppGuardOverlayController.dismiss(appContext)
                                val guardSnap = com.example.guard.AppGuardManager.evaluateActiveSnapshot(appContext, store)
                                com.example.guard.AppGuardManager.syncServiceState(
                                    context = appContext,
                                    shouldRun = guardSnap.isAnyLockActive || (guardSnap.appGuardConfig.enabled && guardSnap.appGuardConfig.lockedExtraPackages.isNotEmpty())
                                )
                                if (anchor.activeLockSaved) {
                                    store.earnStars(
                                        title = StarEarnReason.SLEEP_NIGHT.label,
                                        emoji = StarEarnReason.SLEEP_NIGHT.emoji,
                                        stars = StarEarnReason.SLEEP_NIGHT.stars,
                                        nowMillis = nowWall
                                    )
                                    store.recordNightSleepCelebration(
                                        kidId = store.getActiveKidId(),
                                        sleepHoursLabel = "${config.clampedDurationHours}h",
                                        starsEarned = StarEarnReason.SLEEP_NIGHT.stars
                                    )
                                }
                            } else if (eval.status.isLocked) {
                                NotificationHelper.showSleepLockPopupNotification(appContext, config, eval.status)
                                com.example.guard.AppGuardManager.syncServiceState(appContext, shouldRun = true)
                            }
                        }
                        else -> {
                            if (eval.status.isLocked) {
                                NotificationHelper.cancelBedtimeWarningNotification(appContext)
                                NotificationHelper.showSleepLockPopupNotification(appContext, config, eval.status)
                                com.example.guard.AppGuardManager.rotateAndDeliverFromBackground(
                                    context = appContext,
                                    store = store,
                                    reason = com.example.model.PasscodeRotationReason.SLEEP_LOCK_START,
                                    lockScope = com.example.model.LockScope.SLEEP_LOCK,
                                    lockTitle = "Bedtime Sleep Lock",
                                    details = "Sleep Lock started at ${config.formattedStartTime()} until ${eval.status.unlockTimeFormatted}."
                                )
                                com.example.guard.AppGuardManager.syncServiceState(appContext, shouldRun = true)
                                com.example.guard.AppGuardManager.bringLockScreenToFront(appContext, "sleep_lock")
                            } else {
                                NotificationHelper.cancelSleepLockNotification(appContext)
                            }
                        }
                    }

                    val existingSnap = store.getWidgetSnapshot()
                    store.saveWidgetSnapshot(
                        existingSnap.copy(
                            isSleepLocked = eval.status.isLocked,
                            sleepStatusText = if (eval.status.isLocked) {
                                "Until ${eval.status.unlockTimeFormatted}"
                            } else {
                                "Lock ${config.formattedStartTime()}"
                            }
                        )
                    )
                    LifeBuddyWidgetUpdater.refreshAll(appContext)

                    scheduler.rescheduleSleepLock(
                        config = config,
                        nowMillis = if (action == ACTION_TRIGGER_SLEEP_LOCK || action == ACTION_BEDTIME_WARNING) {
                            nowWall + 2000L
                        } else {
                            nowWall
                        },
                        resolvedStatus = eval.status
                    )
                } finally {
                    pendingResult.finish()
                }
            }
            return
        }

        val scheduleId = intent.getStringExtra(EXTRA_SCHEDULE_ID) ?: return pendingResult.finish()
        val type = ScheduleType.fromRaw(intent.getStringExtra(EXTRA_SCHEDULE_TYPE))
        val label = intent.getStringExtra(EXTRA_LABEL) ?: type.label
        val message = intent.getStringExtra(EXTRA_MESSAGE) ?: ""
        val soundType = SoundType.fromRaw(intent.getStringExtra(EXTRA_SOUND_TYPE))
        val vibrate = intent.getBooleanExtra(EXTRA_VIBRATE, true)
        val snoozeMinutes = intent.getIntExtra(EXTRA_SNOOZE_MINUTES, 10)
        val isSnooze = intent.getBooleanExtra(EXTRA_IS_SNOOZE, false)

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val store = LocalPreferencesStore(appContext)
                val scheduler = AlarmScheduler(appContext)
                val cached = store.getCachedSchedules()
                val matchingSchedule = cached.firstOrNull { it.id == scheduleId }
                    ?: ScheduleItem(
                        id = scheduleId,
                        type = type.name,
                        label = label,
                        message = message,
                        snoozeMinutes = snoozeMinutes.toLong(),
                        soundType = soundType.name,
                        vibrate = vibrate
                    )

                when (action) {
                    ACTION_SNOOZE -> {
                        NotificationHelper.cancelNotification(appContext, scheduleId)
                        if (type == ScheduleType.ALARM) {
                            store.clearActiveRingingAlarm()
                        }
                        scheduler.scheduleSnooze(matchingSchedule, snoozeMinutes)
                    }
                    ACTION_DISMISS -> {
                        NotificationHelper.cancelNotification(appContext, scheduleId)
                        if (type == ScheduleType.ALARM) {
                            store.clearActiveRingingAlarm()
                        }
                    }
                    else -> {
                        NotificationHelper.showScheduleNotification(
                            context = appContext,
                            scheduleId = scheduleId,
                            type = type,
                            title = label,
                            message = message,
                            soundType = soundType,
                            vibrate = vibrate,
                            snoozeMinutes = snoozeMinutes
                        )
                        store.recordNotificationFired(scheduleId, type)
                        if (!isSnooze && matchingSchedule.enabled) {
                            scheduler.rescheduleAll(cached)
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_TRIGGER_REMINDER = "com.example.lifebuddy.ACTION_TRIGGER_REMINDER"
        const val ACTION_SNOOZE = "com.example.lifebuddy.ACTION_SNOOZE"
        const val ACTION_DISMISS = "com.example.lifebuddy.ACTION_DISMISS"
        const val ACTION_BEDTIME_WARNING = "com.example.lifebuddy.ACTION_BEDTIME_WARNING"
        const val ACTION_TRIGGER_SLEEP_LOCK = "com.example.lifebuddy.ACTION_TRIGGER_SLEEP_LOCK"
        const val ACTION_SLEEP_LOCK_ENDED = "com.example.lifebuddy.ACTION_SLEEP_LOCK_ENDED"

        const val EXTRA_SCHEDULE_ID = "extra_schedule_id"
        const val EXTRA_SCHEDULE_TYPE = "extra_schedule_type"
        const val EXTRA_LABEL = "extra_label"
        const val EXTRA_MESSAGE = "extra_message"
        const val EXTRA_SOUND_TYPE = "extra_sound_type"
        const val EXTRA_VIBRATE = "extra_vibrate"
        const val EXTRA_SNOOZE_MINUTES = "extra_snooze_minutes"
        const val EXTRA_IS_SNOOZE = "extra_is_snooze"
    }
}
