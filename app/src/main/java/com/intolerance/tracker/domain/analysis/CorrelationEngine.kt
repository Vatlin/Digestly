package com.intolerance.tracker.domain.analysis

import com.intolerance.tracker.data.local.entity.MealEventEntity
import com.intolerance.tracker.data.local.entity.OutcomeEventEntity
import com.intolerance.tracker.domain.model.GasSeverity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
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
    val confoundingCount: Int = 0,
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
    val gasBand: TimeBand = AnalysisWindowDefaults.DEFAULT_GAS_BAND,
    val bristolBands: Array<TimeBand> = AnalysisWindowDefaults.defaultBristolBands(),
    val outcomeType: OutcomeAnalysisType = OutcomeAnalysisType.GAS,
    val gasThreshold: Int = GasSeverity.DEFAULT_THRESHOLD,
    val bristolThreshold: Int = 5,
    val fromTimestamp: Long = 0L,
    val toTimestamp: Long = Long.MAX_VALUE
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as AnalysisParams
        return gasBand == other.gasBand &&
            bristolBands.contentEquals(other.bristolBands) &&
            outcomeType == other.outcomeType &&
            gasThreshold == other.gasThreshold &&
            bristolThreshold == other.bristolThreshold &&
            fromTimestamp == other.fromTimestamp &&
            toTimestamp == other.toTimestamp
    }

    override fun hashCode(): Int {
        var result = gasBand.hashCode()
        result = 31 * result + bristolBands.contentHashCode()
        result = 31 * result + outcomeType.hashCode()
        result = 31 * result + gasThreshold
        result = 31 * result + bristolThreshold
        result = 31 * result + fromTimestamp.hashCode()
        result = 31 * result + toTimestamp.hashCode()
        return result
    }
}

data class TrendPoint(
    val label: String,
    val value: Double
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

internal data class OutcomeAttribution(
    val outcome: OutcomeEventEntity,
    val primaryMeal: MealEventEntity,
    val confoundingMeals: List<MealEventEntity>,
    val band: TimeBand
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
        val attributions = buildOutcomeAttributions(filteredMeals, filteredOutcomes, params)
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
                attributions = attributions,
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
        val attributions = buildOutcomeAttributions(filteredMeals, filteredOutcomes, params)
        val mealIngredients = filteredMeals.associate { (meal, ids) -> meal.id to ids.toSet() }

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

            val suspectOutcomes = mutableSetOf<Long>()
            val confoundingOutcomes = mutableSetOf<Long>()
            attributions.forEach { attribution ->
                val primaryIds = mealIngredients[attribution.primaryMeal.id].orEmpty()
                val pairInPrimary = idA in primaryIds && idB in primaryIds
                if (pairInPrimary) {
                    suspectOutcomes.add(attribution.outcome.id)
                } else {
                    val pairInConfounding = attribution.confoundingMeals.any { meal ->
                        val ids = mealIngredients[meal.id].orEmpty()
                        idA in ids && idB in ids
                    }
                    if (pairInConfounding) {
                        confoundingOutcomes.add(attribution.outcome.id)
                    }
                }
            }
            confoundingOutcomes.removeAll(suspectOutcomes)

            var clearCount = 0
            meals.forEach { meal ->
                if (isMealInAttribution(meal, attributions)) return@forEach
                when (classifyMealExposure(meal, filteredOutcomes, allOutcomes, params)) {
                    ExposureOutcome.CLEAR -> clearCount++
                    ExposureOutcome.EXCLUDED -> Unit
                    ExposureOutcome.SUSPECT -> Unit
                }
            }

            val suspectCount = suspectOutcomes.size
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

    fun computeDailyIntensityTrend(
        outcomes: List<OutcomeEventEntity>,
        outcomeType: OutcomeAnalysisType,
        windowStart: Long,
        windowEnd: Long
    ): List<TrendPoint> = trendEngine.computeDailyIntensityTrend(
        outcomes, outcomeType, windowStart, windowEnd
    )

    fun computeBaselineComparison(
        ingredientId: Long,
        mealsWithIngredients: List<Pair<MealEventEntity, List<Long>>>,
        outcomes: List<OutcomeEventEntity>,
        params: AnalysisParams
    ): BaselineComparison? {
        val (filteredMeals, filteredOutcomes, allOutcomes) = filterAnalysisInputs(
            mealsWithIngredients, outcomes, params
        )
        val attributions = buildOutcomeAttributions(filteredMeals, filteredOutcomes, params)
        val mealIngredients = filteredMeals.associate { (meal, ids) -> meal.id to ids.toSet() }

        var withSuspect = 0
        var withClear = 0
        var withoutSuspect = 0
        var withoutClear = 0

        filteredMeals.forEach { (meal, ids) ->
            val containsIngredient = ingredientId in ids
            val exposure = classifyIngredientMealExposure(
                meal = meal,
                ingredientId = ingredientId,
                mealIngredients = mealIngredients,
                attributions = attributions,
                qualifyingOutcomes = filteredOutcomes,
                allOutcomes = allOutcomes,
                params = params
            )
            when (exposure) {
                ExposureOutcome.SUSPECT -> {
                    if (containsIngredient) withSuspect++ else withoutSuspect++
                }
                ExposureOutcome.CLEAR -> {
                    if (containsIngredient) withClear++ else withoutClear++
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
        val attributions = buildOutcomeAttributions(filteredMeals, filteredOutcomes, params)
        val mealIngredients = filteredMeals.associate { (meal, ids) -> meal.id to ids.toSet() }

        val now = System.currentTimeMillis()
        val monthMs = 30L * 24 * 60 * 60 * 1000
        return (months - 1 downTo 0).map { offset ->
            val start = now - (offset + 1) * monthMs
            val end = now - offset * monthMs
            val monthAttributions = attributions.filter { it.outcome.occurredAt in start..end }
            val suspectOutcomes = monthAttributions
                .filter { ingredientId in mealIngredients[it.primaryMeal.id].orEmpty() }
                .map { it.outcome.id }
                .toSet()
                .size
            var clearCount = 0

            filteredMeals
                .filter { (meal, ids) ->
                    meal.occurredAt in start..end && ingredientId in ids
                }
                .forEach { (meal, _) ->
                    if (isMealInAttribution(meal, monthAttributions)) return@forEach
                    when (classifyMealExposure(meal, filteredOutcomes, allOutcomes, params)) {
                        ExposureOutcome.CLEAR -> clearCount++
                        else -> Unit
                    }
                }

            SuspectClearPoint(
                label = formatMonthLabel(start),
                suspectCount = suspectOutcomes,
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

    private fun buildOutcomeAttributions(
        mealsWithIngredients: List<Pair<MealEventEntity, List<Long>>>,
        qualifyingOutcomes: List<OutcomeEventEntity>,
        params: AnalysisParams
    ): List<OutcomeAttribution> {
        val allMeals = mealsWithIngredients.map { it.first }.sortedBy { it.occurredAt }
        return qualifyingOutcomes.mapNotNull { outcome ->
            val band = bandForOutcome(outcome, params)
            val candidates = allMeals.filter { meal -> outcomeMatchesMeal(meal, outcome, params) }
            if (candidates.isEmpty()) return@mapNotNull null
            val primaryMeal = selectPrimaryMeal(candidates, outcome, band)
            val confoundingMeals = candidates.filter { it.id != primaryMeal.id }
            OutcomeAttribution(
                outcome = outcome,
                primaryMeal = primaryMeal,
                confoundingMeals = confoundingMeals,
                band = band
            )
        }
    }

    private fun computeForIngredient(
        ingredientId: Long,
        ingredientName: String,
        mealsWithIngredients: List<Pair<MealEventEntity, List<Long>>>,
        qualifyingOutcomes: List<OutcomeEventEntity>,
        allOutcomes: List<OutcomeEventEntity>,
        sourceOutcomes: List<OutcomeEventEntity>,
        attributions: List<OutcomeAttribution>,
        params: AnalysisParams
    ): SuspectResult {
        val exposureMeals = mealsWithIngredients.filter { (_, ids) -> ingredientId in ids }
        val mealIngredients = mealsWithIngredients.associate { (meal, ids) -> meal.id to ids.toSet() }

        val suspectOutcomeIds = mutableSetOf<Long>()
        val confoundingOutcomeIds = mutableSetOf<Long>()
        val onsetDelays = mutableListOf<Double>()

        attributions.forEach { attribution ->
            val primaryIds = mealIngredients[attribution.primaryMeal.id].orEmpty()
            if (ingredientId in primaryIds) {
                suspectOutcomeIds.add(attribution.outcome.id)
                onsetDelays.add(delayHoursFromMeal(attribution.primaryMeal, attribution.outcome))
            }
            if (attribution.confoundingMeals.any { meal ->
                    ingredientId in mealIngredients[meal.id].orEmpty()
                }) {
                confoundingOutcomeIds.add(attribution.outcome.id)
            }
        }

        var clearCount = 0
        var excludedCount = 0
        exposureMeals.forEach { (meal, _) ->
            when (
                classifyIngredientMealExposure(
                    meal = meal,
                    ingredientId = ingredientId,
                    mealIngredients = mealIngredients,
                    attributions = attributions,
                    qualifyingOutcomes = qualifyingOutcomes,
                    allOutcomes = allOutcomes,
                    params = params
                )
            ) {
                ExposureOutcome.CLEAR -> clearCount++
                ExposureOutcome.EXCLUDED -> excludedCount++
                ExposureOutcome.SUSPECT -> Unit
            }
        }

        val suspectCount = suspectOutcomeIds.size
        val metrics = computeExposureScore(
            suspectCount = suspectCount,
            clearCount = clearCount
        )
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
            onsetHistogram = OnsetHistogramBinner.buildHistogram(onsetDelays),
            excludedCount = excludedCount,
            confoundingCount = confoundingOutcomeIds.size,
            baselineComparison = baseline
        )
    }

    private fun classifyIngredientMealExposure(
        meal: MealEventEntity,
        ingredientId: Long,
        mealIngredients: Map<Long, Set<Long>>,
        attributions: List<OutcomeAttribution>,
        qualifyingOutcomes: List<OutcomeEventEntity>,
        allOutcomes: List<OutcomeEventEntity>,
        params: AnalysisParams
    ): ExposureOutcome {
        if (ingredientId !in mealIngredients[meal.id].orEmpty()) {
            return ExposureOutcome.CLEAR
        }
        if (isMealPrimaryForIngredient(meal, ingredientId, mealIngredients, attributions)) {
            return ExposureOutcome.SUSPECT
        }
        if (isMealConfoundingForIngredient(meal, ingredientId, mealIngredients, attributions)) {
            return ExposureOutcome.EXCLUDED
        }
        return classifyMealExposure(meal, qualifyingOutcomes, allOutcomes, params)
    }

    private fun isMealPrimaryForIngredient(
        meal: MealEventEntity,
        ingredientId: Long,
        mealIngredients: Map<Long, Set<Long>>,
        attributions: List<OutcomeAttribution>
    ): Boolean = attributions.any { attribution ->
        attribution.primaryMeal.id == meal.id &&
            ingredientId in mealIngredients[meal.id].orEmpty()
    }

    private fun isMealConfoundingForIngredient(
        meal: MealEventEntity,
        ingredientId: Long,
        mealIngredients: Map<Long, Set<Long>>,
        attributions: List<OutcomeAttribution>
    ): Boolean = attributions.any { attribution ->
        attribution.confoundingMeals.any { it.id == meal.id } &&
            ingredientId in mealIngredients[meal.id].orEmpty()
    }

    private fun isMealInAttribution(
        meal: MealEventEntity,
        attributions: List<OutcomeAttribution>
    ): Boolean = attributions.any { attribution ->
        attribution.primaryMeal.id == meal.id ||
            attribution.confoundingMeals.any { it.id == meal.id }
    }

    private fun classifyMealExposure(
        meal: MealEventEntity,
        qualifyingOutcomes: List<OutcomeEventEntity>,
        allOutcomes: List<OutcomeEventEntity>,
        params: AnalysisParams
    ): ExposureOutcome {
        val matchingQualifying = qualifyingOutcomes.filter { outcome ->
            outcomeMatchesMeal(meal, outcome, params)
        }
        if (matchingQualifying.isNotEmpty()) {
            return ExposureOutcome.SUSPECT
        }

        val hasAnyInBand = allOutcomes.any { outcome ->
            outcomeMatchesMeal(meal, outcome, params)
        }
        return if (!hasAnyInBand) {
            ExposureOutcome.CLEAR
        } else {
            ExposureOutcome.EXCLUDED
        }
    }

    private fun outcomeMatchesMeal(
        meal: MealEventEntity,
        outcome: OutcomeEventEntity,
        params: AnalysisParams
    ): Boolean {
        val band = bandForOutcome(outcome, params)
        val start = meal.occurredAt + band.minHours * 3_600_000L
        val end = meal.occurredAt + band.maxHours * 3_600_000L
        return outcome.occurredAt in start..end
    }

    private fun bandForOutcome(outcome: OutcomeEventEntity, params: AnalysisParams): TimeBand =
        when (params.outcomeType) {
            OutcomeAnalysisType.GAS -> params.gasBand
            OutcomeAnalysisType.BRISTOL -> AnalysisWindowDefaults.bandForBristolType(
                outcome.bristolType ?: 0,
                params.bristolBands
            )
        }

    private fun selectPrimaryMeal(
        candidates: List<MealEventEntity>,
        outcome: OutcomeEventEntity,
        band: TimeBand
    ): MealEventEntity = candidates.minWith(
        compareBy<MealEventEntity> { midpointDistance(it, outcome, band) }
            .thenBy { it.occurredAt }
    )

    private fun selectDominantOutcome(
        meal: MealEventEntity,
        matches: List<OutcomeEventEntity>,
        params: AnalysisParams
    ): OutcomeEventEntity? {
        if (matches.isEmpty()) return null
        return matches.minWith(
            compareByDescending<OutcomeEventEntity> { outcomeSeverity(it, params) }
                .thenBy { midpointDistance(meal, it, bandForOutcome(it, params)) }
                .thenBy { it.occurredAt }
        )
    }

    private fun outcomeSeverity(outcome: OutcomeEventEntity, params: AnalysisParams): Int =
        when (params.outcomeType) {
            OutcomeAnalysisType.GAS -> outcome.gasLevel ?: 0
            OutcomeAnalysisType.BRISTOL -> {
                val type = outcome.bristolType ?: 0
                if (params.bristolThreshold <= 3) {
                    Int.MAX_VALUE - type
                } else {
                    type
                }
            }
        }

    private fun midpointDistance(
        meal: MealEventEntity,
        outcome: OutcomeEventEntity,
        band: TimeBand
    ): Double = abs(delayHoursFromMeal(meal, outcome) - AnalysisWindowDefaults.bandMidpointHours(band))

    private fun delayHoursFromMeal(meal: MealEventEntity, outcome: OutcomeEventEntity): Double =
        (outcome.occurredAt - meal.occurredAt) / 3_600_000.0

    private fun computeExposureScore(
        suspectCount: Int,
        clearCount: Int
    ): ExposureScore {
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
