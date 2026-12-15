package com.example.crimewatch

import com.example.crimewatch.work.ReportCleanupWorker
import org.junit.Assert.assertEquals
import org.junit.Test

/*
 * Local unit test (runs on the computer, no emulator needed).
 * Checks the cutoff time the cleanup worker uses to decide what is "old".
 */
class ReportCleanupWorkerUnitTest {

    private val oneDayMillis = 24L * 60 * 60 * 1000

    @Test
    fun cutoffIsThirtyDaysBeforeNowByDefault() {
        val now = 100L * oneDayMillis

        val cutoff = ReportCleanupWorker.cutoffMillis(now)

        assertEquals(70L * oneDayMillis, cutoff)
    }

    @Test
    fun cutoffUsesCustomRetentionPeriod() {
        val now = 10L * oneDayMillis

        val cutoff = ReportCleanupWorker.cutoffMillis(now, retentionDays = 7)

        assertEquals(3L * oneDayMillis, cutoff)
    }
}
