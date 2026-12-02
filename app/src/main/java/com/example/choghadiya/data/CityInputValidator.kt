package com.example.choghadiya.data

import com.example.choghadiya.model.CityLocation
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.roundToInt

/** Validation and automatic time-zone detection for "Add New City". Pure Kotlin, unit-tested. */
object CityInputValidator {

    /** Rough bounding box of India (mainland, islands and Ladakh). */
    private const val INDIA_LAT_MIN = 6.0
    private const val INDIA_LAT_MAX = 37.6
    private const val INDIA_LNG_MIN = 68.0
    private const val INDIA_LNG_MAX = 97.6

    /** A known Indian place this close means the coordinates are in India. */
    const val INDIA_NEAREST_MAX_KM = 50.0

    /** Outside India, borrow the time zone of a built-in city this close (when custom list provided). */
    const val WORLD_NEAREST_MAX_KM = 600.0

    /** Global anchor fallback radius for worldwide offline time-zone detection. */
    const val GLOBAL_ANCHOR_MAX_KM = 1500.0

    /** Difference between a zone's offset and solar time (longitude / 15) above which we warn. */
    const val MISMATCH_WARNING_HOURS = 3.0

    private data class ZoneAnchor(val latitude: Double, val longitude: Double, val timeZoneId: String)

    /**
     * Compact offline anchor points across world time zones and India's immediate neighbours.
     * Lets Add New City detect zones worldwide without bundling timezone boundary shapefiles.
     */
    private val GLOBAL_TIMEZONE_ANCHORS = listOf(
        // Immediate neighbours (disambiguate border coordinates accurately)
        ZoneAnchor(31.5204, 74.3587, "Asia/Karachi"), // Lahore
        ZoneAnchor(24.8607, 67.0011, "Asia/Karachi"), // Karachi
        ZoneAnchor(33.6844, 73.0479, "Asia/Karachi"), // Islamabad
        ZoneAnchor(23.8103, 90.4125, "Asia/Dhaka"), // Dhaka
        ZoneAnchor(27.4728, 89.6393, "Asia/Thimphu"), // Thimphu
        ZoneAnchor(16.8409, 96.1735, "Asia/Yangon"), // Yangon
        ZoneAnchor(4.1755, 73.5093, "Indian/Maldives"), // Male
        ZoneAnchor(34.5553, 69.2075, "Asia/Kabul"), // Kabul
        // Middle East & Africa
        ZoneAnchor(25.2854, 51.5310, "Asia/Qatar"), // Doha
        ZoneAnchor(24.7136, 46.6753, "Asia/Riyadh"), // Riyadh
        ZoneAnchor(29.3759, 47.9774, "Asia/Kuwait"), // Kuwait
        ZoneAnchor(23.5880, 58.3829, "Asia/Muscat"), // Muscat
        ZoneAnchor(35.6892, 51.3890, "Asia/Tehran"), // Tehran
        ZoneAnchor(31.7683, 35.2137, "Asia/Jerusalem"), // Jerusalem
        ZoneAnchor(30.0444, 31.2357, "Africa/Cairo"), // Cairo
        ZoneAnchor(-1.2921, 36.8219, "Africa/Nairobi"), // Nairobi
        ZoneAnchor(9.0320, 38.7469, "Africa/Addis_Ababa"), // Addis Ababa
        ZoneAnchor(-26.2041, 28.0473, "Africa/Johannesburg"), // Johannesburg
        ZoneAnchor(6.5244, 3.3792, "Africa/Lagos"), // Lagos
        ZoneAnchor(33.5731, -7.5898, "Africa/Casablanca"), // Casablanca
        // Europe
        ZoneAnchor(53.3498, -6.2603, "Europe/Dublin"), // Dublin
        ZoneAnchor(38.7223, -9.1393, "Europe/Lisbon"), // Lisbon
        ZoneAnchor(48.8566, 2.3522, "Europe/Paris"), // Paris
        ZoneAnchor(40.4168, -3.7038, "Europe/Madrid"), // Madrid
        ZoneAnchor(50.8503, 4.3517, "Europe/Brussels"), // Brussels
        ZoneAnchor(52.3676, 4.9041, "Europe/Amsterdam"), // Amsterdam
        ZoneAnchor(52.5200, 13.4050, "Europe/Berlin"), // Berlin
        ZoneAnchor(47.3769, 8.5417, "Europe/Zurich"), // Zurich
        ZoneAnchor(41.9028, 12.4964, "Europe/Rome"), // Rome
        ZoneAnchor(59.3293, 18.0686, "Europe/Stockholm"), // Stockholm
        ZoneAnchor(52.2297, 21.0122, "Europe/Warsaw"), // Warsaw
        ZoneAnchor(37.9838, 23.7275, "Europe/Athens"), // Athens
        ZoneAnchor(44.4268, 26.1025, "Europe/Bucharest"), // Bucharest
        ZoneAnchor(41.0082, 28.9784, "Europe/Istanbul"), // Istanbul
        ZoneAnchor(55.7558, 37.6173, "Europe/Moscow"), // Moscow
        ZoneAnchor(64.1466, -21.9426, "Atlantic/Reykjavik"), // Reykjavik
        // Asia-Pacific
        ZoneAnchor(41.2995, 69.2401, "Asia/Tashkent"), // Tashkent
        ZoneAnchor(43.2220, 76.8512, "Asia/Almaty"), // Almaty
        ZoneAnchor(-6.2088, 106.8456, "Asia/Jakarta"), // Jakarta
        ZoneAnchor(-8.6705, 115.2126, "Asia/Makassar"), // Denpasar / Bali
        ZoneAnchor(21.0278, 105.8342, "Asia/Ho_Chi_Minh"), // Hanoi
        ZoneAnchor(14.5995, 120.9842, "Asia/Manila"), // Manila
        ZoneAnchor(22.3193, 114.1694, "Asia/Hong_Kong"), // Hong Kong
        ZoneAnchor(25.0330, 121.5654, "Asia/Taipei"), // Taipei
        ZoneAnchor(31.2304, 121.4737, "Asia/Shanghai"), // Shanghai
        ZoneAnchor(39.9042, 116.4074, "Asia/Shanghai"), // Beijing
        ZoneAnchor(37.5665, 126.9780, "Asia/Seoul"), // Seoul
        ZoneAnchor(-31.9505, 115.8605, "Australia/Perth"), // Perth
        ZoneAnchor(-34.9285, 138.6007, "Australia/Adelaide"), // Adelaide
        ZoneAnchor(-27.4698, 153.0251, "Australia/Brisbane"), // Brisbane
        ZoneAnchor(-18.1416, 178.4419, "Pacific/Fiji"), // Suva
        // Americas
        ZoneAnchor(21.3069, -157.8583, "Pacific/Honolulu"), // Honolulu
        ZoneAnchor(61.2181, -149.9003, "America/Anchorage"), // Anchorage
        ZoneAnchor(34.0522, -118.2437, "America/Los_Angeles"), // Los Angeles
        ZoneAnchor(39.7392, -104.9903, "America/Denver"), // Denver
        ZoneAnchor(33.4484, -112.0740, "America/Phoenix"), // Phoenix
        ZoneAnchor(19.4326, -99.1332, "America/Mexico_City"), // Mexico City
        ZoneAnchor(25.7617, -80.1918, "America/New_York"), // Miami
        ZoneAnchor(45.5017, -73.5673, "America/Toronto"), // Montreal
        ZoneAnchor(4.7110, -74.0721, "America/Bogota"), // Bogota
        ZoneAnchor(-12.0464, -77.0428, "America/Lima"), // Lima
        ZoneAnchor(-33.4489, -70.6693, "America/Santiago"), // Santiago
        ZoneAnchor(-23.5505, -46.6333, "America/Sao_Paulo"), // Sao Paulo
        ZoneAnchor(-34.6037, -58.3816, "America/Argentina/Buenos_Aires") // Buenos Aires
    )

    sealed interface Warning {
        /** The zone's UTC offset is far from local solar time at this longitude. */
        data class TimeZoneMismatch(val hours: Double) : Warning

        /** Indian Standard Time chosen for coordinates outside India. */
        data object OutsideIndiaWithIst : Warning
    }

    /**
     * Parses a latitude/longitude typed by the user: accepts "28.6139", "28,6139", "−77.2",
     * "28.61 N", "77.2E", "33.9 S" (S and W make the value negative).
     */
    fun parseCoordinate(text: String): Double? = parseCoordinate(text, ALL_HEMISPHERES)

    /** Parses a latitude value (allows N/S hemisphere suffixes, rejects E/W). */
    fun parseLatitude(text: String): Double? = parseCoordinate(text, LAT_HEMISPHERES)

    /** Parses a longitude value (allows E/W hemisphere suffixes, rejects N/S). */
    fun parseLongitude(text: String): Double? = parseCoordinate(text, LNG_HEMISPHERES)

    private val LAT_HEMISPHERES = setOf('N', 'S')
    private val LNG_HEMISPHERES = setOf('E', 'W')
    private val ALL_HEMISPHERES = LAT_HEMISPHERES + LNG_HEMISPHERES

    private fun parseCoordinate(text: String, allowedHemispheres: Set<Char>): Double? {
        var t = text.trim().uppercase().replace('−', '-').replace(',', '.').replace("°", "").trim()
        if (t.isEmpty()) return null
        var sign = 1.0
        val last = t.last()
        if (last in ALL_HEMISPHERES) {
            if (last !in allowedHemispheres) return null
            t = t.dropLast(1).trim()
            if (t.isEmpty() || t.startsWith('-') || t.startsWith('+')) return null
            if (last == 'S' || last == 'W') sign = -1.0
        }
        val value = t.toDoubleOrNull() ?: return null
        if (value.isNaN() || value.isInfinite()) return null
        return sign * value
    }

    fun isValidLatitude(lat: Double?) = lat != null && lat in -90.0..90.0
    fun isValidLongitude(lng: Double?) = lng != null && lng in -180.0..180.0
    fun isZeroPoint(lat: Double?, lng: Double?) = lat == 0.0 && lng == 0.0

    fun isInsideIndiaBounds(lat: Double, lng: Double) =
        lat in INDIA_LAT_MIN..INDIA_LAT_MAX && lng in INDIA_LNG_MIN..INDIA_LNG_MAX

    fun isIndianTimeZone(id: String) = id == IndiaPlaces.TIME_ZONE || id == "Asia/Calcutta"

    /** Resolves user-typed time-zone IDs case-insensitively and maps Asia/Calcutta to Asia/Kolkata. */
    fun resolveTimeZoneId(input: String, availableZones: Collection<String>): String? {
        val t = input.trim()
        if (t.isEmpty()) return null
        if (t.equals("Asia/Calcutta", ignoreCase = true)) return IndiaPlaces.TIME_ZONE
        return availableZones.firstOrNull { it.equals(t, ignoreCase = true) }
    }

    /**
     * Suggests the time zone for coordinates: Asia/Kolkata when inside India near a known Indian
     * place (unless an international anchor city is strictly closer); otherwise the zone of the
     * nearest reference city within range; otherwise null (the user keeps choosing).
     */
    fun suggestTimeZone(
        lat: Double,
        lng: Double,
        nearestIndianPlace: Pair<IndiaPlaces.Place, Double>?,
        builtInCities: List<CityLocation> = CityDatabase.CITIES
    ): String? {
        val useGlobalAnchors = builtInCities === CityDatabase.CITIES
        val anchors = buildList(builtInCities.size + if (useGlobalAnchors) GLOBAL_TIMEZONE_ANCHORS.size else 0) {
            builtInCities.forEach { add(ZoneAnchor(it.latitude, it.longitude, it.timeZoneId)) }
            if (useGlobalAnchors) addAll(GLOBAL_TIMEZONE_ANCHORS)
        }
        if (nearestIndianPlace != null && nearestIndianPlace.second <= INDIA_NEAREST_MAX_KM && isInsideIndiaBounds(lat, lng)) {
            val nearestForeign = anchors
                .filterNot { isIndianTimeZone(it.timeZoneId) }
                .minByOrNull { IndiaPlaces.distanceKm(lat, lng, it.latitude, it.longitude) }
            val foreignKm = nearestForeign?.let { IndiaPlaces.distanceKm(lat, lng, it.latitude, it.longitude) } ?: Double.MAX_VALUE
            return if (foreignKm < nearestIndianPlace.second) nearestForeign!!.timeZoneId else IndiaPlaces.TIME_ZONE
        }
        val nearestAnchor = anchors.minByOrNull { IndiaPlaces.distanceKm(lat, lng, it.latitude, it.longitude) } ?: return null
        val km = IndiaPlaces.distanceKm(lat, lng, nearestAnchor.latitude, nearestAnchor.longitude)
        val maxKm = if (useGlobalAnchors) GLOBAL_ANCHOR_MAX_KM else WORLD_NEAREST_MAX_KM
        return if (km <= maxKm) nearestAnchor.timeZoneId else null
    }

    /** Degrees / minutes / seconds representation used by the GPS location editor. */
    data class DmsCoordinate(
        val degrees: Int,
        val minutes: Int,
        val seconds: Int,
        val hemisphere: Char
    ) {
        fun toDecimal(): Double {
            val absVal = degrees + minutes / 60.0 + seconds / 3600.0
            return if (hemisphere == 'S' || hemisphere == 'W') -absVal else absVal
        }
    }

    /** Converts signed decimal degrees into clamped DMS components. */
    fun toDms(value: Double, isLatitude: Boolean): DmsCoordinate {
        val hemisphere = if (isLatitude) (if (value < 0) 'S' else 'N') else (if (value < 0) 'W' else 'E')
        val maxDegrees = if (isLatitude) 90 else 180
        val totalSeconds = (abs(value) * 3600.0).roundToInt().coerceIn(0, maxDegrees * 3600)
        val deg = totalSeconds / 3600
        val min = (totalSeconds % 3600) / 60
        val sec = totalSeconds % 60
        return DmsCoordinate(deg, min, sec, hemisphere)
    }

    /** Formats a time zone's current UTC offset in hours (e.g. "5.5", "-5", "0"). */
    fun formatUtcOffsetHours(timeZoneId: String, atMillis: Long = System.currentTimeMillis()): String {
        val hours = TimeZone.getTimeZone(timeZoneId).getOffset(atMillis) / 3_600_000.0
        return if (abs(hours - hours.roundToInt()) < 1e-6) {
            hours.roundToInt().toString()
        } else {
            String.format(Locale.ENGLISH, "%.2f", hours).trimEnd('0').trimEnd('.')
        }
    }

    /** Warnings (not errors): the user may still add the city after reading them. */
    fun warnings(lat: Double, lng: Double, timeZoneId: String, atMillis: Long = System.currentTimeMillis()): List<Warning> {
        val result = mutableListOf<Warning>()
        val offsetHours = TimeZone.getTimeZone(timeZoneId).getOffset(atMillis) / 3_600_000.0
        val mismatch = abs(offsetHours - lng / 15.0)
        if (mismatch > MISMATCH_WARNING_HOURS) result += Warning.TimeZoneMismatch(mismatch)
        if (isIndianTimeZone(timeZoneId) && !isInsideIndiaBounds(lat, lng)) result += Warning.OutsideIndiaWithIst
        return result
    }
}
