package com.example.crimewatch

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.crimewatch.data.CrimeWatchDatabase
import com.example.crimewatch.data.Incident
import com.example.crimewatch.work.ReportCleanupScheduler
import com.example.crimewatch.work.ReportCleanupWorker
import androidx.work.WorkInfo
import androidx.work.WorkManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

/*
 * REPORTS VIEWMODEL (the ViewModel part of MVVM)
 * Holds the incident report state shared by the Home, Reports, Detail and
 * Edit screens, and is the only class that talks to the Room DAO.
 * It survives rotation, so data is not reloaded or lost on configuration change.
 */
class ReportsViewModel(
    application: Application
) : AndroidViewModel(application) {

    // Step 1: connect to the database
    private val incidentDao = CrimeWatchDatabase.getDatabase(application).incidentDao()

    // Step 2: state exposed to the UI as read-only StateFlows
    // All saved reports (empty until loaded)
    private val _reports = MutableStateFlow<List<Incident>>(emptyList())
    val reports: StateFlow<List<Incident>> = _reports.asStateFlow()

    // The single report currently being viewed or edited
    private val _selectedReport = MutableStateFlow<Incident?>(null)
    val selectedReport: StateFlow<Incident?> = _selectedReport.asStateFlow()

    // A photo just taken on the Camera screen, waiting to be picked up by the report form
    private val _pendingPhotoPath = MutableStateFlow<String?>(null)
    val pendingPhotoPath: StateFlow<String?> = _pendingPhotoPath.asStateFlow()

    // Step 3: load saved reports as soon as the ViewModel is created
    init {
        loadReports()
    }

    // Status of the "Run cleanup now" task, shown on the Settings screen.
    // WorkManager reports each state change (queued, running, finished) as a Flow.
    val cleanupStatus: StateFlow<String?> = WorkManager.getInstance(application)
        .getWorkInfosForUniqueWorkFlow(ReportCleanupScheduler.CLEANUP_NOW)
        .map { infos -> infos.firstOrNull() }
        .onEach { info ->
            // Reports may have been deleted in the background, so re-read the list
            if (info?.state == WorkInfo.State.SUCCEEDED) loadReports()
        }
        .map { info -> describeCleanup(info) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    // Start the cleanup straight away (one-time work request)
    fun runCleanupNow() {
        ReportCleanupScheduler.runNow(getApplication())
    }

    // Turns WorkManager's state into a short message for the UI
    private fun describeCleanup(info: WorkInfo?): String? = when (info?.state) {
        null -> null
        WorkInfo.State.ENQUEUED, WorkInfo.State.BLOCKED -> "Cleanup queued…"
        WorkInfo.State.RUNNING -> "Cleaning up…"
        WorkInfo.State.SUCCEEDED -> {
            val count = info.outputData.getInt(ReportCleanupWorker.KEY_DELETED_COUNT, 0)
            when (count) {
                0 -> "Cleanup finished: no old reports to remove."
                1 -> "Cleanup finished: removed 1 old report."
                else -> "Cleanup finished: removed $count old reports."
            }
        }
        WorkInfo.State.FAILED -> "Cleanup failed. Try again later."
        WorkInfo.State.CANCELLED -> "Cleanup cancelled."
    }

    // READ: refresh the full list from Room.
    // Public so screens can re-read after the daily background cleanup may have run.
    fun loadReports() {
        viewModelScope.launch {
            _reports.value = incidentDao.getAllIncidents()
        }
    }

    // READ: load one report for the Detail / Edit screens
    fun loadReport(id: Int) {
        viewModelScope.launch {
            _selectedReport.value = incidentDao.getIncidentById(id)
        }
    }

    // Clear the selection when opening a blank "new report" form
    fun clearSelectedReport() {
        _selectedReport.value = null
    }

    // Called by the Camera screen after a photo is saved
    fun setPendingPhoto(photoPath: String) {
        _pendingPhotoPath.value = photoPath
    }

    // Called by the report form once it has taken the new photo
    fun consumePendingPhoto() {
        _pendingPhotoPath.value = null
    }

    // Deletes a photo that was taken on the form but never saved to a report
    // (retaken, removed, or the form was cancelled), so it doesn't waste storage
    fun discardUnsavedPhoto(photoPath: String?, savedPhotoPath: String?) {
        if (photoPath != null && photoPath != savedPhotoPath) {
            deletePhotoFile(photoPath)
        }
    }

    // CREATE or UPDATE: existing == null means a new report
    fun saveReport(
        existing: Incident?,
        title: String,
        category: String,
        description: String,
        location: String,
        photoPath: String?
    ) {
        // Remove spaces from the start and end of every field
        val cleanTitle = title.trim()
        // Never save a report without a title or category
        if (cleanTitle.isEmpty() || category.isEmpty()) return

        viewModelScope.launch {
            if (existing == null) {
                incidentDao.insert(
                    Incident(
                        title = cleanTitle,
                        category = category,
                        description = description.trim(),
                        location = location.trim(),
                        photoPath = photoPath
                    )
                )
            } else {
                // copy() keeps the id and original reportedAt time
                val updated = existing.copy(
                    title = cleanTitle,
                    category = category,
                    description = description.trim(),
                    location = location.trim(),
                    photoPath = photoPath
                )
                incidentDao.update(updated)
                // The photo was replaced or removed: delete the old file
                if (existing.photoPath != null && existing.photoPath != photoPath) {
                    deletePhotoFile(existing.photoPath)
                }
                _selectedReport.value = updated
            }
            // Re-read so every screen shows the latest data
            _reports.value = incidentDao.getAllIncidents()
        }
    }

    // DELETE
    fun deleteReport(incident: Incident) {
        viewModelScope.launch {
            incidentDao.delete(incident)
            // Remove the report's photo from storage as well
            incident.photoPath?.let { deletePhotoFile(it) }
            _selectedReport.value = null
            _reports.value = incidentDao.getAllIncidents()
        }
    }

    // Deletes a photo file from the app's private storage
    private fun deletePhotoFile(path: String) {
        File(path).delete()
    }
}
