package com.intolerance.tracker.domain.analysis

import com.intolerance.tracker.data.local.entity.MealEventEntity
import com.intolerance.tracker.data.local.entity.OutcomeEventEntity
import com.intolerance.tracker.domain.model.GasSeverity
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

/** How strongly the diary supports a link between an ingredient and symptoms. */
enum class EvidenceLevel {
    /** Fewer than [CorrelationEngine.MIN_GROUP_MEALS] meals with or without the ingredient. */
    INSUFFICIENT,
    /** Enough meals to look, too few to trust. */
    EARLY,
    /** Symptoms follow the ingredient more often, but not clearly beyond chance. */
    EMERGING,
    /** Clearly higher symptom rate with the ingredient than without it. */
    STRONG,
    /** Symptom rate with the ingredient is about the same as without it. */
    NO_LINK
}

/**
 * The with-vs-without 2x2 table (unit = meal) plus the numbers derived from it.
 * [rateWithout] and [lift] are null when no meal lacks the ingredient.
 */
data class ExposureStats(
    val withSymptom: Int,
    val withClear: Int,
    val withoutSymptom: Int,
    val withoutClear: Int,
    val rateWith: Double,
    val rateWithout: Double?,
    val ciLow: Double,
    val ciHigh: Double,
    val lift: Double?,
    val evidence: EvidenceLevel,
    val rankScore: Double
) {
    val withTotal: Int get() = withSymptom + withClear
    val withoutTotal: Int get() = withoutSymptom + withoutClear
}

data class SuspectResult(
    val ingredientId: Long,
    val ingredientName: String,
    val stats: ExposureStats,
    val averageOnsetHours: Double?,
    val onsetHistogram: List<Int>,
    val excludedCount: Int,
    val confoundingCount: Int = 0
) {
    val symptomCount: Int get() = stats.withSymptom
    val clearCount: Int get() = stats.withClear
    val totalExposures: Int get() = stats.withTotal
}

data class PairSuspectResult(
    val ingredientIdA: Long,
    val ingredientIdB: Long,
    val displayName: String,
    val stats: ExposureStats
) {
    val symptomCount: Int get() = stats.withSymptom
    val clearCount: Int get() = stats.withClear
    val totalExposures: Int get() = stats.withTotal
}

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
    val value: Double,
    val startMillis: Long = 0L
)

data class SuspectClearPoint(
    val label: String,
    val symptomCount: Int,
    val clearCount: Int
)

enum class TrendRange {
    THREE_MONTHS,
    SIX_MONTHS,
    TWELVE_MONTHS,
    ALL
}

private enum class ExposureOutcome {
    SYMPTOM, CLEAR, EXCLUDED
}

private class Tally {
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

private class ClassifiedMeal(
    val meal: MealEventEntity,
    val ingredients: Set<Long>,
    val outcome: ExposureOutcome
)

private class AnalysisContext(
    val meals: List<ClassifiedMeal>,
    val attributions: List<OutcomeAttribution>,
    val symptomTotal: Int,
    val clearTotal: Int
)

internal data class OutcomeAttribution(
    val outcome: OutcomeEventEntity,
    val primaryMeal: MealEventEntity,
    val confoundingMeals: List<MealEventEntity>,
    val band: TimeBand
)

/**
 * Compares, within one person's diary, how often symptoms follow meals that contain an
 * ingredient against meals that do not (a case-crossover style N-of-1 comparison).
 * Every meal is classified once; ingredient and pair results are tallies of that classification.
 */
class CorrelationEngine {

    private val trendEngine = CorrelationTrendEngine()

    fun analyze(
        mealsWithIngredients: List<Pair<MealEventEntity, List<Long>>>,
        outcomes: List<OutcomeEventEntity>,
        ingredientNames: Map<Long, String>,
        params: AnalysisParams
    ): List<SuspectResult> {
        val context = buildContext(mealsWithIngredients, outcomes, params)
        val tallies = ingredientTallies(context)
        val ingredientsByMeal = context.meals.associate { it.meal.id to it.ingredients }

        val onsetDelays = HashMap<Long, MutableList<Double>>()
        val confoundedOutcomes = HashMap<Long, MutableSet<Long>>()
        context.attributions.forEach { attribution ->
            val delay = delayHoursFromMeal(attribution.primaryMeal, attribution.outcome)
            ingredientsByMeal[attribution.primaryMeal.id].orEmpty().forEach { id ->
                onsetDelays.getOrPut(id) { mutableListOf() }.add(delay)
            }
            attribution.confoundingMeals
                .flatMap { ingredientsByMeal[it.id].orEmpty() }
                .toSet()
                .forEach { id ->
                    confoundedOutcomes.getOrPut(id) { mutableSetOf() }.add(attribution.outcome.id)
                }
        }

        return tallies.mapNotNull { (ingredientId, tally) ->
            val name = ingredientNames[ingredientId] ?: return@mapNotNull null
            if (tally.symptom + tally.clear < 1) return@mapNotNull null
            val delays = onsetDelays[ingredientId].orEmpty()
            SuspectResult(
                ingredientId = ingredientId,
                ingredientName = name,
                stats = computeStats(tally, context),
                averageOnsetHours = delays.takeIf { it.isNotEmpty() }?.average(),
                onsetHistogram = OnsetHistogramBinner.buildHistogram(delays),
                excludedCount = tally.excluded,
                confoundingCount = confoundedOutcomes[ingredientId]?.size ?: 0
            )
        }.sortedWith(
            compareByDescending<SuspectResult> { it.stats.rankScore }
                .thenByDescending { it.totalExposures }
        )
    }

    fun analyzePairs(
        mealsWithIngredients: List<Pair<MealEventEntity, List<Long>>>,
        outcomes: List<OutcomeEventEntity>,
        ingredientNames: Map<Long, String>,
        params: AnalysisParams,
        minExposures: Int = MIN_PAIR_EXPOSURES
    ): List<PairSuspectResult> {
        val context = buildContext(mealsWithIngredients, outcomes, params)
        val singleLift = ingredientTallies(context).mapValues { (_, tally) ->
            computeStats(tally, context).lift ?: 0.0
        }

        val pairTallies = HashMap<Pair<Long, Long>, Tally>()
        context.meals.forEach { classified ->
            val ids = classified.ingredients.sorted()
            for (i in ids.indices) {
                for (j in i + 1 until ids.size) {
                    pairTallies.getOrPut(ids[i] to ids[j]) { Tally() }.add(classified.outcome)
                }
            }
        }

        return pairTallies.mapNotNull { (key, tally) ->
            val (idA, idB) = key
            val nameA = ingredientNames[idA] ?: return@mapNotNull null
            val nameB = ingredientNames[idB] ?: return@mapNotNull null
            if (tally.symptom + tally.clear < minExposures) return@mapNotNull null

            val stats = computeStats(tally, context)
            val pairLift = stats.lift
            val bestSingle = maxOf(singleLift[idA] ?: 0.0, singleLift[idB] ?: 0.0)
            if (pairLift != null && pairLift <= bestSingle + PAIR_EXTRA_LIFT) return@mapNotNull null

            PairSuspectResult(
                ingredientIdA = idA,
                ingredientIdB = idB,
                displayName = listOf(nameA, nameB).sorted().joinToString(" + "),
                stats = stats
            )
        }.sortedWith(
            compareByDescending<PairSuspectResult> { it.stats.rankScore }
                .thenByDescending { it.totalExposures }
        )
    }

    /**
     * Weekly share (0–100) of diary-active days that had a qualifying symptom.
     * Weeks without any log are omitted rather than plotted as zero.
     */
    fun computeWeeklySymptomTrend(
        meals: List<MealEventEntity>,
        outcomes: List<OutcomeEventEntity>,
        params: AnalysisParams
    ): List<TrendPoint> {
        val inRange = { timestamp: Long -> timestamp in params.fromTimestamp..params.toTimestamp }
        val rangedOutcomes = outcomes.filter { inRange(it.occurredAt) }
        val active = meals.filter { inRange(it.occurredAt) }.map { it.occurredAt } +
            rangedOutcomes.map { it.occurredAt }
        val symptoms = rangedOutcomes.filter { qualifiesOutcome(it, params) }.map { it.occurredAt }
        return trendEngine.computeWeeklySymptomShare(active, symptoms)
    }

    /** Meals with the ingredient per calendar month, split into symptom-followed and clear. */
    fun computeMonthlyExposureTrend(
        ingredientId: Long,
        mealsWithIngredients: List<Pair<MealEventEntity, List<Long>>>,
        outcomes: List<OutcomeEventEntity>,
        params: AnalysisParams,
        months: Int,
        now: Long = System.currentTimeMillis()
    ): List<SuspectClearPoint> {
        val context = buildContext(mealsWithIngredients, outcomes, params)
        val exposures = context.meals.filter { ingredientId in it.ingredients }
        val format = SimpleDateFormat(if (months > 12) "MMM yy" else "MMM", Locale.getDefault())
        return (months - 1 downTo 0).map { offset ->
            val start = monthStart(now, -offset)
            val end = monthStart(now, -offset + 1) - 1
            val inMonth = exposures.filter { it.meal.occurredAt in start..end }
            SuspectClearPoint(
                label = format.format(Date(start)),
                symptomCount = inMonth.count { it.outcome == ExposureOutcome.SYMPTOM },
                clearCount = inMonth.count { it.outcome == ExposureOutcome.CLEAR }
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

    private fun monthStart(now: Long, monthOffset: Int): Long {
        val calendar = Calendar.getInstance()
        calendar.timeInMillis = now
        calendar.set(Calendar.DAY_OF_MONTH, 1)
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        calendar.add(Calendar.MONTH, monthOffset)
        return calendar.timeInMillis
    }

    private fun buildContext(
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
        val loggedTimes = (meals.map { it.first.occurredAt } + allOutcomes.map { it.occurredAt })
            .sorted()
            .toLongArray()

        val classified = meals.map { (meal, ids) ->
            val outcome = when {
                meal.id in primaryIds -> ExposureOutcome.SYMPTOM
                meal.id in confoundingIds -> ExposureOutcome.EXCLUDED
                allOutcomes.any { outcomeMatchesMeal(meal, it, params) } -> ExposureOutcome.EXCLUDED
                meal.occurredAt + windowMax * MS_PER_HOUR > params.toTimestamp -> ExposureOutcome.EXCLUDED
                !hasLogBetween(
                    loggedTimes,
                    meal.occurredAt + windowMin * MS_PER_HOUR,
                    meal.occurredAt + (windowMax + ENGAGEMENT_GRACE_HOURS) * MS_PER_HOUR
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

    private fun ingredientTallies(context: AnalysisContext): Map<Long, Tally> {
        val tallies = HashMap<Long, Tally>()
        context.meals.forEach { classified ->
            classified.ingredients.forEach { id ->
                tallies.getOrPut(id) { Tally() }.add(classified.outcome)
            }
        }
        return tallies
    }

    private fun computeStats(tally: Tally, context: AnalysisContext): ExposureStats {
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

        val evidence = if (rateWithout == null || lift == null ||
            withTotal < MIN_GROUP_MEALS || withoutTotal < MIN_GROUP_MEALS
        ) {
            EvidenceLevel.INSUFFICIENT
        } else when {
            withTotal < ESTABLISHED_MEALS -> EvidenceLevel.EARLY
            lift >= STRONG_LIFT && ciLow > rateWithout -> EvidenceLevel.STRONG
            lift < NO_LINK_LIFT -> EvidenceLevel.NO_LINK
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

    private fun buildOutcomeAttributions(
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

    /** Earliest start / latest end (hours after a meal) of any window that can qualify an outcome. */
    private fun windowBoundsHours(params: AnalysisParams): Pair<Int, Int> = when (params.outcomeType) {
        OutcomeAnalysisType.GAS -> params.gasBand.minHours to params.gasBand.maxHours
        OutcomeAnalysisType.BRISTOL -> {
            val bands = (params.bristolThreshold.coerceIn(1, 7)..7).map {
                AnalysisWindowDefaults.bandForBristolType(it, params.bristolBands)
            }
            bands.minOf { it.minHours } to bands.maxOf { it.maxHours }
        }
    }

    private fun hasLogBetween(sortedTimes: LongArray, start: Long, end: Long): Boolean {
        var index = sortedTimes.binarySearch(start)
        if (index < 0) index = -index - 1
        return index < sortedTimes.size && sortedTimes[index] <= end
    }

    private fun outcomeMatchesMeal(
        meal: MealEventEntity,
        outcome: OutcomeEventEntity,
        params: AnalysisParams
    ): Boolean {
        val band = bandForOutcome(outcome, params)
        val start = meal.occurredAt + band.minHours * MS_PER_HOUR
        val end = meal.occurredAt + band.maxHours * MS_PER_HOUR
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

    private fun midpointDistance(
        meal: MealEventEntity,
        outcome: OutcomeEventEntity,
        band: TimeBand
    ): Double = abs(delayHoursFromMeal(meal, outcome) - AnalysisWindowDefaults.bandMidpointHours(band))

    private fun delayHoursFromMeal(meal: MealEventEntity, outcome: OutcomeEventEntity): Double =
        (outcome.occurredAt - meal.occurredAt) / MS_PER_HOUR.toDouble()

    private fun qualifiesOutcome(outcome: OutcomeEventEntity, params: AnalysisParams): Boolean =
        when (params.outcomeType) {
            OutcomeAnalysisType.GAS -> (outcome.gasLevel ?: 0) >= params.gasThreshold
            OutcomeAnalysisType.BRISTOL -> (outcome.bristolType ?: 0) >= params.bristolThreshold
        }

    companion object {
        const val MIN_GROUP_MEALS = 3
        const val ESTABLISHED_MEALS = 5
        const val MIN_PAIR_EXPOSURES = 3
        const val STRONG_LIFT = 0.20
        const val NO_LINK_LIFT = 0.10
        const val PAIR_EXTRA_LIFT = 0.10
        const val ENGAGEMENT_GRACE_HOURS = 12
        const val MAX_TREND_MONTHS = 24
        private const val MS_PER_HOUR = 3_600_000L
    }
}
