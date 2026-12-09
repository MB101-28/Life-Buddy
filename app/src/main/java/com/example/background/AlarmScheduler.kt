package com.example.background

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.example.MainActivity
import com.example.model.ScheduleItem
import com.example.model.ScheduleType
import com.example.model.SleepLockConfig
import com.example.model.SleepLockStatus
import com.example.model.computeNextBedtimeWarningMillis
import com.example.model.computeNextSleepLockStartMillis
import com.example.model.evaluateSleepLockWindow
import java.util.Calendar

class AlarmScheduler(private val context: Context) {

    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun rescheduleAll(schedules: List<ScheduleItem>): Int {
        var scheduledCount = 0
        schedules.forEach { schedule ->
            cancelSchedule(schedule.id)
            if (schedule.enabled && schedule.weekdays.isNotEmpty()) {
                val triggerAt = computeNextTriggerMillis(schedule)
                if (triggerAt != null) {
                    scheduleAt(schedule, triggerAt)
                    scheduledCount++
                }
            }
        }
        return scheduledCount
    }

    fun scheduleSnooze(schedule: ScheduleItem, snoozeMinutes: Int) {
        val triggerAt = System.currentTimeMillis() + snoozeMinutes.coerceIn(1, 60) * 60_000L
        scheduleAt(schedule, triggerAt, isSnooze = true)
    }

    fun cancelSchedule(scheduleId: String) {
        val intent = Intent(context, ReminderAlarmReceiver::class.java)
        val requestCode = stableRequestCode(scheduleId)
        val pending = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pending)
        pending.cancel()
    }

    fun rescheduleSleepLock(
        config: SleepLockConfig,
        nowMillis: Long = System.currentTimeMillis(),
        resolvedStatus: SleepLockStatus? = null
    ) {
        cancelSleepLockAlarms()
        val status = resolvedStatus ?: evaluateSleepLockWindow(config, nowMillis)
        if (!config.enabled && !status.isLocked) return

        if (config.enabled) {
            val nextStartMillis = computeNextSleepLockStartMillis(config, nowMillis)
            if (nextStartMillis != null) {
                val startIntent = Intent(context, ReminderAlarmReceiver::class.java).apply {
                    action = ReminderAlarmReceiver.ACTION_TRIGGER_SLEEP_LOCK
                    putExtra(ReminderAlarmReceiver.EXTRA_SCHEDULE_ID, SLEEP_LOCK_START_ID)
                }
                val startReq = stableRequestCode(SLEEP_LOCK_START_ID)
                val startPending = PendingIntent.getBroadcast(
                    context,
                    startReq,
                    startIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                scheduleExactAlarmOrClock(
                    triggerAtMillis = nextStartMillis,
                    pending = startPending,
                    showRoute = "sleep_lock",
                    showReqCode = startReq + 10000
                )
            }

            val nextWarningMillis = computeNextBedtimeWarningMillis(config, nowMillis)
            if (nextWarningMillis != null && !status.isLocked) {
                val warnIntent = Intent(context, ReminderAlarmReceiver::class.java).apply {
                    action = ReminderAlarmReceiver.ACTION_BEDTIME_WARNING
                    putExtra(ReminderAlarmReceiver.EXTRA_SCHEDULE_ID, SLEEP_LOCK_WARNING_ID)
                }
                val warnPending = PendingIntent.getBroadcast(
                    context,
                    stableRequestCode(SLEEP_LOCK_WARNING_ID),
                    warnIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                scheduleExactSimple(nextWarningMillis, warnPending)
            }
        }

        if (status.isLocked && status.remainingMillis > 1500L) {
            val endIntent = Intent(context, ReminderAlarmReceiver::class.java).apply {
                action = ReminderAlarmReceiver.ACTION_SLEEP_LOCK_ENDED
                putExtra(ReminderAlarmReceiver.EXTRA_SCHEDULE_ID, SLEEP_LOCK_END_ID)
            }
            val endReq = stableRequestCode(SLEEP_LOCK_END_ID)
            val endPending = PendingIntent.getBroadcast(
                context,
                endReq,
                endIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            scheduleExactSimple(nowMillis + status.remainingMillis, endPending)
        }
    }

    fun cancelSleepLockAlarms() {
        listOf(
            SLEEP_LOCK_WARNING_ID to ReminderAlarmReceiver.ACTION_BEDTIME_WARNING,
            SLEEP_LOCK_START_ID to ReminderAlarmReceiver.ACTION_TRIGGER_SLEEP_LOCK,
            SLEEP_LOCK_END_ID to ReminderAlarmReceiver.ACTION_SLEEP_LOCK_ENDED
        ).forEach { (id, act) ->
            val intent = Intent(context, ReminderAlarmReceiver::class.java).apply { action = act }
            val pending = PendingIntent.getBroadcast(
                context,
                stableRequestCode(id),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            alarmManager.cancel(pending)
            pending.cancel()
        }
    }

    private fun scheduleExactAlarmOrClock(
        triggerAtMillis: Long,
        pending: PendingIntent,
        showRoute: String,
        showReqCode: Int
    ) {
        val exactAllowed = canScheduleExactAlarms()
        try {
            if (exactAllowed) {
                val showIntent = Intent(context, MainActivity::class.java).apply {
                    putExtra(MainActivity.EXTRA_NAV_ROUTE, showRoute)
                    putExtra(MainActivity.EXTRA_SCHEDULE_ID, SLEEP_LOCK_START_ID)
                }
                val showPending = PendingIntent.getActivity(
                    context,
                    showReqCode,
                    showIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                alarmManager.setAlarmClock(
                    AlarmManager.AlarmClockInfo(triggerAtMillis, showPending),
                    pending
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pending
                )
            }
        } catch (e: SecurityException) {
            Log.w(TAG, "Exact sleep lock alarm unavailable, falling back", e)
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pending
            )
        }
    }

    private fun scheduleExactSimple(triggerAtMillis: Long, pending: PendingIntent) {
        try {
            if (canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
            }
        } catch (e: SecurityException) {
            Log.w(TAG, "Exact unlock alarm unavailable, falling back", e)
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
        }
    }

    private fun scheduleAt(schedule: ScheduleItem, triggerAtMillis: Long, isSnooze: Boolean = false) {
        val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            action = ReminderAlarmReceiver.ACTION_TRIGGER_REMINDER
            putExtra(ReminderAlarmReceiver.EXTRA_SCHEDULE_ID, schedule.id)
            putExtra(ReminderAlarmReceiver.EXTRA_SCHEDULE_TYPE, schedule.type)
            putExtra(ReminderAlarmReceiver.EXTRA_LABEL, schedule.label)
            putExtra(ReminderAlarmReceiver.EXTRA_MESSAGE, schedule.message)
            putExtra(ReminderAlarmReceiver.EXTRA_SOUND_TYPE, schedule.soundType)
            putExtra(ReminderAlarmReceiver.EXTRA_VIBRATE, schedule.vibrate)
            putExtra(ReminderAlarmReceiver.EXTRA_SNOOZE_MINUTES, schedule.snoozeInt())
            putExtra(ReminderAlarmReceiver.EXTRA_IS_SNOOZE, isSnooze)
        }

        val requestCode = stableRequestCode(schedule.id)
        val pending = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val exactAllowed = canScheduleExactAlarms()
        try {
            if (schedule.resolvedType() == ScheduleType.ALARM && exactAllowed) {
                val showIntent = Intent(context, MainActivity::class.java).apply {
                    putExtra(MainActivity.EXTRA_NAV_ROUTE, "alarm_ring")
                    putExtra(MainActivity.EXTRA_SCHEDULE_ID, schedule.id)
                }
                val showPending = PendingIntent.getActivity(
                    context,
                    requestCode + 10000,
                    showIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                alarmManager.setAlarmClock(
                    AlarmManager.AlarmClockInfo(triggerAtMillis, showPending),
                    pending
                )
            } else if (exactAllowed) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pending
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pending
                )
            }
        } catch (e: SecurityException) {
            Log.w(TAG, "Exact alarm permission unavailable, falling back to inexact alarm", e)
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pending
            )
        }
    }

    companion object {
        private const val TAG = "AlarmScheduler"
        const val SLEEP_LOCK_WARNING_ID = "lifebuddy_bedtime_warning"
        const val SLEEP_LOCK_START_ID = "lifebuddy_sleep_lock_start"
        const val SLEEP_LOCK_END_ID = "lifebuddy_sleep_lock_end"

        fun stableRequestCode(scheduleId: String): Int =
            (scheduleId.hashCode() and 0x0FFFFFFF).coerceAtLeast(100)

        fun isDeviceAutoTimeEnabled(context: Context): Boolean = try {
            android.provider.Settings.Global.getInt(
                context.contentResolver,
                android.provider.Settings.Global.AUTO_TIME,
                1
            ) == 1
        } catch (_: Exception) {
            true
        }

        fun computeNextTriggerMillis(schedule: ScheduleItem, nowMillis: Long = System.currentTimeMillis()): Long? {
            if (!schedule.enabled || schedule.weekdays.isEmpty()) return null
            val targetHour = schedule.hourInt()
            val targetMinute = schedule.minuteInt()
            val activeDays = schedule.weekdays.map { it.toInt() }.toSet()

            val base = Calendar.getInstance().apply { timeInMillis = nowMillis }
            for (dayOffset in 0..7) {
                val candidate = (base.clone() as Calendar).apply {
                    add(Calendar.DAY_OF_YEAR, dayOffset)
                    set(Calendar.HOUR_OF_DAY, targetHour)
                    set(Calendar.MINUTE, targetMinute)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                val isoWeekday = toIsoWeekday(candidate.get(Calendar.DAY_OF_WEEK))
                if (isoWeekday in activeDays && candidate.timeInMillis > nowMillis + 1500L) {
                    return candidate.timeInMillis
                }
            }
            return null
        }

        fun findNextAlarm(schedules: List<ScheduleItem>, typeFilter: ScheduleType? = null): Pair<ScheduleItem, Long>? {
            val now = System.currentTimeMillis()
            return schedules
                .filter { it.enabled && (typeFilter == null || it.resolvedType() == typeFilter) }
                .mapNotNull { item ->
                    computeNextTriggerMillis(item, now)?.let { item to it }
                }
                .minByOrNull { it.second }
        }

        // Calendar.MONDAY (2) -> 1, ..., Calendar.SUNDAY (1) -> 7
        fun toIsoWeekday(calendarDayOfWeek: Int): Int = when (calendarDayOfWeek) {
            Calendar.MONDAY -> 1
            Calendar.TUESDAY -> 2
            Calendar.WEDNESDAY -> 3
            Calendar.THURSDAY -> 4
            Calendar.FRIDAY -> 5
            Calendar.SATURDAY -> 6
            Calendar.SUNDAY -> 7
            else -> 1
        }
    }
}
