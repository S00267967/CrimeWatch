package com.example.crimewatch.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.crimewatch.data.CrimeWatchDatabase
import java.io.File
import java.util.concurrent.TimeUnit

/*
 * REPORT CLEANUP WORKER (background task run by WorkManager)
 * Deletes incident reports older than RETENTION_DAYS so the local database
 * only keeps recent, relevant reports and does not grow forever.
 * It runs once a day (see ReportCleanupScheduler) and can also be started
 * from the Settings screen with "Run cleanup now".
 */
class ReportCleanupWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    // doWork() runs on a background thread, so the database call never blocks the UI
    override suspend fun doWork(): Result {
        return try {
            val dao = CrimeWatchDatabase.getDatabase(applicationContext).incidentDao()
            val cutoff = cutoffMillis(System.currentTimeMillis())

            // Delete the photo files of the old reports first...
            dao.getIncidentsOlderThan(cutoff).forEach { report ->
                report.photoPath?.let { File(it).delete() }
            }
            // ...then the reports themselves
            val deleted = dao.deleteOlderThan(cutoff)

            // Output data lets the Settings screen show how many reports were removed
            Result.success(workDataOf(KEY_DELETED_COUNT to deleted))
        } catch (e: Exception) {
            // Something went wrong (e.g. database busy): let WorkManager try again later
            Result.retry()
        }
    }

    companion object {
        // Reports older than this are removed
        const val RETENTION_DAYS = 30L

        // Key for the number of deleted reports in the worker's output data
        const val KEY_DELETED_COUNT = "deleted_count"

        // Pure function, kept separate so it can be unit tested without a device
        fun cutoffMillis(now: Long, retentionDays: Long = RETENTION_DAYS): Long =
            now - TimeUnit.DAYS.toMillis(retentionDays)
    }
}
