package com.intolerance.tracker.domain.analysis

import org.junit.Assert.assertEquals
import org.junit.Test

class OnsetHistogramBinnerTest {

    @Test
    fun binIndex_oneHourBuckets_beforeTwelve() {
        assertEquals(5, OnsetHistogramBinner.binIndex(5.0))
        assertEquals(11, OnsetHistogramBinner.binIndex(11.9))
    }

    @Test
    fun binIndex_twoHourBuckets_betweenTwelveAndTwentyFour() {
        assertEquals(12, OnsetHistogramBinner.binIndex(12.0))
        assertEquals(13, OnsetHistogramBinner.binIndex(14.0))
    }

    @Test
    fun binIndex_sixHourBuckets_afterTwentyFour() {
        assertEquals(18, OnsetHistogramBinner.binIndex(24.0))
        assertEquals(19, OnsetHistogramBinner.binIndex(30.0))
    }

    @Test
    fun binIndex_capsAtSeventyTwoHours() {
        assertEquals(25, OnsetHistogramBinner.binIndex(80.0))
    }

    @Test
    fun buildHistogram_aggregatesDelays() {
        val histogram = OnsetHistogramBinner.buildHistogram(listOf(5.0, 5.5, 14.0))
        assertEquals(2, histogram[5])
        assertEquals(1, histogram[13])
        assertEquals(OnsetHistogramBinner.BIN_COUNT, histogram.size)
    }

    @Test
    fun binLabels_hasTwentySixEntries() {
        assertEquals(26, OnsetHistogramBinner.binLabels().size)
    }
}
