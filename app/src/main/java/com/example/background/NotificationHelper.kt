package com.example.background

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.model.ScheduleType
import com.example.model.SleepLockConfig
import com.example.model.SleepLockStatus
import com.example.model.SoundType

object NotificationHelper {

    const val CHANNEL_HYDRATION = "lifebuddy_hydration"
    const val CHANNEL_ALARM = "lifebuddy_alarm"
    const val CHANNEL_BEDTIME = "lifebuddy_bedtime"
    const val CHANNEL_SLEEP_LOCK = "lifebuddy_sleep_lock"
    const val CHANNEL_MOVEMENT = "lifebuddy_movement"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val notifSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        val alarmAudio = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val channels = listOf(
            NotificationChannel(CHANNEL_HYDRATION, "Hydration Reminders", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Gentle reminders for water check-ins"
                setSound(notifSound, null)
                enableVibration(true)
            },
            NotificationChannel(CHANNEL_ALARM, "Morning Alarms", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Morning wake-up alarms"
                setSound(alarmSound, alarmAudio)
                enableVibration(true)
            },
            NotificationChannel(CHANNEL_BEDTIME, "Bedtime & Wind-Down", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Calm wind-down and sleep routine reminders"
                setSound(notifSound, null)
            },
            NotificationChannel(CHANNEL_SLEEP_LOCK, "Night Sleep Lock", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "11 PM bedtime Sleep Lock popup and countdown alert"
                setSound(notifSound, null)
                enableVibration(true)
            },
            NotificationChannel(CHANNEL_MOVEMENT, "Movement Breaks", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Stretch, walk, and screen-break reminders"
                setSound(notifSound, null)
                enableVibration(true)
            }
        )
        channels.forEach { nm.createNotificationChannel(it) }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun showScheduleNotification(
        context: Context,
        scheduleId: String,
        type: ScheduleType,
        title: String,
        message: String,
        soundType: SoundType,
        vibrate: Boolean,
        snoozeMinutes: Int
    ) {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) return

        val channelId = when (type) {
            ScheduleType.HYDRATION -> CHANNEL_HYDRATION
            ScheduleType.ALARM -> CHANNEL_ALARM
            ScheduleType.WIND_DOWN, ScheduleType.BEDTIME -> CHANNEL_BEDTIME
            ScheduleType.MOVEMENT -> CHANNEL_MOVEMENT
        }

        val targetRoute = when (type) {
            ScheduleType.HYDRATION -> "water_checkin"
            ScheduleType.ALARM -> "alarm_ring"
            ScheduleType.WIND_DOWN, ScheduleType.BEDTIME -> "bedtime"
            ScheduleType.MOVEMENT -> "routines"
        }

        val notifId = AlarmScheduler.stableRequestCode(scheduleId)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(MainActivity.EXTRA_NAV_ROUTE, targetRoute)
            putExtra(MainActivity.EXTRA_SCHEDULE_ID, scheduleId)
        }
        val openPending = PendingIntent.getActivity(
            context,
            notifId + 20000,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            action = ReminderAlarmReceiver.ACTION_SNOOZE
            putExtra(ReminderAlarmReceiver.EXTRA_SCHEDULE_ID, scheduleId)
            putExtra(ReminderAlarmReceiver.EXTRA_SCHEDULE_TYPE, type.name)
            putExtra(ReminderAlarmReceiver.EXTRA_LABEL, title)
            putExtra(ReminderAlarmReceiver.EXTRA_MESSAGE, message)
            putExtra(ReminderAlarmReceiver.EXTRA_SOUND_TYPE, soundType.name)
            putExtra(ReminderAlarmReceiver.EXTRA_VIBRATE, vibrate)
            putExtra(ReminderAlarmReceiver.EXTRA_SNOOZE_MINUTES, snoozeMinutes)
        }
        val snoozePending = PendingIntent.getBroadcast(
            context,
            notifId + 30000,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val dismissIntent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            action = ReminderAlarmReceiver.ACTION_DISMISS
            putExtra(ReminderAlarmReceiver.EXTRA_SCHEDULE_ID, scheduleId)
            putExtra(ReminderAlarmReceiver.EXTRA_SCHEDULE_TYPE, type.name)
        }
        val dismissPending = PendingIntent.getBroadcast(
            context,
            notifId + 40000,
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val displayBody = message.ifBlank {
            when (type) {
                ScheduleType.HYDRATION -> "Time for a refreshing water break! 💧"
                ScheduleType.ALARM -> "Good morning! Rise and shine ☀️"
                ScheduleType.WIND_DOWN -> "Time to start winding down for sleep 🌇"
                ScheduleType.BEDTIME -> "Bedtime routine is ready 🌙"
                ScheduleType.MOVEMENT -> "Stand up, stretch, and smile! 🏃"
            }
        }

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_lifebuddy_icon)
            .setContentTitle("${type.emoji} $title")
            .setContentText(displayBody)
            .setStyle(NotificationCompat.BigTextStyle().bigText(displayBody))
            .setContentIntent(openPending)
            .setAutoCancel(type != ScheduleType.ALARM)
            .setPriority(
                if (type == ScheduleType.ALARM || type == ScheduleType.HYDRATION) {
                    NotificationCompat.PRIORITY_HIGH
                } else {
                    NotificationCompat.PRIORITY_DEFAULT
                }
            )
            .addAction(0, "Snooze ${snoozeMinutes}m", snoozePending)
            .addAction(0, if (type == ScheduleType.ALARM) "Stop" else "Dismiss", dismissPending)

        if (type == ScheduleType.ALARM) {
            builder.setCategory(NotificationCompat.CATEGORY_ALARM)
            builder.setFullScreenIntent(openPending, true)
            builder.setOngoing(true)
        }

        if (soundType == SoundType.SILENT) {
            builder.setSilent(true)
        }

        if (vibrate && soundType != SoundType.SILENT) {
            triggerGentleVibration(context, isAlarm = type == ScheduleType.ALARM)
        }

        try {
            NotificationManagerCompat.from(context).notify(notifId, builder.build())
        } catch (_: SecurityException) {
            // Permission may have been revoked between check and notify
        }
    }

    fun showSleepLockPopupNotification(
        context: Context,
        config: SleepLockConfig,
        status: SleepLockStatus
    ) {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) return

        val notifId = AlarmScheduler.stableRequestCode(AlarmScheduler.SLEEP_LOCK_START_ID)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(MainActivity.EXTRA_NAV_ROUTE, "sleep_lock")
            putExtra(MainActivity.EXTRA_SCHEDULE_ID, AlarmScheduler.SLEEP_LOCK_START_ID)
        }
        val openPending = PendingIntent.getActivity(
            context,
            notifId + 25000,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val body = "Phone Sleep Lock is active for ${config.clampedDurationHours} hours until ${status.unlockTimeFormatted}. Sweet dreams! 🌟"
        val builder = NotificationCompat.Builder(context, CHANNEL_SLEEP_LOCK)
            .setSmallIcon(R.drawable.ic_lifebuddy_icon)
            .setContentTitle("🌙 Sleep Time — ${config.formattedStartTime()}")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(openPending)
            .setFullScreenIntent(openPending, true)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setOngoing(true)
            .addAction(0, "Open Sleep Lock 🌙", openPending)

        triggerGentleVibration(context, isAlarm = false)

        try {
            NotificationManagerCompat.from(context).notify(notifId, builder.build())
        } catch (_: SecurityException) {
            // Permission may have been revoked between check and notify
        }
    }

    fun showBedtimeWarningNotification(
        context: Context,
        config: SleepLockConfig
    ) {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) return

        val notifId = AlarmScheduler.stableRequestCode(AlarmScheduler.SLEEP_LOCK_WARNING_ID)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(MainActivity.EXTRA_NAV_ROUTE, "bedtime")
        }
        val openPending = PendingIntent.getActivity(
            context,
            notifId + 26000,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val body = "Wind-down time! Sleep Lock starts at ${config.formattedStartTime()}. Tap for cozy sleep sounds & stories 🌙🎧"
        val builder = NotificationCompat.Builder(context, CHANNEL_BEDTIME)
            .setSmallIcon(R.drawable.ic_lifebuddy_icon)
            .setContentTitle("⏳ 30 Minutes Until Sleep Lock")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(openPending)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .addAction(0, "Open Bedtime Prep 🌙", openPending)

        triggerGentleVibration(context, isAlarm = false)

        try {
            NotificationManagerCompat.from(context).notify(notifId, builder.build())
        } catch (_: SecurityException) {
            // Permission may have been revoked between check and notify
        }
    }

    fun cancelBedtimeWarningNotification(context: Context) {
        val notifId = AlarmScheduler.stableRequestCode(AlarmScheduler.SLEEP_LOCK_WARNING_ID)
        NotificationManagerCompat.from(context).cancel(notifId)
    }

    fun cancelSleepLockNotification(context: Context) {
        val notifId = AlarmScheduler.stableRequestCode(AlarmScheduler.SLEEP_LOCK_START_ID)
        NotificationManagerCompat.from(context).cancel(notifId)
    }

    fun cancelNotification(context: Context, scheduleId: String) {
        val notifId = AlarmScheduler.stableRequestCode(scheduleId)
        NotificationManagerCompat.from(context).cancel(notifId)
    }

    private fun triggerGentleVibration(context: Context, isAlarm: Boolean) {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vm.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            if (!vibrator.hasVibrator()) return
            val pattern = if (isAlarm) longArrayOf(0, 400, 300, 400, 300, 400) else longArrayOf(0, 220, 140, 220)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(pattern, -1)
            }
        } catch (_: Exception) {
            // Ignore devices without vibrator permissions or hardware
        }
    }
}
