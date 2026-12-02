package com.example.choghadiya.tracking

import org.junit.Assert.assertEquals
import org.junit.Test

class TcfConsentTest {

    @Test
    fun allPurposesGranted() {
        assertEquals(
            TcfConsent(gdprApplies = true, storage = true, personalisedAds = true, measurement = true),
            TcfConsent.fromPurposeString("1111111111")
        )
    }

    @Test
    fun rejectAllDeniesEverything() {
        assertEquals(
            TcfConsent(gdprApplies = true, storage = false, personalisedAds = false, measurement = false),
            TcfConsent.fromPurposeString("0000000000")
        )
    }

    @Test
    fun storageOnlyWithoutPersonalisation() {
        // Purpose 1 (storage) and 7 (measurement) granted, 3 + 4 (personalised ads) refused.
        assertEquals(
            TcfConsent(gdprApplies = true, storage = true, personalisedAds = false, measurement = true),
            TcfConsent.fromPurposeString("1100001000")
        )
    }

    @Test
    fun personalisationNeedsBothPurpose3And4() {
        assertEquals(false, TcfConsent.fromPurposeString("1110001").personalisedAds)
        assertEquals(true, TcfConsent.fromPurposeString("1111001").personalisedAds)
    }

    @Test
    fun emptyStringMeansNoConsent() {
        assertEquals(
            TcfConsent(gdprApplies = true, storage = false, personalisedAds = false, measurement = false),
            TcfConsent.fromPurposeString("")
        )
    }
}
