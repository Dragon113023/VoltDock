package io.github.dragon113023.voltdock.core.sensor

import io.github.dragon113023.voltdock.core.model.DevicePosture
import kotlin.math.abs
import kotlin.math.atan2

/**
 * Low-pass filtered accelerometer posture detector with hysteresis & hold-time debouncing.
 *
 * Supports upright and low-angle charging stands (down to ~31° inclination from flat)
 * while rejecting portrait orientation, diagonal hand tilts, and flat-on-table resting.
 * Dual-threshold hysteresis prevents minor desk vibrations from resetting the hold timer.
 */
class LandscapePostureFilter(
    private val alpha: Float = 0.25f,
    private val holdMillis: Long = 1_200L,
) {
    private var gx = 0f
    private var gy = 0f
    private var gz = 0f
    private var initialized = false
    private var inLandscape = false
    private var landscapeSinceMillis: Long? = null

    fun onAccelerometer(ax: Float, ay: Float, az: Float, nowMillis: Long): DevicePosture {
        if (!initialized) {
            gx = ax
            gy = ay
            gz = az
            initialized = true
        } else {
            gx += alpha * (ax - gx)
            gy += alpha * (ay - gy)
            gz += alpha * (az - gz)
        }

        val absX = abs(gx)
        val absY = abs(gy)
        val absZ = abs(gz)

        // Enter thresholds (~31° stand inclination or steeper, clearly landscape over portrait).
        // Exit thresholds are slightly wider (hysteresis) so small vibrations don't reset the timer.
        val isLandscapeNow = if (!inLandscape) {
            absX >= ENTER_MIN_GX && absX >= absY * ENTER_XY_RATIO && absZ <= ENTER_MAX_GZ
        } else {
            absX >= EXIT_MIN_GX && absX >= absY * EXIT_XY_RATIO && absZ <= EXIT_MAX_GZ
        }
        inLandscape = isLandscapeNow

        val rollDegrees = Math.toDegrees(atan2(gx.toDouble(), gy.toDouble())).toFloat()

        val isStableLandscape = if (isLandscapeNow) {
            val start = landscapeSinceMillis
            if (start == null) {
                landscapeSinceMillis = nowMillis
                holdMillis <= 0L
            } else {
                nowMillis - start >= holdMillis
            }
        } else {
            landscapeSinceMillis = null
            false
        }

        return DevicePosture(
            isLandscape = isLandscapeNow,
            isStableLandscape = isStableLandscape,
            rollDegrees = rollDegrees,
        )
    }

    fun reset() {
        initialized = false
        inLandscape = false
        landscapeSinceMillis = null
    }

    private companion object {
        const val ENTER_MIN_GX = 5.0f
        const val ENTER_XY_RATIO = 1.45f
        const val ENTER_MAX_GZ = 8.4f

        const val EXIT_MIN_GX = 3.8f
        const val EXIT_XY_RATIO = 1.10f
        const val EXIT_MAX_GZ = 8.9f
    }
}
