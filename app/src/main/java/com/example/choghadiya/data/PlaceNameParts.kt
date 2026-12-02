package com.example.choghadiya.data

import com.example.choghadiya.model.CityLocation

/**
 * Splits a saved city name ("Sirsa, Haryana", "Surat, India", "London, UK") into the City /
 * State / Country fields of the GPS screen.
 *
 * Indian places are stored as "City, State" and built-in Indian cities as "City, India", so
 * for any city in India's time zone the country is always "India" and the text after the
 * comma is the state (unless it is "India" itself, then the state is found later from the
 * offline places database with [stateFor]). Elsewhere the text after the comma is the
 * country, as before.
 */
data class PlaceNameParts(val city: String, val state: String, val country: String) {

    val isIndia: Boolean get() = country == INDIA

    companion object {
        const val INDIA = "India"

        fun of(location: CityLocation): PlaceNameParts {
            val city = location.name.substringBefore(',').trim()
            val suffix = location.name.substringAfter(',', "").trim()
            val inIndia = location.timeZoneId.trim() in INDIA_TIME_ZONES || suffix.equals(INDIA, ignoreCase = true)
            return if (inIndia) {
                PlaceNameParts(city, state = if (suffix.equals(INDIA, ignoreCase = true)) "" else suffix, country = INDIA)
            } else {
                PlaceNameParts(city, state = "", country = suffix)
            }
        }

        /**
         * State for an Indian city from the offline places database: first a place with the same
         * name close to the coordinates (so "Chandigarh" gives Chandigarh, not a nearby Haryana
         * village), otherwise the nearest place. "" when nothing is close by.
         */
        fun stateFor(places: IndiaPlaces, cityName: String, latitude: Double, longitude: Double): String {
            val key = IndiaPlaces.normalize(cityName)
            if (key.isNotEmpty()) {
                places.search(cityName, limit = 60).places
                    .filter { IndiaPlaces.normalize(it.name) == key && it.state.isNotBlank() }
                    .map { it to IndiaPlaces.distanceKm(latitude, longitude, it.latitude, it.longitude) }
                    .filter { it.second <= NAME_MATCH_MAX_KM }
                    // Most important match first (the city itself), then the closest one.
                    .sortedWith(compareByDescending<Pair<IndiaPlaces.Place, Double>> { it.first.rank }.thenBy { it.second })
                    .firstOrNull()
                    ?.let { return it.first.state }
            }
            val (place, km) = places.nearest(latitude, longitude) ?: return ""
            return if (km <= CityInputValidator.INDIA_NEAREST_MAX_KM) place.state else ""
        }

        private const val NAME_MATCH_MAX_KM = 30.0

        private val INDIA_TIME_ZONES = setOf("Asia/Kolkata", "Asia/Calcutta")
    }
}
