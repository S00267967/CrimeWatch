package com.example.crimewatch

import com.example.crimewatch.sensors.SensorRules
import com.example.crimewatch.sensors.ShakeDetector
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/*
 * Local unit tests (no emulator needed) for the decisions the app
 * makes from light sensor and accelerometer readings.
 */
class SensorRulesTest {

    private val g = SensorRules.GRAVITY

    // LIGHT SENSOR
    @Test
    fun darkSceneIsLowLight() {
        assertTrue(SensorRules.isLowLight(3f))
    }

    @Test
    fun normalRoomIsNotLowLight() {
        assertFalse(SensorRules.isLowLight(300f))
    }

    // ACCELEROMETER
    @Test
    fun phoneLyingStillIsOneG() {
        assertEquals(1f, SensorRules.gForce(0f, 0f, g), 0.001f)
    }

    @Test
    fun phoneLyingStillIsNotAShake() {
        val detector = ShakeDetector()
        assertFalse(detector.onReading(0f, 0f, g, timeMs = 0L))
    }

    @Test
    fun strongMovementIsAShake() {
        val detector = ShakeDetector()
        assertTrue(detector.onReading(3f * g, 0f, g, timeMs = 0L))
    }

    @Test
    fun secondShakeInsideCooldownIsIgnored() {
        val detector = ShakeDetector(cooldownMs = 1_500L)
        assertTrue(detector.onReading(3f * g, 0f, 0f, timeMs = 10_000L))
        assertFalse(detector.onReading(3f * g, 0f, 0f, timeMs = 10_500L))
        assertTrue(detector.onReading(3f * g, 0f, 0f, timeMs = 12_000L))
    }
}
