package com.intolerance.tracker.ui.locale

import com.intolerance.tracker.data.preferences.AppLanguage
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class AppLanguageTest {
    @Test
    fun toLanguageTag_usesExplicitRegionTags() {
        assertEquals("en-US", AppLanguage.ENGLISH.toLanguageTag())
        assertEquals("fr-FR", AppLanguage.FRENCH.toLanguageTag())
    }

    @Test
    fun languageTag_resolvesToExpectedLocale() {
        val english = Locale.forLanguageTag(AppLanguage.ENGLISH.toLanguageTag())
        val french = Locale.forLanguageTag(AppLanguage.FRENCH.toLanguageTag())
        assertEquals("en", english.language)
        assertEquals("fr", french.language)
    }

    @Test
    fun parseOrNull_roundTripsAndRejectsUnknown() {
        AppLanguage.entries.forEach { assertEquals(it, AppLanguage.parseOrNull(it.name)) }
        assertEquals(null, AppLanguage.parseOrNull("KLINGON"))
        assertEquals(null, AppLanguage.parseOrNull(null))
    }
}
