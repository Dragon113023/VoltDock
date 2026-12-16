package io.github.dragon113023.voltdock.dream

import android.content.Intent
import android.service.dreams.DreamService
import android.view.WindowManager
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import io.github.dragon113023.voltdock.MainActivity
import io.github.dragon113023.voltdock.core.data.AlarmMonitor
import io.github.dragon113023.voltdock.core.data.BatteryMonitor
import io.github.dragon113023.voltdock.core.data.SettingsRepository
import io.github.dragon113023.voltdock.core.data.TimeTicker
import io.github.dragon113023.voltdock.core.model.AmbientLightState
import io.github.dragon113023.voltdock.core.model.BatteryStatus
import io.github.dragon113023.voltdock.core.model.DockSettings
import io.github.dragon113023.voltdock.core.sensor.SensorFusionMonitor
import io.github.dragon113023.voltdock.core.ui.theme.VoltDockTheme
import io.github.dragon113023.voltdock.feature.standby.StandbyIntent
import io.github.dragon113023.voltdock.feature.standby.StandbyScreen
import io.github.dragon113023.voltdock.feature.standby.StandbyUiState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Native Android Screen Saver ([DreamService]) for Pixel, Samsung, and AOSP devices.
 *
 * Hosts Compose directly inside the Dream window with proper lifecycle & saved-state bridges,
 * memoized sensor/data flows (zero per-second re-subscription churn), and full HUD/brightness support.
 */
class VoltDockDreamService : DreamService(), LifecycleOwner, SavedStateRegistryOwner {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface DreamEntryPoint {
        fun settingsRepository(): SettingsRepository
        fun batteryMonitor(): BatteryMonitor
        fun alarmMonitor(): AlarmMonitor
        fun sensorFusionMonitor(): SensorFusionMonitor
        fun timeTicker(): TimeTicker
    }

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateRegistryController = SavedStateRegistryController.create(this)
    private val dreamScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateRegistryController.savedStateRegistry

    override fun onCreate() {
        super.onCreate()
        savedStateRegistryController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        isInteractive = true
        isFullscreen = true
        isScreenBright = true

        val deps = EntryPointAccessors.fromApplication(applicationContext, DreamEntryPoint::class.java)
        val settingsRepo = deps.settingsRepository()
        val batteryMonitor = deps.batteryMonitor()
        val alarmMonitor = deps.alarmMonitor()
        val sensorMonitor = deps.sensorFusionMonitor()
        val timeTicker = deps.timeTicker()

        val composeView = ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@VoltDockDreamService)
            setViewTreeSavedStateRegistryOwner(this@VoltDockDreamService)
            setContent {
                VoltDockTheme {
                    val settings by settingsRepo.settingsFlow.collectAsState(initial = DockSettings())

                    // Memoize every Flow so wall-clock ticks NEVER tear down and re-register
                    // sensors or broadcast receivers!
                    val batteryFlow = remember(batteryMonitor) { batteryMonitor.observeBatteryStatus() }
                    val alarmFlow = remember(alarmMonitor) { alarmMonitor.observeNextAlarm() }
                    val proximityFlow = remember(sensorMonitor) { sensorMonitor.observeProximityNear() }
                    val lightFlow = remember(
                        sensorMonitor,
                        settings.nightEnterLuxThreshold,
                        settings.nightExitLuxThreshold,
                    ) {
                        sensorMonitor.observeAmbientLight(
                            enterDarkLux = settings.nightEnterLuxThreshold,
                            exitDarkLux = settings.nightExitLuxThreshold,
                        )
                    }
                    val timeFlow = remember(timeTicker, settings.showSeconds) {
                        timeTicker.observeTime(settings.showSeconds)
                    }

                    val initialBattery = remember(batteryMonitor) { batteryMonitor.currentSnapshot() }
                    val initialAlarm = remember(alarmMonitor) { alarmMonitor.currentNextAlarm() }

                    val battery by batteryFlow.collectAsState(initial = initialBattery)
                    val nextAlarm by alarmFlow.collectAsState(initial = initialAlarm)
                    val light by lightFlow.collectAsState(initial = AmbientLightState())
                    val near by proximityFlow.collectAsState(initial = false)
                    val time by timeFlow.collectAsState(initial = null)

                    var isHudVisible by remember { mutableStateOf(false) }
                    var liveDragBrightness by remember { mutableStateOf<Float?>(null) }

                    val state = StandbyUiState(
                        settings = settings,
                        battery = battery,
                        ambientLight = light,
                        nextAlarm = nextAlarm,
                        isProximityCovered = near,
                        isHudVisible = isHudVisible,
                        liveDragBrightness = liveDragBrightness,
                    )

                    LaunchedEffect(state.effectiveBrightness) {
                        val win = window ?: return@LaunchedEffect
                        val lp = win.attributes
                        val target = if (state.effectiveBrightness < 0f) {
                            WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                        } else {
                            state.effectiveBrightness.coerceIn(0.01f, 1.0f)
                        }
                        if (lp.screenBrightness != target) {
                            lp.screenBrightness = target
                            win.attributes = lp
                        }
                    }

                    StandbyScreen(
                        uiState = state,
                        time = time,
                        onIntent = { intent ->
                            when (intent) {
                                is StandbyIntent.SelectClock -> {
                                    dreamScope.launch { settingsRepo.setSelectedClock(intent.style) }
                                }
                                StandbyIntent.ToggleHud -> {
                                    isHudVisible = !isHudVisible
                                }
                                StandbyIntent.HideHud -> {
                                    isHudVisible = false
                                }
                                StandbyIntent.ToggleManualNightRed -> {
                                    dreamScope.launch {
                                        settingsRepo.setForceNightRedMode(!settings.forceNightRedMode)
                                    }
                                }
                                is StandbyIntent.PreviewBrightness -> {
                                    liveDragBrightness = intent.brightness
                                }
                                is StandbyIntent.CommitBrightness -> {
                                    liveDragBrightness = null
                                    dreamScope.launch {
                                        if (intent.forNightMode) {
                                            settingsRepo.setNightBrightness(intent.brightness)
                                        } else {
                                            settingsRepo.setStandbyBrightness(intent.brightness)
                                        }
                                    }
                                }
                            }
                        },
                        onOpenSettings = {
                            runCatching {
                                startActivity(
                                    Intent(this@VoltDockDreamService, MainActivity::class.java).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                                    },
                                )
                            }
                            finish()
                        },
                        onExitStandby = { finish() },
                    )
                }
            }
        }
        setContentView(composeView)
    }

    override fun onDreamingStarted() {
        super.onDreamingStarted()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
    }

    override fun onDreamingStopped() {
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        super.onDreamingStopped()
    }

    override fun onDestroy() {
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        dreamScope.cancel()
        super.onDestroy()
    }
}
