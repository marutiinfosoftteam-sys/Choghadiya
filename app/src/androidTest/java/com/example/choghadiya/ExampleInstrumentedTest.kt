package com.example.choghadiya

import android.Manifest
import android.content.res.Configuration
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.choghadiya.calculator.ChoghadiyaCalculator
import com.example.choghadiya.data.CityDatabase
import com.example.choghadiya.data.CityInputValidator
import com.example.choghadiya.data.IndiaPlaces
import com.example.choghadiya.data.UserPreferencesRepository
import com.example.choghadiya.model.ChoghadiyaDate
import com.example.choghadiya.util.LocaleHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Locale

@RunWith(AndroidJUnit4::class)
class ExampleInstrumentedTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun useAppContext() {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        assertEquals("com.marutiinfosoft.choghadiya", appContext.packageName)
    }

    @Test
    fun indiaPlacesLoadsFromAssetsAndComputesChoghadiyaOnDevice() {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        val places = IndiaPlaces.load(appContext)
        assertTrue(places.size > 500_000)

        val rampur = places.search("Rampur Bareilly")
        assertTrue(rampur.places.isNotEmpty())
        val first = rampur.places.first().toCityLocation()
        assertEquals(IndiaPlaces.TIME_ZONE, first.timeZoneId)

        val bombay = places.search("Bombay Maharashtra")
        assertTrue(bombay.places.any { it.name == "Mumbai" && it.state == "Maharashtra" })

        val nearDelhi = places.nearest(CityDatabase.DEFAULT_CITY.latitude, CityDatabase.DEFAULT_CITY.longitude)
        assertNotNull(nearDelhi)
        assertEquals(
            IndiaPlaces.TIME_ZONE,
            CityInputValidator.suggestTimeZone(CityDatabase.DEFAULT_CITY.latitude, CityDatabase.DEFAULT_CITY.longitude, nearDelhi)
        )

        val data = ChoghadiyaCalculator.calculateDayChoghadiya(ChoghadiyaDate(2026, 11, 30), first, 0L)
        assertFalse(data.isPolar)
        assertEquals(8, data.dayPeriods.size)
        assertEquals(8, data.nightPeriods.size)
    }

    @Test
    fun allSupportedLocalesContainGeoNamesAttribution() {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        for (lang in LocaleHelper.SUPPORTED) {
            val config = Configuration(appContext.resources.configuration).apply {
                setLocale(Locale.forLanguageTag(lang.tag))
            }
            val localizedContext = appContext.createConfigurationContext(config)
            val dataBody = localizedContext.getString(R.string.about_data_body)
            assertTrue("Missing GeoNames credit in ${lang.tag}", dataBody.contains("GeoNames"))
            assertTrue("Missing CC BY 4.0 reference in ${lang.tag}", dataBody.contains("4.0"))
            assertTrue("Missing tagline in ${lang.tag}", localizedContext.getString(R.string.app_tagline).isNotBlank())
            assertTrue("Missing onboarding CTA in ${lang.tag}", localizedContext.getString(R.string.onb_get_started).isNotBlank())
            assertTrue("Missing onboarding lang title in ${lang.tag}", localizedContext.getString(R.string.onb_lang_title).isNotBlank())
            assertTrue("Missing onboarding city title in ${lang.tag}", localizedContext.getString(R.string.onb_city_title).isNotBlank())
            assertTrue("Missing onboarding denied note in ${lang.tag}", localizedContext.getString(R.string.onb_city_denied_note).isNotBlank())
        }
    }

    @Test
    fun onboardingPreferencesPersistCompletionAndMumbaiFallback() {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        val repo = UserPreferencesRepository(appContext)
        val prevDone = repo.onboardingCompleted
        val prevCity = repo.selectedCity
        try {
            repo.onboardingCompleted = false
            assertFalse(repo.onboardingCompleted)
            repo.selectedCity = CityDatabase.MUMBAI
            repo.onboardingCompleted = true
            assertTrue(repo.onboardingCompleted)
            assertEquals("Mumbai, India", repo.selectedCity.name)
            assertEquals(19.0760, repo.selectedCity.latitude, 1e-4)
            assertEquals(72.8777, repo.selectedCity.longitude, 1e-4)
        } finally {
            repo.onboardingCompleted = prevDone
            repo.selectedCity = prevCity
        }
    }

    @Test
    fun endToEndSettingsLanguagePopupsManualSearchAndGpsFlow() {
        val inst = InstrumentationRegistry.getInstrumentation()
        val pkg = inst.targetContext.packageName
        inst.uiAutomation.grantRuntimePermission(pkg, Manifest.permission.ACCESS_FINE_LOCATION)
        inst.uiAutomation.grantRuntimePermission(pkg, Manifest.permission.ACCESS_COARSE_LOCATION)

        // Complete 3-screen onboarding if shown on first launch
        if (composeRule.onAllNodesWithText("1 / 3").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNode(hasText("Get Started") or hasText("શરૂ કરો")).performClick()
            composeRule.onNodeWithText("2 / 3").assertIsDisplayed()
            composeRule.onNodeWithText("English").performClick()
            composeRule.onNodeWithText("Choose Your Language").assertIsDisplayed()
            composeRule.onNodeWithText("Continue").performClick()
            composeRule.onNodeWithText("3 / 3").assertIsDisplayed()
            composeRule.waitUntil(10_000) {
                composeRule.onAllNodes(hasText("Start Using Choghadiya") and isEnabled())
                    .fetchSemanticsNodes().isNotEmpty()
            }
            composeRule.onNodeWithText("Start Using Choghadiya").assertIsEnabled().performClick()
        }

        // Open Settings via overflow menu (ModalNavigationDrawer also holds an off-screen "Settings" item)
        composeRule.onNodeWithContentDescription("More options").performClick()
        composeRule.onAllNodesWithText("Settings").onLast().performClick()

        // Language switch: English -> Hindi -> English (instant in-place recomposition, no Activity recreation crash)
        composeRule.onNodeWithText("Choghadiya Language").performClick()
        composeRule.onNodeWithText("हिन्दी").performClick()
        composeRule.onNodeWithText("भाषा").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("वापस").performClick()
        composeRule.onNodeWithText("भाषा").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("English").performClick()
        composeRule.onNodeWithContentDescription("Back").performClick()
        composeRule.onNodeWithText("Choghadiya Language").assertIsDisplayed()

        // Theme switch: Classic -> Dark -> Classic
        composeRule.onNodeWithText("Theme").performClick()
        composeRule.onNodeWithText("Dark").performClick()
        composeRule.onNodeWithText("Theme").performClick()
        composeRule.onNodeWithText("Classic").performClick()

        // City Search -> Choose From -> Manually -> Search screen
        composeRule.onNodeWithText("City Search").performClick()
        composeRule.onNodeWithText("Choose From").assertIsDisplayed()
        composeRule.onNodeWithText("Manually (recommended)").performClick()
        composeRule.onNodeWithText("Search city…").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Back").performClick()

        // City Search -> Choose From -> GPS -> GPS Location screen -> SAVE
        composeRule.onNodeWithText("City Search").performClick()
        composeRule.onNodeWithText("GPS").performClick()
        composeRule.onNodeWithText("GPS Location").assertIsDisplayed()
        composeRule.onNodeWithText("Olson Timezone").assertIsDisplayed()
        composeRule.onNodeWithText("SAVE").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("Day Choghadiya").assertIsDisplayed()

        // Reopen Settings -> Add New City dialog
        composeRule.onNodeWithContentDescription("More options").performClick()
        composeRule.onAllNodesWithText("Settings").onLast().performClick()
        composeRule.onNodeWithText("Add New City").performClick()
        composeRule.onNodeWithText("Add City").assertIsDisplayed()
        composeRule.onNodeWithText("Cancel").performClick()
        assertTrue(composeRule.onAllNodesWithText("Add City").fetchSemanticsNodes().isEmpty())

        // Verify Activity state saving / recreation never crashes (rememberSaveable + SavedStateHandle)
        composeRule.activityRule.scenario.recreate()
        composeRule.onNodeWithText("Choghadiya Language").assertIsDisplayed()
    }

    @Test
    fun localeHelperWrapAndLocalizedContextWorkAcrossSupportedTags() {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        val wrappedDefault = LocaleHelper.wrap(appContext)
        assertNotNull(wrappedDefault)
        val localizedHi = LocaleHelper.localizedContext(appContext, "hi")
        assertEquals("चौघड़िया", localizedHi.getString(R.string.app_name))
        val localizedEmpty = LocaleHelper.localizedContext(appContext, "")
        assertNotNull(localizedEmpty.getString(R.string.app_name))
    }
}
