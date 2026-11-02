package com.intolerance.tracker.domain.model

import java.time.chrono.IsoChronology
import java.time.format.DateTimeFormatterBuilder
import java.time.format.FormatStyle
import java.util.Locale

/**
 * Date patterns that follow the locale's own word order (for example "12 oct." in French and
 * "Oct 12" in English), instead of one hard-coded English layout. Pure JVM, so the analysis
 * domain can use it too.
 */
object DatePatterns {

    private val yearWithSeparators = Regex("[^A-Za-z']*y+[^A-Za-z']*")

    private fun localized(style: FormatStyle, locale: Locale): String =
        DateTimeFormatterBuilder.getLocalizedDateTimePattern(style, null, IsoChronology.INSTANCE, locale)

    private fun withoutYear(pattern: String): String =
        pattern.replace(yearWithSeparators, " ").trim()

    /** Day, abbreviated month and year, e.g. "Oct 12, 2026" / "12 oct. 2026". */
    fun mediumDate(locale: Locale): String = localized(FormatStyle.MEDIUM, locale)

    /** Day and abbreviated month, e.g. "Oct 12" / "12 oct.". */
    fun monthDay(locale: Locale): String = withoutYear(localized(FormatStyle.MEDIUM, locale))

    /** Abbreviated weekday, day and month, e.g. "Mon, Oct 12" / "lun. 12 oct.". */
    fun weekdayMonthDay(locale: Locale): String =
        withoutYear(localized(FormatStyle.FULL, locale)).replace("EEEE", "EEE").replace("MMMM", "MMM")

    /** Full weekday, day and abbreviated month, e.g. "Monday, Oct 12" / "lundi 12 oct.". */
    fun fullWeekdayMonthDay(locale: Locale): String =
        withoutYear(localized(FormatStyle.FULL, locale)).replace("MMMM", "MMM")
}
