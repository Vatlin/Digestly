package com.intolerance.tracker.domain.analysis

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AnalysisWindowDefaultsTest {

    @Test
    fun defaultGasBand_isThreeToTwelve() {
        val defaults = AnalysisWindowDefaults.defaultAnalysisSettings()
        assertEquals(3, defaults.gasBand.minHours)
        assertEquals(12, defaults.gasBand.maxHours)
    }

    @Test
    fun defaultBristolBands_areMonotonic() {
        val bands = AnalysisWindowDefaults.defaultBristolBands()
        for (type in 1 until 7) {
            assertTrue(bands[type].minHours >= bands[type + 1].minHours)
            assertTrue(bands[type].maxHours >= bands[type + 1].maxHours)
        }
    }

    @Test
    fun validateGasBand_ensuresMinLessThanMax() {
        val validated = AnalysisWindowDefaults.validateGasBand(TimeBand(10, 8))
        assertTrue(validated.minHours < validated.maxHours)
    }

    @Test
    fun validateTimeBand_topOfRangeMinDoesNotProduceZeroWidthBand() {
        val validated = AnalysisWindowDefaults.validateTimeBand(TimeBand(72, 72), 1..72, 4..72)
        assertEquals(71, validated.minHours)
        assertEquals(72, validated.maxHours)
    }

    @Test
    fun defaultAnalysisSettings_containsAllBristolTypes() {
        val snapshot = AnalysisWindowDefaults.defaultAnalysisSettings()
        assertEquals(7, snapshot.bristolBands.size - 1)
        assertEquals(40, snapshot.bristolBands[1].minHours)
        assertEquals(12, snapshot.bristolBands[7].maxHours)
    }
}
