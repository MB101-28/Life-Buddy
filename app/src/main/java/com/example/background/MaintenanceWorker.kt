package com.example.background

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.LocalPreferencesStore
import com.example.data.PhotoPrivacyManager
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

class MaintenanceWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        return try {
            val store = LocalPreferencesStore(applicationContext)
            val schedules = store.getCachedSchedules()
            val count = AlarmScheduler(applicationContext).rescheduleAll(schedules)
            store.recordBootRecovery("PERIODIC_MAINTENANCE", count)

            // Prune check-in photos older than 7 days to protect child privacy and save storage
            PhotoPrivacyManager(applicationContext).pruneOldPhotos()

            // Retry any queued rotating passcode email if connectivity is available
            val passcodeState = store.getRotatingPasscodeState()
            if (passcodeState.pendingEmailDelivery && passcodeState.pendingEmailCode.length == 6 &&
                com.example.data.NetworkMonitor(applicationContext).isOnlineNow()
            ) {
                val kidId = runCatching { store.getActiveKidId() }.getOrDefault(com.example.model.DEFAULT_KID_ID)
                val childName = runCatching {
                    store.getFamilyRegistry().kids.firstOrNull { it.id == kidId }?.name
                }.getOrNull().orEmpty().ifBlank { "Buddy" }
                val emailSnapshot = com.example.guard.AppGuardManager.buildEmailSnapshot(
                    context = applicationContext,
                    store = store
                )
                val res = com.example.email.GuardianEmailSender.sendRotatingPasscodeEmail(
                    context = applicationContext,
                    recipientEmail = passcodeState.resolvedRecipientEmail,
                    childName = childName,
                    passcode = passcodeState.pendingEmailCode,
                    reason = passcodeState.lastRotationReason.label,
                    lockTitle = passcodeState.lockScope.label,
                    rotationSequence = passcodeState.rotationSequence,
                    snapshot = emailSnapshot
                )
                if (res is com.example.email.EmailSendResult.Sent) {
                    store.saveRotatingPasscodeState(
                        passcodeState.copy(
                            pendingEmailDelivery = false,
                            pendingEmailCode = "",
                            lastEmailSentMillis = System.currentTimeMillis(),
                            lastEmailStatus = "One-time code #${passcodeState.rotationSequence} emailed via ${res.viaChannel} to ${com.example.model.maskEmailAddress(res.recipientEmail)}"
                        )
                    )
                }
            }

            // Send scheduled Daily/Weekly Parent Wellness Digest if enabled and due
            val lockdownCfg = store.getHabitLockdownConfig()
            val recipient = lockdownCfg.guardianEmail.trim()
                .takeIf { com.example.model.isValidEmailFormat(it) }
                ?: passcodeState.resolvedRecipientEmail
            if (com.example.model.isAutoDigestDue(lockdownCfg.autoDigestFrequency, lockdownCfg.lastDigestSentMillis) &&
                com.example.model.isValidEmailFormat(recipient) &&
                com.example.data.NetworkMonitor(applicationContext).isOnlineNow()
            ) {
                val kidId = runCatching { store.getActiveKidId() }.getOrDefault(com.example.model.DEFAULT_KID_ID)
                val childName = runCatching {
                    store.getFamilyRegistry().kids.firstOrNull { it.id == kidId }?.name
                }.getOrNull().orEmpty().ifBlank { "Buddy" }
                val uid = LocalPreferencesStore.GUEST_UID
                val logs = store.getCachedHabitLogs(uid)
                val routines = store.getCachedRoutines(uid)
                val todayKey = com.example.data.LifeBuddyRepository.todayDateKey()
                val doneToday = routines.count { it.enabled && it.isCompletedOn(todayKey) }
                val report = com.example.model.computeWeeklyWellnessReport(
                    logs = logs,
                    routinesCompletedToday = doneToday,
                    starHistory = emptyList(),
                    tamperEvents = emptyList()
                )
                val emailSnapshot = com.example.guard.AppGuardManager.buildEmailSnapshot(
                    context = applicationContext,
                    store = store
                )
                val screenTime = store.screenTimeFlow.first()
                val digestRes = com.example.email.GuardianEmailSender.sendWellnessDigestEmail(
                    context = applicationContext,
                    recipientEmail = recipient,
                    childName = childName,
                    digestPeriodLabel = lockdownCfg.autoDigestFrequency.label,
                    report = report,
                    snapshot = emailSnapshot,
                    screenUsedMinutesToday = screenTime.usedMinutes,
                    screenLimitMinutes = screenTime.clampedLimitMinutes
                )
                if (digestRes is com.example.email.EmailSendResult.Sent) {
                    store.saveHabitLockdownConfig(
                        lockdownCfg.copy(
                            lastDigestSentMillis = System.currentTimeMillis(),
                            lastDigestStatus = "Auto ${lockdownCfg.autoDigestFrequency.label} digest sent via ${digestRes.viaChannel}"
                        )
                    )
                }
            }
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "lifebuddy_daily_maintenance"

        fun enqueuePeriodic(context: Context) {
            val request = PeriodicWorkRequestBuilder<MaintenanceWorker>(
                24, TimeUnit.HOURS
            ).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
