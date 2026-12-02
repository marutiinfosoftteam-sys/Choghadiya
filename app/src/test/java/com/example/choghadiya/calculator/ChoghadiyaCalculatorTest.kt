package com.example.choghadiya.calculator

import com.example.choghadiya.data.CityDatabase
import com.example.choghadiya.model.ChoghadiyaDate
import com.example.choghadiya.model.ChoghadiyaType
import com.example.choghadiya.model.CityLocation
import com.example.choghadiya.model.SunriseMode
import com.example.choghadiya.model.VelaType
import com.example.choghadiya.util.TimeFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.abs

class ChoghadiyaCalculatorTest {

    private val delhi = CityDatabase.DEFAULT_CITY
    private val ist = TimeZone.getTimeZone("Asia/Kolkata")
    private val nov30 = ChoghadiyaDate(2026, 11, 30) // Monday

    private fun millis(tz: TimeZone, year: Int, month: Int, day: Int, hour: Int, minute: Int): Long =
        Calendar.getInstance(tz).apply { clear(); set(year, month - 1, day, hour, minute, 0) }.timeInMillis

    private fun istMillis(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long =
        millis(ist, year, month, day, hour, minute)

    private fun minutesOfDayIst(millis: Long): Double {
        val cal = Calendar.getInstance(ist).apply { timeInMillis = millis }
        return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE) + cal.get(Calendar.SECOND) / 60.0
    }

    @Test
    fun ahmedabadSunriseSunsetNov302026() {
        val ahmedabad = CityDatabase.CITIES.first { it.name.startsWith("Ahmedabad") }
        val data = ChoghadiyaCalculator.calculateDayChoghadiya(nov30, ahmedabad, istMillis(2026, 11, 30, 12, 0), SunriseMode.UPPER_LIMB)
        // Reference ≈ 07:03 and 17:53 IST; allow ±2 minutes.
        assertTrue(abs(minutesOfDayIst(data.sunriseEpochMillis) - (7 * 60 + 3)) <= 2.0)
        assertTrue(abs(minutesOfDayIst(data.sunsetEpochMillis) - (17 * 60 + 53)) <= 2.0)
        assertEquals(8, data.dayPeriods.size)
        assertEquals(8, data.nightPeriods.size)
    }

    /**
     * Published Panchang timings for New Delhi, Thursday 3 December 2026 (Hindu sunrise,
     * 24-hour clock). Every boundary must match to the minute.
     */
    @Test
    fun hinduSunriseMatchesPublishedTimingsNewDelhi() {
        val dec3 = ChoghadiyaDate(2026, 12, 3)
        val data = ChoghadiyaCalculator.calculateDayChoghadiya(dec3, delhi, 0L, SunriseMode.HINDU)
        val f = TimeFormatter(ist, dec3, is24Hour = true, am = "AM", pm = "PM")
        val day = data.dayPeriods.map { f.format(it.startTimeEpochMillis) } + f.format(data.sunsetEpochMillis)
        val night = data.nightPeriods.map { f.format(it.endTimeEpochMillis) }
        assertEquals(listOf("07:02", "08:19", "09:36", "10:54", "12:11", "13:28", "14:45", "16:02", "17:20"), day)
        assertEquals(listOf("19:03", "20:45", "22:28", "00:11", "01:54", "03:37", "05:20", "07:03"), night)
        // Thursday: Shubh first; Rahu Kaal 6th part; Kaal Vela 7th; Vaar Vela 8th; Kaal Ratri 5th night part.
        assertEquals(ChoghadiyaType.SHUBH, data.dayPeriods[0].type)
        assertTrue(data.dayPeriods[5].isRahuKalam)
        assertEquals(VelaType.KAAL_VELA, data.dayPeriods[6].velaType)
        assertEquals(VelaType.VAAR_VELA, data.dayPeriods[7].velaType)
        assertEquals(VelaType.KAAL_RATRI, data.nightPeriods[4].velaType)
    }

    /** Published "running now" banner for Monday 30 November 2026: Shubh 09:35 to 10:52. */
    @Test
    fun hinduSunriseMatchesPublishedBannerNov30() {
        val data = ChoghadiyaCalculator.calculateDayChoghadiya(nov30, delhi, istMillis(2026, 11, 30, 10, 1), SunriseMode.HINDU)
        val f = TimeFormatter(ist, nov30, is24Hour = true, am = "AM", pm = "PM")
        val current = data.currentPeriod!!
        assertEquals(ChoghadiyaType.SHUBH, current.type)
        assertEquals("09:35", f.format(current.startTimeEpochMillis))
        assertEquals("10:52", f.format(current.endTimeEpochMillis))
    }

    @Test
    fun mondayMarkers() {
        val data = ChoghadiyaCalculator.calculateDayChoghadiya(nov30, delhi, istMillis(2026, 11, 30, 12, 0))
        assertTrue(data.dayPeriods[1].isRahuKalam)                         // Monday Rahu Kaal: 2nd part
        assertEquals(VelaType.KAAL_VELA, data.dayPeriods[1].velaType)      // Kaal Vela: 2nd part
        assertEquals(VelaType.VAAR_VELA, data.dayPeriods[6].velaType)      // Vaar Vela: 7th part
        assertEquals(VelaType.KAAL_RATRI, data.nightPeriods[3].velaType)   // Kaal Ratri: 4th night part
        assertEquals(2, data.dayPeriods.count { it.isVela })
        assertEquals(1, data.nightPeriods.count { it.isVela })
    }

    @Test
    fun kaalVelaAlwaysFallsOnKaalChoghadiya() {
        // Kaal Vela is the daytime part ruled by Saturn, i.e. a Kaal Choghadiya.
        for (d in Calendar.SUNDAY..Calendar.SATURDAY) {
            val (day, _) = ChoghadiyaCalculator.getChoghadiyaSequences(d)
            assertEquals(ChoghadiyaType.KAAL, day[ChoghadiyaCalculator.getKaalVelaSlot(d) - 1])
        }
    }

    @Test
    fun allSevenWeekdaySequencesAndMarkers() {
        val firsts = mapOf(
            Calendar.SUNDAY to (ChoghadiyaType.UDVEG to ChoghadiyaType.SHUBH),
            Calendar.MONDAY to (ChoghadiyaType.AMRIT to ChoghadiyaType.CHAR),
            Calendar.TUESDAY to (ChoghadiyaType.ROG to ChoghadiyaType.KAAL),
            Calendar.WEDNESDAY to (ChoghadiyaType.LABH to ChoghadiyaType.UDVEG),
            Calendar.THURSDAY to (ChoghadiyaType.SHUBH to ChoghadiyaType.AMRIT),
            Calendar.FRIDAY to (ChoghadiyaType.CHAR to ChoghadiyaType.ROG),
            Calendar.SATURDAY to (ChoghadiyaType.KAAL to ChoghadiyaType.LABH)
        )
        val vaarExpected = listOf(4, 7, 2, 5, 8, 3, 6)
        val kaalExpected = listOf(5, 2, 6, 3, 7, 4, 8)
        val ratriExpected = listOf(listOf(6), listOf(4), listOf(2), listOf(7), listOf(5), listOf(3), listOf(1, 8))

        firsts.forEach { (dow, expected) ->
            val (day, night) = ChoghadiyaCalculator.getChoghadiyaSequences(dow)
            assertEquals(expected.first, day[0])
            assertEquals(expected.first, day[7]) // first and last day part share the weekday lord
            assertEquals(expected.second, night[0])
            assertEquals(7, day.toSet().size)
            assertEquals(7, night.toSet().size)
            assertEquals(vaarExpected[dow - 1], ChoghadiyaCalculator.getVaarVelaSlot(dow))
            assertEquals(kaalExpected[dow - 1], ChoghadiyaCalculator.getKaalVelaSlot(dow))
            assertEquals(ratriExpected[dow - 1], (1..8).filter { ChoghadiyaCalculator.isKaalRatriSlot(dow, it) })
        }
    }

    @Test
    fun rahuKalamSlots() {
        val expected = listOf(8, 2, 7, 5, 6, 4, 3) // Sun..Sat
        (Calendar.SUNDAY..Calendar.SATURDAY).forEach {
            assertEquals(expected[it - 1], ChoghadiyaCalculator.getRahuKalamSlotIndex(it))
        }
    }

    @Test
    fun choghadiyaDayContinuesUntilSunrise() {
        // 04:30 on 30 Nov is still the Choghadiya day of 29 Nov.
        val now = istMillis(2026, 11, 30, 4, 30)
        val date = ChoghadiyaCalculator.currentChoghadiyaDate(now, delhi)
        assertEquals(ChoghadiyaDate(2026, 11, 29), date)

        val data = ChoghadiyaCalculator.calculateDayChoghadiya(date, delhi, now)
        assertNotNull(data.currentPeriod)
        assertTrue(data.currentPeriod!!.isNight)

        // After sunrise the new day starts.
        assertEquals(nov30, ChoghadiyaCalculator.currentChoghadiyaDate(istMillis(2026, 11, 30, 8, 0), delhi))
    }

    @Test
    fun rolloverAcrossYearAndLeapDayBoundaries() {
        val jan1Early = istMillis(2027, 1, 1, 2, 0)
        assertEquals(ChoghadiyaDate(2026, 12, 31), ChoghadiyaCalculator.currentChoghadiyaDate(jan1Early, delhi))

        val mar1Early = istMillis(2024, 3, 1, 2, 0)
        assertEquals(ChoghadiyaDate(2024, 2, 29), ChoghadiyaCalculator.currentChoghadiyaDate(mar1Early, delhi))
    }

    @Test
    fun otherDaysHaveNoCurrentPeriod() {
        val data = ChoghadiyaCalculator.calculateDayChoghadiya(nov30.plusDays(3), delhi, istMillis(2026, 11, 30, 12, 0))
        assertNull(data.currentPeriod)
    }

    @Test
    fun slotsAreEqualAndContiguous() {
        val data = ChoghadiyaCalculator.calculateDayChoghadiya(nov30, delhi, istMillis(2026, 11, 30, 12, 0))
        val all = data.dayPeriods + data.nightPeriods
        all.zipWithNext().forEach { (a, b) -> assertEquals(a.endTimeEpochMillis, b.startTimeEpochMillis) }
        assertEquals(data.sunriseEpochMillis, all.first().startTimeEpochMillis)
        assertEquals(data.nextSunriseEpochMillis, all.last().endTimeEpochMillis)
        val dayLengths = data.dayPeriods.map { it.endTimeEpochMillis - it.startTimeEpochMillis }
        assertTrue(dayLengths.max() - dayLengths.min() <= 8L)
    }

    @Test
    fun allBuiltInCitiesValidAndCalculableAcrossSeasons() {
        val availableZones = TimeZone.getAvailableIDs().toSet()
        val seasonalDates = listOf(
            ChoghadiyaDate(2026, 3, 20),
            ChoghadiyaDate(2026, 6, 21),
            ChoghadiyaDate(2026, 9, 22),
            ChoghadiyaDate(2026, 12, 21)
        )
        assertTrue("Expected at least 60 built-in cities", CityDatabase.CITIES.size >= 60)
        for (city in CityDatabase.CITIES) {
            assertTrue("Blank city name", city.name.isNotBlank())
            assertTrue("Invalid lat for ${city.name}", city.latitude in -90.0..90.0)
            assertTrue("Invalid lng for ${city.name}", city.longitude in -180.0..180.0)
            assertTrue("Unknown timezone ${city.timeZoneId} for ${city.name}", city.timeZoneId in availableZones)

            val tz = TimeZone.getTimeZone(city.timeZoneId)
            for (date in seasonalDates) {
                for (mode in SunriseMode.entries) {
                    val noon = millis(tz, date.year, date.month, date.day, 12, 0)
                    val data = ChoghadiyaCalculator.calculateDayChoghadiya(date, city, noon, mode)
                    assertFalse("No built-in city should be polar: ${city.name}", data.isPolar)
                    assertEquals(8, data.dayPeriods.size)
                    assertEquals(8, data.nightPeriods.size)
                    assertTrue(data.sunriseEpochMillis < data.sunsetEpochMillis)
                    assertTrue(data.sunsetEpochMillis < data.nextSunriseEpochMillis)
                    assertEquals(1, data.dayPeriods.count { it.isRahuKalam })
                    assertEquals(1, data.dayPeriods.count { it.velaType == VelaType.VAAR_VELA })
                    assertEquals(1, data.dayPeriods.count { it.velaType == VelaType.KAAL_VELA })
                    assertEquals(if (date.dayOfWeek == Calendar.SATURDAY) 2 else 1, data.nightPeriods.count { it.velaType == VelaType.KAAL_RATRI })
                    assertNotNull("Expected current period at noon for ${city.name} on $date", data.currentPeriod)
                    assertFalse(data.currentPeriod!!.isNight)

                    val all = data.dayPeriods + data.nightPeriods
                    all.zipWithNext().forEach { (a, b) -> assertEquals(a.endTimeEpochMillis, b.startTimeEpochMillis) }
                }
            }
        }
    }

    @Test
    fun dstTransitionsPreserveContiguityAndLocalWallClock() {
        val dstChecks = listOf(
            "London, UK" to ChoghadiyaDate(2026, 3, 29), // UK spring forward
            "London, UK" to ChoghadiyaDate(2026, 10, 25), // UK fall back
            "New York, USA" to ChoghadiyaDate(2026, 3, 8), // US spring forward
            "New York, USA" to ChoghadiyaDate(2026, 11, 1), // US fall back
            "Sydney, Australia" to ChoghadiyaDate(2026, 4, 5), // AU fall back
            "Sydney, Australia" to ChoghadiyaDate(2026, 10, 4) // AU spring forward
        )
        for ((cityPrefix, date) in dstChecks) {
            val city = CityDatabase.CITIES.first { it.name.startsWith(cityPrefix) }
            val tz = TimeZone.getTimeZone(city.timeZoneId)
            val data = ChoghadiyaCalculator.calculateDayChoghadiya(date, city, millis(tz, date.year, date.month, date.day, 12, 0))
            assertEquals(8, data.dayPeriods.size)
            assertEquals(8, data.nightPeriods.size)
            val all = data.dayPeriods + data.nightPeriods
            all.zipWithNext().forEach { (a, b) -> assertEquals(a.endTimeEpochMillis, b.startTimeEpochMillis) }
            val totalDayDurationHours = (data.nextSunriseEpochMillis - data.sunriseEpochMillis) / 3_600_000.0
            assertTrue(totalDayDurationHours in 23.8..24.2)

            val fmt = TimeFormatter(tz, date, is24Hour = true, am = "AM", pm = "PM")
            // Next sunrise (after midnight) is shown as a plain clock time, without "+".
            val shown = fmt.format(data.nextSunriseEpochMillis)
            assertTrue(shown, Regex("^([01]\\d|2[0-3]):[0-5]\\d$").matches(shown))
        }
    }

    @Test
    fun polarDatesAreFlagged() {
        val svalbard = CityLocation("Longyearbyen", 78.2232, 15.6267, "Arctic/Longyearbyen")
        val data = ChoghadiyaCalculator.calculateDayChoghadiya(ChoghadiyaDate(2026, 12, 21), svalbard, 0L)
        assertTrue(data.isPolar)
        assertTrue(data.dayPeriods.isEmpty())
    }
}
