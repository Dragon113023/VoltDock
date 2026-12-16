package io.github.dragon113023.voltdock.feature.clocks

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.dragon113023.voltdock.core.model.BatteryStatus
import io.github.dragon113023.voltdock.core.model.ClockStyle
import io.github.dragon113023.voltdock.core.model.ClockTimeSnapshot
import io.github.dragon113023.voltdock.core.model.DockSettings

/**
 * Renders the requested [ClockStyle] face with unified telemetry and display settings.
 *
 * Set [animate] to false for off-screen tabs or recessed preview cards to avoid background GPU spinning.
 */
@Composable
fun VoltDockClockFace(
    style: ClockStyle,
    time: ClockTimeSnapshot,
    battery: BatteryStatus,
    settings: DockSettings,
    modifier: Modifier = Modifier,
    animate: Boolean = true,
) {
    when (style) {
        ClockStyle.NEON_POP -> NeonPopClock(
            time = time,
            settings = settings,
            modifier = modifier,
            animate = animate,
        )
        ClockStyle.RETRO_FLIP -> RetroFlipClock(
            time = time,
            settings = settings,
            modifier = modifier,
            animate = animate,
        )
        ClockStyle.NOTHING_DOT_MATRIX -> NothingDotMatrixClock(
            time = time,
            battery = battery,
            settings = settings,
            modifier = modifier,
            animate = animate,
        )
        ClockStyle.DALA_CONSTELLATION -> DalaConstellationClock(
            time = time,
            battery = battery,
            settings = settings,
            modifier = modifier,
            animate = animate,
        )
        ClockStyle.DALA_ORBITAL -> DalaOrbitalClock(
            time = time,
            battery = battery,
            settings = settings,
            modifier = modifier,
            animate = animate,
        )
        ClockStyle.DALA_MONOLITH -> DalaMonolithClock(
            time = time,
            battery = battery,
            settings = settings,
            modifier = modifier,
            animate = animate,
        )
        ClockStyle.SOLSTICE -> SolsticeClock(
            time = time,
            battery = battery,
            settings = settings,
            modifier = modifier,
            animate = animate,
        )
        ClockStyle.CORONA -> CoronaClock(
            time = time,
            battery = battery,
            settings = settings,
            modifier = modifier,
            animate = animate,
        )
        ClockStyle.OBELISK -> ObeliskClock(
            time = time,
            battery = battery,
            settings = settings,
            modifier = modifier,
            animate = animate,
        )
        ClockStyle.MERIDIAN -> MeridianClock(
            time = time,
            battery = battery,
            settings = settings,
            modifier = modifier,
            animate = animate,
        )
        ClockStyle.CHROMA -> ChromaClock(
            time = time,
            battery = battery,
            settings = settings,
            modifier = modifier,
            animate = animate,
        )
        ClockStyle.PENDULUM -> PendulumClock(
            time = time,
            battery = battery,
            settings = settings,
            modifier = modifier,
            animate = animate,
        )
        ClockStyle.SOLARI -> SolariClock(
            time = time,
            battery = battery,
            settings = settings,
            modifier = modifier,
            animate = animate,
        )
        ClockStyle.SILK -> SilkClock(
            time = time,
            battery = battery,
            settings = settings,
            modifier = modifier,
            animate = animate,
        )
    }
}
