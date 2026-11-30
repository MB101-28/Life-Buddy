package com.example.background

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import com.example.data.LocalPreferencesStore
import com.example.model.ScheduleItem
import com.example.model.ScheduleType
import com.example.model.SoundType
import com.example.model.evaluateSleepLockSecure
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        val action = intent.action ?: ACTION_TRIGGER_REMINDER
        if (action == ACTION_TRIGGER_SLEEP_LOCK || action == ACTION_SLEEP_LOCK_ENDED) {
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
                    if (eval.status.isLocked) {
                        if (action == ACTION_TRIGGER_SLEEP_LOCK || eval.status.isTamperLocked) {
                            NotificationHelper.showSleepLockPopupNotification(appContext, config, eval.status)
                        }
                    } else {
                        NotificationHelper.cancelSleepLockNotification(appContext)
                    }
                    scheduler.rescheduleSleepLock(
                        config = config,
                        nowMillis = if (action == ACTION_TRIGGER_SLEEP_LOCK) nowWall + 2000L else nowWall,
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
