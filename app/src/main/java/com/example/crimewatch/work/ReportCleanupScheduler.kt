package com.example.crimewatch.work

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

/*
 * Schedules the cleanup worker. Unique work names stop duplicates being
 * queued every time the app opens.
 */
object ReportCleanupScheduler {

    // Name of the daily periodic task
    const val DAILY_CLEANUP = "daily_report_cleanup"

    // Name of the one-time task started from Settings
    const val CLEANUP_NOW = "report_cleanup_now"

    // PERIODIC: run once a day, only when the battery is not low.
    // KEEP means an already-scheduled task is left as it is.
    fun scheduleDaily(context: Context) {
        val request = PeriodicWorkRequestBuilder<ReportCleanupWorker>(1, TimeUnit.DAYS)
            .setConstraints(
                Constraints.Builder()
                    .setRequiresBatteryNotLow(true)
                    .build()
            )
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            DAILY_CLEANUP,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    // ONE-TIME: run the same cleanup immediately (Settings button).
    // REPLACE means tapping again restarts it instead of queuing a second copy.
    fun runNow(context: Context) {
        val request = OneTimeWorkRequestBuilder<ReportCleanupWorker>().build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            CLEANUP_NOW,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }
}