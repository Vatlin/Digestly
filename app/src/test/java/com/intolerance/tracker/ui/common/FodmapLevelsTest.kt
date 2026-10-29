package com.intolerance.tracker.ui.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FodmapLevelsTest {

    @Test
    fun worst_picksHighestSeverity() {
        assertEquals("HIGH", worstFodmapLevel(listOf("LOW", "HIGH", "MODERATE")))
        assertEquals("MODERATE", worstFodmapLevel(listOf("LOW", "MODERATE")))
        assertEquals("LOW", worstFodmapLevel(listOf("LOW", "LOW")))
    }

    @Test
    fun worst_ignoresUnratedValues() {
        assertEquals("LOW", worstFodmapLevel(listOf("", "LOW", "UNKNOWN")))
    }

    @Test
    fun worst_isNullWhenNothingIsRated() {
        assertNull(worstFodmapLevel(emptyList()))
        assertNull(worstFodmapLevel(listOf("", "UNKNOWN")))
    }
}
