package com.example.background

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.LocalPreferencesStore
import com.example.data.PhotoPrivacyManager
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
