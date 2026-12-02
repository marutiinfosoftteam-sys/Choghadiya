package com.example.choghadiya.data

import com.example.choghadiya.model.CityLocation
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

class PlaceNamePartsTest {

    private fun parts(name: String, tz: String = "Asia/Kolkata") =
        PlaceNameParts.of(CityLocation(name, 0.0, 0.0, tz))

    @Test
    fun indianPlacesShowStateAndIndia() {
        assertEquals(PlaceNameParts("Sirsa", "Haryana", "India"), parts("Sirsa, Haryana"))
        assertEquals(PlaceNameParts("Bardoli", "Gujarat", "India"), parts("Bardoli, Gujarat"))
        assertEquals(PlaceNameParts("Rampur", "Uttar Pradesh", "India"), parts("Rampur, Uttar Pradesh"))
        assertEquals(PlaceNameParts("Leh", "Ladakh", "India"), parts("Leh, Ladakh"))
        assertEquals(
            PlaceNameParts("Silvassa", "Dadra and Nagar Haveli and Daman and Diu", "India"),
            parts("Silvassa, Dadra and Nagar Haveli and Daman and Diu")
        )
        assertEquals(PlaceNameParts("Shimla", "Himachal Pradesh", "India"), parts("Shimla, Himachal Pradesh", "Asia/Calcutta"))
    }

    @Test
    fun builtInIndianCitiesShowIndiaWithStateLeftForLookup() {
        assertEquals(PlaceNameParts("Surat", "", "India"), parts("Surat, India"))
        assertEquals(PlaceNameParts("New Delhi", "", "India"), parts("New Delhi, India"))
    }

    @Test
    fun otherCountriesAreUnchanged() {
        assertEquals(PlaceNameParts("London", "", "UK"), parts("London, UK", "Europe/London"))
        assertEquals(PlaceNameParts("New York", "", "USA"), parts("New York, USA", "America/New_York"))
        assertEquals(PlaceNameParts("Singapore", "", ""), parts("Singapore", "Asia/Singapore"))
        assertEquals(PlaceNameParts("Kathmandu", "", "Nepal"), parts("Kathmandu, Nepal", "Asia/Kathmandu"))
    }

    @Test
    fun nearestPlaceGivesTheRightStateForBuiltInIndianCities() {
        val bytes = sequenceOf("src/main/assets/india_places.bin", "app/src/main/assets/india_places.bin")
            .map(::File).first { it.isFile }.readBytes()
        val places = IndiaPlaces.parse(bytes)
        val expected = mapOf(
            "Surat, India" to "Gujarat",
            "Mumbai, India" to "Maharashtra",
            "Ahmedabad, India" to "Gujarat",
            "Bengaluru, India" to "Karnataka",
            "Kolkata, India" to "West Bengal",
            "Chennai, India" to "Tamil Nadu",
            "Hyderabad, India" to "Telangana",
            "Jaipur, India" to "Rajasthan",
            "Lucknow, India" to "Uttar Pradesh",
            "Patna, India" to "Bihar",
            "Bhopal, India" to "Madhya Pradesh",
            "Amritsar, India" to "Punjab",
            "Guwahati, India" to "Assam",
            "Bhubaneswar, India" to "Odisha",
            "Kochi, India" to "Kerala",
            "Dehradun, India" to "Uttarakhand",
            "Shimla, India" to "Himachal Pradesh",
            "Srinagar, India" to "Jammu and Kashmir",
            "Ranchi, India" to "Jharkhand",
            "Raipur, India" to "Chhattisgarh",
            "Gurugram, India" to "Haryana",
            "Chandigarh, India" to "Chandigarh",
            "New Delhi, India" to "Delhi"
        )
        for ((name, state) in expected) {
            val city = CityDatabase.CITIES.first { it.name == name }
            assertEquals(name, state, PlaceNameParts.stateFor(places, name.substringBefore(','), city.latitude, city.longitude))
        }
        // Far away from India: no state.
        assertEquals("", PlaceNameParts.stateFor(places, "London", 51.5074, -0.1278))
    }
}
