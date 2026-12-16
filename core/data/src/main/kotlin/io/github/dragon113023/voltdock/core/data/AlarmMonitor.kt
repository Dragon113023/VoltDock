package io.github.dragon113023.voltdock.core.data

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.dragon113023.voltdock.core.model.NextAlarmInfo
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Observes the next scheduled system alarm via [AlarmManager.getNextAlarmClock].
 *
 * Requires zero runtime permissions and automatically updates whenever the user adds,
 * toggles, or dismisses an alarm in any standard Clock app.
 */
@Singleton
class AlarmMonitor @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    fun currentNextAlarm(): NextAlarmInfo? {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            ?: return null
        val info = alarmManager.nextAlarmClock ?: return null
        val triggerMs = info.triggerTime
        if (triggerMs <= 0L) return null

        val zdt = Instant.ofEpochMilli(triggerMs).atZone(ZoneId.systemDefault())
        val locale = Locale.getDefault()
        val fmt24 = DateTimeFormatter.ofPattern("HH:mm", locale).format(zdt)
        val fmt12 = DateTimeFormatter.ofPattern("h:mm a", locale).format(zdt)
        val dayPrefix = DateTimeFormatter.ofPattern("EEE", locale).format(zdt)

        return NextAlarmInfo(
            triggerTimeMillis = triggerMs,
            formatted24h = fmt24,
            formatted12h = fmt12,
            dayPrefix = dayPrefix,
        )
    }

    fun observeNextAlarm(): Flow<NextAlarmInfo?> = callbackFlow {
        trySend(currentNextAlarm())

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                trySend(currentNextAlarm())
            }
        }

        val filter = IntentFilter(AlarmManager.ACTION_NEXT_ALARM_CLOCK_CHANGED)
        ContextCompat.registerReceiver(
            context,
            receiver,
            filter,
            ContextCompat.RECEIVER_EXPORTED,
        )

        awaitClose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }.distinctUntilChanged()
}
