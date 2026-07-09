package com.intolerance.tracker.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class GasSeverityTest {

    @Test
    fun migrateFromLegacy10_mapsLowValuesToMinimum() {
        assertEquals(1, GasSeverity.migrateFromLegacy10(1))
        assertEquals(1, GasSeverity.migrateFromLegacy10(3))
    }

    @Test
    fun migrateFromLegacy10_mapsMidValuesToAverage() {
        assertEquals(2, GasSeverity.migrateFromLegacy10(4))
        assertEquals(2, GasSeverity.migrateFromLegacy10(5))
        assertEquals(2, GasSeverity.migrateFromLegacy10(7))
    }

    @Test
    fun migrateFromLegacy10_mapsHighValuesToExcessive() {
        assertEquals(3, GasSeverity.migrateFromLegacy10(8))
        assertEquals(3, GasSeverity.migrateFromLegacy10(10))
    }

    @Test
    fun label_returnsExpectedNames() {
        assertEquals("Minimum", GasSeverity.label(1))
        assertEquals("Average", GasSeverity.label(2))
        assertEquals("Excessive", GasSeverity.label(3))
    }

    @Test
    fun thresholdLabel_includesSeverityName() {
        assertEquals("At or above Average", GasSeverity.thresholdLabel(2))
    }
}
