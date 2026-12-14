package com.example.crimewatch

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.crimewatch.data.CrimeWatchDatabase
import com.example.crimewatch.data.Incident
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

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

    // Step 3: load saved reports as soon as the ViewModel is created
    init {
        loadReports()
    }

    // READ: refresh the full list from Room
    private fun loadReports() {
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

    // CREATE or UPDATE: existing == null means a new report
    fun saveReport(
        existing: Incident?,
        title: String,
        category: String,
        description: String,
        location: String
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
                        location = location.trim()
                    )
                )
            } else {
                // copy() keeps the id and original reportedAt time
                val updated = existing.copy(
                    title = cleanTitle,
                    category = category,
                    description = description.trim(),
                    location = location.trim()
                )
                incidentDao.update(updated)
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
            _selectedReport.value = null
            _reports.value = incidentDao.getAllIncidents()
        }
    }
}
