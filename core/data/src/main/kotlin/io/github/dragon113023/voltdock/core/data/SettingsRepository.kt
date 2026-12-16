package io.github.dragon113023.voltdock.core.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.dragon113023.voltdock.core.model.ClockStyle
import io.github.dragon113023.voltdock.core.model.DockSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

private val Context.voltDockDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "voltdock_settings",
)

@Singleton
class SettingsRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private object Keys {
        val SELECTED_CLOCK = stringPreferencesKey("selected_clock")
        val AUTO_LAUNCH_ON_CHARGE = booleanPreferencesKey("auto_launch_on_charge")
        val REQUIRE_LANDSCAPE = booleanPreferencesKey("require_landscape")
        val AUTO_EXIT_ON_UNPLUG = booleanPreferencesKey("auto_exit_on_unplug")
        val USE_24_HOUR = booleanPreferencesKey("use_24_hour")
        val SHOW_SECONDS = booleanPreferencesKey("show_seconds")
        val SHOW_DATE = booleanPreferencesKey("show_date")
        val SHOW_BATTERY_PILL = booleanPreferencesKey("show_battery_pill")
        val SHOW_NEXT_ALARM = booleanPreferencesKey("show_next_alarm")
        val OLED_BURN_IN_PROTECTION = booleanPreferencesKey("oled_burn_in_protection")
        val AUTO_NIGHT_RED = booleanPreferencesKey("auto_night_red")
        val FORCE_NIGHT_RED = booleanPreferencesKey("force_night_red")
        val NIGHT_ENTER_LUX = floatPreferencesKey("night_enter_lux")
        val PROXIMITY_DIM = booleanPreferencesKey("proximity_dim")
        val STANDBY_BRIGHTNESS = floatPreferencesKey("standby_brightness")
        val NIGHT_BRIGHTNESS = floatPreferencesKey("night_brightness")
    }

    val settingsFlow: Flow<DockSettings> = context.voltDockDataStore.data
        .catch { cause ->
            if (cause is IOException) {
                emit(emptyPreferences())
            } else {
                throw cause
            }
        }
        .map { prefs ->
            val enterLux = prefs[Keys.NIGHT_ENTER_LUX] ?: 5f
            DockSettings(
                selectedClock = ClockStyle.fromId(prefs[Keys.SELECTED_CLOCK]),
                autoLaunchOnCharge = prefs[Keys.AUTO_LAUNCH_ON_CHARGE] ?: true,
                requireLandscapeForAutoLaunch = prefs[Keys.REQUIRE_LANDSCAPE] ?: true,
                autoExitOnUnplug = prefs[Keys.AUTO_EXIT_ON_UNPLUG] ?: true,
                use24HourFormat = prefs[Keys.USE_24_HOUR] ?: true,
                showSeconds = prefs[Keys.SHOW_SECONDS] ?: true,
                showDate = prefs[Keys.SHOW_DATE] ?: true,
                showBatteryPill = prefs[Keys.SHOW_BATTERY_PILL] ?: true,
                showNextAlarm = prefs[Keys.SHOW_NEXT_ALARM] ?: true,
                oledBurnInProtection = prefs[Keys.OLED_BURN_IN_PROTECTION] ?: true,
                autoNightRedMode = prefs[Keys.AUTO_NIGHT_RED] ?: true,
                forceNightRedMode = prefs[Keys.FORCE_NIGHT_RED] ?: false,
                nightEnterLuxThreshold = enterLux,
                nightExitLuxThreshold = enterLux + 10f,
                proximityDimEnabled = prefs[Keys.PROXIMITY_DIM] ?: true,
                standbyBrightness = prefs[Keys.STANDBY_BRIGHTNESS] ?: -1f,
                nightBrightness = (prefs[Keys.NIGHT_BRIGHTNESS] ?: 0.08f).coerceIn(0.02f, 0.40f),
            )
        }
        .distinctUntilChanged()

    suspend fun setSelectedClock(style: ClockStyle) {
        context.voltDockDataStore.edit { it[Keys.SELECTED_CLOCK] = style.id }
    }

    suspend fun setAutoLaunchOnCharge(enabled: Boolean) {
        context.voltDockDataStore.edit { it[Keys.AUTO_LAUNCH_ON_CHARGE] = enabled }
    }

    suspend fun setRequireLandscape(enabled: Boolean) {
        context.voltDockDataStore.edit { it[Keys.REQUIRE_LANDSCAPE] = enabled }
    }

    suspend fun setAutoExitOnUnplug(enabled: Boolean) {
        context.voltDockDataStore.edit { it[Keys.AUTO_EXIT_ON_UNPLUG] = enabled }
    }

    suspend fun setUse24HourFormat(enabled: Boolean) {
        context.voltDockDataStore.edit { it[Keys.USE_24_HOUR] = enabled }
    }

    suspend fun setShowSeconds(enabled: Boolean) {
        context.voltDockDataStore.edit { it[Keys.SHOW_SECONDS] = enabled }
    }

    suspend fun setShowDate(enabled: Boolean) {
        context.voltDockDataStore.edit { it[Keys.SHOW_DATE] = enabled }
    }

    suspend fun setShowBatteryPill(enabled: Boolean) {
        context.voltDockDataStore.edit { it[Keys.SHOW_BATTERY_PILL] = enabled }
    }

    suspend fun setOledBurnInProtection(enabled: Boolean) {
        context.voltDockDataStore.edit { it[Keys.OLED_BURN_IN_PROTECTION] = enabled }
    }

    suspend fun setAutoNightRedMode(enabled: Boolean) {
        context.voltDockDataStore.edit { it[Keys.AUTO_NIGHT_RED] = enabled }
    }

    suspend fun setForceNightRedMode(enabled: Boolean) {
        context.voltDockDataStore.edit { it[Keys.FORCE_NIGHT_RED] = enabled }
    }

    suspend fun setNightEnterLux(lux: Float) {
        context.voltDockDataStore.edit { it[Keys.NIGHT_ENTER_LUX] = lux.coerceIn(1f, 30f) }
    }

    suspend fun setProximityDimEnabled(enabled: Boolean) {
        context.voltDockDataStore.edit { it[Keys.PROXIMITY_DIM] = enabled }
    }

    suspend fun setShowNextAlarm(enabled: Boolean) {
        context.voltDockDataStore.edit { it[Keys.SHOW_NEXT_ALARM] = enabled }
    }

    suspend fun setStandbyBrightness(brightness: Float) {
        val clamped = if (brightness < 0f) -1f else brightness.coerceIn(0.02f, 1.0f)
        context.voltDockDataStore.edit { it[Keys.STANDBY_BRIGHTNESS] = clamped }
    }

    suspend fun setNightBrightness(brightness: Float) {
        context.voltDockDataStore.edit { it[Keys.NIGHT_BRIGHTNESS] = brightness.coerceIn(0.02f, 0.40f) }
    }
}
