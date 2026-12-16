package io.github.dragon113023.voltdock.core.data

import io.github.dragon113023.voltdock.core.model.ClockTimeSnapshot
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Low-power wall-clock emitter that aligns coroutine wakeups strictly to second
 * or minute boundaries so CPU stays idle during standby.
 *
 * Uses [java.time] with per-day formatted-date caching to eliminate per-second
 * Calendar / Date / SimpleDateFormat allocations and respect live timezone changes.
 */
@Singleton
class TimeTicker @Inject constructor() {

    fun observeTime(tickEverySecond: Boolean): Flow<ClockTimeSnapshot> = flow {
        var cachedDate: LocalDate? = null
        var cachedLocale: Locale? = null
        var dateLabel = ""
        var dayOfWeekLabel = ""
        var shortWeekdayEn = "MON"
        var shortMonthEn = "JAN"

        val shortWeekEnFmt = DateTimeFormatter.ofPattern("EEE", Locale.US)
        val shortMonthEnFmt = DateTimeFormatter.ofPattern("MMM", Locale.US)
        var localizedLocale: Locale? = null
        var dateFmt: DateTimeFormatter? = null
        var weekFmt: DateTimeFormatter? = null

        while (true) {
            val now = System.currentTimeMillis()
            val zone = ZoneId.systemDefault()
            val zdt = Instant.ofEpochMilli(now).atZone(zone)
            val localDate = zdt.toLocalDate()
            val locale = Locale.getDefault()

            if (localDate != cachedDate || locale != cachedLocale) {
                if (locale != localizedLocale || dateFmt == null || weekFmt == null) {
                    localizedLocale = locale
                    dateFmt = DateTimeFormatter.ofPattern("MMM d", locale)
                    weekFmt = DateTimeFormatter.ofPattern("EEEE", locale)
                }
                dateLabel = dateFmt.format(localDate)
                dayOfWeekLabel = weekFmt.format(localDate)
                shortWeekdayEn = shortWeekEnFmt.format(localDate).uppercase(Locale.US)
                shortMonthEn = shortMonthEnFmt.format(localDate).uppercase(Locale.US)
                cachedDate = localDate
                cachedLocale = locale
            }

            val hour24 = zdt.hour
            val hour12Raw = hour24 % 12
            val hour12 = if (hour12Raw == 0) 12 else hour12Raw

            emit(
                ClockTimeSnapshot(
                    epochMillis = now,
                    hour24 = hour24,
                    hour12 = hour12,
                    minute = zdt.minute,
                    second = zdt.second,
                    millisInSecond = zdt.nano / 1_000_000,
                    isAm = hour24 < 12,
                    dateLabel = dateLabel,
                    dayOfWeekLabel = dayOfWeekLabel,
                    dayOfMonth = localDate.dayOfMonth,
                    shortWeekdayEn = shortWeekdayEn,
                    shortMonthEn = shortMonthEn,
                ),
            )

            val nextDelay = if (tickEverySecond) {
                (1_000L - (now % 1_000L)).coerceAtLeast(16L)
            } else {
                (60_000L - (now % 60_000L)).coerceAtLeast(100L)
            }
            delay(nextDelay)
        }
    }
}
