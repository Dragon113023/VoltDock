package io.github.dragon113023.voltdock.core.sensor

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SensorFiltersTest {

    @Test
    fun ambientLightHysteresis_preventsFlickerBetweenThresholds() {
        val filter = AmbientLightHysteresisFilter(
            enterDarkLux = 5f,
            exitDarkLux = 15f,
            sustainMillis = 3_000L,
        )

        // Initial reading below threshold starts timer but does not immediately flip
        assertFalse(filter.onReading(lux = 3f, nowMillis = 0L))
        assertFalse(filter.onReading(lux = 3f, nowMillis = 2_000L))
        // Sustained past 3s -> enters dark mode
        assertTrue(filter.onReading(lux = 3f, nowMillis = 3_100L))

        // Hovering in hysteresis dead-band (between 5 and 15 lux) keeps dark mode stable
        assertTrue(filter.onReading(lux = 10f, nowMillis = 10_000L))
        assertTrue(filter.onReading(lux = 14f, nowMillis = 20_000L))

        // Brief bright spike below sustain duration does not exit dark mode
        assertTrue(filter.onReading(lux = 30f, nowMillis = 21_000L))
        assertTrue(filter.onReading(lux = 8f, nowMillis = 22_000L))

        // Sustained bright environment exits dark mode
        assertTrue(filter.onReading(lux = 25f, nowMillis = 30_000L))
        assertFalse(filter.onReading(lux = 25f, nowMillis = 33_500L))
    }

    @Test
    fun landscapePostureFilter_requiresSustainedLandscapeHold() {
        val filter = LandscapePostureFilter(alpha = 1f, holdMillis = 1_500L)

        // Portrait gravity along Y
        val portrait = filter.onAccelerometer(ax = 0.2f, ay = 9.7f, az = 0.5f, nowMillis = 0L)
        assertFalse(portrait.isLandscape)
        assertFalse(portrait.isStableLandscape)

        // Tilted landscape at t = 1000ms -> isLandscape=true, not yet stable
        val firstLandscape = filter.onAccelerometer(ax = 9.5f, ay = 0.4f, az = 1.2f, nowMillis = 1_000L)
        assertTrue(firstLandscape.isLandscape)
        assertFalse(firstLandscape.isStableLandscape)

        // Held landscape past 1500ms -> stable!
        val stable = filter.onAccelerometer(ax = 9.4f, ay = 0.5f, az = 1.1f, nowMillis = 2_600L)
        assertTrue(stable.isLandscape)
        assertTrue(stable.isStableLandscape)

        // Laid flat on table (high Z) -> not landscape stand posture
        val flat = filter.onAccelerometer(ax = 0.1f, ay = 0.1f, az = 9.8f, nowMillis = 3_000L)
        assertFalse(flat.isLandscape)
        assertFalse(flat.isStableLandscape)
    }

    @Test
    fun landscapePostureFilter_supportsLowAngleWirelessStandAndHysteresis() {
        val filter = LandscapePostureFilter(alpha = 1f, holdMillis = 1_200L)

        // ~35° wireless charging stand inclination: |gx| ~= 5.6, |gz| ~= 8.0
        val entered = filter.onAccelerometer(ax = -5.6f, ay = 0.3f, az = 8.0f, nowMillis = 0L)
        assertTrue(entered.isLandscape)
        assertFalse(entered.isStableLandscape)

        // Minor desk vibration stays inside hysteresis deadband without resetting timer
        val vibrated = filter.onAccelerometer(ax = -4.4f, ay = 0.8f, az = 8.6f, nowMillis = 700L)
        assertTrue(vibrated.isLandscape)
        assertFalse(vibrated.isStableLandscape)

        // Reaches hold duration -> stable landscape!
        val stable = filter.onAccelerometer(ax = -5.5f, ay = 0.4f, az = 8.1f, nowMillis = 1_250L)
        assertTrue(stable.isLandscape)
        assertTrue(stable.isStableLandscape)

        // Diagonal 45° hand tilt (|gx| == |gy|) is rejected
        filter.reset()
        val diagonal = filter.onAccelerometer(ax = 6.5f, ay = 6.5f, az = 1.0f, nowMillis = 2_000L)
        assertFalse(diagonal.isLandscape)
        assertFalse(diagonal.isStableLandscape)
    }
}
