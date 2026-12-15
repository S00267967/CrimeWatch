package com.example.crimewatch

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.crimewatch.camera.CameraScreen
import com.example.crimewatch.sensors.ShakeListener

// Top-level destinations shown in the bottom navigation bar
enum class Destination(val route: String, val label: String, val icon: ImageVector) {
    Home("home", "Home", Icons.Filled.Home),
    Reports("reports", "Reports", Icons.AutoMirrored.Filled.List),
    Settings("settings", "Settings", Icons.Filled.Settings)
}

// Routes for screens opened from the Reports flow.
// Only the report id is passed; each screen loads the report from Room.
object ReportRoutes {
    const val ARG_REPORT_ID = "reportId"

    const val DETAIL = "report/{$ARG_REPORT_ID}"
    fun detail(id: Int) = "report/$id"

    // Optional argument: no id (or -1) means "create a new report"
    const val EDIT = "report_edit?$ARG_REPORT_ID={$ARG_REPORT_ID}"
    fun edit(id: Int = NEW_REPORT_ID) = "report_edit?$ARG_REPORT_ID=$id"

    // Camera screen, opened from the report form (no arguments needed)
    const val CAMERA = "camera"
}

@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    // One ViewModel shared by every screen (scoped to the activity, survives rotation)
    val reportsViewModel: ReportsViewModel = viewModel()
    val reports by reportsViewModel.reports.collectAsStateWithLifecycle()
    val cleanupStatus by reportsViewModel.cleanupStatus.collectAsStateWithLifecycle()

    // Only show the bottom bar on the three top-level screens
    val showBottomBar = Destination.entries.any { it.route == currentRoute }

    // ACCELEROMETER: shaking the phone on a main screen starts a new report.
    // Only active on Home, Reports and Settings, so a shake can't
    // interrupt someone filling in a form or taking a photo.
    if (showBottomBar) {
        ShakeListener(onShake = { navController.navigate(ReportRoutes.edit()) })
    }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    Destination.entries.forEach { destination ->
                        NavigationBarItem(
                            selected = currentRoute == destination.route,
                            onClick = {
                                navController.navigate(destination.route) {
                                    // Keeps the back stack short: Back returns to Home
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(destination.icon, contentDescription = null) },
                            label = { Text(destination.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                indicatorColor = MaterialTheme.colorScheme.primary,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Destination.Home.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Destination.Home.route) {
                // Re-read in case the daily background cleanup removed old reports
                LaunchedEffect(Unit) { reportsViewModel.loadReports() }
                HomeScreen(
                    reportCount = reports.size,
                    onReportIncident = { navController.navigate(ReportRoutes.edit()) }
                )
            }

            composable(Destination.Reports.route) {
                LaunchedEffect(Unit) { reportsViewModel.loadReports() }
                ReportsScreen(
                    reports = reports,
                    onReportClick = { id -> navController.navigate(ReportRoutes.detail(id)) },
                    onAddReport = { navController.navigate(ReportRoutes.edit()) }
                )
            }

            composable(Destination.Settings.route) {
                SettingsScreen(
                    cleanupStatus = cleanupStatus,
                    onRunCleanupNow = { reportsViewModel.runCleanupNow() }
                )
            }

            // Detail: READ one report + DELETE
            composable(
                route = ReportRoutes.DETAIL,
                arguments = listOf(navArgument(ReportRoutes.ARG_REPORT_ID) { type = NavType.IntType })
            ) { entry ->
                val id = entry.arguments?.getInt(ReportRoutes.ARG_REPORT_ID) ?: NEW_REPORT_ID
                ReportDetailScreen(
                    reportId = id,
                    viewModel = reportsViewModel,
                    onBack = { navController.popBackStack() },
                    onEdit = { reportId -> navController.navigate(ReportRoutes.edit(reportId)) },
                    onDeleted = { navController.popBackStack() }
                )
            }

            // Add / Edit form: CREATE + UPDATE
            composable(
                route = ReportRoutes.EDIT,
                arguments = listOf(navArgument(ReportRoutes.ARG_REPORT_ID) {
                    type = NavType.IntType
                    defaultValue = NEW_REPORT_ID
                })
            ) { entry ->
                val id = entry.arguments?.getInt(ReportRoutes.ARG_REPORT_ID) ?: NEW_REPORT_ID
                ReportEditScreen(
                    reportId = id,
                    viewModel = reportsViewModel,
                    // Cancel and Save both return to whichever screen opened the form
                    onCancel = { navController.popBackStack() },
                    onSaved = { navController.popBackStack() },
                    onAddPhoto = { navController.navigate(ReportRoutes.CAMERA) }
                )
            }

            // Camera: take a photo, hand its path to the form, go back
            composable(ReportRoutes.CAMERA) {
                CameraScreen(
                    onPhotoTaken = { path ->
                        reportsViewModel.setPendingPhoto(path)
                        navController.popBackStack()
                    },
                    onClose = { navController.popBackStack() }
                )
            }
        }
    }
}
