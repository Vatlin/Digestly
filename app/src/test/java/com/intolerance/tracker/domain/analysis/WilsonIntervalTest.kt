package com.intolerance.tracker.domain.analysis

import org.junit.Assert.assertEquals
import org.junit.Test

class WilsonIntervalTest {

    @Test
    fun emptySample_isFullRange() {
        assertEquals(0.0 to 1.0, WilsonInterval.bounds(0, 0))
    }

    @Test
    fun oneOfOne_isWideNotCertain() {
        val (low, high) = WilsonInterval.bounds(1, 1)
        assertEquals(0.2065, low, 0.01)
        assertEquals(1.0, high, 0.01)
    }

    @Test
    fun fiveOfTen_isSymmetricAroundHalf() {
        val (low, high) = WilsonInterval.bounds(5, 10)
        assertEquals(0.2366, low, 0.01)
        assertEquals(0.7634, high, 0.01)
    }
}
