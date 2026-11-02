package com.intolerance.tracker.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

class DatePatternsTest {

    private val day = LocalDate.of(2026, 10, 12)

    private fun format(pattern: String, locale: Locale): String =
        DateTimeFormatter.ofPattern(pattern, locale).format(day)

    @Test
    fun french_putsTheDayBeforeTheMonth() {
        val text = format(DatePatterns.monthDay(Locale.FRENCH), Locale.FRENCH)
        assertTrue("Expected day before month, got '$text'", text.startsWith("12"))
        assertTrue("Year should be dropped, got '$text'", !text.contains("2026"))
    }

    @Test
    fun english_putsTheMonthBeforeTheDay() {
        val text = format(DatePatterns.monthDay(Locale.US), Locale.US)
        assertEquals("Oct 12", text)
    }

    @Test
    fun mediumDate_keepsTheYearInTheLocaleOrder() {
        val fr = format(DatePatterns.mediumDate(Locale.FRENCH), Locale.FRENCH)
        val en = format(DatePatterns.mediumDate(Locale.US), Locale.US)
        assertTrue("French: '$fr'", fr.startsWith("12") && fr.endsWith("2026"))
        assertTrue("English: '$en'", en.startsWith("Oct") && en.endsWith("2026"))
    }

    @Test
    fun weekdayPatterns_includeTheDayName() {
        val fr = format(DatePatterns.weekdayMonthDay(Locale.FRENCH), Locale.FRENCH)
        val frFull = format(DatePatterns.fullWeekdayMonthDay(Locale.FRENCH), Locale.FRENCH)
        assertTrue("French short: '$fr'", fr.startsWith("lun"))
        assertTrue("French full: '$frFull'", frFull.startsWith("lundi"))
    }
}
