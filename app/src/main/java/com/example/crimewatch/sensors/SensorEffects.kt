package com.example.crimewatch.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect

/*
 * SENSOR HELPERS FOR COMPOSE (Android Sensor Framework)
 * Each helper registers a SensorEventListener with the SensorManager while
 * the screen is visible (resumed) and unregisters it when the app is paused,
 * so sensors never run in the background and waste battery.
 */

/*
 * Live values of one sensor, or null if the device doesn't have it.
 * Light sensor: values[0] = lux. Accelerometer: values = x, y, z in m/s².
 */
@Composable
fun rememberSensorValues(sensorType: Int): FloatArray? {
    val context = LocalContext.current
    val sensorManager = remember {
        context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    }
    val sensor = remember(sensorType) { sensorManager.getDefaultSensor(sensorType) }
    var values by remember(sensorType) { mutableStateOf<FloatArray?>(null) }

    LifecycleResumeEffect(sensor) {
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                // Copy: Android reuses the event's array for the next reading
                values = event.values.copyOf()
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        sensor?.let {
            sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI)
        }
        onPauseOrDispose { sensorManager.unregisterListener(listener) }
    }
    return values
}

// LIGHT SENSOR: current brightness in lux, or null if unavailable / not read yet
@Composable
fun rememberLightLevel(): Float? =
    rememberSensorValues(Sensor.TYPE_LIGHT)?.getOrNull(0)

// ACCELEROMETER: current total force in g, or null if unavailable / not read yet
@Composable
fun rememberGForce(): Float? =
    rememberSensorValues(Sensor.TYPE_ACCELEROMETER)?.let { v ->
        SensorRules.gForce(v[0], v[1], v[2])
    }

// True if this device has the given sensor
@Composable
fun hasSensor(sensorType: Int): Boolean {
    val context = LocalContext.current
    return remember(sensorType) {
        val manager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        manager.getDefaultSensor(sensorType) != null
    }
}

/*
 * ACCELEROMETER: calls onShake when the phone is shaken.
 * Only listens while this composable is on screen and the app is resumed.
 */
@Composable
fun ShakeListener(onShake: () -> Unit) {
    val context = LocalContext.current
    // Always call the newest onShake, even if the screen recomposes
    val currentOnShake by rememberUpdatedState(onShake)
    val detector = remember { ShakeDetector() }

    LifecycleResumeEffect(Unit) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val (x, y, z) = event.values
                if (detector.onReading(x, y, z, System.currentTimeMillis())) {
                    currentOnShake()
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        accelerometer?.let {
            sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI)
        }
        onPauseOrDispose { sensorManager.unregisterListener(listener) }
    }
}
