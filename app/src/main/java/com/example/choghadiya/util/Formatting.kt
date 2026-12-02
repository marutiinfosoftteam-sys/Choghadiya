package com.example.choghadiya.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import com.example.choghadiya.R
import com.example.choghadiya.model.ChoghadiyaDate
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/**
 * Formats Choghadiya times. Digits are always Western (0–9) so every language
 * shows identical, unambiguous timings. Times after midnight are shown as normal
 * clock times (00:28 / 12:28 AM), without any marker.
 */
class TimeFormatter(
    private val timeZone: TimeZone,
    @Suppress("unused") private val choghadiyaDate: ChoghadiyaDate,
    private val is24Hour: Boolean,
    private val am: String,
    private val pm: String
) {
    fun format(epochMillis: Long): String {
        // Round to the nearest minute so that, for example, 06:54:40 is shown as 06:55.
        val rounded = Math.floorDiv(epochMillis + 30_000L, 60_000L) * 60_000L
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = rounded }
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        val minute = cal.get(Calendar.MINUTE)
        return if (is24Hour) {
            String.format(Locale.ENGLISH, "%02d:%02d", hour, minute)
        } else {
            val h12 = if (hour % 12 == 0) 12 else hour % 12
            String.format(Locale.ENGLISH, "%02d:%02d %s", h12, minute, if (hour < 12) am else pm)
        }
    }
}

@Composable
fun rememberTimeFormatter(timeZoneId: String, date: ChoghadiyaDate, is24Hour: Boolean): TimeFormatter {
    val am = stringResource(R.string.time_am)
    val pm = stringResource(R.string.time_pm)
    return remember(timeZoneId, date, is24Hour, am, pm) {
        TimeFormatter(TimeZone.getTimeZone(timeZoneId), date, is24Hour, am, pm)
    }
}

@Composable
fun fullDateText(date: ChoghadiyaDate): String {
    val weekdays = stringArrayResource(R.array.weekdays_full)
    val months = stringArrayResource(R.array.months_full)
    return stringResource(
        R.string.date_full,
        weekdays[date.dayOfWeek - 1],
        months[date.month - 1],
        date.day.toString(),
        date.year.toString()
    )
}

/**
 * "start – end" kept left-to-right even in Urdu, Sindhi and Kashmiri (RTL), so the
 * earlier time is always read first. Uses Unicode LEFT-TO-RIGHT ISOLATE … POP DIRECTIONAL ISOLATE.
 */
@Composable
fun timeRangeText(formatter: TimeFormatter, startMillis: Long, endMillis: Long): String =
    LEFT_TO_RIGHT_ISOLATE +
        stringResource(R.string.time_range, formatter.format(startMillis), formatter.format(endMillis)) +
        POP_DIRECTIONAL_ISOLATE

private val LEFT_TO_RIGHT_ISOLATE = Char(0x2066).toString()
private val POP_DIRECTIONAL_ISOLATE = Char(0x2069).toString()

fun formatCountdown(remainingMillis: Long): String {
    val totalSeconds = (remainingMillis.coerceAtLeast(0L) + 999L) / 1000L
    return String.format(
        Locale.ENGLISH, "%02d:%02d:%02d",
        totalSeconds / 3600, (totalSeconds % 3600) / 60, totalSeconds % 60
    )
}

fun formatCoordinate(value: Double): String = String.format(Locale.ENGLISH, "%.4f", value)
