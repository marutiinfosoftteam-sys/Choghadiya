package com.example.choghadiya.calculator

import com.example.choghadiya.data.CityDatabase
import com.example.choghadiya.model.SunriseMode
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.abs

class SolarCalculatorTest {

    private val ist = TimeZone.getTimeZone("Asia/Kolkata")

    private fun minutesOfDay(millis: Long, tz: TimeZone): Double {
        val cal = Calendar.getInstance(tz).apply { timeInMillis = millis }
        return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE) + cal.get(Calendar.SECOND) / 60.0
    }

    private fun dayLengthHours(sunriseMillis: Long, sunsetMillis: Long): Double =
        (sunsetMillis - sunriseMillis) / 3_600_000.0

    @Test
    fun newDelhiNov30() {
        val c = CityDatabase.DEFAULT_CITY
        val s = SolarCalculator.calculateSolarTimes(2026, 11, 30, c.latitude, c.longitude, SunriseMode.UPPER_LIMB)
        // Reference ≈ 06:55 / 17:24 IST.
        assertTrue(abs(minutesOfDay(s.sunriseMillis, ist) - (6 * 60 + 55)) <= 1.0)
        assertTrue(abs(minutesOfDay(s.sunsetMillis, ist) - (17 * 60 + 24)) <= 1.0)
        assertFalse(s.isPolar)
    }

    @Test
    fun mumbaiNov30() {
        val c = CityDatabase.CITIES.first { it.name.startsWith("Mumbai") }
        val s = SolarCalculator.calculateSolarTimes(2026, 11, 30, c.latitude, c.longitude, SunriseMode.UPPER_LIMB)
        // Reference ≈ 06:55 / 17:59 IST.
        assertTrue(abs(minutesOfDay(s.sunriseMillis, ist) - (6 * 60 + 55)) <= 1.0)
        assertTrue(abs(minutesOfDay(s.sunsetMillis, ist) - (17 * 60 + 59)) <= 1.0)
    }

    @Test
    fun equinoxesAndSolsticesNewDelhi() {
        val c = CityDatabase.DEFAULT_CITY
        val marEq = SolarCalculator.calculateSolarTimes(2026, 3, 20, c.latitude, c.longitude, SunriseMode.UPPER_LIMB)
        val junSol = SolarCalculator.calculateSolarTimes(2026, 6, 21, c.latitude, c.longitude, SunriseMode.UPPER_LIMB)
        val sepEq = SolarCalculator.calculateSolarTimes(2026, 9, 22, c.latitude, c.longitude, SunriseMode.UPPER_LIMB)
        val decSol = SolarCalculator.calculateSolarTimes(2026, 12, 21, c.latitude, c.longitude, SunriseMode.UPPER_LIMB)

        assertTrue(dayLengthHours(marEq.sunriseMillis, marEq.sunsetMillis) in 12.0..12.2)
        assertTrue(dayLengthHours(sepEq.sunriseMillis, sepEq.sunsetMillis) in 12.0..12.3)
        assertTrue(dayLengthHours(junSol.sunriseMillis, junSol.sunsetMillis) in 13.8..14.1)
        assertTrue(dayLengthHours(decSol.sunriseMillis, decSol.sunsetMillis) in 10.2..10.5)
        assertTrue(minutesOfDay(junSol.sunriseMillis, ist) < minutesOfDay(marEq.sunriseMillis, ist))
        assertTrue(minutesOfDay(decSol.sunsetMillis, ist) < minutesOfDay(junSol.sunsetMillis, ist))
    }

    @Test
    fun indianExtremeCornersEastToWestProgression() {
        val dong = SolarCalculator.calculateSolarTimes(2026, 11, 30, 28.1567, 97.0225, SunriseMode.UPPER_LIMB)
        val kolkata = SolarCalculator.calculateSolarTimes(2026, 11, 30, 22.5726, 88.3639, SunriseMode.UPPER_LIMB)
        val delhi = SolarCalculator.calculateSolarTimes(2026, 11, 30, 28.6139, 77.2090, SunriseMode.UPPER_LIMB)
        val dwarka = SolarCalculator.calculateSolarTimes(2026, 11, 30, 22.2442, 68.9685, SunriseMode.UPPER_LIMB)
        val kanyakumari = SolarCalculator.calculateSolarTimes(2026, 11, 30, 8.0883, 77.5385, SunriseMode.UPPER_LIMB)
        val leh = SolarCalculator.calculateSolarTimes(2026, 11, 30, 34.1526, 77.5771, SunriseMode.UPPER_LIMB)

        // Easternmost Dong rises before Kolkata, before Delhi, before westernmost Dwarka.
        assertTrue(dong.sunriseMillis < kolkata.sunriseMillis)
        assertTrue(kolkata.sunriseMillis < delhi.sunriseMillis)
        assertTrue(delhi.sunriseMillis < dwarka.sunriseMillis)
        // In northern winter, southern Kanyakumari rises earlier and sets later than northern Leh.
        assertTrue(kanyakumari.sunriseMillis < leh.sunriseMillis)
        assertTrue(kanyakumari.sunsetMillis > leh.sunsetMillis)
    }

    @Test
    fun westernHemisphereSunsetFallsOnLocalDate() {
        val sf = CityDatabase.CITIES.first { it.name.startsWith("San Francisco") }
        val tz = TimeZone.getTimeZone(sf.timeZoneId)
        val s = SolarCalculator.calculateSolarTimes(2026, 6, 21, sf.latitude, sf.longitude)
        val sunset = Calendar.getInstance(tz).apply { timeInMillis = s.sunsetMillis }
        assertTrue(sunset.get(Calendar.DAY_OF_MONTH) == 21 && sunset.get(Calendar.HOUR_OF_DAY) == 20)
    }

    @Test
    fun easternDateLineAucklandFallsOnRequestedLocalDate() {
        val auckland = CityDatabase.CITIES.first { it.name.startsWith("Auckland") }
        val tz = TimeZone.getTimeZone(auckland.timeZoneId)
        val s = SolarCalculator.calculateSolarTimes(2026, 12, 21, auckland.latitude, auckland.longitude, SunriseMode.UPPER_LIMB)
        val sunrise = Calendar.getInstance(tz).apply { timeInMillis = s.sunriseMillis }
        val sunset = Calendar.getInstance(tz).apply { timeInMillis = s.sunsetMillis }
        assertTrue(sunrise.get(Calendar.MONTH) == Calendar.DECEMBER && sunrise.get(Calendar.DAY_OF_MONTH) == 21)
        assertTrue(sunset.get(Calendar.MONTH) == Calendar.DECEMBER && sunset.get(Calendar.DAY_OF_MONTH) == 21)
        assertTrue(s.sunriseMillis < s.sunsetMillis)
    }

    @Test
    fun southernHemisphereSeasonalInversion() {
        val sydney = CityDatabase.CITIES.first { it.name.startsWith("Sydney") }
        val jun = SolarCalculator.calculateSolarTimes(2026, 6, 21, sydney.latitude, sydney.longitude, SunriseMode.UPPER_LIMB)
        val dec = SolarCalculator.calculateSolarTimes(2026, 12, 21, sydney.latitude, sydney.longitude, SunriseMode.UPPER_LIMB)
        assertTrue(dayLengthHours(jun.sunriseMillis, jun.sunsetMillis) in 9.7..10.1)
        assertTrue(dayLengthHours(dec.sunriseMillis, dec.sunsetMillis) in 14.2..14.6)
    }

    @Test
    fun equatorialSingaporeDayLengthNearlyConstant() {
        val sg = CityDatabase.CITIES.first { it.name.startsWith("Singapore") }
        listOf(3 to 20, 6 to 21, 9 to 22, 12 to 21).forEach { (m, d) ->
            val s = SolarCalculator.calculateSolarTimes(2026, m, d, sg.latitude, sg.longitude, SunriseMode.UPPER_LIMB)
            assertTrue(dayLengthHours(s.sunriseMillis, s.sunsetMillis) in 11.9..12.3)
        }
    }

    @Test
    fun hinduSunriseIsLaterThanUpperLimbAcrossSeasons() {
        val c = CityDatabase.DEFAULT_CITY
        listOf(3 to 20, 6 to 21, 9 to 22, 11 to 30, 12 to 21).forEach { (m, d) ->
            val upper = SolarCalculator.calculateSolarTimes(2026, m, d, c.latitude, c.longitude, SunriseMode.UPPER_LIMB)
            val centre = SolarCalculator.calculateSolarTimes(2026, m, d, c.latitude, c.longitude, SunriseMode.HINDU)
            val diffMinutes = (centre.sunriseMillis - upper.sunriseMillis) / 60_000.0
            assertTrue(diffMinutes in 2.0..6.0)
            assertTrue(centre.sunsetMillis < upper.sunsetMillis)
        }
    }

    @Test
    fun julianDayContinuityAcrossLeapAndCenturyYears() {
        assertTrue(SolarCalculator.getJulianDay(2024, 2, 29) - SolarCalculator.getJulianDay(2024, 2, 28) == 1.0)
        assertTrue(SolarCalculator.getJulianDay(2024, 3, 1) - SolarCalculator.getJulianDay(2024, 2, 29) == 1.0)
        assertTrue(SolarCalculator.getJulianDay(1900, 3, 1) - SolarCalculator.getJulianDay(1900, 2, 28) == 1.0)
        assertTrue(SolarCalculator.getJulianDay(2000, 3, 1) - SolarCalculator.getJulianDay(2000, 2, 28) == 2.0)
    }

    @Test
    fun polarRegionHandlingAndAllLatitudesSafe() {
        assertTrue(SolarCalculator.calculateSolarTimes(2026, 6, 21, 78.2232, 15.6267).isPolarDay)
        assertTrue(SolarCalculator.calculateSolarTimes(2026, 12, 21, 78.2232, 15.6267).isPolarNight)
        assertTrue(SolarCalculator.calculateSolarTimes(2026, 12, 21, -77.8419, 166.6863).isPolarDay)
        assertTrue(SolarCalculator.calculateSolarTimes(2026, 6, 21, -77.8419, 166.6863).isPolarNight)
        assertTrue(SolarCalculator.calculateSolarTimes(2026, 6, 21, 90.0, 0.0).isPolarDay)
        assertTrue(SolarCalculator.calculateSolarTimes(2026, 12, 21, 90.0, 0.0).isPolarNight)
        assertTrue(SolarCalculator.calculateSolarTimes(2026, 6, 21, -90.0, 0.0).isPolarNight)
        assertTrue(SolarCalculator.calculateSolarTimes(2026, 12, 21, -90.0, 0.0).isPolarDay)

        for (lat in -90..90 step 5) {
            for (mode in SunriseMode.entries) {
                for ((m, d) in listOf(3 to 20, 6 to 21, 9 to 22, 12 to 21)) {
                    val s = SolarCalculator.calculateSolarTimes(2026, m, d, lat.toDouble(), 77.0, mode)
                    assertFalse("NaN-like invalid times at lat=$lat", s.sunriseMillis == Long.MIN_VALUE || s.sunsetMillis == Long.MAX_VALUE)
                    if (!s.isPolar) {
                        assertTrue("Expected sunrise < sunset at lat=$lat $m/$d", s.sunriseMillis < s.sunsetMillis)
                    }
                }
            }
        }
    }
}
