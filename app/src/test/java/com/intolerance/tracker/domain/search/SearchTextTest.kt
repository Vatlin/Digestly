package com.intolerance.tracker.domain.search

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchTextTest {

    @Test
    fun ligatureCanBeTypedAsTwoLetters() {
        assertTrue(matchesSearch("oeuf", "Œuf", ""))
        assertTrue(matchesSearch("œuf", "Œuf", ""))
    }

    @Test
    fun accentsAreOptional() {
        assertTrue(matchesSearch("cafe", "Café", ""))
        assertTrue(matchesSearch("PATES", "Pâtes", ""))
        assertTrue(matchesSearch("café", "Cafe", ""))
    }

    @Test
    fun synonymsMatch() {
        assertTrue(matchesSearch("mais", "Polenta", "farine de maïs"))
    }

    @Test
    fun blankQueryMatchesEverything() {
        assertTrue(matchesSearch("  ", "Œuf", ""))
    }

    @Test
    fun unrelatedTextDoesNotMatch() {
        assertFalse(matchesSearch("riz", "Œuf", "egg"))
    }
}
