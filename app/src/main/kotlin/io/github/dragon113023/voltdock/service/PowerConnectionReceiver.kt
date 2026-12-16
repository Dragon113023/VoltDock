package io.github.dragon113023.voltdock.service

import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import io.github.dragon113023.voltdock.core.data.BatteryMonitor
import io.github.dragon113023.voltdock.core.data.SettingsRepository
import io.github.dragon113023.voltdock.core.sensor.SensorFusionMonitor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Listens for power connection / boot / update broadcasts and starts/stops [DockMonitorService].
 *
 * Includes an Android 12+ fallback path: if `startForegroundService` is restricted because the user
 * has not yet granted Overlay or Battery Optimization exemption, this receiver still evaluates
 * posture / lock state inside `goAsync()` and triggers [StandbyWakeLauncher] directly via
 * Full-Screen Intent so locked charging wake works out of the box.
 */
class PowerConnectionReceiver : BroadcastReceiver() {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface ReceiverEntryPoint {
        fun settingsRepository(): SettingsRepository
        fun batteryMonitor(): BatteryMonitor
        fun sensorFusionMonitor(): SensorFusionMonitor
    }

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        val entryPoint = EntryPointAccessors.fromApplication(
            appContext,
            ReceiverEntryPoint::class.java,
        )

        CoroutineScope(Dispatchers.Default).launch {
            try {
                handlePowerAction(appContext, action, entryPoint)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        internal suspend fun handlePowerAction(
            appContext: Context,
            action: String,
            entryPoint: ReceiverEntryPoint,
        ) {
            when (action) {
                Intent.ACTION_POWER_DISCONNECTED -> {
                    DockMonitorService.stop(appContext)
                }
                Intent.ACTION_POWER_CONNECTED -> {
                    val settings = entryPoint.settingsRepository().settingsFlow.first()
                    if (!settings.autoLaunchOnCharge) return

                    // Do NOT reject on sticky BatteryManager.isCharging == false here because
                    // ACTION_POWER_CONNECTED can beat the kernel's sticky ACTION_BATTERY_CHANGED update.
                    val startedFgs = runCatching {
                        DockMonitorService.start(appContext, fromPowerConnected = true)
                    }.isSuccess

                    if (!startedFgs) {
                        // Android 12+ ForegroundServiceStartNotAllowedException fallback:
                        // Wake over lock screen directly via Full-Screen Intent if already docked.
                        runFallbackWakeIfEligible(appContext, settings, entryPoint.sensorFusionMonitor())
                    }
                }
                Intent.ACTION_BOOT_COMPLETED,
                Intent.ACTION_MY_PACKAGE_REPLACED,
                -> {
                    val settings = entryPoint.settingsRepository().settingsFlow.first()
                    val charging = entryPoint.batteryMonitor().currentSnapshot().isCharging
                    if (settings.autoLaunchOnCharge && charging) {
                        runCatching { DockMonitorService.start(appContext, fromPowerConnected = false) }
                    }
                }
            }
        }

        private suspend fun runFallbackWakeIfEligible(
            appContext: Context,
            settings: io.github.dragon113023.voltdock.core.model.DockSettings,
            sensorFusionMonitor: SensorFusionMonitor,
        ) {
            val pm = appContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
            val km = appContext.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            val isLockedOrScreenOff = pm?.isInteractive == false || km?.isKeyguardLocked == true

            val wakeLock = runCatching {
                pm?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "VoltDock:ReceiverFallback")
            }.getOrNull()
            runCatching { wakeLock?.acquire(4_500L) }
            try {
                val postureOk = if (settings.requireLandscapeForAutoLaunch) {
                    sensorFusionMonitor.awaitStableLandscape(timeoutMillis = 3_200L, holdMillis = 900L)
                } else {
                    true
                }
                if (postureOk && (isLockedOrScreenOff || settings.requireLandscapeForAutoLaunch)) {
                    StandbyWakeLauncher.launchStandby(
                        context = appContext,
                        launchedAutomatically = true,
                    )
                }
            } finally {
                runCatching {
                    if (wakeLock?.isHeld == true) wakeLock.release()
                }
            }
        }
    }
}
