package com.intolerance.tracker.domain.analysis

import com.intolerance.tracker.data.local.entity.MealEventEntity
import com.intolerance.tracker.data.local.entity.OutcomeEventEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.TimeUnit

class CorrelationEngineTest {

    private val engine = CorrelationEngine()
    private val defaultParams = AnalysisParams(
        gasBand = AnalysisWindowDefaults.DEFAULT_GAS_BAND,
        outcomeType = OutcomeAnalysisType.GAS,
        gasThreshold = 2
    )

    @Test
    fun gasBelowMinBand_isClear() {
        val base = System.currentTimeMillis()
        val meals = listOf(meal(base, listOf(1L)))
        val outcomes = listOf(outcome(base + TimeUnit.HOURS.toMillis(2), gas = 3))
        val results = engine.analyze(meals, outcomes, mapOf(1L to "Milk"), defaultParams)
        assertEquals(0, results.single().suspectCount)
        assertEquals(1, results.single().clearCount)
    }

    @Test
    fun gasWithinBand_isSuspect() {
        val base = System.currentTimeMillis()
        val meals = listOf(meal(base, listOf(1L)))
        val outcomes = listOf(outcome(base + TimeUnit.HOURS.toMillis(6), gas = 3))
        val results = engine.analyze(meals, outcomes, mapOf(1L to "Milk"), defaultParams)
        assertEquals(1, results.single().suspectCount)
    }

    @Test
    fun gasAboveMaxBand_isClear() {
        val base = System.currentTimeMillis()
        val meals = listOf(meal(base, listOf(1L)))
        val outcomes = listOf(outcome(base + TimeUnit.HOURS.toMillis(14), gas = 3))
        val results = engine.analyze(meals, outcomes, mapOf(1L to "Milk"), defaultParams)
        assertEquals(0, results.single().suspectCount)
        assertEquals(1, results.single().clearCount)
    }

    @Test
    fun bristolType1_withinBand_isSuspect() {
        val base = System.currentTimeMillis()
        val bands = AnalysisWindowDefaults.defaultBristolBands()
        val meals = listOf(meal(base, listOf(2L)))
        val outcomes = listOf(outcome(base + TimeUnit.HOURS.toMillis(50), bristol = 1))
        val params = AnalysisParams(
            bristolBands = bands,
            outcomeType = OutcomeAnalysisType.BRISTOL,
            bristolThreshold = 1
        )
        val results = engine.analyze(meals, outcomes, mapOf(2L to "Bread"), params)
        assertEquals(1, results.single().suspectCount)
    }

    @Test
    fun bristolType1_belowMinBand_isClear() {
        val base = System.currentTimeMillis()
        val bands = AnalysisWindowDefaults.defaultBristolBands()
        val meals = listOf(meal(base, listOf(2L)))
        val outcomes = listOf(outcome(base + TimeUnit.HOURS.toMillis(10), bristol = 1))
        val params = AnalysisParams(
            bristolBands = bands,
            outcomeType = OutcomeAnalysisType.BRISTOL,
            bristolThreshold = 1
        )
        val results = engine.analyze(meals, outcomes, mapOf(2L to "Bread"), params)
        assertEquals(0, results.single().suspectCount)
    }

    @Test
    fun outcomePrimary_dailyStaple_countsOneSuspect() {
        val base = System.currentTimeMillis()
        val bands = AnalysisWindowDefaults.defaultBristolBands()
        val meals = (0 until 6).map { meal(base + TimeUnit.HOURS.toMillis(it * 4L), listOf(3L)) }
        val outcomeTime = base + TimeUnit.HOURS.toMillis(50)
        val outcomes = listOf(outcome(outcomeTime, bristol = 1))
        val params = AnalysisParams(
            bristolBands = bands,
            outcomeType = OutcomeAnalysisType.BRISTOL,
            bristolThreshold = 1
        )
        val result = engine.analyze(meals, outcomes, mapOf(3L to "Bread"), params).single()
        assertEquals(1, result.suspectCount)
        assertTrue(result.confoundingCount >= 1)
    }

    @Test
    fun onsetHistogram_usesDynamicBins() {
        val base = System.currentTimeMillis()
        val meals = listOf(meal(base, listOf(5L)))
        val outcomes = listOf(outcome(base + TimeUnit.HOURS.toMillis(6), gas = 3))
        val result = engine.analyze(meals, outcomes, mapOf(5L to "Apple"), defaultParams).single()
        assertEquals(OnsetHistogramBinner.BIN_COUNT, result.onsetHistogram.size)
        assertEquals(1, result.onsetHistogram[6])
    }

    @Test
    fun pairCounted_whenBothInPrimaryMeal() {
        val base = System.currentTimeMillis()
        val meals = listOf(meal(base, listOf(1L, 2L)))
        val outcomes = listOf(outcome(base + TimeUnit.HOURS.toMillis(6), gas = 3))
        val names = mapOf(1L to "Garlic", 2L to "Onion")
        val results = engine.analyzePairs(
            meals, outcomes, names,
            defaultParams,
            minExposures = 1
        )
        assertEquals(1, results.single().suspectCount)
    }

    @Test
    fun baselineComparison_higherWithRateWhenIngredientTriggersSymptoms() {
        val base = System.currentTimeMillis()
        val params = defaultParams
        val meals = listOf(
            meal(base, listOf(1L)),
            meal(base + TimeUnit.HOURS.toMillis(8), listOf(1L)),
            meal(base + TimeUnit.HOURS.toMillis(16), listOf(1L)),
            meal(base + TimeUnit.HOURS.toMillis(12), listOf(2L)),
            meal(base + TimeUnit.HOURS.toMillis(20), listOf(2L)),
            meal(base + TimeUnit.HOURS.toMillis(28), listOf(2L))
        )
        val outcomes = listOf(
            outcome(base + TimeUnit.HOURS.toMillis(6), gas = 3),
            outcome(base + TimeUnit.HOURS.toMillis(14), gas = 3),
            outcome(base + TimeUnit.HOURS.toMillis(22), gas = 3)
        )
        val baseline = engine.computeBaselineComparison(1L, meals, outcomes, params)
        assertNotNull(baseline)
        assertTrue(baseline!!.withSymptomRate > baseline.withoutSymptomRate)
    }

    @Test
    fun baselineComparison_returnsNullWhenInsufficientData() {
        val base = System.currentTimeMillis()
        val meals = listOf(meal(base, listOf(1L)))
        val outcomes = listOf(outcome(base + TimeUnit.HOURS.toMillis(6), gas = 3))
        val baseline = engine.computeBaselineComparison(1L, meals, outcomes, defaultParams)
        assertNull(baseline)
    }

    private fun meal(at: Long, ingredients: List<Long>) =
        MealEventEntity(id = at, occurredAt = at, mealType = "LUNCH") to ingredients

    private fun outcome(at: Long, gas: Int? = null, bristol: Int? = null) =
        OutcomeEventEntity(id = at, occurredAt = at, gasLevel = gas, bristolType = bristol)
}
