package com.example.choghadiya.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LanguageDefaultTest {

    @Test
    fun newUserGetsEnglish() {
        assertEquals("en", LocaleHelper.initialTag(hasSavedChoice = false, systemAppLocales = ""))
    }

    @Test
    fun savedChoiceIsAlwaysKept() {
        // Includes users who chose "Device language" (saved as an empty tag).
        assertNull(LocaleHelper.initialTag(hasSavedChoice = true, systemAppLocales = ""))
        assertNull(LocaleHelper.initialTag(hasSavedChoice = true, systemAppLocales = "hi"))
    }

    @Test
    fun choiceMadeInAndroidAppLanguageSettingsIsKept() {
        assertNull(LocaleHelper.initialTag(hasSavedChoice = false, systemAppLocales = "ta"))
    }

    @Test
    fun allSupportedLanguagesArePresent() {
        val tags = LocaleHelper.SUPPORTED.map { it.tag }
        val required = listOf("gu", "hi", "en", "mr", "bn", "pa", "ta", "te", "kn", "ml", "or", "as", "ur", "sa")
        assertTrue(tags.containsAll(required))
        assertEquals(23, tags.size)
        assertEquals(23, tags.toSet().size)
        assertTrue(LocaleHelper.DEFAULT_TAG in tags)
    }
}
