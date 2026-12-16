package io.github.dragon113023.voltdock.feature.standby

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.dragon113023.voltdock.core.data.AlarmMonitor
import io.github.dragon113023.voltdock.core.data.BatteryMonitor
import io.github.dragon113023.voltdock.core.data.SettingsRepository
import io.github.dragon113023.voltdock.core.data.TimeTicker
import io.github.dragon113023.voltdock.core.model.AmbientLightState
import io.github.dragon113023.voltdock.core.model.BatteryStatus
import io.github.dragon113023.voltdock.core.model.ClockStyle
import io.github.dragon113023.voltdock.core.model.ClockTimeSnapshot
import io.github.dragon113023.voltdock.core.model.DockSettings
import io.github.dragon113023.voltdock.core.model.NextAlarmInfo
import io.github.dragon113023.voltdock.core.sensor.SensorFusionMonitor
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Immutable MVI state for the Standby full-screen dock experience.
 */
@Immutable
data class StandbyUiState(
    val settings: DockSettings = DockSettings(),
    val battery: BatteryStatus = BatteryStatus(),
    val ambientLight: AmbientLightState = AmbientLightState(),
    val nextAlarm: NextAlarmInfo? = null,
    val isProximityCovered: Boolean = false,
    val isHudVisible: Boolean = false,
    /** Transient brightness value while the user is actively swiping vertically (null when idle). */
    val liveDragBrightness: Float? = null,
) {
    val isNightRedActive: Boolean
        get() = settings.forceNightRedMode ||
            (settings.autoNightRedMode && ambientLight.isDarkEnvironment)

    val shouldBlackoutForProximity: Boolean
        get() = settings.proximityDimEnabled && isProximityCovered

    /**
     * Effective target brightness for the Standby window (-1f = follow system).
     */
    val effectiveBrightness: Float
        get() = when {
            shouldBlackoutForProximity -> 0.01f
            liveDragBrightness != null -> liveDragBrightness
            isNightRedActive -> settings.nightBrightness.coerceIn(0.02f, 0.40f)
            settings.standbyBrightness > 0f -> settings.standbyBrightness.coerceIn(0.02f, 1.0f)
            else -> -1f
        }
}

sealed interface StandbyIntent {
    data class SelectClock(val style: ClockStyle) : StandbyIntent
    data object ToggleHud : StandbyIntent
    data object HideHud : StandbyIntent
    data object ToggleManualNightRed : StandbyIntent
    data class PreviewBrightness(val brightness: Float) : StandbyIntent
    data class CommitBrightness(val brightness: Float, val forNightMode: Boolean) : StandbyIntent
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class StandbyViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    batteryMonitor: BatteryMonitor,
    alarmMonitor: AlarmMonitor,
    sensorFusionMonitor: SensorFusionMonitor,
    timeTicker: TimeTicker,
) : ViewModel() {

    private val hudVisibleFlow = MutableStateFlow(false)
    private val liveDragBrightnessFlow = MutableStateFlow<Float?>(null)
    private var brightnessCommitToken = 0L

    // Only propagate hysteresis-stabilized dark-environment transitions so noisy lux ticks
    // never trigger full-screen Standby recompositions.
    private val ambientLightFlow = settingsRepository.settingsFlow
        .map { it.nightEnterLuxThreshold to it.nightExitLuxThreshold }
        .distinctUntilChanged()
        .flatMapLatest { (enterLux, exitLux) ->
            sensorFusionMonitor.observeAmbientLight(
                enterDarkLux = enterLux,
                exitDarkLux = exitLux,
            )
        }
        .distinctUntilChangedBy { it.isDarkEnvironment }

    /**
     * Separate time stream isolated from [uiState] so wall-clock ticks never trigger
     * recomposition of settings, HUD, or telemetry subtrees.
     */
    val timeFlow: StateFlow<ClockTimeSnapshot?> = settingsRepository.settingsFlow
        .map { it.showSeconds }
        .distinctUntilChanged()
        .flatMapLatest { showSeconds ->
            timeTicker.observeTime(tickEverySecond = showSeconds)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null,
        )

    private val environmentFlow = combine(
        batteryMonitor.observeBatteryStatus().distinctUntilChanged(),
        ambientLightFlow,
        alarmMonitor.observeNextAlarm().distinctUntilChanged(),
        sensorFusionMonitor.observeProximityNear().distinctUntilChanged(),
    ) { battery, light, alarm, near ->
        EnvironmentSlice(battery, light, alarm, near)
    }.distinctUntilChanged()

    val uiState: StateFlow<StandbyUiState> = combine(
        settingsRepository.settingsFlow,
        environmentFlow,
        hudVisibleFlow,
        liveDragBrightnessFlow,
    ) { settings, env, hudVisible, dragBrightness ->
        StandbyUiState(
            settings = settings,
            battery = env.battery,
            ambientLight = env.light,
            nextAlarm = env.alarm,
            isProximityCovered = env.near,
            isHudVisible = hudVisible,
            liveDragBrightness = dragBrightness,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = StandbyUiState(
            battery = batteryMonitor.currentSnapshot(),
            nextAlarm = alarmMonitor.currentNextAlarm(),
        ),
    )

    fun onIntent(intent: StandbyIntent) {
        when (intent) {
            is StandbyIntent.SelectClock -> {
                viewModelScope.launch {
                    settingsRepository.setSelectedClock(intent.style)
                }
            }
            StandbyIntent.ToggleHud -> {
                hudVisibleFlow.value = !hudVisibleFlow.value
            }
            StandbyIntent.HideHud -> {
                hudVisibleFlow.value = false
            }
            StandbyIntent.ToggleManualNightRed -> {
                viewModelScope.launch {
                    val current = uiState.value.settings.forceNightRedMode
                    settingsRepository.setForceNightRedMode(!current)
                }
            }
            is StandbyIntent.PreviewBrightness -> {
                brightnessCommitToken++
                liveDragBrightnessFlow.value = intent.brightness
            }
            is StandbyIntent.CommitBrightness -> {
                // Keep liveDragBrightness held until DataStore write finishes so the window
                // brightness does not flash back to the previous persisted level in between.
                val token = ++brightnessCommitToken
                liveDragBrightnessFlow.value = intent.brightness
                viewModelScope.launch {
                    try {
                        if (intent.forNightMode) {
                            settingsRepository.setNightBrightness(intent.brightness)
                        } else {
                            settingsRepository.setStandbyBrightness(intent.brightness)
                        }
                    } finally {
                        if (brightnessCommitToken == token) {
                            liveDragBrightnessFlow.value = null
                        }
                    }
                }
            }
        }
    }

    private data class EnvironmentSlice(
        val battery: BatteryStatus,
        val light: AmbientLightState,
        val alarm: NextAlarmInfo?,
        val near: Boolean,
    )
}
