package com.intolerance.tracker.domain.analysis

import com.intolerance.tracker.data.local.entity.MealEventEntity
import com.intolerance.tracker.data.local.entity.OutcomeEventEntity

// Classifies each meal once. CorrelationEngine's ingredient and pair results are tallies of this classification.

internal enum class ExposureOutcome {
    SYMPTOM, CLEAR, EXCLUDED
}

internal class Tally {
    var symptom = 0
    var clear = 0
    var excluded = 0

    fun add(outcome: ExposureOutcome) {
        when (outcome) {
            ExposureOutcome.SYMPTOM -> symptom++
            ExposureOutcome.CLEAR -> clear++
            ExposureOutcome.EXCLUDED -> excluded++
        }
    }
}

internal class ClassifiedMeal(
    val meal: MealEventEntity,
    val ingredients: Set<Long>,
    val outcome: ExposureOutcome
)

internal class AnalysisContext(
    val meals: List<ClassifiedMeal>,
    val attributions: List<OutcomeAttribution>,
    val symptomTotal: Int,
    val clearTotal: Int
)

internal fun buildContext(
    mealsWithIngredients: List<Pair<MealEventEntity, List<Long>>>,
    outcomes: List<OutcomeEventEntity>,
    params: AnalysisParams
): AnalysisContext {
    val inRange = { timestamp: Long -> timestamp in params.fromTimestamp..params.toTimestamp }
    val meals = mealsWithIngredients.filter { (meal, _) -> inRange(meal.occurredAt) }
    val allOutcomes = outcomes.filter { inRange(it.occurredAt) }
    val qualifying = allOutcomes.filter { qualifiesOutcome(it, params) }

    val attributions = buildOutcomeAttributions(meals.map { it.first }, qualifying, params)
    val primaryIds = attributions.mapTo(HashSet()) { it.primaryMeal.id }
    val confoundingIds = attributions.flatMapTo(HashSet()) { a -> a.confoundingMeals.map { it.id } }

    val (windowMin, windowMax) = windowBoundsHours(params)
    // Proof the diary was in use: meal logs, plus outcome logs of the analysed kind only
    // (a stool-only log says nothing about gas, and vice versa). A sub-threshold log is CLEAR evidence.
    val loggedTimes = (
        meals.map { it.first.occurredAt } +
            allOutcomes.filter { recordsOutcomeType(it, params) }.map { it.occurredAt }
        )
        .sorted()
        .toLongArray()

    // Every meal in a qualifying outcome's band is either its primary meal or a confounding one.
    val classified = meals.map { (meal, ids) ->
        val outcome = when {
            meal.id in primaryIds -> ExposureOutcome.SYMPTOM
            meal.id in confoundingIds -> ExposureOutcome.EXCLUDED
            meal.occurredAt + windowMax * MS_PER_HOUR > params.toTimestamp -> ExposureOutcome.EXCLUDED
            !hasLogBetween(
                loggedTimes,
                meal.occurredAt + windowMin * MS_PER_HOUR,
                meal.occurredAt + (windowMax + CorrelationEngine.ENGAGEMENT_GRACE_HOURS) * MS_PER_HOUR
            ) -> ExposureOutcome.EXCLUDED
            else -> ExposureOutcome.CLEAR
        }
        ClassifiedMeal(meal, ids.toSet(), outcome)
    }
    return AnalysisContext(
        meals = classified,
        attributions = attributions,
        symptomTotal = classified.count { it.outcome == ExposureOutcome.SYMPTOM },
        clearTotal = classified.count { it.outcome == ExposureOutcome.CLEAR }
    )
}

internal fun ingredientTallies(context: AnalysisContext): Map<Long, Tally> {
    val tallies = HashMap<Long, Tally>()
    context.meals.forEach { classified ->
        classified.ingredients.forEach { id ->
            tallies.getOrPut(id) { Tally() }.add(classified.outcome)
        }
    }
    return tallies
}

internal fun computeStats(tally: Tally, context: AnalysisContext): ExposureStats {
    val withSymptom = tally.symptom
    val withClear = tally.clear
    val withoutSymptom = context.symptomTotal - withSymptom
    val withoutClear = context.clearTotal - withClear
    val withTotal = withSymptom + withClear
    val withoutTotal = withoutSymptom + withoutClear

    val rateWith = if (withTotal == 0) 0.0 else withSymptom.toDouble() / withTotal
    val rateWithout = if (withoutTotal == 0) null else withoutSymptom.toDouble() / withoutTotal
    val (ciLow, ciHigh) = WilsonInterval.bounds(withSymptom, withTotal)
    val lift = rateWithout?.let { rateWith - it }

    val tooFewMeals = withTotal < CorrelationEngine.MIN_GROUP_MEALS ||
        withoutTotal < CorrelationEngine.MIN_GROUP_MEALS
    val evidence = if (rateWithout == null || lift == null || tooFewMeals) {
        EvidenceLevel.INSUFFICIENT
    } else when {
        withTotal < CorrelationEngine.ESTABLISHED_MEALS -> EvidenceLevel.EARLY
        lift >= CorrelationEngine.STRONG_LIFT && ciLow > rateWithout -> EvidenceLevel.STRONG
        lift < CorrelationEngine.NO_LINK_LIFT -> EvidenceLevel.NO_LINK
        else -> EvidenceLevel.EMERGING
    }

    return ExposureStats(
        withSymptom = withSymptom,
        withClear = withClear,
        withoutSymptom = withoutSymptom,
        withoutClear = withoutClear,
        rateWith = rateWith,
        rateWithout = rateWithout,
        ciLow = ciLow,
        ciHigh = ciHigh,
        lift = lift,
        evidence = evidence,
        rankScore = ciLow - (rateWithout ?: rateWith)
    )
}

internal fun buildOutcomeAttributions(
    meals: List<MealEventEntity>,
    qualifyingOutcomes: List<OutcomeEventEntity>,
    params: AnalysisParams
): List<OutcomeAttribution> {
    val sortedMeals = meals.sortedBy { it.occurredAt }
    return qualifyingOutcomes.mapNotNull { outcome ->
        val band = bandForOutcome(outcome, params)
        val candidates = sortedMeals.filter { meal -> outcomeMatchesMeal(meal, outcome, params) }
        if (candidates.isEmpty()) return@mapNotNull null
        val primaryMeal = candidates.minWith(
            compareBy<MealEventEntity> { midpointDistance(it, outcome, band) }
                .thenBy { it.occurredAt }
        )
        OutcomeAttribution(
            outcome = outcome,
            primaryMeal = primaryMeal,
            confoundingMeals = candidates.filter { it.id != primaryMeal.id },
            band = band
        )
    }
}
