package com.intolerance.tracker.ui.navigation

import com.intolerance.tracker.domain.analysis.OutcomeAnalysisType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.fail
import org.junit.Test

class DeepLinkParserTest {

    @Test
    fun parse_whenNavRouteNull_returnsNull() {
        val deepLink = DeepLink.parse(navRoute = null, challengeId = -1L)
        assertNull(deepLink)
    }

    @Test
    fun parse_whenFodmapHubRoute_returnsFodmapHub() {
        val deepLink = DeepLink.parse(navRoute = Routes.FODMAP, challengeId = -1L)
        assertEquals(DeepLink.FodmapHub, deepLink)
    }

    @Test
    fun parse_whenFodmapStep1Route_returnsFodmapStep1() {
        val deepLink = DeepLink.parse(navRoute = Routes.FODMAP_STEP1, challengeId = -1L)
        assertEquals(DeepLink.FodmapStep1, deepLink)
    }

    @Test
    fun parse_whenFodmapStep2RouteAndValidChallengeId_returnsStep2() {
        val deepLink = DeepLink.parse(navRoute = Routes.FODMAP_STEP2, challengeId = 123L)
        val challengeId = when (deepLink) {
            is DeepLink.FodmapStep2 -> deepLink.challengeId
            else -> fail("Expected DeepLink.FodmapStep2")
        }
        assertEquals(123L, challengeId)
    }

    @Test
    fun parse_whenFodmapStep2RouteAndInvalidChallengeId_returnsNull() {
        assertNull(DeepLink.parse(navRoute = Routes.FODMAP_STEP2, challengeId = -1L))
        assertNull(DeepLink.parse(navRoute = Routes.FODMAP_STEP2, challengeId = 0L))
    }

    @Test
    fun parseOutcomeAnalysisTypeOrNull_validValue_returnsEnum() {
        assertEquals(OutcomeAnalysisType.GAS, parseOutcomeAnalysisTypeOrNull("GAS"))
        assertEquals(OutcomeAnalysisType.BRISTOL, parseOutcomeAnalysisTypeOrNull("BRISTOL"))
    }

    @Test
    fun parseOutcomeAnalysisTypeOrNull_invalidValue_returnsNull() {
        assertNull(parseOutcomeAnalysisTypeOrNull("NOT_A_TYPE"))
        assertNull(parseOutcomeAnalysisTypeOrNull(null))
    }
}

