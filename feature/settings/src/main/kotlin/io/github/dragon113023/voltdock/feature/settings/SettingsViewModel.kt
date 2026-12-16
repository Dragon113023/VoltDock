package io.github.dragon113023.voltdock.feature.settings

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.dragon113023.voltdock.core.data.AlarmMonitor
import io.github.dragon113023.voltdock.core.data.BatteryMonitor
import io.github.dragon113023.voltdock.core.data.SettingsRepository
import io.github.dragon113023.voltdock.core.data.TimeTicker
import io.github.dragon113023.voltdock.core.model.BatteryStatus
import io.github.dragon113023.voltdock.core.model.ClockStyle
import io.github.dragon113023.voltdock.core.model.ClockTimeSnapshot
import io.github.dragon113023.voltdock.core.model.DockSettings
import io.github.dragon113023.voltdock.core.model.NextAlarmInfo
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@Immutable
data class SettingsUiState(
    val settings: DockSettings = DockSettings(),
    val battery: BatteryStatus = BatteryStatus(),
    val nextAlarm: NextAlarmInfo? = null,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    batteryMonitor: BatteryMonitor,
    alarmMonitor: AlarmMonitor,
    timeTicker: TimeTicker,
) : ViewModel() {

    /**
     * Granular shared streams so leaf composables (battery card, live clock preview, alarm row)
     * can observe ONLY the slice they render without recomposing whole tabs on battery ticks.
     */
    val settingsFlow: StateFlow<DockSettings> = settingsRepository.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = DockSettings(),
        )

    val batteryFlow: StateFlow<BatteryStatus> = batteryMonitor.observeBatteryStatus()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = BatteryStatus(),
        )

    val nextAlarmFlow: StateFlow<NextAlarmInfo?> = alarmMonitor.observeNextAlarm()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null,
        )

    val uiState: StateFlow<SettingsUiState> = combine(
        settingsFlow,
        batteryFlow,
        nextAlarmFlow,
    ) { settings, battery, alarm ->
        SettingsUiState(
            settings = settings,
            battery = battery,
            nextAlarm = alarm,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState(),
    )

    /**
     * Isolated live clock stream for real-time clock previews on Home & Themes tabs.
     */
    val previewTimeFlow: StateFlow<ClockTimeSnapshot?> = timeTicker
        .observeTime(tickEverySecond = true)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null,
        )

    fun selectClock(style: ClockStyle) = launchEdit { settingsRepository.setSelectedClock(style) }
    fun setAutoLaunch(enabled: Boolean) = launchEdit { settingsRepository.setAutoLaunchOnCharge(enabled) }
    fun setRequireLandscape(enabled: Boolean) = launchEdit { settingsRepository.setRequireLandscape(enabled) }
    fun setAutoExitOnUnplug(enabled: Boolean) = launchEdit { settingsRepository.setAutoExitOnUnplug(enabled) }
    fun setUse24Hour(enabled: Boolean) = launchEdit { settingsRepository.setUse24HourFormat(enabled) }
    fun setShowSeconds(enabled: Boolean) = launchEdit { settingsRepository.setShowSeconds(enabled) }
    fun setShowDate(enabled: Boolean) = launchEdit { settingsRepository.setShowDate(enabled) }
    fun setShowBatteryPill(enabled: Boolean) = launchEdit { settingsRepository.setShowBatteryPill(enabled) }
    fun setShowNextAlarm(enabled: Boolean) = launchEdit { settingsRepository.setShowNextAlarm(enabled) }
    fun setBurnInProtection(enabled: Boolean) = launchEdit { settingsRepository.setOledBurnInProtection(enabled) }
    fun setAutoNightRed(enabled: Boolean) = launchEdit { settingsRepository.setAutoNightRedMode(enabled) }
    fun setForceNightRed(enabled: Boolean) = launchEdit { settingsRepository.setForceNightRedMode(enabled) }
    fun setNightEnterLux(lux: Float) = launchEdit { settingsRepository.setNightEnterLux(lux) }
    fun setNightBrightness(brightness: Float) = launchEdit { settingsRepository.setNightBrightness(brightness) }
    fun resetStandbyBrightness() = launchEdit { settingsRepository.setStandbyBrightness(-1f) }
    fun setProximityDim(enabled: Boolean) = launchEdit { settingsRepository.setProximityDimEnabled(enabled) }

    private fun launchEdit(block: suspend () -> Unit) {
        viewModelScope.launch { block() }
    }
}
