package com.example.crimewatch

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import android.hardware.Sensor
import com.example.crimewatch.sensors.SensorRules
import com.example.crimewatch.sensors.hasSensor
import com.example.crimewatch.sensors.rememberGForce
import com.example.crimewatch.sensors.rememberLightLevel
import com.example.crimewatch.work.ReportCleanupWorker
import java.util.Locale

/*
 * SETTINGS SCREEN
 * Explains the automatic background cleanup (WorkManager) and lets the
 * user run it immediately, showing its live status.
 */
@Composable
fun SettingsScreen(
    cleanupStatus: String?,
    onRunCleanupNow: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Settings",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = "App preferences",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        // Sensors: live readings and what each one does in the app
        val lux = rememberLightLevel()
        val gForce = rememberGForce()
        val hasLight = hasSensor(Sensor.TYPE_LIGHT)
        val hasAccelerometer = hasSensor(Sensor.TYPE_ACCELEROMETER)
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Sensors",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = when {
                        !hasLight -> "Light sensor: not available on this device"
                        lux == null -> "Light sensor: waiting for a reading…"
                        else -> "Light: ${lux.toInt()} lux" +
                                if (SensorRules.isLowLight(lux)) " (low light, camera flash turns on)" else " (normal)"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = when {
                        !hasAccelerometer -> "Accelerometer: not available on this device"
                        gForce == null -> "Accelerometer: waiting for a reading…"
                        else -> "Movement: " + String.format(Locale.UK, "%.2f", gForce) + " g"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Shake the phone on Home, Reports or Settings to start a new report.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Appearance: the theme follows the device setting
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Appearance",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "CrimeWatch uses light or dark mode to match your device. " +
                            "Change it in your phone's Display settings.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Automatic cleanup",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Once a day, reports older than ${ReportCleanupWorker.RETENTION_DAYS} days " +
                            "are deleted in the background so only recent incidents are kept.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = onRunCleanupNow,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text("Run cleanup now")
                }
                // Live status from WorkManager (hidden until the button is used)
                if (cleanupStatus != null) {
                    Text(
                        text = cleanupStatus,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
