package com.intolerance.tracker.domain.analysis

import com.intolerance.tracker.data.local.entity.MealEventEntity
import com.intolerance.tracker.data.local.entity.OutcomeEventEntity
import com.intolerance.tracker.domain.analysis.OutcomeAnalysisType
import com.intolerance.tracker.domain.model.GasSeverity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.ln
import kotlin.math.roundToInt

enum class ConfidenceLevel {
    LOW, MEDIUM, HIGH
}

data class SuspectResult(
    val ingredientId: Long,
    val ingredientName: String,
    val suspectCount: Int,
    val clearCount: Int,
    val suspectRatio: Double,
    val score: Int,
    val confidence: ConfidenceLevel,
    val confidencePercent: Int,
    val averageOnsetHours: Double?,
    val totalExposures: Int,
    val onsetHistogram: List<Int>,
    val excludedCount: Int,
    val baselineComparison: BaselineComparison?
)

data class PairSuspectResult(
    val ingredientIdA: Long,
    val ingredientIdB: Long,
    val displayName: String,
    val suspectCount: Int,
    val clearCount: Int,
    val suspectRatio: Double,
    val score: Int,
    val confidence: ConfidenceLevel,
    val confidencePercent: Int,
    val totalExposures: Int
)

data class AnalysisParams(
    val windowHours: Int = 24,
    val outcomeType: OutcomeAnalysisType = OutcomeAnalysisType.GAS,
    val gasThreshold: Int = GasSeverity.DEFAULT_THRESHOLD,
    val bristolThreshold: Int = 5,
    val fromTimestamp: Long = 0L,
    val toTimestamp: Long = Long.MAX_VALUE
)

data class TrendPoint(
    val label: String,
    val value: Double
)

data class CoOccurrencePoint(
    val label: String,
    val ingredientCount: Int,
    val outcomeCount: Int
)

data class BaselineComparison(
    val withSymptomRate: Double,
    val withoutSymptomRate: Double,
    val withExposures: Int,
    val withoutExposures: Int
)

data class SuspectClearPoint(
    val label: String,
    val suspectCount: Int,
    val clearCount: Int
)

enum class TrendRange {
    THREE_MONTHS,
    SIX_MONTHS,
    TWELVE_MONTHS,
    ALL
}

private enum class ExposureOutcome {
    SUSPECT, CLEAR, EXCLUDED
}

private data class ExposureScore(
    val suspectRatio: Double,
    val score: Int,
    val confidence: ConfidenceLevel,
    val confidencePercent: Int,
    val totalExposures: Int
)

class CorrelationEngine {

    private val trendEngine = CorrelationTrendEngine()

    fun analyze(
        mealsWithIngredients: List<Pair<MealEventEntity, List<Long>>>,
        outcomes: List<OutcomeEventEntity>,
        ingredientNames: Map<Long, String>,
        params: AnalysisParams
    ): List<SuspectResult> {
        val (filteredMeals, filteredOutcomes, allOutcomes) = filterAnalysisInputs(
            mealsWithIngredients, outcomes, params
        )

        val ingredientIds = filteredMeals.flatMap { it.second }.distinct()
        val results = ingredientIds.mapNotNull { ingredientId ->
            val name = ingredientNames[ingredientId] ?: return@mapNotNull null
            computeForIngredient(
                ingredientId = ingredientId,
                ingredientName = name,
                mealsWithIngredients = filteredMeals,
                qualifyingOutcomes = filteredOutcomes,
                allOutcomes = allOutcomes,
                sourceOutcomes = outcomes,
                params = params
            )
        }

        return results
            .filter { it.totalExposures >= 1 }
            .sortedByDescending { it.score }
    }

    fun analyzePairs(
        mealsWithIngredients: List<Pair<MealEventEntity, List<Long>>>,
        outcomes: List<OutcomeEventEntity>,
        ingredientNames: Map<Long, String>,
        params: AnalysisParams,
        minExposures: Int = 2
    ): List<PairSuspectResult> {
        val (filteredMeals, filteredOutcomes, allOutcomes) = filterAnalysisInputs(
            mealsWithIngredients, outcomes, params
        )

        val mealsByPair = mutableMapOf<Pair<Long, Long>, MutableList<MealEventEntity>>()
        filteredMeals.forEach { (meal, ids) ->
            val distinctIds = ids.distinct()
            for (i in distinctIds.indices) {
                for (j in i + 1 until distinctIds.size) {
                    val key = canonicalPair(distinctIds[i], distinctIds[j])
                    mealsByPair.getOrPut(key) { mutableListOf() }.add(meal)
                }
            }
        }

        return mealsByPair.mapNotNull { (pairKey, meals) ->
            val (idA, idB) = pairKey
            val nameA = ingredientNames[idA] ?: return@mapNotNull null
            val nameB = ingredientNames[idB] ?: return@mapNotNull null
            val displayName = listOf(nameA, nameB).sorted().joinToString(" + ")

            var suspectCount = 0
            var clearCount = 0
            meals.forEach { meal ->
                when (classifyMealExposure(meal, filteredOutcomes, allOutcomes, params)) {
                    ExposureOutcome.SUSPECT -> suspectCount++
                    ExposureOutcome.CLEAR -> clearCount++
                    ExposureOutcome.EXCLUDED -> Unit
                }
            }

            val total = suspectCount + clearCount
            if (total < minExposures) return@mapNotNull null

            val metrics = computeExposureScore(suspectCount, clearCount)
            PairSuspectResult(
                ingredientIdA = idA,
                ingredientIdB = idB,
                displayName = displayName,
                suspectCount = suspectCount,
                clearCount = clearCount,
                suspectRatio = metrics.suspectRatio,
                score = metrics.score,
                confidence = metrics.confidence,
                confidencePercent = metrics.confidencePercent,
                totalExposures = metrics.totalExposures
            )
        }.sortedByDescending { it.score }
    }

    fun computeWeeklyIntensityTrend(
        outcomes: List<OutcomeEventEntity>,
        outcomeType: OutcomeAnalysisType,
        windowStart: Long,
        windowEnd: Long
    ): List<TrendPoint> = trendEngine.computeWeeklyIntensityTrend(
        outcomes, outcomeType, windowStart, windowEnd
    )

    fun computeCoOccurrenceTrend(
        mealsWithIngredients: List<Pair<MealEventEntity, List<Long>>>,
        outcomes: List<OutcomeEventEntity>,
        ingredientId: Long,
        outcomeType: OutcomeAnalysisType,
        months: Int,
        params: AnalysisParams
    ): List<CoOccurrencePoint> {
        val now = System.currentTimeMillis()
        val monthMs = 30L * 24 * 60 * 60 * 1000
        return (months - 1 downTo 0).map { offset ->
            val start = now - (offset + 1) * monthMs
            val end = now - offset * monthMs
            val mealCount = mealsWithIngredients.count { (meal, ids) ->
                meal.occurredAt in start..end && ingredientId in ids
            }
            val outcomeCount = outcomes.count { outcome ->
                outcome.occurredAt in start..end &&
                    qualifiesOutcome(outcome, params.copy(outcomeType = outcomeType))
            }
            CoOccurrencePoint(
                label = formatMonthLabel(start),
                ingredientCount = mealCount,
                outcomeCount = outcomeCount
            )
        }
    }

    fun computeBaselineComparison(
        ingredientId: Long,
        mealsWithIngredients: List<Pair<MealEventEntity, List<Long>>>,
        outcomes: List<OutcomeEventEntity>,
        params: AnalysisParams
    ): BaselineComparison? {
        val (filteredMeals, filteredOutcomes, allOutcomes) = filterAnalysisInputs(
            mealsWithIngredients, outcomes, params
        )

        var withSuspect = 0
        var withClear = 0
        var withoutSuspect = 0
        var withoutClear = 0

        filteredMeals.forEach { (meal, ids) ->
            when (classifyMealExposure(meal, filteredOutcomes, allOutcomes, params)) {
                ExposureOutcome.SUSPECT -> {
                    if (ingredientId in ids) withSuspect++ else withoutSuspect++
                }
                ExposureOutcome.CLEAR -> {
                    if (ingredientId in ids) withClear++ else withoutClear++
                }
                ExposureOutcome.EXCLUDED -> Unit
            }
        }

        val withTotal = withSuspect + withClear
        val withoutTotal = withoutSuspect + withoutClear
        if (withTotal < MIN_BASELINE_EXPOSURES || withoutTotal < MIN_BASELINE_EXPOSURES) {
            return null
        }

        return BaselineComparison(
            withSymptomRate = withSuspect.toDouble() / withTotal,
            withoutSymptomRate = withoutSuspect.toDouble() / withoutTotal,
            withExposures = withTotal,
            withoutExposures = withoutTotal
        )
    }

    fun computeMonthlySuspectClearTrend(
        ingredientId: Long,
        mealsWithIngredients: List<Pair<MealEventEntity, List<Long>>>,
        outcomes: List<OutcomeEventEntity>,
        params: AnalysisParams,
        months: Int
    ): List<SuspectClearPoint> {
        val (filteredMeals, filteredOutcomes, allOutcomes) = filterAnalysisInputs(
            mealsWithIngredients, outcomes, params
        )

        val now = System.currentTimeMillis()
        val monthMs = 30L * 24 * 60 * 60 * 1000
        return (months - 1 downTo 0).map { offset ->
            val start = now - (offset + 1) * monthMs
            val end = now - offset * monthMs
            var suspectCount = 0
            var clearCount = 0

            filteredMeals
                .filter { (meal, ids) ->
                    meal.occurredAt in start..end && ingredientId in ids
                }
                .forEach { (meal, _) ->
                    when (classifyMealExposure(meal, filteredOutcomes, allOutcomes, params)) {
                        ExposureOutcome.SUSPECT -> suspectCount++
                        ExposureOutcome.CLEAR -> clearCount++
                        ExposureOutcome.EXCLUDED -> Unit
                    }
                }

            SuspectClearPoint(
                label = formatMonthLabel(start),
                suspectCount = suspectCount,
                clearCount = clearCount
            )
        }
    }

    fun monthsForAllRange(earliestTimestamp: Long): Int {
        if (earliestTimestamp <= 0L) return 3
        val now = System.currentTimeMillis()
        val monthMs = 30L * 24 * 60 * 60 * 1000
        val span = (now - earliestTimestamp).coerceAtLeast(monthMs)
        return (span / monthMs).toInt().coerceIn(1, MAX_TREND_MONTHS)
    }

    private fun filterAnalysisInputs(
        mealsWithIngredients: List<Pair<MealEventEntity, List<Long>>>,
        outcomes: List<OutcomeEventEntity>,
        params: AnalysisParams
    ): Triple<List<Pair<MealEventEntity, List<Long>>>, List<OutcomeEventEntity>, List<OutcomeEventEntity>> {
        val filteredMeals = mealsWithIngredients.filter { (meal, _) ->
            meal.occurredAt in params.fromTimestamp..params.toTimestamp
        }
        val filteredOutcomes = outcomes.filter { outcome ->
            outcome.occurredAt in params.fromTimestamp..params.toTimestamp &&
                qualifiesOutcome(outcome, params)
        }
        val allOutcomes = outcomes.filter { it.occurredAt in params.fromTimestamp..params.toTimestamp }
        return Triple(filteredMeals, filteredOutcomes, allOutcomes)
    }

    private fun computeForIngredient(
        ingredientId: Long,
        ingredientName: String,
        mealsWithIngredients: List<Pair<MealEventEntity, List<Long>>>,
        qualifyingOutcomes: List<OutcomeEventEntity>,
        allOutcomes: List<OutcomeEventEntity>,
        sourceOutcomes: List<OutcomeEventEntity>,
        params: AnalysisParams
    ): SuspectResult {
        val exposureMeals = mealsWithIngredients.filter { (_, ids) -> ingredientId in ids }
        var suspectCount = 0
        var clearCount = 0
        var excludedCount = 0
        val onsetDelays = mutableListOf<Double>()
        val histogram = IntArray(params.windowHours.coerceAtMost(24)) { 0 }

        exposureMeals.forEach { (meal, _) ->
            when (classifyMealExposure(meal, qualifyingOutcomes, allOutcomes, params)) {
                ExposureOutcome.SUSPECT -> {
                    suspectCount++
                    val windowEnd = meal.occurredAt + params.windowHours * 3600_000L
                    val first = qualifyingOutcomes
                        .filter { it.occurredAt in meal.occurredAt..windowEnd }
                        .minBy { it.occurredAt }
                    val delayHours = (first.occurredAt - meal.occurredAt) / 3600_000.0
                    onsetDelays.add(delayHours)
                    val bucket = delayHours.toInt().coerceIn(0, histogram.size - 1)
                    histogram[bucket]++
                }
                ExposureOutcome.CLEAR -> clearCount++
                ExposureOutcome.EXCLUDED -> excludedCount++
            }
        }

        val metrics = computeExposureScore(suspectCount, clearCount)
        val baseline = computeBaselineComparison(
            ingredientId = ingredientId,
            mealsWithIngredients = mealsWithIngredients,
            outcomes = sourceOutcomes,
            params = params
        )

        return SuspectResult(
            ingredientId = ingredientId,
            ingredientName = ingredientName,
            suspectCount = suspectCount,
            clearCount = clearCount,
            suspectRatio = metrics.suspectRatio,
            score = metrics.score,
            confidence = metrics.confidence,
            confidencePercent = metrics.confidencePercent,
            averageOnsetHours = onsetDelays.takeIf { it.isNotEmpty() }?.average(),
            totalExposures = metrics.totalExposures,
            onsetHistogram = histogram.toList(),
            excludedCount = excludedCount,
            baselineComparison = baseline
        )
    }

    private fun classifyMealExposure(
        meal: MealEventEntity,
        qualifyingOutcomes: List<OutcomeEventEntity>,
        allOutcomes: List<OutcomeEventEntity>,
        params: AnalysisParams
    ): ExposureOutcome {
        val windowEnd = meal.occurredAt + params.windowHours * 3600_000L
        val matchingOutcomes = qualifyingOutcomes.filter { outcome ->
            outcome.occurredAt in meal.occurredAt..windowEnd
        }

        if (matchingOutcomes.isNotEmpty()) {
            return ExposureOutcome.SUSPECT
        }

        val hasAnyOutcomeInWindow = allOutcomes.any { outcome ->
            outcome.occurredAt in meal.occurredAt..windowEnd
        }
        return if (!hasAnyOutcomeInWindow || !hasConfoundingOutcome(allOutcomes, meal.occurredAt, windowEnd, params)) {
            ExposureOutcome.CLEAR
        } else {
            ExposureOutcome.EXCLUDED
        }
    }

    private fun computeExposureScore(suspectCount: Int, clearCount: Int): ExposureScore {
        val total = suspectCount + clearCount
        val ratio = if (total == 0) 0.0 else suspectCount.toDouble() / total
        val frequencyWeight = if (total <= 1) 1.0 else ln(total.toDouble() + 1)
        val score = (ratio * frequencyWeight * 100).roundToInt().coerceIn(0, 100)
        val confidence = confidenceLevel(total)
        val confidencePercent = when (confidence) {
            ConfidenceLevel.LOW -> 25
            ConfidenceLevel.MEDIUM -> 55
            ConfidenceLevel.HIGH -> 85
        }
        return ExposureScore(
            suspectRatio = ratio,
            score = score,
            confidence = confidence,
            confidencePercent = confidencePercent,
            totalExposures = total
        )
    }

    private fun canonicalPair(idA: Long, idB: Long): Pair<Long, Long> =
        if (idA < idB) idA to idB else idB to idA

    private fun hasConfoundingOutcome(
        outcomes: List<OutcomeEventEntity>,
        from: Long,
        to: Long,
        params: AnalysisParams
    ): Boolean = outcomes.any { it.occurredAt in from..to && qualifiesOutcome(it, params) }

    private fun qualifiesOutcome(outcome: OutcomeEventEntity, params: AnalysisParams): Boolean =
        when (params.outcomeType) {
            OutcomeAnalysisType.GAS -> (outcome.gasLevel ?: 0) >= params.gasThreshold
            OutcomeAnalysisType.BRISTOL -> (outcome.bristolType ?: 0) >= params.bristolThreshold
        }

    private fun confidenceLevel(exposures: Int): ConfidenceLevel = when {
        exposures >= 15 -> ConfidenceLevel.HIGH
        exposures >= 5 -> ConfidenceLevel.MEDIUM
        else -> ConfidenceLevel.LOW
    }

    private fun formatMonthLabel(timestamp: Long): String =
        SimpleDateFormat("MMM", Locale.getDefault()).format(Date(timestamp))

    fun scoreLabel(score: Int): String = when {
        score >= 70 -> "High"
        score >= 40 -> "Medium"
        else -> "Low"
    }

    fun confidenceLabel(level: ConfidenceLevel): String = when (level) {
        ConfidenceLevel.HIGH -> "High"
        ConfidenceLevel.MEDIUM -> "Medium"
        ConfidenceLevel.LOW -> "Low"
    }

    companion object {
        const val MIN_BASELINE_EXPOSURES = 3
        const val MAX_TREND_MONTHS = 24
    }
}
