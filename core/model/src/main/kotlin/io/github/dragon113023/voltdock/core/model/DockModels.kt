package io.github.dragon113023.voltdock.core.model

/**
 * Built-in clock faces supported by VoltDock.
 */
enum class ClockStyle(
    val id: String,
    val displayName: String,
    val subtitle: String,
) {
    NEON_POP(
        id = "neon_pop",
        displayName = "Neon Pop",
        subtitle = "Bold vibrant dual-tone numerals inspired by iOS StandBy",
    ),
    RETRO_FLIP(
        id = "retro_flip",
        displayName = "Retro Flip",
        subtitle = "Tactile 3D split-flap mechanical desk clock",
    ),
    NOTHING_DOT_MATRIX(
        id = "nothing_dot_matrix",
        displayName = "Nothing Matrix",
        subtitle = "Industrial circular dot-matrix dual-column display",
    ),
    DALA_CONSTELLATION(
        id = "dala_constellation",
        displayName = "Dala Constellation",
        subtitle = "3D glowing square-pyramid nebula floating on pure black void",
    ),
    DALA_ORBITAL(
        id = "dala_orbital",
        displayName = "Dala Orbital",
        subtitle = "60 tumbling square-pyramid dial with Orbit / Vortex / Arc modes",
    ),
    DALA_MONOLITH(
        id = "dala_monolith",
        displayName = "Dala Monolith",
        subtitle = "Sculptural staggered numerals bridged by a 3D pyramid energy river",
    ),
    SOLSTICE(
        id = "solstice",
        displayName = "Solstice",
        subtitle = "Optical crystal prism with real-time chromatic refraction",
    ),
    CORONA(
        id = "corona",
        displayName = "Corona",
        subtitle = "Volumetric solar eclipse shifting with 24-hour atmospheric light",
    ),
    OBELISK(
        id = "obelisk",
        displayName = "Obelisk",
        subtitle = "Architectural shadow-casting monoliths with vertical battery light-slit",
    ),
    MERIDIAN(
        id = "meridian",
        displayName = "Meridian",
        subtitle = "Sunlit optical pool caustics with interactive water-ripple refraction",
    ),
    CHROMA(
        id = "chroma",
        displayName = "Chroma",
        subtitle = "Floating dichroic glass panes with thin-film spectral interference",
    ),
    PENDULUM(
        id = "pendulum",
        displayName = "Pendulum",
        subtitle = "Kinetic swinging disc with real-time optical typography inversion",
    ),
    SOLARI(
        id = "solari",
        displayName = "Solari",
        subtitle = "3D rotating cylindrical mechanical drums with continuous seconds roller",
    ),
    SILK(
        id = "silk",
        displayName = "Silk",
        subtitle = "Billowing 3D acoustic silk drapery with anisotropic fabric sheen",
    );

    /**
     * Whether this clock face renders its own integrated battery/telemetry readout.
     */
    val hasBuiltInBatteryDisplay: Boolean
        get() = this == NOTHING_DOT_MATRIX ||
            this == DALA_CONSTELLATION ||
            this == DALA_ORBITAL ||
            this == DALA_MONOLITH ||
            this == SOLSTICE ||
            this == CORONA ||
            this == OBELISK ||
            this == MERIDIAN ||
            this == CHROMA ||
            this == PENDULUM ||
            this == SOLARI ||
            this == SILK

    companion object {
        fun fromId(id: String?): ClockStyle =
            entries.firstOrNull { it.id == id } ?: NEON_POP
    }
}

/**
 * User-configurable VoltDock preferences persisted via Jetpack DataStore.
 */
data class DockSettings(
    val selectedClock: ClockStyle = ClockStyle.NEON_POP,
    val autoLaunchOnCharge: Boolean = true,
    val requireLandscapeForAutoLaunch: Boolean = true,
    val autoExitOnUnplug: Boolean = true,
    val use24HourFormat: Boolean = true,
    val showSeconds: Boolean = true,
    val showDate: Boolean = true,
    val showBatteryPill: Boolean = true,
    val showNextAlarm: Boolean = true,
    val oledBurnInProtection: Boolean = true,
    val autoNightRedMode: Boolean = true,
    val forceNightRedMode: Boolean = false,
    val nightEnterLuxThreshold: Float = 5f,
    val nightExitLuxThreshold: Float = 15f,
    val proximityDimEnabled: Boolean = true,
    /** -1f means follow system brightness (or clock default); 0.02f..1f is user-set brightness. */
    val standbyBrightness: Float = -1f,
    /** Bedside brightness used when Night Red mode is active (0.02f..0.40f). */
    val nightBrightness: Float = 0.08f,
)

/**
 * Next scheduled system alarm read via AlarmManager without requiring extra permissions.
 */
data class NextAlarmInfo(
    val triggerTimeMillis: Long,
    val formatted24h: String,
    val formatted12h: String,
    val dayPrefix: String,
)

/**
 * Snapshot of real-time battery and charging telemetry.
 */
data class BatteryStatus(
    val levelPercent: Int = 0,
    val isCharging: Boolean = false,
    val chargeSource: ChargeSource = ChargeSource.NONE,
    val temperatureCelsius: Float = 0f,
    val voltageMilliVolts: Int = 0,
    val currentMilliAmps: Float = 0f,
    val estimatedWatts: Float = 0f,
)

enum class ChargeSource {
    NONE,
    USB,
    AC,
    WIRELESS,
    DOCK,
}

/**
 * Filtered physical posture derived from accelerometer readings.
 */
data class DevicePosture(
    val isLandscape: Boolean = false,
    val isStableLandscape: Boolean = false,
    val rollDegrees: Float = 0f,
)

/**
 * Ambient light reading with hysteresis-stabilized dark environment decision.
 */
data class AmbientLightState(
    val lux: Float = 100f,
    val isDarkEnvironment: Boolean = false,
    val hasSensor: Boolean = true,
)

/**
 * Formatted wall-clock time slice optimized for clock face rendering.
 */
data class ClockTimeSnapshot(
    val epochMillis: Long,
    val hour24: Int,
    val hour12: Int,
    val minute: Int,
    val second: Int,
    val millisInSecond: Int,
    val isAm: Boolean,
    val dateLabel: String,
    val dayOfWeekLabel: String,
    val dayOfMonth: Int,
    val shortWeekdayEn: String = "MON",
    val shortMonthEn: String = "JAN",
)
