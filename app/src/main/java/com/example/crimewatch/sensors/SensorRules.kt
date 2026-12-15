package com.example.crimewatch.sensors

import kotlin.math.sqrt

/*
 * SENSOR RULES
 * The decisions CrimeWatch makes from raw sensor numbers. Kept as plain
 * Kotlin (no Android sensor objects) so they can be unit tested.
 */
object SensorRules {

    // Below this many lux the scene is too dark for a clear photo
    // (a dim room is roughly 10-50 lux, an office around 300-500 lux)
    const val LOW_LIGHT_LUX = 10f

    // A shake must be at least this strong, in g (1 g = normal gravity)
    const val SHAKE_THRESHOLD_G = 2.5f

    // Standard gravity in m/s² (same value as SensorManager.GRAVITY_EARTH)
    const val GRAVITY = 9.80665f

    // Minimum time between two shakes, so one shake can't open several forms
    const val SHAKE_COOLDOWN_MS = 1_500L

    // LIGHT SENSOR: is it too dark for a good photo?
    fun isLowLight(lux: Float): Boolean = lux < LOW_LIGHT_LUX

    // ACCELEROMETER: total force on the phone in g.
    // Lying still on a table this is about 1.0 (just gravity).
    fun gForce(x: Float, y: Float, z: Float): Float =
        sqrt(x * x + y * y + z * z) / GRAVITY
}

/*
 * Decides when accelerometer readings count as a "shake".
 * Returns true at most once per cooldown period.
 */
class ShakeDetector(
    private val thresholdG: Float = SensorRules.SHAKE_THRESHOLD_G,
    private val cooldownMs: Long = SensorRules.SHAKE_COOLDOWN_MS
) {
    private var lastShakeTime = 0L
    private var hasShaken = false

    fun onReading(x: Float, y: Float, z: Float, timeMs: Long): Boolean {
        if (SensorRules.gForce(x, y, z) < thresholdG) return false
        if (hasShaken && timeMs - lastShakeTime < cooldownMs) return false
        lastShakeTime = timeMs
        hasShaken = true
        return true
    }
}
