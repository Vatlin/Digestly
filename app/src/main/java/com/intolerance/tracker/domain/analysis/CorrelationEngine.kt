package com.intolerance.tracker.domain.analysis

import com.intolerance.tracker.data.local.entity.MealEventEntity
import com.intolerance.tracker.data.local.entity.OutcomeEventEntity
import com.intolerance.tracker.domain.model.GasSeverity
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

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

/** With-vs-without stats for a FODMAP group: a meal counts as "with" when any of its ingredients carries the group. */
data class GroupSuspectResult(
    val group: String,
    val stats: ExposureStats
)

data class AnalysisParams(
    val gasBand: TimeBand = AnalysisWindowDefaults.DEFAULT_GAS_BAND,
    val bristolBands: Array<TimeBand> = AnalysisWindowDefaults.defaultBristolBands(),
    val outcomeType: OutcomeAnalysisType = OutcomeAnalysisType.GAS,
    val gasThreshold: Int = GasSeverity.DEFAULT_THRESHOLD,
    val bristolThreshold: Int = 5,
    val fromTimestamp: Long = 0L,
    /**
     * End of the analysed window; production passes the current time. Required, because
     * `Long.MAX_VALUE` disables the guard that keeps still-maturing meals out of the "clear" group.
     */
    val toTimestamp: Long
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
     * Same comparison as [analyze], pooled by FODMAP group: onion, garlic and wheat all add to "fructans",
     * so a group reaches a verdict with far fewer meals than any single ingredient.
     */
    fun analyzeGroups(
        mealsWithIngredients: List<Pair<MealEventEntity, List<Long>>>,
        outcomes: List<OutcomeEventEntity>,
        ingredientGroups: Map<Long, Set<String>>,
        params: AnalysisParams
    ): List<GroupSuspectResult> {
        val context = buildContext(mealsWithIngredients, outcomes, params)
        val tallies = HashMap<String, Tally>()
        context.meals.forEach { classified ->
            classified.ingredients
                .flatMapTo(HashSet()) { ingredientGroups[it].orEmpty() }
                .forEach { group -> tallies.getOrPut(group) { Tally() }.add(classified.outcome) }
        }
        return tallies
            .filterValues { it.symptom + it.clear > 0 }
            .map { (group, tally) -> GroupSuspectResult(group, computeStats(tally, context)) }
            .sortedWith(
                compareByDescending<GroupSuspectResult> { it.stats.rankScore }
                    .thenByDescending { it.stats.withTotal }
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

    companion object {
        const val MIN_GROUP_MEALS = 3
        const val ESTABLISHED_MEALS = 5
        const val MIN_PAIR_EXPOSURES = 3
        const val STRONG_LIFT = 0.20
        const val NO_LINK_LIFT = 0.10
        const val PAIR_EXTRA_LIFT = 0.10
        const val ENGAGEMENT_GRACE_HOURS = 12
        const val MAX_TREND_MONTHS = 24
    }
}
