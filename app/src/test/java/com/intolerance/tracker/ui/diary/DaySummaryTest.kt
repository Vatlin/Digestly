package com.intolerance.tracker.ui.diary

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DaySummaryTest {
    private fun meal(id: Long) = TimelineItem(id = id, timestamp = id, isMeal = true)

    private fun outcome(id: Long, gas: Int? = null, bristol: Int? = null) = TimelineItem(
        id = id,
        timestamp = id,
        isMeal = false,
        outcomeGasLevel = gas,
        outcomeBristolType = bristol
    )

    @Test
    fun emptyDayIsEmpty() {
        val summary = daySummary(emptyList())
        assertTrue(summary.isEmpty)
        assertNull(summary.maxGasLevel)
        assertNull(summary.minBristolType)
    }

    @Test
    fun countsMealsAndIgnoresOutcomesForMealCount() {
        val summary = daySummary(listOf(meal(1), meal(2), outcome(3, gas = 1)))
        assertEquals(2, summary.mealCount)
    }

    @Test
    fun takesHighestGasLevel() {
        val summary = daySummary(listOf(outcome(1, gas = 1), outcome(2, gas = 3), outcome(3, gas = 2)))
        assertEquals(3, summary.maxGasLevel)
    }

    @Test
    fun reportsBristolRange() {
        val summary = daySummary(listOf(outcome(1, bristol = 6), outcome(2, bristol = 3), outcome(3, gas = 2)))
        assertEquals(3, summary.minBristolType)
        assertEquals(6, summary.maxBristolType)
    }

    @Test
    fun singleBristolReadingHasEqualBounds() {
        val summary = daySummary(listOf(outcome(1, bristol = 4)))
        assertEquals(4, summary.minBristolType)
        assertEquals(4, summary.maxBristolType)
    }
}
