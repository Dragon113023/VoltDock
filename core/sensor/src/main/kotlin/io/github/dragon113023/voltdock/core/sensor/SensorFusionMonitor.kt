package io.github.dragon113023.voltdock.core.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.dragon113023.voltdock.core.model.AmbientLightState
import io.github.dragon113023.voltdock.core.model.DevicePosture
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Unified reactive wrapper over Android hardware sensors (accelerometer, light, proximity).
 */
@Singleton
class SensorFusionMonitor @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val sensorManager: SensorManager?
        get() = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager

    fun observePosture(holdMillis: Long = 1_200L): Flow<DevicePosture> = callbackFlow {
        val manager = sensorManager
        val accel = manager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (manager == null || accel == null) {
            trySend(DevicePosture())
            close()
            return@callbackFlow
        }

        // Emit initial neutral posture immediately so downstream combine() operators never stall.
        trySend(DevicePosture())

        val filter = LandscapePostureFilter(holdMillis = holdMillis)
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val posture = filter.onAccelerometer(
                    ax = event.values[0],
                    ay = event.values[1],
                    az = event.values[2],
                    nowMillis = SystemClock.elapsedRealtime(),
                )
                trySend(posture)
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        val registered = manager.registerListener(listener, accel, SensorManager.SENSOR_DELAY_UI)
        if (!registered) {
            close()
            return@callbackFlow
        }
        awaitClose { manager.unregisterListener(listener) }
    }.distinctUntilChanged { old, new ->
        old.isLandscape == new.isLandscape && old.isStableLandscape == new.isStableLandscape
    }

    /**
     * One-shot bounded check used as a fallback when foreground-service startup is restricted
     * by Android 12+ background rules right after charger plug-in.
     */
    suspend fun awaitStableLandscape(
        timeoutMillis: Long = 3_000L,
        holdMillis: Long = 900L,
    ): Boolean = withTimeoutOrNull(timeoutMillis) {
        observePosture(holdMillis = holdMillis).first { it.isStableLandscape }
        true
    } ?: false

    fun observeAmbientLight(
        enterDarkLux: Float = 5f,
        exitDarkLux: Float = 15f,
        sustainMillis: Long = 3_000L,
    ): Flow<AmbientLightState> = callbackFlow {
        val manager = sensorManager
        val lightSensor = manager?.getDefaultSensor(Sensor.TYPE_LIGHT)
        if (manager == null || lightSensor == null) {
            trySend(AmbientLightState(lux = 100f, isDarkEnvironment = false, hasSensor = false))
            close()
            return@callbackFlow
        }

        // Emit initial baseline immediately so combine() in StandbyViewModel never blocks.
        trySend(AmbientLightState(lux = 100f, isDarkEnvironment = false, hasSensor = true))

        val filter = AmbientLightHysteresisFilter(
            enterDarkLux = enterDarkLux,
            exitDarkLux = exitDarkLux,
            sustainMillis = sustainMillis,
        )
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val lux = event.values.firstOrNull() ?: return
                val isDark = filter.onReading(lux, SystemClock.elapsedRealtime())
                trySend(AmbientLightState(lux = lux, isDarkEnvironment = isDark, hasSensor = true))
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        manager.registerListener(listener, lightSensor, SensorManager.SENSOR_DELAY_NORMAL)
        awaitClose { manager.unregisterListener(listener) }
    }.distinctUntilChanged { old, new ->
        // UI only reacts to hysteresis-filtered dark state (raw lux fluctuations shouldn't
        // trigger continuous UI recompositions).
        old.isDarkEnvironment == new.isDarkEnvironment && old.hasSensor == new.hasSensor
    }

    fun observeProximityNear(): Flow<Boolean> = callbackFlow {
        val manager = sensorManager
        val proximity = manager?.getDefaultSensor(Sensor.TYPE_PROXIMITY)
        if (manager == null || proximity == null) {
            trySend(false)
            close()
            return@callbackFlow
        }

        // Emit initial not-covered state immediately so combine() never blocks on OEMs
        // whose proximity sensor is strictly on-change.
        trySend(false)

        val nearThreshold = minOf(proximity.maximumRange, 5f)
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val distance = event.values.firstOrNull() ?: return
                trySend(distance < nearThreshold)
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        manager.registerListener(listener, proximity, SensorManager.SENSOR_DELAY_NORMAL)
        awaitClose { manager.unregisterListener(listener) }
    }.distinctUntilChanged()
}
