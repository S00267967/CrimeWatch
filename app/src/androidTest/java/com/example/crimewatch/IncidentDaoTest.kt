package com.example.crimewatch

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.crimewatch.data.CrimeWatchDatabase
import com.example.crimewatch.data.Incident
import com.example.crimewatch.data.IncidentDao
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/*
 * Instrumented tests for the Room DAO (run on an emulator or device).
 * An in-memory database is used so tests never touch the real app data
 * and every test starts from an empty table.
 */
@RunWith(AndroidJUnit4::class)
class IncidentDaoTest {

    private lateinit var database: CrimeWatchDatabase
    private lateinit var dao: IncidentDao

    @Before
    fun createDatabase() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            CrimeWatchDatabase::class.java
        ).allowMainThreadQueries().build()
        dao = database.incidentDao()
    }

    @After
    fun closeDatabase() {
        database.close()
    }

    private fun sampleIncident(title: String = "Bike stolen", reportedAt: Long = 1_000L) =
        Incident(
            title = title,
            category = "Theft",
            description = "Bike taken from the rack",
            location = "Library",
            reportedAt = reportedAt
        )

    // CREATE + READ: an inserted report can be read back by its id
    @Test
    fun insertAndReadById() = runBlocking {
        val id = dao.insert(sampleIncident()).toInt()

        val saved = dao.getIncidentById(id)

        assertEquals("Bike stolen", saved?.title)
        assertEquals("Theft", saved?.category)
    }

    // READ: the list is returned newest first
    @Test
    fun getAllIncidentsNewestFirst() = runBlocking {
        dao.insert(sampleIncident(title = "Older", reportedAt = 1_000L))
        dao.insert(sampleIncident(title = "Newer", reportedAt = 2_000L))

        val all = dao.getAllIncidents()

        assertEquals(listOf("Newer", "Older"), all.map { it.title })
    }

    // UPDATE: changes are saved and the original id is kept
    @Test
    fun updateChangesStoredReport() = runBlocking {
        val id = dao.insert(sampleIncident()).toInt()
        val original = dao.getIncidentById(id)!!

        dao.update(original.copy(title = "Bike recovered", category = "Other"))

        val updated = dao.getIncidentById(id)
        assertEquals("Bike recovered", updated?.title)
        assertEquals("Other", updated?.category)
        assertEquals(1, dao.getAllIncidents().size)
    }

    // DELETE: the report is removed from the table
    @Test
    fun deleteRemovesReport() = runBlocking {
        val id = dao.insert(sampleIncident()).toInt()
        val saved = dao.getIncidentById(id)!!

        dao.delete(saved)

        assertNull(dao.getIncidentById(id))
        assertTrue(dao.getAllIncidents().isEmpty())
    }

    // DELETE (cleanup): only reports older than the cutoff are removed
    @Test
    fun deleteOlderThanRemovesOnlyOldReports() = runBlocking {
        dao.insert(sampleIncident(title = "Old", reportedAt = 1_000L))
        dao.insert(sampleIncident(title = "Recent", reportedAt = 5_000L))

        val deleted = dao.deleteOlderThan(cutoff = 2_000L)

        assertEquals(1, deleted)
        assertEquals(listOf("Recent"), dao.getAllIncidents().map { it.title })
    }

    // CAMERA: the photo path is saved with the report and can be changed or removed
    @Test
    fun photoPathIsStoredUpdatedAndCleared() = runBlocking {
        val id = dao.insert(sampleIncident().copy(photoPath = "/photos/report_1.jpg")).toInt()
        assertEquals("/photos/report_1.jpg", dao.getIncidentById(id)?.photoPath)

        // Retake: a new path replaces the old one
        dao.update(dao.getIncidentById(id)!!.copy(photoPath = "/photos/report_2.jpg"))
        assertEquals("/photos/report_2.jpg", dao.getIncidentById(id)?.photoPath)

        // Remove photo: the column goes back to null
        dao.update(dao.getIncidentById(id)!!.copy(photoPath = null))
        assertNull(dao.getIncidentById(id)?.photoPath)
    }

    // CLEANUP: the worker reads the old reports first so it can delete their photo files
    @Test
    fun getIncidentsOlderThanReturnsOnlyOldReports() = runBlocking {
        dao.insert(sampleIncident(title = "Old", reportedAt = 1_000L).copy(photoPath = "/photos/old.jpg"))
        dao.insert(sampleIncident(title = "Recent", reportedAt = 5_000L))

        val old = dao.getIncidentsOlderThan(cutoff = 2_000L)

        assertEquals(listOf("Old"), old.map { it.title })
        assertEquals("/photos/old.jpg", old.first().photoPath)
    }
}
