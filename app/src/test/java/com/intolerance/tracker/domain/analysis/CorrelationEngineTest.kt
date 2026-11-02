package com.intolerance.tracker.domain.analysis

import com.intolerance.tracker.data.local.entity.MealEventEntity
import com.intolerance.tracker.data.local.entity.OutcomeEventEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.concurrent.TimeUnit

class CorrelationEngineTest {

    private val engine = CorrelationEngine()
    private val defaultParams = AnalysisParams(
        gasBand = AnalysisWindowDefaults.DEFAULT_GAS_BAND,
        outcomeType = OutcomeAnalysisType.GAS,
        gasThreshold = 2,
        toTimestamp = Long.MAX_VALUE
    )
    private val base = 1_700_000_000_000L

    private fun hours(n: Long) = TimeUnit.HOURS.toMillis(n)

    @Test
    fun gasBelowMinBand_isClear() {
        val meals = listOf(
            meal(base, listOf(1L)),
            meal(base + hours(10), listOf(2L))
        )
        val outcomes = listOf(outcome(base + hours(2), gas = 3))
        val result = analyzeFor(1L, meals, outcomes, defaultParams)
        assertEquals(0, result.symptomCount)
        assertEquals(1, result.clearCount)
    }

    @Test
    fun gasWithinBand_isSymptom() {
        val meals = listOf(meal(base, listOf(1L)))
        val outcomes = listOf(outcome(base + hours(6), gas = 3))
        val result = analyzeFor(1L, meals, outcomes, defaultParams)
        assertEquals(1, result.symptomCount)
    }

    @Test
    fun gasAboveMaxBand_isClear() {
        val meals = listOf(meal(base, listOf(1L)))
        val outcomes = listOf(outcome(base + hours(14), gas = 3))
        val result = analyzeFor(1L, meals, outcomes, defaultParams)
        assertEquals(0, result.symptomCount)
        assertEquals(1, result.clearCount)
    }

    @Test
    fun loggedNoSymptomInsideWindow_countsAsClear() {
        val meals = listOf(meal(base, listOf(1L)))
        val outcomes = listOf(outcome(base + hours(6), gas = 0))
        val result = analyzeFor(1L, meals, outcomes, defaultParams)
        assertEquals(0, result.symptomCount)
        assertEquals(1, result.clearCount)
    }

    @Test
    fun bristolType1_withinBand_isSymptom() {
        val params = bristolParams()
        val meals = listOf(meal(base, listOf(2L)))
        val outcomes = listOf(outcome(base + hours(50), bristol = 1))
        assertEquals(1, analyzeFor(2L, meals, outcomes, params).symptomCount)
    }

    @Test
    fun bristolType1_belowMinBand_isClear() {
        val params = bristolParams()
        val meals = listOf(meal(base, listOf(2L)))
        val outcomes = listOf(outcome(base + hours(10), bristol = 1))
        val result = analyzeFor(2L, meals, outcomes, params)
        assertEquals(0, result.symptomCount)
        assertEquals(1, result.clearCount)
    }

    @Test
    fun bristolNormalStool_isClear_withLooseThreshold() {
        val meals = listOf(meal(base, listOf(2L)))
        val outcomes = listOf(outcome(base + hours(20), bristol = 4))
        val result = analyzeFor(2L, meals, outcomes, bristolParams())
        assertEquals(0, result.symptomCount)
        assertEquals(1, result.clearCount)
    }

    @Test
    fun gasMode_stoolOnlyLog_isNotEvidenceOfNoGas() {
        val meals = listOf(meal(base, listOf(1L)))
        val outcomes = listOf(outcome(base + hours(6), bristol = 4))
        val results = engine.analyze(meals, outcomes, mapOf(1L to "Milk"), defaultParams)
        assertTrue(results.isEmpty())
    }

    @Test
    fun groups_poolIngredientsSharingAGroup() {
        val garlicMeals = (0 until 3).map { meal(base + hours(it * 24L), listOf(1L)) }
        val onionMeals = (3 until 6).map { meal(base + hours(it * 24L), listOf(2L)) }
        val riceMeals = (6 until 12).map { meal(base + hours(it * 24L), listOf(3L)) }
        val outcomes = (0 until 6).map { outcome(base + hours(it * 24L + 6), gas = 3) }
        val groups = engine.analyzeGroups(
            garlicMeals + onionMeals + riceMeals,
            outcomes,
            mapOf(1L to setOf("FRUCTANS"), 2L to setOf("FRUCTANS", "GOS")),
            defaultParams
        )
        val fructans = groups.first()
        assertEquals("FRUCTANS", fructans.group)
        assertEquals(6, fructans.stats.withSymptom)
        assertEquals(EvidenceLevel.STRONG, fructans.stats.evidence)
        assertEquals(3, groups.single { it.group == "GOS" }.stats.withTotal)
    }

    @Test
    fun outcomePrimary_dailyStaple_countsOneSymptomMeal() {
        val meals = (0 until 6).map { meal(base + hours(it * 4L), listOf(3L)) }
        val outcomes = listOf(outcome(base + hours(50), bristol = 1))
        val result = analyzeFor(3L, meals, outcomes, bristolParams())
        assertEquals(1, result.symptomCount)
        assertTrue(result.confoundingCount >= 1)
    }

    @Test
    fun onsetHistogram_usesTwoHourBins() {
        val meals = listOf(meal(base, listOf(5L)))
        val outcomes = listOf(outcome(base + hours(6), gas = 3))
        val result = analyzeFor(5L, meals, outcomes, defaultParams)
        assertEquals(OnsetHistogramBinner.BIN_COUNT, result.onsetHistogram.size)
        assertEquals(1, result.onsetHistogram[3])
    }

    @Test
    fun singleExposureWithSymptom_isInsufficientNotStrong() {
        val meals = listOf(meal(base, listOf(1L)))
        val outcomes = listOf(outcome(base + hours(6), gas = 3))
        val result = analyzeFor(1L, meals, outcomes, defaultParams)
        assertEquals(EvidenceLevel.INSUFFICIENT, result.stats.evidence)
    }

    @Test
    fun ingredientInEveryMeal_neverRanksAsTrigger() {
        val meals = (0 until 8).map { meal(base + hours(it * 24L), listOf(1L)) }
        val outcomes = (0 until 8 step 2).map { outcome(base + hours(it * 24L + 6), gas = 3) }
        val result = analyzeFor(1L, meals, outcomes, defaultParams)
        assertNull(result.stats.rateWithout)
        assertEquals(EvidenceLevel.INSUFFICIENT, result.stats.evidence)
        assertTrue(result.stats.rankScore < 0)
    }

    @Test
    fun clearTrigger_isStrongAndRankedFirst() {
        val triggerMeals = (0 until 6).map { meal(base + hours(it * 24L), listOf(1L)) }
        val safeMeals = (6 until 12).map { meal(base + hours(it * 24L), listOf(2L)) }
        val outcomes = (0 until 6).map { outcome(base + hours(it * 24L + 6), gas = 3) }
        val results = engine.analyze(
            triggerMeals + safeMeals,
            outcomes,
            mapOf(1L to "Garlic", 2L to "Rice"),
            defaultParams
        )
        assertEquals(1L, results.first().ingredientId)
        assertEquals(EvidenceLevel.STRONG, results.first().stats.evidence)
        assertEquals(EvidenceLevel.NO_LINK, results.last().stats.evidence)
    }

    @Test
    fun mealWithNoLaterLog_isNotCountedAsClear() {
        val meals = listOf(meal(base, listOf(1L)))
        val results = engine.analyze(meals, emptyList(), mapOf(1L to "Milk"), defaultParams)
        assertTrue(results.isEmpty())
    }

    @Test
    fun mealWhoseWindowHasNotElapsed_isNotCountedAsClear() {
        val meals = listOf(
            meal(base, listOf(1L)),
            meal(base + hours(4), listOf(2L))
        )
        val params = defaultParams.copy(toTimestamp = base + hours(5))
        val results = engine.analyze(meals, emptyList(), mapOf(1L to "Milk", 2L to "Egg"), params)
        assertTrue(results.isEmpty())
    }

    @Test
    fun pairCounted_whenBothInSymptomMeal() {
        val meals = listOf(meal(base, listOf(1L, 2L)))
        val outcomes = listOf(outcome(base + hours(6), gas = 3))
        val results = engine.analyzePairs(
            meals, outcomes, mapOf(1L to "Garlic", 2L to "Onion"),
            defaultParams,
            minExposures = 1
        )
        assertEquals(1, results.single().symptomCount)
    }

    @Test
    fun pair_isDropped_whenSingleIngredientExplainsIt() {
        val pairMeals = (0 until 4).map { meal(base + hours(it * 24L), listOf(1L, 2L)) }
        val otherMeals = (4 until 8).map { meal(base + hours(it * 24L), listOf(3L)) }
        val outcomes = (0 until 4).map { outcome(base + hours(it * 24L + 6), gas = 3) }
        val results = engine.analyzePairs(
            pairMeals + otherMeals,
            outcomes,
            mapOf(1L to "Garlic", 2L to "Onion", 3L to "Rice"),
            defaultParams
        )
        assertTrue(results.isEmpty())
    }

    @Test
    fun weeklySymptomTrend_ignoresUnloggedDays() {
        val weekStart = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_WEEK, firstDayOfWeek)
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val dayOne = weekStart
        val dayTwo = weekStart + hours(24)
        val meals = listOf(meal(dayOne, listOf(1L)).first, meal(dayTwo, listOf(1L)).first)
        val outcomes = listOf(outcome(dayOne + hours(1), gas = 3))
        val trend = engine.computeWeeklySymptomTrend(meals, outcomes, defaultParams)
        assertEquals(50.0, trend.single().value, 0.001)
    }

    @Test
    fun monthlyExposureTrend_usesCalendarMonths() {
        val now = Calendar.getInstance().apply {
            set(2025, Calendar.JUNE, 15, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val mealTime = now - hours(48)
        val meals = listOf(meal(mealTime, listOf(1L)))
        val outcomes = listOf(outcome(mealTime + hours(6), gas = 3))
        val trend = engine.computeMonthlyExposureTrend(1L, meals, outcomes, defaultParams, months = 2, now = now)
        assertEquals(2, trend.size)
        assertEquals(0, trend.first().symptomCount)
        assertEquals(1, trend.last().symptomCount)
    }

    private fun bristolParams() = AnalysisParams(
        bristolBands = AnalysisWindowDefaults.defaultBristolBands(),
        outcomeType = OutcomeAnalysisType.BRISTOL,
        bristolThreshold = AnalysisWindowDefaults.DEFAULT_BRISTOL_THRESHOLD,
        toTimestamp = Long.MAX_VALUE
    )

    private fun analyzeFor(
        ingredientId: Long,
        meals: List<Pair<MealEventEntity, List<Long>>>,
        outcomes: List<OutcomeEventEntity>,
        params: AnalysisParams
    ): SuspectResult {
        val names = meals.flatMap { it.second }.distinct().associateWith { "Item $it" }
        return engine.analyze(meals, outcomes, names, params).first { it.ingredientId == ingredientId }
    }

    private fun meal(at: Long, ingredients: List<Long>) =
        MealEventEntity(id = at, occurredAt = at, mealType = "LUNCH") to ingredients

    private fun outcome(at: Long, gas: Int? = null, bristol: Int? = null) =
        OutcomeEventEntity(id = at, occurredAt = at, gasLevel = gas, bristolType = bristol)
}
