package com.example.crimewatch.camera

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.view.Surface
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.compose.CameraXViewfinder
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LargeFloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.crimewatch.sensors.SensorRules
import com.example.crimewatch.sensors.rememberLightLevel
import android.content.res.Configuration

/*
 * CAMERA SCREEN
 * 1. Checks / asks for the CAMERA permission.
 * 2. Shows the live CameraX preview with a capture button and a close button.
 * 3. When a photo is saved, returns its file path through onPhotoTaken.
 */
@Composable
fun CameraScreen(
    onPhotoTaken: (photoPath: String) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current

    // Is the permission already granted?
    var hasPermission by remember { mutableStateOf(isCameraGranted(context)) }
    // Did the user say no to the system dialog?
    var permissionDenied by remember { mutableStateOf(false) }
    // After two refusals Android stops showing the dialog ("don't ask again"),
    // so the only way left is the app's page in the phone's Settings
    var permanentlyDenied by remember { mutableStateOf(false) }

    // Standard Activity Result API for asking for a runtime permission
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
        permissionDenied = !granted
        // If Android will no longer show a rationale, the dialog is blocked for good
        permanentlyDenied = !granted && context.findActivity()?.let { activity ->
            !ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.CAMERA)
        } == true
    }

    // Ask once when the screen first opens
    LaunchedEffect(Unit) {
        if (!hasPermission) permissionLauncher.launch(Manifest.permission.CAMERA)
    }

    // Re-check whenever the user comes back to the app (e.g. from Settings)
    LifecycleResumeEffect(Unit) {
        hasPermission = isCameraGranted(context)
        onPauseOrDispose { }
    }

    if (hasPermission) {
        CameraPreviewContent(onPhotoTaken = onPhotoTaken, onClose = onClose)
    } else {
        PermissionMessage(
            denied = permissionDenied,
            openSettings = permanentlyDenied,
            onRequest = {
                if (permanentlyDenied) {
                    // Open this app's page in the phone's Settings
                    val intent = Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", context.packageName, null)
                    )
                    context.startActivity(intent)
                } else {
                    permissionLauncher.launch(Manifest.permission.CAMERA)
                }
            },
            onClose = onClose
        )
    }
}

// Live preview + buttons (only shown once permission is granted)
@Composable
private fun CameraPreviewContent(
    onPhotoTaken: (String) -> Unit,
    onClose: () -> Unit,
    viewModel: CameraViewModel = viewModel()
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val view = LocalView.current
    val surfaceRequest by viewModel.surfaceRequest.collectAsStateWithLifecycle()
    val isCapturing by viewModel.isCapturing.collectAsStateWithLifecycle()
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()

    // LIGHT SENSOR: in a dark scene, switch the flash on automatically
    val lux = rememberLightLevel()
    val isLowLight = lux != null && SensorRules.isLowLight(lux)
    LaunchedEffect(isLowLight) { viewModel.setLowLightFlash(isLowLight) }

    // Start the camera; it stops automatically when this screen leaves
    LaunchedEffect(lifecycleOwner) {
        viewModel.bindToCamera(context.applicationContext, lifecycleOwner)
    }

    // In landscape the capture button moves to the side so it stays reachable
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // The live camera image
        surfaceRequest?.let { request ->
            CameraXViewfinder(
                surfaceRequest = request,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Close (X) button, top left
        FilledIconButton(
            onClick = onClose,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(16.dp),
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface
            )
        ) {
            Icon(Icons.Filled.Close, contentDescription = "Close camera")
        }

        // Low-light notice from the light sensor
        if (isLowLight) {
            Text(
                text = "Low light: flash on",
                color = MaterialTheme.colorScheme.onPrimary,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
                    .background(MaterialTheme.colorScheme.primary, MaterialTheme.shapes.small)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }

        // Error message, if the camera or capture failed
        errorMessage?.let { message ->
            Text(
                text = message,
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 80.dp, start = 24.dp, end = 24.dp)
                    .background(MaterialTheme.colorScheme.surface, MaterialTheme.shapes.medium)
                    .padding(12.dp)
            )
        }

        // Capture button: bottom centre in portrait, right centre in landscape
        LargeFloatingActionButton(
            onClick = {
                if (!isCapturing) {
                    val rotation = view.display?.rotation ?: Surface.ROTATION_0
                    viewModel.takePhoto(context, rotation, onSaved = onPhotoTaken)
                }
            },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(if (isLandscape) Alignment.CenterEnd else Alignment.BottomCenter)
                .padding(32.dp)
        ) {
            if (isCapturing) {
                CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(32.dp)
                )
            } else {
                Text("Capture", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

// Shown while waiting for, or after refusing, the camera permission
@Composable
private fun PermissionMessage(
    denied: Boolean,
    openSettings: Boolean,
    onRequest: () -> Unit,
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Camera access needed",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = if (openSettings) {
                "Camera access is turned off for CrimeWatch. Tap Open settings, " +
                        "then Permissions > Camera > Allow, and come back."
            } else if (denied) {
                "CrimeWatch needs the camera to add a photo to your report. " +
                        "You can allow it below, or in your phone's app settings."
            } else {
                "Allow camera access to take a photo for your report."
            },
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Button(
            onClick = onRequest,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        ) { Text(if (openSettings) "Open settings" else "Allow camera") }
        OutlinedButton(
            onClick = onClose,
            modifier = Modifier.fillMaxWidth()
        ) { Text("Not now") }
    }
}

// True if the CAMERA permission is currently granted
private fun isCameraGranted(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED

// Finds the Activity behind a Compose context (needed for the rationale check)
private fun Context.findActivity(): Activity? {
    var current = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}
