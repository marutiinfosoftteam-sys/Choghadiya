package com.example.choghadiya.util

import com.example.choghadiya.model.ChoghadiyaDate
import com.example.choghadiya.model.CityLocation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class FormattingAndModelsTest {

    private val ist = TimeZone.getTimeZone("Asia/Kolkata")

    private fun istMillis(year: Int, month: Int, day: Int, hour: Int, minute: Int, second: Int = 0): Long =
        Calendar.getInstance(ist).apply {
            clear()
            set(year, month - 1, day, hour, minute, second)
        }.timeInMillis

    @Test
    fun timeFormatterRoundsAndShowsPlainTimesAfterMidnight() {
        val date = ChoghadiyaDate(2026, 11, 30)
        val f24 = TimeFormatter(ist, date, is24Hour = true, am = "AM", pm = "PM")
        val f12 = TimeFormatter(ist, date, is24Hour = false, am = "AM", pm = "PM")

        val morning = istMillis(2026, 11, 30, 6, 54, 40)
        assertEquals("06:55", f24.format(morning))
        assertEquals("06:55 AM", f12.format(morning))

        val midnightEdge = istMillis(2026, 11, 30, 23, 59, 45)
        assertEquals("00:00", f24.format(midnightEdge))
        assertEquals("12:00 AM", f12.format(midnightEdge))

        val nextMorning = istMillis(2026, 12, 1, 1, 15, 0)
        assertEquals("01:15", f24.format(nextMorning))
        assertEquals("01:15 AM", f12.format(nextMorning))
    }

    @Test
    fun timeFormatterHandlesPre1970Millis() {
        val date = ChoghadiyaDate(1969, 7, 20)
        val f24 = TimeFormatter(ist, date, is24Hour = true, am = "AM", pm = "PM")
        val t = istMillis(1969, 7, 20, 6, 12, 40)
        assertEquals("06:13", f24.format(t))
    }

    @Test
    fun countdownAndCoordinateFormatting() {
        assertEquals("00:00:00", formatCountdown(0L))
        assertEquals("00:00:00", formatCountdown(-500L))
        assertEquals("00:00:01", formatCountdown(1L))
        assertEquals("01:02:03", formatCountdown(3_723_000L))
        assertEquals("28.6139", formatCoordinate(28.6139))
        assertEquals("-74.0060", formatCoordinate(-74.006))
    }

    @Test
    fun choghadiyaDateOperations() {
        val nov30 = ChoghadiyaDate(2026, 11, 30)
        assertEquals(Calendar.MONDAY, nov30.dayOfWeek)
        assertEquals(ChoghadiyaDate(2026, 12, 1), nov30.plusDays(1))
        assertEquals(ChoghadiyaDate(2026, 11, 29), nov30.withDayOfWeek(Calendar.SUNDAY))
        assertEquals(ChoghadiyaDate(2026, 12, 5), nov30.withDayOfWeek(Calendar.SATURDAY))

        val leapFeb = ChoghadiyaDate(2024, 2, 28)
        assertEquals(ChoghadiyaDate(2024, 2, 29), leapFeb.plusDays(1))
        assertEquals(ChoghadiyaDate(2024, 3, 1), leapFeb.plusDays(2))
    }

    @Test
    fun cityLocationSameAsSurvivesFloatRoundTrip() {
        val orig = CityLocation("New Delhi, India", 28.6139, 77.2090, "Asia/Kolkata")
        val rounded = CityLocation("New Delhi, India", 28.6139f.toDouble(), 77.2090f.toDouble(), "Asia/Kolkata")
        val differentTz = CityLocation("New Delhi, India", 28.6139, 77.2090, "UTC")
        assertTrue(orig.sameAs(rounded))
        assertFalse(orig.sameAs(differentTz))
    }
}
