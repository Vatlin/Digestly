package com.intolerance.tracker.domain.analysis

import com.intolerance.tracker.data.local.entity.MealEventEntity
import com.intolerance.tracker.data.local.entity.OutcomeEventEntity
import com.intolerance.tracker.domain.analysis.OutcomeAnalysisType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.TimeUnit

class CorrelationEngineTest {

    private val engine = CorrelationEngine()

    @Test
    fun suspectEvent_countedWhenOutcomeWithinWindow() {
        val base = System.currentTimeMillis()
        val meals = listOf(
            meal(base, listOf(1L)),
            meal(base + TimeUnit.HOURS.toMillis(48), listOf(1L))
        )
        val outcomes = listOf(
            outcome(base + TimeUnit.HOURS.toMillis(2), gas = 3),
            outcome(base + TimeUnit.HOURS.toMillis(50), gas = 1)
        )
        val results = engine.analyze(
            meals, outcomes, mapOf(1L to "Milk"),
            AnalysisParams(outcomeType = OutcomeAnalysisType.GAS, gasThreshold = 2)
        )
        assertEquals(1, results.single().suspectCount)
        assertEquals(1, results.single().clearCount)
    }

    @Test
    fun outcomeOutside24hWindow_isClearEvent() {
        val base = System.currentTimeMillis()
        val meals = listOf(meal(base, listOf(2L)))
        val outcomes = listOf(outcome(base + TimeUnit.HOURS.toMillis(30), gas = 3))
        val results = engine.analyze(
            meals, outcomes, mapOf(2L to "Wheat"),
            AnalysisParams(windowHours = 24, outcomeType = OutcomeAnalysisType.GAS, gasThreshold = 2)
        )
        assertEquals(0, results.single().suspectCount)
        assertEquals(1, results.single().clearCount)
    }

    @Test
    fun bristolThreshold_filtersCorrectly() {
        val base = System.currentTimeMillis()
        val meals = listOf(meal(base, listOf(3L)))
        val outcomes = listOf(outcome(base + TimeUnit.HOURS.toMillis(1), bristol = 6))
        val results = engine.analyze(
            meals, outcomes, mapOf(3L to "Onion"),
            AnalysisParams(outcomeType = OutcomeAnalysisType.BRISTOL, bristolThreshold = 6)
        )
        assertEquals(1, results.single().suspectCount)
    }

    @Test
    fun higherSuspectRatio_yieldsHigherScore() {
        val base = System.currentTimeMillis()
        val highMeals = (0 until 5).map { meal(base + it * 3600_000, listOf(10L)) }
        val highOutcomes = (0 until 4).map { outcome(base + it * 3600_000 + 1800_000, gas = 3) }
        val lowMeals = (0 until 5).map { meal(base + it * 3600_000, listOf(11L)) }
        val lowOutcomes = listOf(outcome(base + 1800_000, gas = 3))

        val params = AnalysisParams(outcomeType = OutcomeAnalysisType.GAS, gasThreshold = 2)
        val high = engine.analyze(highMeals, highOutcomes, mapOf(10L to "A"), params).single()
        val low = engine.analyze(lowMeals, lowOutcomes, mapOf(11L to "B"), params).single()
        assertTrue(high.score >= low.score)
    }

    @Test
    fun pairCounted_whenBothPresentAndSymptomInWindow() {
        val base = System.currentTimeMillis()
        val meals = listOf(meal(base, listOf(1L, 2L)))
        val outcomes = listOf(outcome(base + TimeUnit.HOURS.toMillis(2), gas = 3))
        val names = mapOf(1L to "Garlic", 2L to "Onion")
        val results = engine.analyzePairs(
            meals, outcomes, names,
            AnalysisParams(outcomeType = OutcomeAnalysisType.GAS, gasThreshold = 2),
            minExposures = 1
        )
        assertEquals(1, results.single().suspectCount)
        assertEquals(0, results.single().clearCount)
        assertEquals("Garlic + Onion", results.single().displayName)
    }

    @Test
    fun pairNotCounted_whenOnlyOneIngredientPresent() {
        val base = System.currentTimeMillis()
        val meals = listOf(meal(base, listOf(1L)))
        val outcomes = listOf(outcome(base + TimeUnit.HOURS.toMillis(2), gas = 3))
        val names = mapOf(1L to "Garlic", 2L to "Onion")
        val results = engine.analyzePairs(
            meals, outcomes, names,
            AnalysisParams(outcomeType = OutcomeAnalysisType.GAS, gasThreshold = 2),
            minExposures = 1
        )
        assertTrue(results.isEmpty())
    }

    @Test
    fun higherPairSuspectRatio_yieldsHigherScore() {
        val base = System.currentTimeMillis()
        val highMeals = (0 until 5).map { meal(base + it * 3600_000, listOf(20L, 21L)) }
        val highOutcomes = (0 until 4).map { outcome(base + it * 3600_000 + 1800_000, gas = 3) }
        val lowMeals = (0 until 5).map { meal(base + it * 3600_000, listOf(22L, 23L)) }
        val lowOutcomes = listOf(outcome(base + 1800_000, gas = 3))

        val params = AnalysisParams(outcomeType = OutcomeAnalysisType.GAS, gasThreshold = 2)
        val names = mapOf(
            20L to "A", 21L to "B",
            22L to "C", 23L to "D"
        )
        val high = engine.analyzePairs(highMeals, highOutcomes, names, params).single()
        val low = engine.analyzePairs(lowMeals, lowOutcomes, names, params).single()
        assertTrue(high.score >= low.score)
    }

    @Test
    fun pairRequiresMinExposures() {
        val base = System.currentTimeMillis()
        val meals = listOf(meal(base, listOf(1L, 2L)))
        val outcomes = listOf(outcome(base + TimeUnit.HOURS.toMillis(2), gas = 3))
        val names = mapOf(1L to "Garlic", 2L to "Onion")
        val results = engine.analyzePairs(
            meals, outcomes, names,
            AnalysisParams(outcomeType = OutcomeAnalysisType.GAS, gasThreshold = 2),
            minExposures = 2
        )
        assertTrue(results.isEmpty())
    }

    @Test
    fun baselineComparison_higherWithRateWhenIngredientTriggersSymptoms() {
        val base = System.currentTimeMillis()
        val params = AnalysisParams(outcomeType = OutcomeAnalysisType.GAS, gasThreshold = 2)
        val meals = listOf(
            meal(base, listOf(1L)),
            meal(base + TimeUnit.HOURS.toMillis(4), listOf(1L)),
            meal(base + TimeUnit.HOURS.toMillis(8), listOf(1L)),
            meal(base + TimeUnit.HOURS.toMillis(12), listOf(2L)),
            meal(base + TimeUnit.HOURS.toMillis(16), listOf(2L)),
            meal(base + TimeUnit.HOURS.toMillis(20), listOf(2L))
        )
        val outcomes = listOf(
            outcome(base + TimeUnit.HOURS.toMillis(1), gas = 3),
            outcome(base + TimeUnit.HOURS.toMillis(5), gas = 3),
            outcome(base + TimeUnit.HOURS.toMillis(9), gas = 3),
            // Far enough after ingredient-2 meals to stay outside the 24h window (clear events).
            outcome(base + TimeUnit.HOURS.toMillis(50), gas = 3)
        )

        val baseline = engine.computeBaselineComparison(1L, meals, outcomes, params)
        assertNotNull(baseline)
        assertTrue(baseline!!.withSymptomRate > baseline.withoutSymptomRate)
    }

    @Test
    fun baselineComparison_returnsNullWhenInsufficientData() {
        val base = System.currentTimeMillis()
        val meals = listOf(meal(base, listOf(1L)))
        val outcomes = listOf(outcome(base + TimeUnit.HOURS.toMillis(1), gas = 3))
        val baseline = engine.computeBaselineComparison(
            1L, meals, outcomes,
            AnalysisParams(outcomeType = OutcomeAnalysisType.GAS, gasThreshold = 2)
        )
        assertNull(baseline)
    }

    @Test
    fun monthlySuspectClearTrend_countsPerMonth() {
        val base = System.currentTimeMillis()
        val monthMs = 30L * 24 * 60 * 60 * 1000
        val meals = listOf(
            meal(base - monthMs, listOf(1L)),
            meal(base - monthMs / 2, listOf(1L))
        )
        val outcomes = listOf(
            outcome(base - monthMs + TimeUnit.HOURS.toMillis(2), gas = 3)
        )
        val params = AnalysisParams(outcomeType = OutcomeAnalysisType.GAS, gasThreshold = 2)
        val trend = engine.computeMonthlySuspectClearTrend(1L, meals, outcomes, params, months = 2)
        assertEquals(2, trend.size)
        assertTrue(trend.any { it.suspectCount + it.clearCount > 0 })
    }

    @Test
    fun excludedCount_defaultsToZeroWhenNoConfoundedMeals() {
        val base = System.currentTimeMillis()
        val meals = listOf(meal(base, listOf(1L)))
        val outcomes = listOf(outcome(base + TimeUnit.HOURS.toMillis(2), gas = 3))
        val results = engine.analyze(
            meals, outcomes, mapOf(1L to "Milk"),
            AnalysisParams(outcomeType = OutcomeAnalysisType.GAS, gasThreshold = 2)
        )
        assertEquals(0, results.single().excludedCount)
        assertEquals(1, results.single().suspectCount)
    }

    @Test
    fun weeklyIntensityTrend_usesDayLabelsAndMinTwoWeeks() {
        val base = System.currentTimeMillis()
        val weekMs = TimeUnit.DAYS.toMillis(7)
        val outcomes = listOf(
            outcome(base, gas = 2),
            outcome(base + weekMs, gas = 3)
        )
        val trend = engine.computeWeeklyIntensityTrend(
            outcomes,
            OutcomeAnalysisType.GAS,
            windowStart = base,
            windowEnd = base + weekMs
        )
        assertTrue(trend.size >= CorrelationTrendEngine.MIN_AUTO_WEEKS)
        assertTrue(trend.all { it.label.isNotBlank() })
    }

    @Test
    fun weeklyIntensityTrend_labelsFirstOutcomeDateInBin() {
        val base = System.currentTimeMillis()
        val outcomes = listOf(outcome(base + TimeUnit.DAYS.toMillis(2), gas = 3))
        val trend = engine.computeWeeklyIntensityTrend(
            outcomes,
            OutcomeAnalysisType.GAS,
            windowStart = base,
            windowEnd = base + TimeUnit.DAYS.toMillis(7)
        )
        assertTrue(trend.size >= CorrelationTrendEngine.MIN_AUTO_WEEKS)
        assertTrue(trend.any { it.value == 3.0 })
    }

    private fun meal(at: Long, ingredients: List<Long>) =
        MealEventEntity(id = at, occurredAt = at, mealType = "LUNCH") to ingredients

    private fun outcome(at: Long, gas: Int? = null, bristol: Int? = null) =
        OutcomeEventEntity(id = at, occurredAt = at, gasLevel = gas, bristolType = bristol)
}
