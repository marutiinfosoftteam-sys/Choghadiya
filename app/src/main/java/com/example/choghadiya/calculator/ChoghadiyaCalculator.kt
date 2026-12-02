package com.example.choghadiya.calculator

import com.example.choghadiya.model.ChoghadiyaDate
import com.example.choghadiya.model.ChoghadiyaPeriod
import com.example.choghadiya.model.ChoghadiyaType
import com.example.choghadiya.model.ChoghadiyaType.AMRIT
import com.example.choghadiya.model.ChoghadiyaType.CHAR
import com.example.choghadiya.model.ChoghadiyaType.KAAL
import com.example.choghadiya.model.ChoghadiyaType.LABH
import com.example.choghadiya.model.ChoghadiyaType.ROG
import com.example.choghadiya.model.ChoghadiyaType.SHUBH
import com.example.choghadiya.model.ChoghadiyaType.UDVEG
import com.example.choghadiya.model.CityLocation
import com.example.choghadiya.model.DayChoghadiyaData
import com.example.choghadiya.model.SunriseMode
import com.example.choghadiya.model.VelaType
import java.util.Calendar
import java.util.TimeZone

object ChoghadiyaCalculator {

    /**
     * A Choghadiya day runs from sunrise to the next sunrise, so between midnight
     * and sunrise the current Choghadiya day is still the previous calendar date.
     */
    fun currentChoghadiyaDate(
        nowMillis: Long,
        location: CityLocation,
        sunriseMode: SunriseMode = SunriseMode.HINDU
    ): ChoghadiyaDate {
        val tz = TimeZone.getTimeZone(location.timeZoneId)
        val civilDate = ChoghadiyaDate.of(nowMillis, tz)
        val solar = solarFor(civilDate, location, sunriseMode)
        return if (!solar.isPolar && nowMillis < solar.sunriseMillis) civilDate.plusDays(-1) else civilDate
    }

    fun calculateDayChoghadiya(
        date: ChoghadiyaDate,
        location: CityLocation,
        currentTimeMillis: Long = System.currentTimeMillis(),
        sunriseMode: SunriseMode = SunriseMode.HINDU
    ): DayChoghadiyaData {
        val dayOfWeek = date.dayOfWeek
        val todaySolar = solarFor(date, location, sunriseMode)
        val tomorrowSolar = solarFor(date.plusDays(1), location, sunriseMode)

        val sunriseMillis = todaySolar.sunriseMillis
        val sunsetMillis = todaySolar.sunsetMillis
        val nextSunriseMillis = tomorrowSolar.sunriseMillis

        if (todaySolar.isPolar || tomorrowSolar.isPolar) {
            return DayChoghadiyaData(
                date = date,
                timeZoneId = location.timeZoneId,
                sunriseEpochMillis = sunriseMillis,
                sunsetEpochMillis = sunsetMillis,
                nextSunriseEpochMillis = nextSunriseMillis,
                dayPeriods = emptyList(),
                nightPeriods = emptyList(),
                currentPeriod = null,
                isPolar = true
            )
        }

        val daySlot = (sunsetMillis - sunriseMillis) / 8L
        val nightSlot = (nextSunriseMillis - sunsetMillis) / 8L
        val (daySequence, nightSequence) = getChoghadiyaSequences(dayOfWeek)
        val rahuSlot = getRahuKalamSlotIndex(dayOfWeek)

        val dayPeriods = (0 until 8).map { i ->
            val start = sunriseMillis + i * daySlot
            val end = if (i == 7) sunsetMillis else start + daySlot
            ChoghadiyaPeriod(
                slotIndex = i,
                type = daySequence[i],
                isNight = false,
                startTimeEpochMillis = start,
                endTimeEpochMillis = end,
                isRahuKalam = (i + 1) == rahuSlot,
                velaType = dayVelaType(dayOfWeek, i + 1),
                isCurrent = currentTimeMillis in start until end
            )
        }

        val nightPeriods = (0 until 8).map { i ->
            val start = sunsetMillis + i * nightSlot
            val end = if (i == 7) nextSunriseMillis else start + nightSlot
            ChoghadiyaPeriod(
                slotIndex = i,
                type = nightSequence[i],
                isNight = true,
                startTimeEpochMillis = start,
                endTimeEpochMillis = end,
                isRahuKalam = false,
                velaType = if (isKaalRatriSlot(dayOfWeek, i + 1)) VelaType.KAAL_RATRI else null,
                isCurrent = currentTimeMillis in start until end
            )
        }

        return DayChoghadiyaData(
            date = date,
            timeZoneId = location.timeZoneId,
            sunriseEpochMillis = sunriseMillis,
            sunsetEpochMillis = sunsetMillis,
            nextSunriseEpochMillis = nextSunriseMillis,
            dayPeriods = dayPeriods,
            nightPeriods = nightPeriods,
            currentPeriod = (dayPeriods + nightPeriods).firstOrNull { it.isCurrent }
        )
    }

    private fun solarFor(date: ChoghadiyaDate, location: CityLocation, mode: SunriseMode) =
        SolarCalculator.calculateSolarTimes(date.year, date.month, date.day, location.latitude, location.longitude, mode)

    /** Day and night sequences. The first and last day Choghadiya belong to the weekday lord. */
    fun getChoghadiyaSequences(dayOfWeek: Int): Pair<List<ChoghadiyaType>, List<ChoghadiyaType>> = when (dayOfWeek) {
        Calendar.SUNDAY -> listOf(UDVEG, CHAR, LABH, AMRIT, KAAL, SHUBH, ROG, UDVEG) to
            listOf(SHUBH, AMRIT, CHAR, ROG, KAAL, LABH, UDVEG, SHUBH)
        Calendar.MONDAY -> listOf(AMRIT, KAAL, SHUBH, ROG, UDVEG, CHAR, LABH, AMRIT) to
            listOf(CHAR, ROG, KAAL, LABH, UDVEG, SHUBH, AMRIT, CHAR)
        Calendar.TUESDAY -> listOf(ROG, UDVEG, CHAR, LABH, AMRIT, KAAL, SHUBH, ROG) to
            listOf(KAAL, LABH, UDVEG, SHUBH, AMRIT, CHAR, ROG, KAAL)
        Calendar.WEDNESDAY -> listOf(LABH, AMRIT, KAAL, SHUBH, ROG, UDVEG, CHAR, LABH) to
            listOf(UDVEG, SHUBH, AMRIT, CHAR, ROG, KAAL, LABH, UDVEG)
        Calendar.THURSDAY -> listOf(SHUBH, ROG, UDVEG, CHAR, LABH, AMRIT, KAAL, SHUBH) to
            listOf(AMRIT, CHAR, ROG, KAAL, LABH, UDVEG, SHUBH, AMRIT)
        Calendar.FRIDAY -> listOf(CHAR, LABH, AMRIT, KAAL, SHUBH, ROG, UDVEG, CHAR) to
            listOf(ROG, KAAL, LABH, UDVEG, SHUBH, AMRIT, CHAR, ROG)
        Calendar.SATURDAY -> listOf(KAAL, SHUBH, ROG, UDVEG, CHAR, LABH, AMRIT, KAAL) to
            listOf(LABH, UDVEG, SHUBH, AMRIT, CHAR, ROG, KAAL, LABH)
        else -> throw IllegalArgumentException("dayOfWeek must be 1..7, was $dayOfWeek")
    }

    /** Rahu Kaal as the 1-based eighth of daytime. */
    fun getRahuKalamSlotIndex(dayOfWeek: Int): Int = when (dayOfWeek) {
        Calendar.SUNDAY -> 8
        Calendar.MONDAY -> 2
        Calendar.TUESDAY -> 7
        Calendar.WEDNESDAY -> 5
        Calendar.THURSDAY -> 6
        Calendar.FRIDAY -> 4
        Calendar.SATURDAY -> 3
        else -> throw IllegalArgumentException("dayOfWeek must be 1..7, was $dayOfWeek")
    }

    /** Vaar Vela (Ardha Prahara): Sun 4, Mon 7, Tue 2, Wed 5, Thu 8, Fri 3, Sat 6. */
    fun getVaarVelaSlot(dayOfWeek: Int): Int = intArrayOf(4, 7, 2, 5, 8, 3, 6)[dayOfWeek - 1]

    /** Kaal Vela, the daytime part ruled by Saturn: Sun 5, Mon 2, Tue 6, Wed 3, Thu 7, Fri 4, Sat 8. */
    fun getKaalVelaSlot(dayOfWeek: Int): Int = intArrayOf(5, 2, 6, 3, 7, 4, 8)[dayOfWeek - 1]

    fun dayVelaType(dayOfWeek: Int, slot1Based: Int): VelaType? = when (slot1Based) {
        getKaalVelaSlot(dayOfWeek) -> VelaType.KAAL_VELA
        getVaarVelaSlot(dayOfWeek) -> VelaType.VAAR_VELA
        else -> null
    }

    /** Kaal Ratri (night): Sun 6, Mon 4, Tue 2, Wed 7, Thu 5, Fri 3, Sat 1 and 8. */
    fun isKaalRatriSlot(dayOfWeek: Int, slot1Based: Int): Boolean = when (dayOfWeek) {
        Calendar.SUNDAY -> slot1Based == 6
        Calendar.MONDAY -> slot1Based == 4
        Calendar.TUESDAY -> slot1Based == 2
        Calendar.WEDNESDAY -> slot1Based == 7
        Calendar.THURSDAY -> slot1Based == 5
        Calendar.FRIDAY -> slot1Based == 3
        Calendar.SATURDAY -> slot1Based == 1 || slot1Based == 8
        else -> false
    }
}
