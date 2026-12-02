package com.example.choghadiya.data

import com.example.choghadiya.model.CityLocation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OnboardingFlowTest {

    @Test
    fun mumbaiFallbackHasAccurateCoordinatesAndTimezone() {
        val mumbai: CityLocation = CityDatabase.MUMBAI
        assertEquals("Mumbai, India", mumbai.name)
        assertEquals(19.0760, mumbai.latitude, 1e-4)
        assertEquals(72.8777, mumbai.longitude, 1e-4)
        assertEquals("Asia/Kolkata", mumbai.timeZoneId)
        assertTrue(CityDatabase.CITIES.any { it.sameAs(mumbai) })
    }
}
