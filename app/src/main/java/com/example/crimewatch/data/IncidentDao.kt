package com.example.crimewatch.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update

/*
 * DAO - Data Access Object
 * Defines every database operation the app uses on the incidents table:
 * Create, Read, Update and Delete (CRUD).
 */
@Dao
interface IncidentDao {

    // CREATE - save a new report, returns the new row id
    @Insert
    suspend fun insert(incident: Incident): Long

    // READ - all reports, newest first (Reports screen list)
    @Query("SELECT * FROM incidents ORDER BY reportedAt DESC")
    suspend fun getAllIncidents(): List<Incident>

    // READ - a single report by id (Detail and Edit screens)
    @Query("SELECT * FROM incidents WHERE id = :id")
    suspend fun getIncidentById(id: Int): Incident?

    // UPDATE - Room matches the row using the primary key (id)
    @Update
    suspend fun update(incident: Incident)

    // DELETE - Room matches the row using the primary key (id)
    @Delete
    suspend fun delete(incident: Incident)

    // READ (background cleanup) - the reports about to be removed, so their
    // photo files can be deleted first
    @Query("SELECT * FROM incidents WHERE reportedAt < :cutoff")
    suspend fun getIncidentsOlderThan(cutoff: Long): List<Incident>

    // DELETE (background cleanup) - removes every report created before the cutoff
    // time and returns how many rows were deleted. Used by ReportCleanupWorker.
    @Query("DELETE FROM incidents WHERE reportedAt < :cutoff")
    suspend fun deleteOlderThan(cutoff: Long): Int
}
