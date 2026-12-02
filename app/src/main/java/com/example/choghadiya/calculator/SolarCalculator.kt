package com.example.choghadiya.calculator

import com.example.choghadiya.model.SunriseMode
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.math.tan

/**
 * Sunrise / sunset from the NOAA solar position equations (Meeus, "Astronomical Algorithms").
 *
 * The Sun's declination and the equation of time are evaluated at the moment of the event
 * itself (iterated until the time changes by less than 0.1 s) rather than once at noon.
 * Declination changes by up to ~0.4° a day, so the single noon evaluation used to shift
 * sunrise/sunset by up to ~20 seconds. Everything is computed on the device, offline.
 */
object SolarCalculator {

    data class SolarTimes(
        val sunriseMillis: Long,
        val sunsetMillis: Long,
        val isPolarDay: Boolean = false,
        val isPolarNight: Boolean = false
    ) {
        val isPolar: Boolean get() = isPolarDay || isPolarNight
    }

    /** Declination (degrees) and equation of time (minutes) of the Sun at a Julian day. */
    internal data class SolarPosition(val declinationDeg: Double, val equationOfTimeMin: Double)

    private const val MAX_ITERATIONS = 6
    private const val CONVERGED_MINUTES = 0.1 / 60.0 // 0.1 second

    /**
     * @param month 1-based (1 = January).
     * Returns sunrise and sunset for the given local calendar date as epoch millis.
     * The longitude decides on which UTC day the events fall, so the result belongs
     * to the local date for any civil time zone.
     */
    fun calculateSolarTimes(
        year: Int,
        month: Int,
        day: Int,
        latitude: Double,
        longitude: Double,
        sunriseMode: SunriseMode = SunriseMode.HINDU
    ): SolarTimes {
        val dayStartUtcMillis = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(year, month - 1, day, 0, 0, 0)
        }.timeInMillis
        val julianDayAt0hUt = getJulianDay(year, month, day)

        // Polar night: Sun stays below horizon at solar noon. Polar day: Sun stays above horizon at solar midnight.
        val noonJd = julianDayAt0hUt + 0.5 - longitude / 360.0
        val noon = solarPosition(noonJd)
        val isPolarNight = cosHourAngle(latitude, noon.declinationDeg, sunriseMode) > 1.0
        val midnight = solarPosition(noonJd + 0.5)
        val isPolarDay = cosHourAngle(latitude, midnight.declinationDeg, sunriseMode) < -1.0

        val sunriseMinutesUtc = eventMinutesUtc(julianDayAt0hUt, latitude, longitude, sunriseMode, rising = true)
        val sunsetMinutesUtc = eventMinutesUtc(julianDayAt0hUt, latitude, longitude, sunriseMode, rising = false)

        return SolarTimes(
            sunriseMillis = dayStartUtcMillis + (sunriseMinutesUtc * 60_000).roundToLong(),
            sunsetMillis = dayStartUtcMillis + (sunsetMinutesUtc * 60_000).roundToLong(),
            isPolarDay = isPolarDay,
            isPolarNight = isPolarNight
        )
    }

    /**
     * Minutes after 0h UT of the sunrise ([rising]) or sunset, iterating the solar position
     * at the current estimate of the event time until it converges.
     */
    private fun eventMinutesUtc(
        julianDayAt0hUt: Double,
        latitude: Double,
        longitude: Double,
        mode: SunriseMode,
        rising: Boolean
    ): Double {
        var minutes = 720.0 - 4.0 * longitude // first guess: local mean noon
        repeat(MAX_ITERATIONS) {
            val position = solarPosition(julianDayAt0hUt + minutes / 1440.0)
            val hourAngleDeg = Math.toDegrees(acos(cosHourAngle(latitude, position.declinationDeg, mode).coerceIn(-1.0, 1.0)))
            val solarNoon = 720.0 - 4.0 * longitude - position.equationOfTimeMin
            val next = if (rising) solarNoon - 4.0 * hourAngleDeg else solarNoon + 4.0 * hourAngleDeg
            val converged = abs(next - minutes) < CONVERGED_MINUTES
            minutes = next
            if (converged) return minutes
        }
        return minutes
    }

    private fun cosHourAngle(latitude: Double, declinationDeg: Double, mode: SunriseMode): Double {
        val latRad = rad(latitude)
        val declinRad = rad(declinationDeg)
        val denom = cos(latRad) * cos(declinRad)
        val numer = cos(rad(mode.zenithDegrees)) - sin(latRad) * sin(declinRad)
        if (abs(denom) < 1e-12) return if (numer >= 0.0) 2.0 else -2.0
        return numer / denom
    }

    /** NOAA solar position at Julian day [jd]. */
    internal fun solarPosition(jd: Double): SolarPosition {
        val t = (jd - 2451545.0) / 36525.0

        val geomMeanLongSun = (280.46646 + t * (36000.76983 + t * 0.0003032)).mod(360.0)
        val geomMeanAnomSun = (357.52911 + t * (35999.05029 - 0.0001537 * t)).mod(360.0)
        val eccentEarthOrbit = 0.016708634 - t * (0.000042037 + 0.0000001267 * t)

        val sunEqOfCenter = sin(rad(geomMeanAnomSun)) * (1.914602 - t * (0.004817 + 0.000014 * t)) +
            sin(rad(2 * geomMeanAnomSun)) * (0.019993 - 0.000101 * t) +
            sin(rad(3 * geomMeanAnomSun)) * 0.000289

        val sunTrueLong = geomMeanLongSun + sunEqOfCenter
        val omega = 125.04 - 1934.136 * t
        val sunAppLong = sunTrueLong - 0.00569 - 0.00478 * sin(rad(omega))

        val meanObliqEcliptic = 23.0 + (26.0 + (21.448 - t * (46.815 + t * (0.00059 - t * 0.001813))) / 60.0) / 60.0
        val obliqCorr = meanObliqEcliptic + 0.00256 * cos(rad(omega))

        val sunDeclin = deg(asin((sin(rad(obliqCorr)) * sin(rad(sunAppLong))).coerceIn(-1.0, 1.0)))

        val varY = tan(rad(obliqCorr / 2.0)) * tan(rad(obliqCorr / 2.0))
        val eqOfTimeMinutes = 4.0 * deg(
            varY * sin(rad(2.0 * geomMeanLongSun)) -
                2.0 * eccentEarthOrbit * sin(rad(geomMeanAnomSun)) +
                4.0 * eccentEarthOrbit * varY * sin(rad(geomMeanAnomSun)) * cos(rad(2.0 * geomMeanLongSun)) -
                0.5 * varY * varY * sin(rad(4.0 * geomMeanLongSun)) -
                1.25 * eccentEarthOrbit * eccentEarthOrbit * sin(rad(2.0 * geomMeanAnomSun))
        )
        return SolarPosition(sunDeclin, eqOfTimeMinutes)
    }

    internal fun getJulianDay(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2.0 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    private fun rad(degrees: Double) = Math.toRadians(degrees)
    private fun deg(radians: Double) = Math.toDegrees(radians)
}
