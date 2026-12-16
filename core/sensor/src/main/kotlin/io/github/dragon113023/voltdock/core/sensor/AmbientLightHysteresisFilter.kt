package io.github.dragon113023.voltdock.core.sensor

/**
 * Dual-threshold hysteresis filter with time debouncing for ambient light readings.
 *
 * Prevents rapid flickering between normal and night-red mode when bedroom lighting
 * hovers near a single threshold.
 */
class AmbientLightHysteresisFilter(
    private val enterDarkLux: Float = 5f,
    private val exitDarkLux: Float = 15f,
    private val sustainMillis: Long = 3_000L,
) {
    private var isDark: Boolean = false
    private var candidateSinceMillis: Long? = null

    fun onReading(lux: Float, nowMillis: Long): Boolean {
        val wantsTransition = if (!isDark) {
            lux <= enterDarkLux
        } else {
            lux >= exitDarkLux
        }

        if (!wantsTransition) {
            candidateSinceMillis = null
            return isDark
        }

        val start = candidateSinceMillis
        if (start == null) {
            candidateSinceMillis = nowMillis
            if (sustainMillis <= 0L) {
                isDark = !isDark
                candidateSinceMillis = null
            }
        } else if (nowMillis - start >= sustainMillis) {
            isDark = !isDark
            candidateSinceMillis = null
        }

        return isDark
    }

    fun reset() {
        isDark = false
        candidateSinceMillis = null
    }
}
