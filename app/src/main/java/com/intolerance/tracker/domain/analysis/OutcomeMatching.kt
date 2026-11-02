package com.intolerance.tracker.domain.analysis

import com.intolerance.tracker.data.local.entity.MealEventEntity
import com.intolerance.tracker.data.local.entity.OutcomeEventEntity
import com.intolerance.tracker.domain.model.BristolScale
import kotlin.math.abs

// Stateless helpers used by CorrelationEngine: which meal an outcome belongs to, and when.

internal const val MS_PER_HOUR = 3_600_000L

/** Earliest start / latest end (hours after a meal) of any window that can qualify an outcome. */
internal fun windowBoundsHours(params: AnalysisParams): Pair<Int, Int> = when (params.outcomeType) {
    OutcomeAnalysisType.GAS -> params.gasBand.minHours to params.gasBand.maxHours
    OutcomeAnalysisType.BRISTOL -> {
        val bands = (BristolScale.TYPE_MIN..BristolScale.TYPE_MAX)
            .filter { BristolScale.isSymptom(it, params.bristolThreshold) }
            .map { AnalysisWindowDefaults.bandForBristolType(it, params.bristolBands) }
        bands.minOf { it.minHours } to bands.maxOf { it.maxHours }
    }
}

/** Whether [outcome] says anything about the analysed symptom (a gas-only log says nothing about stools). */
internal fun recordsOutcomeType(outcome: OutcomeEventEntity, params: AnalysisParams): Boolean =
    when (params.outcomeType) {
        OutcomeAnalysisType.GAS -> outcome.gasLevel != null
        OutcomeAnalysisType.BRISTOL -> outcome.bristolType != null
    }

internal fun hasLogBetween(sortedTimes: LongArray, start: Long, end: Long): Boolean {
    var index = sortedTimes.binarySearch(start)
    if (index < 0) index = -index - 1
    return index < sortedTimes.size && sortedTimes[index] <= end
}

internal fun outcomeMatchesMeal(
    meal: MealEventEntity,
    outcome: OutcomeEventEntity,
    params: AnalysisParams
): Boolean {
    val band = bandForOutcome(outcome, params)
    val start = meal.occurredAt + band.minHours * MS_PER_HOUR
    val end = meal.occurredAt + band.maxHours * MS_PER_HOUR
    return outcome.occurredAt in start..end
}

internal fun bandForOutcome(outcome: OutcomeEventEntity, params: AnalysisParams): TimeBand =
    when (params.outcomeType) {
        OutcomeAnalysisType.GAS -> params.gasBand
        OutcomeAnalysisType.BRISTOL -> AnalysisWindowDefaults.bandForBristolType(
            outcome.bristolType ?: 0,
            params.bristolBands
        )
    }

internal fun midpointDistance(
    meal: MealEventEntity,
    outcome: OutcomeEventEntity,
    band: TimeBand
): Double = abs(delayHoursFromMeal(meal, outcome) - AnalysisWindowDefaults.bandMidpointHours(band))

internal fun delayHoursFromMeal(meal: MealEventEntity, outcome: OutcomeEventEntity): Double =
    (outcome.occurredAt - meal.occurredAt) / MS_PER_HOUR.toDouble()

internal fun qualifiesOutcome(outcome: OutcomeEventEntity, params: AnalysisParams): Boolean =
    when (params.outcomeType) {
        OutcomeAnalysisType.GAS -> (outcome.gasLevel ?: 0) >= params.gasThreshold
        OutcomeAnalysisType.BRISTOL -> outcome.bristolType?.let {
            BristolScale.isSymptom(it, params.bristolThreshold)
        } ?: false
    }
