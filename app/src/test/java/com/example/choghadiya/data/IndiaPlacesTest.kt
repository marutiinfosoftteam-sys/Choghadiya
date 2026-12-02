package com.example.choghadiya.data

import com.example.choghadiya.calculator.ChoghadiyaCalculator
import com.example.choghadiya.model.ChoghadiyaDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class IndiaPlacesTest {

    companion object {
        private val places: IndiaPlaces by lazy {
            val candidates = listOf(
                File("src/main/assets/${IndiaPlaces.ASSET_NAME}"),
                File("app/src/main/assets/${IndiaPlaces.ASSET_NAME}")
            )
            val file = candidates.firstOrNull { it.isFile }
                ?: error("Could not locate ${IndiaPlaces.ASSET_NAME} from ${File(".").absolutePath}")
            IndiaPlaces.parse(file.readBytes())
        }
    }

    @Test
    fun databaseMetadataAndAllIndianStatesPresent() {
        assertTrue("Expected >500k places, got ${places.size}", places.size > 500_000)
        assertTrue("Expected >700 districts, got ${places.districts.size}", places.districts.size > 700)

        val expectedStatesAndUTs = listOf(
            "Andaman and Nicobar", "Andhra Pradesh", "Arunachal Pradesh", "Assam", "Bihar",
            "Chandigarh", "Chhattisgarh", "Dadra and Nagar Haveli and Daman and Diu", "Delhi",
            "Goa", "Gujarat", "Haryana", "Himachal Pradesh", "Jammu and Kashmir", "Jharkhand",
            "Karnataka", "Kerala", "Ladakh", "Lakshadweep", "Madhya Pradesh", "Maharashtra",
            "Manipur", "Meghalaya", "Mizoram", "Nagaland", "Odisha", "Puducherry", "Punjab",
            "Rajasthan", "Sikkim", "Tamil Nadu", "Telangana", "Tripura", "Uttar Pradesh",
            "Uttarakhand", "West Bengal"
        )
        val stateSet = places.states.toSet()
        for (state in expectedStatesAndUTs) {
            assertTrue("Missing state/UT: $state", state in stateSet)
        }
    }

    @Test
    fun everyRecordParsesWithValidCoordinatesAndTimezone() {
        for (i in 0 until places.size) {
            val p = places.place(i)
            assertTrue("Blank name at index $i", p.name.isNotBlank())
            assertTrue("Latitude out of India range for ${p.name}: ${p.latitude}", p.latitude in 6.0..37.6)
            assertTrue("Longitude out of India range for ${p.name}: ${p.longitude}", p.longitude in 68.0..97.6)
            assertTrue("Rank out of byte range at index $i: ${p.rank}", p.rank in 0..255)
            val city = p.toCityLocation()
            assertEquals(IndiaPlaces.TIME_ZONE, city.timeZoneId)
            assertEquals(p.displayName, city.name)
        }
    }

    @Test
    fun choghadiyaCalculatesForPlacesInEveryIndianStateAndUT() {
        val topByState = HashMap<String, IndiaPlaces.Place>()
        for (i in 0 until places.size) {
            val p = places.place(i)
            if (p.state.isBlank()) continue
            val current = topByState[p.state]
            if (current == null || p.rank > current.rank) {
                topByState[p.state] = p
            }
        }
        assertEquals(36, topByState.size)
        val date = ChoghadiyaDate(2026, 11, 30)
        for ((state, place) in topByState) {
            val data = ChoghadiyaCalculator.calculateDayChoghadiya(date, place.toCityLocation(), 0L)
            assertFalse("Unexpected polar flag for $state (${place.name})", data.isPolar)
            assertEquals("Expected 8 day slots for $state", 8, data.dayPeriods.size)
            assertEquals("Expected 8 night slots for $state", 8, data.nightPeriods.size)
            assertTrue(data.sunriseEpochMillis < data.sunsetEpochMillis)
            assertTrue(data.sunsetEpochMillis < data.nextSunriseEpochMillis)
        }
    }

    @Test
    fun searchMajorCitiesTownsAndVillages() {
        val queries = listOf(
            "Mumbai" to "Maharashtra",
            "Prayagraj" to "Uttar Pradesh",
            "Ayodhya" to "Uttar Pradesh",
            "Dwarka" to "Gujarat",
            "Shirdi" to "Maharashtra",
            "Ujjain" to "Madhya Pradesh",
            "Puri" to "Odisha",
            "Haridwar" to "Uttarakhand",
            "Leh" to "Ladakh",
            "Kargil" to "Ladakh",
            "Port Blair" to "Andaman and Nicobar",
            "Kavaratti" to "Lakshadweep",
            "Kibithu" to "Arunachal Pradesh",
            "Lakhpat" to "Gujarat"
        )
        for ((query, expectedState) in queries) {
            val res = places.search(query)
            assertTrue("Expected hits for $query", res.places.isNotEmpty())
            assertTrue(
                "Expected $query in $expectedState, got ${res.places.take(5).map { it.displayName }}",
                res.places.any { it.name.equals(query, ignoreCase = true) && it.state == expectedState }
            )
        }
    }

    @Test
    fun searchWithStateAndDistrictQualifiers() {
        val bareilly = places.search("Rampur Bareilly")
        assertTrue(bareilly.places.isNotEmpty())
        assertTrue(bareilly.places.all { it.name.startsWith("Rampur", ignoreCase = true) && it.district.startsWith("Bareilly", ignoreCase = true) })

        val rampurUp = places.search("Rampur, Uttar Pradesh")
        assertTrue(rampurUp.places.isNotEmpty())
        assertTrue(rampurUp.places.all { it.state == "Uttar Pradesh" })

        val suratGujarat = places.search("Surat Gujarat")
        assertTrue(suratGujarat.places.isNotEmpty())
        assertEquals("Surat", suratGujarat.places.first().name)
        assertEquals("Gujarat", suratGujarat.places.first().state)
    }

    @Test
    fun searchAlternateNamesAndQualifiedAliases() {
        val aliasExpectations = listOf(
            "Bombay" to "Mumbai",
            "Calcutta" to "Kolkata",
            "Panaji" to "Panjim",
            "Bangalore" to "Bengaluru",
            "Baroda" to "Vadodara",
            "Trivandrum" to "Thiruvananthapuram",
            "Cochin" to "Kochi",
            "Benares" to "Varanasi",
            "Poona" to "Pune",
            "Gauhati" to "Guwahati",
            "Kanyakumari" to "Kanniyakumari",
            "Tawang" to "Tawang Town",
            "Bombay Maharashtra" to "Mumbai",
            "Baroda Gujarat" to "Vadodara",
            "Calcutta West Bengal" to "Kolkata"
        )
        for ((query, expectedName) in aliasExpectations) {
            val res = places.search(query)
            assertTrue("Expected $expectedName for alias '$query', got ${res.places.take(5).map { it.displayName }}",
                res.places.any { it.name == expectedName })
        }
    }

    @Test
    fun searchIndicAndArabicScriptAliases() {
        val agra = places.search("آگرہ")
        assertTrue(agra.places.any { it.name == "Agra" && it.state == "Uttar Pradesh" })

        val ashta = places.search("آشٹا")
        assertTrue(ashta.places.any { it.name == "Ashta" })
    }

    @Test
    fun searchStateAndDistrictNames() {
        val sikkim = places.search("Sikkim")
        assertTrue(sikkim.places.isNotEmpty())
        assertTrue(sikkim.places.all { it.state == "Sikkim" })
        assertTrue(sikkim.places.any { it.name == "Gangtok" })

        val lakshadweep = places.search("Lakshadweep")
        assertEquals(10, lakshadweep.totalMatches)
        assertTrue(lakshadweep.places.any { it.name == "Kavaratti" })

        val goa = places.search("Goa")
        assertTrue(goa.places.any { it.state == "Goa" && it.name == "Panjim" })
    }

    @Test
    fun searchEdgeCasesAndNormalization() {
        assertEquals(0, places.search("").totalMatches)
        assertEquals(0, places.search("   ---   ").totalMatches)
        assertEquals(0, places.search("zzzzzznonexistentplace").totalMatches)

        // Single-letter common prefix returns exact limit without error and ranks important cities first.
        val singleLetter = places.search("m", limit = 20)
        assertEquals(20, singleLetter.places.size)
        assertTrue(singleLetter.totalMatches > 10_000)

        assertEquals("new delhi", IndiaPlaces.normalize("  New-Delhi!! "))
        assertEquals("mumbai", IndiaPlaces.normalize("MUMBAI"))
        assertEquals("آگرہ", IndiaPlaces.normalize("آگرہ"))
        assertEquals("rampur uttar pradesh", IndiaPlaces.normalize("Rampur, Uttar Pradesh"))
    }

    @Test
    fun nearestLookupAcrossIndiaCorners() {
        val corners = listOf(
            Triple(34.1526, 77.5771, "Ladakh"),
            Triple(8.0883, 77.5385, "Tamil Nadu"),
            Triple(23.8270, 68.7740, "Gujarat"),
            Triple(28.2833, 97.0167, "Arunachal Pradesh"),
            Triple(11.6234, 92.7265, "Andaman and Nicobar"),
            Triple(10.5669, 72.6420, "Lakshadweep"),
            Triple(21.1458, 79.0882, "Maharashtra")
        )
        for ((lat, lng, expectedState) in corners) {
            val res = places.nearest(lat, lng)
            assertNotNull(res)
            val (place, km) = res!!
            assertTrue(
                "Expected nearest to ($lat, $lng) in $expectedState within 5 km, was ${place.displayName} ($km km)",
                km < 5.0 && place.state == expectedState
            )
        }
    }

    @Test
    fun distanceKmSanity() {
        assertEquals(0.0, IndiaPlaces.distanceKm(28.6139, 77.2090, 28.6139, 77.2090), 1e-6)
        val delhiToMumbai = IndiaPlaces.distanceKm(28.6139, 77.2090, 19.0760, 72.8777)
        assertTrue(delhiToMumbai in 1130.0..1170.0)
    }
}
