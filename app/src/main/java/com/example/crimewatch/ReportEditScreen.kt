package com.example.crimewatch

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.TextButton
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import java.io.File
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.crimewatch.data.IncidentCategories

// Navigation passes this id when the form should create a new report
const val NEW_REPORT_ID = -1

/*
 * REPORT EDIT SCREEN (CREATE + UPDATE)
 * reportId == NEW_REPORT_ID -> blank form, Save inserts a new row.
 * Any other id               -> form filled from Room, Save updates that row.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportEditScreen(
    reportId: Int,
    viewModel: ReportsViewModel,
    onCancel: () -> Unit,
    onSaved: () -> Unit,
    onAddPhoto: () -> Unit
) {
    val isNew = reportId == NEW_REPORT_ID

    // Load the report being edited, or clear any old selection for a new one
    LaunchedEffect(reportId) {
        if (isNew) viewModel.clearSelectedReport() else viewModel.loadReport(reportId)
    }

    val selected by viewModel.selectedReport.collectAsStateWithLifecycle()
    val existing = selected?.takeIf { !isNew && it.id == reportId }

    // Form fields. rememberSaveable keeps typed text through rotation;
    // keying on existing?.id fills the fields once the report has loaded.
    var title by rememberSaveable(existing?.id) { mutableStateOf(existing?.title ?: "") }
    var category by rememberSaveable(existing?.id) { mutableStateOf(existing?.category ?: "") }
    var location by rememberSaveable(existing?.id) { mutableStateOf(existing?.location ?: "") }
    var description by rememberSaveable(existing?.id) { mutableStateOf(existing?.description ?: "") }
    // Path of the report's photo (null = no photo)
    var photoPath by rememberSaveable(existing?.id) { mutableStateOf(existing?.photoPath) }

    // When the Camera screen returns a new photo, show it on the form
    val pendingPhoto by viewModel.pendingPhotoPath.collectAsStateWithLifecycle()
    LaunchedEffect(pendingPhoto) {
        pendingPhoto?.let { newPath ->
            // Retake: the previous photo is thrown away if it was never saved
            viewModel.discardUnsavedPhoto(photoPath, existing?.photoPath)
            photoPath = newPath
            viewModel.consumePendingPhoto()
        }
    }

    // Leaving without saving: delete any photo taken during this visit
    val cancelForm = {
        viewModel.discardUnsavedPhoto(photoPath, existing?.photoPath)
        onCancel()
    }
    // The phone's Back gesture counts as Cancel too
    BackHandler(onBack = cancelForm)

    // Only show validation errors after the user has tried to save
    var showErrors by rememberSaveable { mutableStateOf(false) }
    val titleError = title.isBlank()
    val categoryError = category.isBlank()

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = { Text(if (isNew) "New report" else "Edit report") },
                windowInsets = WindowInsets(0, 0, 0, 0),
                navigationIcon = {
                    IconButton(onClick = cancelForm) {
                        Icon(Icons.Filled.Close, contentDescription = "Cancel")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    navigationIconContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        }
    ) { innerPadding ->
        // LANDSCAPE: the form splits into two columns (details | photo + buttons)
        // instead of stretching one tall portrait column across a wide screen
        val isLandscape =
            LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

        // Part 1: the text fields and category chips
        val detailsSection: @Composable ColumnScope.() -> Unit = {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Title *") },
                singleLine = true,
                isError = showErrors && titleError,
                supportingText = {
                    if (showErrors && titleError) Text("Enter a short title for the incident")
                },
                modifier = Modifier.fillMaxWidth()
            )

            // Category picker: one chip per category
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Category *",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (showErrors && categoryError) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IncidentCategories.all.forEach { option ->
                        FilterChip(
                            selected = category == option,
                            onClick = { category = option },
                            label = { Text(option) }
                        )
                    }
                }
                if (showErrors && categoryError) {
                    Text(
                        text = "Choose a category",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            OutlinedTextField(
                value = location,
                onValueChange = { location = it },
                label = { Text("Location") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

        }

        // Part 2: the photo and the Cancel / Save buttons
        val photoAndActionsSection: @Composable ColumnScope.() -> Unit = {
            // PHOTO: preview of the CameraX photo, or a button to take one
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Photo",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val currentPhoto = photoPath
                if (currentPhoto == null) {
                    OutlinedButton(
                        onClick = onAddPhoto,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Text("  Add photo")
                    }
                } else {
                    // Coil loads the saved JPEG file and shows it the right way up
                    AsyncImage(
                        model = File(currentPhoto),
                        contentDescription = "Photo attached to this report",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(4f / 3f)
                            .clip(MaterialTheme.shapes.medium)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = onAddPhoto,
                            modifier = Modifier.weight(1f)
                        ) { Text("Retake") }
                        TextButton(
                            onClick = {
                                viewModel.discardUnsavedPhoto(photoPath, existing?.photoPath)
                                photoPath = null
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Remove photo", color = MaterialTheme.colorScheme.error) }
                    }
                }
            }

            // Cancel and Save actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = cancelForm,
                    modifier = Modifier.weight(1f)
                ) { Text("Cancel") }

                Button(
                    onClick = {
                        if (titleError || categoryError) {
                            showErrors = true
                        } else {
                            viewModel.saveReport(existing, title, category, description, location, photoPath)
                            onSaved()
                        }
                    },
                    // In edit mode, wait for the report to load so Save never inserts a duplicate
                    enabled = isNew || existing != null,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) { Text(if (isNew) "Save report" else "Save changes") }
            }
        }

        // Scrollable so every field and button stays reachable on small screens
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (isLandscape) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) { detailsSection() }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) { photoAndActionsSection() }
                }
            } else {
                // PORTRAIT: one column, same order as before
                detailsSection()
                photoAndActionsSection()
            }
        }
    }
}
