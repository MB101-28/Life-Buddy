package com.example.compat

import android.app.ActivityManager
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.net.toUri

/**
 * Centralized Android 5.0 (API 21) through Android 16+ (API 36) compatibility helpers.
 * Prevents NoSuchMethodError / NoClassDefFoundError on older family phones and tablets
 * while keeping modern platform capabilities active on Android 7+.
 */
object AndroidCompat {

    const val MIN_CLOUD_AI_SDK: Int = Build.VERSION_CODES.N // API 24 (firebase-ai 18.x floor)
    const val MIN_FIREBASE_SDK: Int = Build.VERSION_CODES.N // API 24 (Firebase BoM 35.x floor)

    fun immutablePendingIntentFlag(sdkInt: Int = Build.VERSION.SDK_INT): Int {
        return if (sdkInt >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0
    }

    fun updateCurrentImmutableFlags(sdkInt: Int = Build.VERSION.SDK_INT): Int {
        return PendingIntent.FLAG_UPDATE_CURRENT or immutablePendingIntentFlag(sdkInt)
    }

    fun canDrawOverlays(
        context: Context,
        sdkInt: Int = Build.VERSION.SDK_INT
    ): Boolean {
        return if (sdkInt >= Build.VERSION_CODES.M) {
            runCatching { Settings.canDrawOverlays(context) }.getOrDefault(false)
        } else {
            // On Android 5.0–5.1 (API 21–22), SYSTEM_ALERT_WINDOW is granted at install time.
            true
        }
    }

    fun createOverlaySettingsIntent(
        context: Context,
        sdkInt: Int = Build.VERSION.SDK_INT
    ): Intent {
        return if (sdkInt >= Build.VERSION_CODES.M) {
            Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                "package:${context.packageName}".toUri()
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        } else {
            Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                "package:${context.packageName}".toUri()
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun isIgnoringBatteryOptimizations(
        context: Context,
        sdkInt: Int = Build.VERSION.SDK_INT
    ): Boolean {
        if (sdkInt < Build.VERSION_CODES.M) return true // Doze mode starts on API 23
        return runCatching {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return@runCatching true
            pm.isIgnoringBatteryOptimizations(context.packageName)
        }.getOrDefault(true)
    }

    @Suppress("DEPRECATION")
    fun isLockTaskPinned(
        activityManager: ActivityManager?,
        sdkInt: Int = Build.VERSION.SDK_INT
    ): Boolean {
        if (activityManager == null) return false
        return runCatching {
            if (sdkInt >= Build.VERSION_CODES.M) {
                activityManager.lockTaskModeState != ActivityManager.LOCK_TASK_MODE_NONE
            } else {
                activityManager.isInLockTaskMode
            }
        }.getOrDefault(false)
    }

    fun scheduleAlarmCompat(
        alarmManager: AlarmManager,
        triggerAtMillis: Long,
        pending: PendingIntent,
        exactAllowed: Boolean,
        sdkInt: Int = Build.VERSION.SDK_INT
    ) {
        if (sdkInt >= Build.VERSION_CODES.M) {
            if (exactAllowed) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
            }
        } else {
            // API 21–22 (Android 5.0–5.1) pre-Doze exact / inexact fallback
            if (exactAllowed) {
                alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
            } else {
                alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
            }
        }
    }

    fun scheduleInexactWhileIdleCompat(
        alarmManager: AlarmManager,
        triggerAtMillis: Long,
        pending: PendingIntent,
        sdkInt: Int = Build.VERSION.SDK_INT
    ) {
        if (sdkInt >= Build.VERSION_CODES.M) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
        } else {
            alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
        }
    }

    fun supportsCloudAi(sdkInt: Int = Build.VERSION.SDK_INT): Boolean =
        sdkInt >= MIN_CLOUD_AI_SDK

    fun supportsModernFirebase(sdkInt: Int = Build.VERSION.SDK_INT): Boolean =
        sdkInt >= MIN_FIREBASE_SDK

    fun isLegacyAndroid(sdkInt: Int = Build.VERSION.SDK_INT): Boolean =
        sdkInt <= Build.VERSION_CODES.M

    fun androidVersionLabel(sdkInt: Int = Build.VERSION.SDK_INT): String = when (sdkInt) {
        21 -> "Android 5.0 Lollipop"
        22 -> "Android 5.1 Lollipop"
        23 -> "Android 6.0 Marshmallow"
        24 -> "Android 7.0 Nougat"
        25 -> "Android 7.1 Nougat"
        26 -> "Android 8.0 Oreo"
        27 -> "Android 8.1 Oreo"
        28 -> "Android 9 Pie"
        29 -> "Android 10"
        30 -> "Android 11"
        31, 32 -> "Android 12"
        33 -> "Android 13"
        34 -> "Android 14"
        35 -> "Android 15"
        36 -> "Android 16"
        else -> "Android API $sdkInt"
    }
}
