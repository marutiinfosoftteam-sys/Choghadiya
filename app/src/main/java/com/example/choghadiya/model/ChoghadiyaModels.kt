package com.example.choghadiya.model

import androidx.annotation.StringRes
import com.example.choghadiya.R
import java.util.Calendar
import java.util.TimeZone

/** Visual tone used to colour a Choghadiya (green / grey / red). */
enum class Tone { GOOD, NEUTRAL, BAD }

enum class Quality(@param:StringRes val labelRes: Int, val tone: Tone) {
    BEST(R.string.quality_best, Tone.GOOD),
    GOOD(R.string.quality_good, Tone.GOOD),
    GAIN(R.string.quality_gain, Tone.GOOD),
    NEUTRAL(R.string.quality_neutral, Tone.NEUTRAL),
    BAD(R.string.quality_bad, Tone.BAD),
    LOSS(R.string.quality_loss, Tone.BAD),
    EVIL(R.string.quality_evil, Tone.BAD)
}

enum class ChoghadiyaType(
    @param:StringRes val nameRes: Int,
    val quality: Quality,
    @param:StringRes val planetRes: Int,
    @param:StringRes val meaningRes: Int
) {
    AMRIT(R.string.chog_amrit, Quality.BEST, R.string.planet_moon, R.string.meaning_amrit),
    SHUBH(R.string.chog_shubh, Quality.GOOD, R.string.planet_jupiter, R.string.meaning_shubh),
    LABH(R.string.chog_labh, Quality.GAIN, R.string.planet_mercury, R.string.meaning_labh),
    CHAR(R.string.chog_char, Quality.NEUTRAL, R.string.planet_venus, R.string.meaning_char),
    UDVEG(R.string.chog_udveg, Quality.BAD, R.string.planet_sun, R.string.meaning_udveg),
    KAAL(R.string.chog_kaal, Quality.LOSS, R.string.planet_saturn, R.string.meaning_kaal),
    ROG(R.string.chog_rog, Quality.EVIL, R.string.planet_mars, R.string.meaning_rog)
}

/** Traditionally avoided sub-periods that can overlap a Choghadiya. */
enum class VelaType(@param:StringRes val labelRes: Int) {
    VAAR_VELA(R.string.vela_vaar),
    KAAL_VELA(R.string.vela_kaal),
    KAAL_RATRI(R.string.vela_kaal_ratri)
}

/** How sunrise / sunset are defined for the calculation. */
enum class SunriseMode(val zenithDegrees: Double) {
    /**
     * Hindu sunrise (default): centre of the Sun's disc on the true horizon, without
     * atmospheric refraction. This is the convention used by traditional Panchang makers;
     * with rounding to the nearest minute it reproduces their published Choghadiya times.
     */
    HINDU(90.0),

    /** Modern civil sunrise: top edge of the Sun visible on the horizon, including refraction. */
    UPPER_LIMB(90.8333)
}

/** LIGHT is the "Classic" parchment theme. */
enum class ThemeMode { LIGHT, RED, GREEN, BLUE, DARK, SYSTEM }

/** Icon shown on Choghadiya badges: TRADITIONAL = lit diya, MODERN = thumbs up / down. */
enum class MuhuratIconStyle { TRADITIONAL, MODERN }

/** A calendar date (month is 1-based) independent of any time zone. */
data class ChoghadiyaDate(val year: Int, val month: Int, val day: Int) {

    private fun utcCalendar(): Calendar = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(year, month - 1, day, 12, 0, 0)
    }

    /** 1 = Sunday … 7 = Saturday (same as [Calendar.DAY_OF_WEEK]). */
    val dayOfWeek: Int get() = utcCalendar().get(Calendar.DAY_OF_WEEK)

    fun plusDays(days: Int): ChoghadiyaDate {
        val cal = utcCalendar().apply { add(Calendar.DAY_OF_MONTH, days) }
        return ChoghadiyaDate(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH))
    }

    /** Shifts to the given weekday within the same Sunday-to-Saturday week. */
    fun withDayOfWeek(target: Int): ChoghadiyaDate = plusDays(target - dayOfWeek)

    companion object {
        /** Local calendar date of [epochMillis] in [timeZone]. */
        fun of(epochMillis: Long, timeZone: TimeZone): ChoghadiyaDate {
            val cal = Calendar.getInstance(timeZone).apply { timeInMillis = epochMillis }
            return ChoghadiyaDate(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH))
        }
    }
}

data class ChoghadiyaPeriod(
    val slotIndex: Int,
    val type: ChoghadiyaType,
    val isNight: Boolean,
    val startTimeEpochMillis: Long,
    val endTimeEpochMillis: Long,
    val isRahuKalam: Boolean = false,
    val velaType: VelaType? = null,
    val isCurrent: Boolean = false
) {
    val isVela: Boolean get() = velaType != null
}

data class CityLocation(
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val timeZoneId: String
) {
    /** Stable identity that survives the Float round-trip in preferences. */
    fun sameAs(other: CityLocation): Boolean =
        name == other.name && timeZoneId == other.timeZoneId &&
            kotlin.math.abs(latitude - other.latitude) < 1e-4 &&
            kotlin.math.abs(longitude - other.longitude) < 1e-4
}

data class DayChoghadiyaData(
    val date: ChoghadiyaDate,
    val timeZoneId: String,
    val sunriseEpochMillis: Long,
    val sunsetEpochMillis: Long,
    val nextSunriseEpochMillis: Long,
    val dayPeriods: List<ChoghadiyaPeriod>,
    val nightPeriods: List<ChoghadiyaPeriod>,
    val currentPeriod: ChoghadiyaPeriod?,
    /** True when the Sun does not rise or set on this date at this location. */
    val isPolar: Boolean = false
)
