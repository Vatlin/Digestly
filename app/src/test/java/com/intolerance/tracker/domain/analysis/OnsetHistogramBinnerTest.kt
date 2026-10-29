package com.intolerance.tracker.domain.analysis

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OnsetHistogramBinnerTest {

    @Test
    fun binIndex_twoHourBuckets() {
        assertEquals(0, OnsetHistogramBinner.binIndex(1.9))
        assertEquals(2, OnsetHistogramBinner.binIndex(5.0))
        assertEquals(11, OnsetHistogramBinner.binIndex(23.9))
    }

    @Test
    fun binIndex_capsAtTwentyFourHoursPlus() {
        assertEquals(12, OnsetHistogramBinner.binIndex(24.0))
        assertEquals(12, OnsetHistogramBinner.binIndex(80.0))
    }

    @Test
    fun buildHistogram_aggregatesDelays() {
        val histogram = OnsetHistogramBinner.buildHistogram(listOf(5.0, 5.5, 14.0))
        assertEquals(2, histogram[2])
        assertEquals(1, histogram[7])
        assertEquals(OnsetHistogramBinner.BIN_COUNT, histogram.size)
    }

    @Test
    fun labels_matchBinCount() {
        assertEquals(13, OnsetHistogramBinner.binLabels().size)
        assertEquals("4–6h", OnsetHistogramBinner.binLabel(2))
        assertEquals("24h+", OnsetHistogramBinner.binLabel(12))
        assertEquals("24+", OnsetHistogramBinner.binStartLabel(12))
    }

    @Test
    fun windowRange_coversBinsOverlappingBand() {
        assertEquals(1..5, OnsetHistogramBinner.binRangeForWindow(3, 12))
    }

    @Test
    fun peakBin_isNullWhenEmpty() {
        assertNull(OnsetHistogramBinner.peakBinIndex(List(13) { 0 }))
        assertEquals(3, OnsetHistogramBinner.peakBinIndex(listOf(0, 1, 0, 4, 2)))
    }
}
