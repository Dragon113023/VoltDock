package io.github.dragon113023.voltdock.core.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.dragon113023.voltdock.core.model.BatteryStatus
import io.github.dragon113023.voltdock.core.model.ChargeSource
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Observes real-time battery level, charging state, temperature, and estimated charging wattage.
 */
@Singleton
class BatteryMonitor @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    fun currentSnapshot(): BatteryStatus {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        return parseIntent(intent)
    }

    fun observeBatteryStatus(): Flow<BatteryStatus> = callbackFlow {
        trySend(currentSnapshot())

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                when (intent?.action) {
                    Intent.ACTION_BATTERY_CHANGED -> {
                        trySend(parseIntent(intent))
                    }
                    Intent.ACTION_POWER_CONNECTED -> {
                        val snapshot = currentSnapshot()
                        // Guard against OEM HAL race where sticky ACTION_BATTERY_CHANGED lags
                        // slightly behind ACTION_POWER_CONNECTED.
                        trySend(if (snapshot.isCharging) snapshot else snapshot.copy(isCharging = true))
                    }
                    Intent.ACTION_POWER_DISCONNECTED -> {
                        val snapshot = currentSnapshot()
                        trySend(
                            if (!snapshot.isCharging) {
                                snapshot
                            } else {
                                snapshot.copy(
                                    isCharging = false,
                                    chargeSource = ChargeSource.NONE,
                                    estimatedWatts = 0f,
                                )
                            },
                        )
                    }
                    else -> {
                        trySend(currentSnapshot())
                    }
                }
            }
        }

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
        }
        ContextCompat.registerReceiver(
            context,
            receiver,
            filter,
            ContextCompat.RECEIVER_EXPORTED,
        )
        awaitClose { runCatching { context.unregisterReceiver(receiver) } }
    }.distinctUntilChanged()

    private fun parseIntent(intent: Intent?): BatteryStatus {
        if (intent == null) return BatteryStatus()

        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
        val percent = if (level >= 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else 0

        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
        // BATTERY_STATUS_FULL can momentarily linger after unplugging at 100%; require plugged != 0
        // unless status explicitly reports active CHARGING.
        val isCharging = plugged != 0 || status == BatteryManager.BATTERY_STATUS_CHARGING

        val source = when {
            (plugged and BatteryManager.BATTERY_PLUGGED_WIRELESS) != 0 -> ChargeSource.WIRELESS
            (plugged and BatteryManager.BATTERY_PLUGGED_AC) != 0 -> ChargeSource.AC
            (plugged and BatteryManager.BATTERY_PLUGGED_USB) != 0 -> ChargeSource.USB
            (plugged and BatteryManager.BATTERY_PLUGGED_DOCK) != 0 -> ChargeSource.DOCK
            else -> ChargeSource.NONE
        }

        val tempTenths = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0)
        val tempC = tempTenths / 10f
        val rawVoltageMv = intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0)
        // Quantize noisy ADC millivolt/milliamp readings so minor jitter during fast charging
        // doesn't cause continuous UI recompositions across Settings & Standby.
        val voltageMv = (rawVoltageMv / 10) * 10

        val batteryManager = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val rawCurrentMicroAmps = batteryManager
            ?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
            ?.takeIf { it != Int.MIN_VALUE }
            ?: 0

        // Normalize microamps vs milliamps across OEM HAL variations
        val rawCurrentMa = if (abs(rawCurrentMicroAmps) > 10_000) {
            abs(rawCurrentMicroAmps) / 1000f
        } else {
            abs(rawCurrentMicroAmps).toFloat()
        }
        val currentMa = ((rawCurrentMa / 10f).roundToInt() * 10).toFloat()

        val rawWatts = if (isCharging && rawVoltageMv > 0 && rawCurrentMa > 0f) {
            (rawVoltageMv / 1000f) * (rawCurrentMa / 1000f)
        } else {
            0f
        }
        val watts = (rawWatts * 10f).roundToInt() / 10f

        return BatteryStatus(
            levelPercent = percent,
            isCharging = isCharging,
            chargeSource = source,
            temperatureCelsius = tempC,
            voltageMilliVolts = voltageMv,
            currentMilliAmps = currentMa,
            estimatedWatts = watts,
        )
    }
}
