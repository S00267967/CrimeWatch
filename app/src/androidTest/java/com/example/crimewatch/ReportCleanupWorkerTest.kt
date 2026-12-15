package com.example.crimewatch

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.ListenableWorker
import androidx.work.testing.TestListenableWorkerBuilder
import com.example.crimewatch.data.CrimeWatchDatabase
import com.example.crimewatch.data.Incident
import com.example.crimewatch.work.ReportCleanupWorker
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.TimeUnit

/*
 * Instrumented test for the WorkManager cleanup task.
 * TestListenableWorkerBuilder runs the worker directly, without waiting
 * for WorkManager's daily schedule. It uses the app's real database, so it
 * removes the test reports it creates when it finishes.
 */
@RunWith(AndroidJUnit4::class)
class ReportCleanupWorkerTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val dao = CrimeWatchDatabase.getDatabase(context).incidentDao()

    @Test
    fun workerDeletesOldReportsAndKeepsRecentOnes() = runBlocking {
        val now = System.currentTimeMillis()
        val oldId = dao.insert(
            Incident(
                title = "TEST old report", category = "Other", description = "",
                location = "", reportedAt = now - TimeUnit.DAYS.toMillis(40)
            )
        ).toInt()
        val recentId = dao.insert(
            Incident(
                title = "TEST recent report", category = "Other", description = "",
                location = "", reportedAt = now
            )
        ).toInt()

        val worker = TestListenableWorkerBuilder<ReportCleanupWorker>(context).build()
        val result = worker.doWork()

        // The worker reports success and how many rows it removed
        assertTrue(result is ListenableWorker.Result.Success)
        val deleted = result.outputData.getInt(ReportCleanupWorker.KEY_DELETED_COUNT, -1)
        assertTrue(deleted >= 1)

        // The 40-day-old report is gone, today's report is kept
        assertNull(dao.getIncidentById(oldId))
        val recent = dao.getIncidentById(recentId)
        assertNotNull(recent)
        assertEquals("TEST recent report", recent?.title)

        // Tidy up the report this test added
        dao.delete(recent!!)
    }
}
