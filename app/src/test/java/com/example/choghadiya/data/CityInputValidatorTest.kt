package com.example.choghadiya.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.TimeZone

class CityInputValidatorTest {

    private val places: IndiaPlaces by lazy {
        val candidates = listOf(
            File("src/main/assets/${IndiaPlaces.ASSET_NAME}"),
            File("app/src/main/assets/${IndiaPlaces.ASSET_NAME}")
        )
        val file = candidates.firstOrNull { it.isFile }
            ?: error("Could not locate ${IndiaPlaces.ASSET_NAME}")
        IndiaPlaces.parse(file.readBytes())
    }

    @Test
    fun parseCoordinateFormats() {
        assertEquals(28.6139, CityInputValidator.parseCoordinate("28.6139")!!, 1e-6)
        assertEquals(28.6139, CityInputValidator.parseCoordinate(" 28,6139 ")!!, 1e-6)
        assertEquals(-74.006, CityInputValidator.parseCoordinate("−74.006")!!, 1e-6)
        assertEquals(28.61, CityInputValidator.parseCoordinate("28.61° N")!!, 1e-6)
        assertEquals(-33.9, CityInputValidator.parseCoordinate("33.9 S")!!, 1e-6)
        assertEquals(77.2, CityInputValidator.parseCoordinate("77.2e")!!, 1e-6)
        assertEquals(-122.4, CityInputValidator.parseCoordinate("122.4 W")!!, 1e-6)
        assertEquals(0.0, CityInputValidator.parseCoordinate("0")!!, 1e-6)

        assertNull(CityInputValidator.parseCoordinate(""))
        assertNull(CityInputValidator.parseCoordinate("abc"))
        assertNull(CityInputValidator.parseCoordinate("NaN"))
        assertNull(CityInputValidator.parseCoordinate("Infinity"))
        assertNull(CityInputValidator.parseCoordinate("-33.9 S"))
        assertNull(CityInputValidator.parseCoordinate("+28.6 N"))
    }

    @Test
    fun parseLatitudeAndLongitudeEnforceHemisphere() {
        assertEquals(28.61, CityInputValidator.parseLatitude("28.61 N")!!, 1e-6)
        assertEquals(-33.87, CityInputValidator.parseLatitude("33.87 S")!!, 1e-6)
        assertNull(CityInputValidator.parseLatitude("77.20 E"))
        assertNull(CityInputValidator.parseLatitude("74.00 W"))

        assertEquals(77.20, CityInputValidator.parseLongitude("77.20 E")!!, 1e-6)
        assertEquals(-74.00, CityInputValidator.parseLongitude("74.00 W")!!, 1e-6)
        assertNull(CityInputValidator.parseLongitude("28.61 N"))
        assertNull(CityInputValidator.parseLongitude("33.87 S"))
    }

    @Test
    fun coordinateBoundsAndZeroPoint() {
        assertTrue(CityInputValidator.isValidLatitude(-90.0))
        assertTrue(CityInputValidator.isValidLatitude(90.0))
        assertFalse(CityInputValidator.isValidLatitude(-90.0001))
        assertFalse(CityInputValidator.isValidLatitude(90.0001))
        assertFalse(CityInputValidator.isValidLatitude(null))

        assertTrue(CityInputValidator.isValidLongitude(-180.0))
        assertTrue(CityInputValidator.isValidLongitude(180.0))
        assertFalse(CityInputValidator.isValidLongitude(-180.0001))
        assertFalse(CityInputValidator.isValidLongitude(180.0001))
        assertFalse(CityInputValidator.isValidLongitude(null))

        assertTrue(CityInputValidator.isZeroPoint(0.0, 0.0))
        assertFalse(CityInputValidator.isZeroPoint(0.0, 77.2))
        assertFalse(CityInputValidator.isZeroPoint(28.6, 0.0))
    }

    @Test
    fun suggestTimeZoneAcrossIndiaAndBorderNeighbors() {
        val indianPoints = listOf(
            28.6139 to 77.2090, // Delhi
            19.0760 to 72.8777, // Mumbai
            31.6340 to 74.8723, // Amritsar (near Pakistan border)
            23.8361 to 91.2794, // Agartala (near Bangladesh border)
            34.1526 to 77.5771, // Leh (Ladakh)
            27.5860 to 91.8594, // Tawang (Arunachal)
            28.2833 to 97.0167, // Kibithoo (easternmost)
            23.8270 to 68.7740, // Lakhpat (westernmost)
            11.6234 to 92.7265, // Port Blair (Andaman)
            10.5669 to 72.6420, // Kavaratti (Lakshadweep)
            8.0883 to 77.5385   // Kanyakumari
        )
        for ((lat, lng) in indianPoints) {
            val near = places.nearest(lat, lng)
            assertEquals("Expected IST for ($lat, $lng)", IndiaPlaces.TIME_ZONE, CityInputValidator.suggestTimeZone(lat, lng, near))
        }

        val borderNeighbors = listOf(
            Triple(31.5204, 74.3587, "Asia/Karachi"), // Lahore
            Triple(24.8607, 67.0011, "Asia/Karachi"), // Karachi
            Triple(23.8103, 90.4125, "Asia/Dhaka"), // Dhaka
            Triple(27.7172, 85.3240, "Asia/Kathmandu"), // Kathmandu
            Triple(27.4728, 89.6393, "Asia/Thimphu"), // Thimphu
            Triple(6.9271, 79.8612, "Asia/Colombo") // Colombo
        )
        for ((lat, lng, expectedTz) in borderNeighbors) {
            val near = places.nearest(lat, lng)
            assertEquals("Expected $expectedTz for ($lat, $lng)", expectedTz, CityInputValidator.suggestTimeZone(lat, lng, near))
        }
    }

    @Test
    fun suggestTimeZoneForWorldCitiesAndOpenOcean() {
        val worldCities = listOf(
            Triple(51.5074, -0.1278, "Europe/London"),
            Triple(48.8566, 2.3522, "Europe/Paris"),
            Triple(52.5200, 13.4050, "Europe/Berlin"),
            Triple(25.2854, 51.5310, "Asia/Qatar"),
            Triple(24.7136, 46.6753, "Asia/Riyadh"),
            Triple(30.0444, 31.2357, "Africa/Cairo"),
            Triple(-26.2041, 28.0473, "Africa/Johannesburg"),
            Triple(34.0522, -118.2437, "America/Los_Angeles"),
            Triple(40.7128, -74.0060, "America/New_York"),
            Triple(21.3069, -157.8583, "Pacific/Honolulu"),
            Triple(-23.5505, -46.6333, "America/Sao_Paulo"),
            Triple(-6.2088, 106.8456, "Asia/Jakarta"),
            Triple(37.5665, 126.9780, "Asia/Seoul"),
            Triple(35.6762, 139.6503, "Asia/Tokyo"),
            Triple(-33.8688, 151.2093, "Australia/Sydney")
        )
        for ((lat, lng, expectedTz) in worldCities) {
            assertEquals(
                "Expected $expectedTz for ($lat, $lng)",
                expectedTz,
                CityInputValidator.suggestTimeZone(lat, lng, null)
            )
        }
        // Open Pacific Ocean (> 1500 km from any anchor) should not guess a zone.
        assertNull(CityInputValidator.suggestTimeZone(0.0, -160.0, null))
    }

    @Test
    fun resolveTimeZoneIdNormalizesAndValidates() {
        val zones = TimeZone.getAvailableIDs().filter { it.contains('/') && !it.startsWith("Etc/") }
        assertEquals("Asia/Kolkata", CityInputValidator.resolveTimeZoneId("Asia/Kolkata", zones))
        assertEquals("Asia/Kolkata", CityInputValidator.resolveTimeZoneId(" asia/kolkata ", zones))
        assertEquals("Asia/Kolkata", CityInputValidator.resolveTimeZoneId("Asia/Calcutta", zones))
        assertEquals("Europe/Paris", CityInputValidator.resolveTimeZoneId("europe/paris", zones))
        assertNull(CityInputValidator.resolveTimeZoneId("", zones))
        assertNull(CityInputValidator.resolveTimeZoneId("Mars/Olympus", zones))
    }

    @Test
    fun warningsDetectMismatchesAndOutsideIndiaIst() {
        assertTrue(CityInputValidator.warnings(28.6139, 77.2090, "Asia/Kolkata").isEmpty())
        assertTrue(CityInputValidator.warnings(40.7128, -74.0060, "America/New_York").isEmpty())

        val nyWithIst = CityInputValidator.warnings(40.7128, -74.0060, "Asia/Kolkata")
        assertTrue(nyWithIst.any { it is CityInputValidator.Warning.TimeZoneMismatch })
        assertTrue(nyWithIst.any { it is CityInputValidator.Warning.OutsideIndiaWithIst })

        val sriLankaWithIst = CityInputValidator.warnings(4.0, 79.8, "Asia/Kolkata")
        assertFalse(sriLankaWithIst.any { it is CityInputValidator.Warning.TimeZoneMismatch })
        assertTrue(sriLankaWithIst.any { it is CityInputValidator.Warning.OutsideIndiaWithIst })
    }

    @Test
    fun dmsConversionAndOffsetFormatting() {
        val suratLat = CityInputValidator.toDms(21.225556, isLatitude = true)
        assertEquals(21, suratLat.degrees)
        assertEquals(13, suratLat.minutes)
        assertEquals(32, suratLat.seconds)
        assertEquals('N', suratLat.hemisphere)
        assertEquals(21.225556, suratLat.toDecimal(), 1e-3)

        val sydneyLat = CityInputValidator.toDms(-33.8688, isLatitude = true)
        assertEquals('S', sydneyLat.hemisphere)
        assertEquals(-33.8688, sydneyLat.toDecimal(), 1e-3)

        val nyLng = CityInputValidator.toDms(-74.0060, isLatitude = false)
        assertEquals(74, nyLng.degrees)
        assertEquals('W', nyLng.hemisphere)
        assertEquals(-74.0060, nyLng.toDecimal(), 1e-3)

        val clampedPole = CityInputValidator.toDms(89.99999, isLatitude = true)
        assertEquals(90, clampedPole.degrees)
        assertEquals(0, clampedPole.minutes)
        assertEquals(0, clampedPole.seconds)

        assertEquals("5.5", CityInputValidator.formatUtcOffsetHours("Asia/Kolkata"))
        assertEquals("5.75", CityInputValidator.formatUtcOffsetHours("Asia/Kathmandu"))
        assertEquals("0", CityInputValidator.formatUtcOffsetHours("UTC"))
    }
}
