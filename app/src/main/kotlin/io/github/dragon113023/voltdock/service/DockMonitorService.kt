package io.github.dragon113023.voltdock.service

import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import dagger.hilt.android.AndroidEntryPoint
import io.github.dragon113023.voltdock.MainActivity
import io.github.dragon113023.voltdock.R
import io.github.dragon113023.voltdock.StandbyActivity
import io.github.dragon113023.voltdock.core.data.BatteryMonitor
import io.github.dragon113023.voltdock.core.data.SettingsRepository
import io.github.dragon113023.voltdock.core.model.DevicePosture
import io.github.dragon113023.voltdock.core.sensor.SensorFusionMonitor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Lightweight charging-only foreground service that monitors landscape posture and screen/lock
 * transitions to launch [StandbyActivity] reliably in BOTH scenarios:
 * 1. Charging + phone placed horizontally (unlocked or locked).
 * 2. Locked / screen-off while charging (even if phone was placed horizontally before or after locking).
 *
 * Holds a charging-only [PowerManager.PARTIAL_WAKE_LOCK] strictly while plugged in so the
 * accelerometer stays active with the screen off; releases everything and stops itself immediately
 * upon unplug to guarantee zero idle battery drain.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@AndroidEntryPoint
class DockMonitorService : Service() {

    @Inject lateinit var settingsRepository: SettingsRepository
    @Inject lateinit var batteryMonitor: BatteryMonitor
    @Inject lateinit var sensorFusionMonitor: SensorFusionMonitor

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var monitorJob: Job? = null
    private var wakeLockRenewJob: Job? = null
    private var chargingWakeLock: PowerManager.WakeLock? = null

    @Volatile private var hasLaunchedDuringCurrentHold = false
    @Volatile private var powerConnectedGraceUntilMs = 0L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }

        if (intent?.getBooleanExtra(EXTRA_FROM_POWER_CONNECTED, false) == true) {
            powerConnectedGraceUntilMs = SystemClock.elapsedRealtime() + POWER_CONNECTED_GRACE_MS
        }

        ensureNotificationChannels()
        val notification = buildMonitorNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        acquireChargingPartialWakeLock()
        startMonitoring()
        return START_STICKY
    }

    /**
     * Keeps the AP awake ONLY while the phone is actively charging so the non-wakeup
     * accelerometer continues delivering orientation samples even when the screen is off.
     * Renewable 30-minute timeout guarantees the lock can never get stuck if the process dies.
     */
    private fun acquireChargingPartialWakeLock() {
        if (wakeLockRenewJob?.isActive == true) return
        val powerManager = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
        val wl = chargingWakeLock ?: powerManager.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "VoltDock:ChargingPostureSensor",
        ).apply {
            setReferenceCounted(false)
            chargingWakeLock = this
        }

        wakeLockRenewJob = serviceScope.launch {
            while (isActive) {
                runCatching { wl.acquire(WAKELOCK_SLICE_MS) }
                delay(WAKELOCK_RENEW_INTERVAL_MS)
            }
        }
    }

    private fun releaseChargingPartialWakeLock() {
        wakeLockRenewJob?.cancel()
        wakeLockRenewJob = null
        runCatching {
            if (chargingWakeLock?.isHeld == true) {
                chargingWakeLock?.release()
            }
        }
    }

    private fun observeScreenLockEvents(): Flow<ScreenLockState> = callbackFlow {
        val powerManager = getSystemService(Context.POWER_SERVICE) as? PowerManager
        val keyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        var generation = 0L

        fun snapshot(justTurnedOff: Boolean = false): ScreenLockState = ScreenLockState(
            isScreenOff = powerManager?.isInteractive == false,
            isKeyguardLocked = keyguardManager?.isKeyguardLocked == true,
            justTurnedOff = justTurnedOff,
            generation = ++generation,
        )

        trySend(snapshot())

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                when (intent?.action) {
                    Intent.ACTION_SCREEN_OFF -> {
                        // If the user explicitly pressed Power while viewing StandbyActivity,
                        // do NOT reset the launch latch (prevents an infinite wake loop).
                        if (!StandbyActivity.wasRecentlyVisible(USER_SCREEN_OFF_SUPPRESS_MS)) {
                            hasLaunchedDuringCurrentHold = false
                            // Give keyguard / display transition ~350ms to settle cleanly before
                            // launching over the lock screen.
                            serviceScope.launch {
                                delay(350L)
                                trySend(snapshot(justTurnedOff = true))
                            }
                        } else {
                            hasLaunchedDuringCurrentHold = true
                        }
                    }
                    Intent.ACTION_SCREEN_ON -> {
                        // Screen woke onto lockscreen (e.g. notification or power button): re-evaluate.
                        trySend(snapshot(justTurnedOff = false))
                    }
                    Intent.ACTION_USER_PRESENT -> {
                        trySend(snapshot(justTurnedOff = false))
                    }
                }
            }
        }

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        ContextCompat.registerReceiver(
            this@DockMonitorService,
            receiver,
            filter,
            ContextCompat.RECEIVER_EXPORTED,
        )
        awaitClose { runCatching { unregisterReceiver(receiver) } }
    }

    private fun startMonitoring() {
        if (monitorJob?.isActive == true) return
        val keyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        val powerManager = getSystemService(Context.POWER_SERVICE) as? PowerManager

        // Only register accelerometer when landscape posture is actually required.
        // When requireLandscapeForAutoLaunch == false, emit satisfied immediately with 0 sensor overhead.
        val postureFlow: Flow<DevicePosture> = settingsRepository.settingsFlow
            .map { it.requireLandscapeForAutoLaunch }
            .distinctUntilChanged()
            .flatMapLatest { requireLandscape ->
                if (requireLandscape) {
                    sensorFusionMonitor.observePosture(holdMillis = LANDSCAPE_HOLD_MS)
                } else {
                    flowOf(DevicePosture(isLandscape = true, isStableLandscape = true))
                }
            }

        monitorJob = serviceScope.launch {
            combine(
                settingsRepository.settingsFlow,
                batteryMonitor.observeBatteryStatus(),
                postureFlow,
                observeScreenLockEvents(),
            ) { settings, battery, posture, screenState ->
                MonitorSnapshot(settings, battery, posture, screenState)
            }.collect { (settings, battery, posture, screenState) ->
                val inGraceWindow = SystemClock.elapsedRealtime() < powerConnectedGraceUntilMs

                // Exit service immediately when disabled or unplugged (respecting brief HAL grace
                // right after ACTION_POWER_CONNECTED).
                if (!settings.autoLaunchOnCharge) {
                    stopSelf()
                    return@collect
                }
                if (!battery.isCharging) {
                    if (!inGraceWindow) {
                        stopSelf()
                    }
                    return@collect
                }

                // If StandbyActivity is already on screen, keep the latch armed and do nothing.
                if (StandbyActivity.isCurrentlyVisible) {
                    hasLaunchedDuringCurrentHold = true
                    return@collect
                }

                val postureSatisfied = !settings.requireLandscapeForAutoLaunch || posture.isStableLandscape
                if (!postureSatisfied) {
                    hasLaunchedDuringCurrentHold = false
                    return@collect
                }

                if (hasLaunchedDuringCurrentHold) {
                    return@collect
                }

                val isScreenOff = screenState.isScreenOff || powerManager?.isInteractive == false
                val isLocked = screenState.isKeyguardLocked || keyguardManager?.isKeyguardLocked == true
                val isLockedOrScreenOff = isScreenOff || isLocked

                val shouldLaunch = when {
                    // Always wake over lock screen / screen-off when charging + posture satisfied.
                    isLockedOrScreenOff -> true
                    // Unlocked + charging + deliberate steady horizontal hold -> wake clock face!
                    // Once launched, hasLaunchedDuringCurrentHold stays true if user exits StandBy
                    // while still horizontal (so videos/games are never interrupted).
                    settings.requireLandscapeForAutoLaunch -> true
                    // Unlocked + requireLandscape disabled: avoid hijacking MainActivity while the
                    // user is actively configuring settings in portrait.
                    else -> !MainActivity.isForeground
                }

                if (shouldLaunch) {
                    hasLaunchedDuringCurrentHold = true
                    StandbyWakeLauncher.launchStandby(
                        context = applicationContext,
                        launchedAutomatically = true,
                    )
                }
            }
        }
    }

    override fun onDestroy() {
        monitorJob?.cancel()
        releaseChargingPartialWakeLock()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun ensureNotificationChannels() {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val monitorChannel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.monitor_channel_name),
            NotificationManager.IMPORTANCE_MIN,
        ).apply {
            description = getString(R.string.monitor_channel_desc)
            setShowBadge(false)
        }
        manager.createNotificationChannel(monitorChannel)

        StandbyWakeLauncher.ensureWakeChannel(this)
    }

    private fun buildMonitorNotification(): Notification {
        val openStandbyPending = PendingIntent.getActivity(
            this,
            101,
            StandbyActivity.createIntent(this, launchedAutomatically = false),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val openSettingsPending = PendingIntent.getActivity(
            this,
            102,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_voltdock_tile)
            .setContentTitle(getString(R.string.monitor_notif_title))
            .setContentText(getString(R.string.monitor_notif_text))
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setContentIntent(openStandbyPending)
            .addAction(0, getString(R.string.monitor_notif_action_settings), openSettingsPending)
            .build()
    }

    private data class ScreenLockState(
        val isScreenOff: Boolean,
        val isKeyguardLocked: Boolean,
        val justTurnedOff: Boolean,
        val generation: Long,
    )

    private data class MonitorSnapshot(
        val settings: io.github.dragon113023.voltdock.core.model.DockSettings,
        val battery: io.github.dragon113023.voltdock.core.model.BatteryStatus,
        val posture: DevicePosture,
        val screenState: ScreenLockState,
    )

    companion object {
        private const val CHANNEL_ID = "voltdock_charge_monitor"
        private const val NOTIFICATION_ID = 4096
        const val WAKE_NOTIFICATION_ID = StandbyWakeLauncher.WAKE_NOTIFICATION_ID

        private const val ACTION_STOP = "io.github.dragon113023.voltdock.action.STOP_MONITOR"
        private const val EXTRA_FROM_POWER_CONNECTED = "extra_from_power_connected"

        private const val LANDSCAPE_HOLD_MS = 1_200L
        private const val POWER_CONNECTED_GRACE_MS = 2_500L
        private const val USER_SCREEN_OFF_SUPPRESS_MS = 2_500L
        private const val WAKELOCK_SLICE_MS = 30 * 60 * 1_000L
        private const val WAKELOCK_RENEW_INTERVAL_MS = 25 * 60 * 1_000L

        fun start(context: Context, fromPowerConnected: Boolean = false) {
            val intent = Intent(context, DockMonitorService::class.java).apply {
                putExtra(EXTRA_FROM_POWER_CONNECTED, fromPowerConnected)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            StandbyWakeLauncher.cancelWakeNotification(context)
            val intent = Intent(context, DockMonitorService::class.java).apply {
                action = ACTION_STOP
            }
            context.stopService(intent)
        }
    }
}
