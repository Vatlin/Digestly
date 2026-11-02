package com.intolerance.tracker.data.repository

import com.intolerance.tracker.data.local.dao.IngredientDao
import com.intolerance.tracker.data.local.dao.MealDao
import com.intolerance.tracker.data.local.dao.OutcomeDao
import com.intolerance.tracker.data.local.entity.MealEventEntity
import com.intolerance.tracker.data.local.entity.OutcomeEventEntity
import com.intolerance.tracker.data.preferences.DateRangeFilter
import com.intolerance.tracker.domain.analysis.OutcomeAnalysisType
import com.intolerance.tracker.data.preferences.SettingsRepository
import com.intolerance.tracker.domain.analysis.AnalysisParams
import com.intolerance.tracker.domain.analysis.CorrelationEngine
import com.intolerance.tracker.domain.analysis.GroupSuspectResult
import com.intolerance.tracker.domain.fodmap.FodmapSubgroupGroups
import com.intolerance.tracker.domain.analysis.PairSuspectResult
import com.intolerance.tracker.domain.analysis.SuspectClearPoint
import com.intolerance.tracker.domain.analysis.SuspectResult
import com.intolerance.tracker.domain.analysis.TrendPoint
import com.intolerance.tracker.domain.analysis.TrendRange
import com.intolerance.tracker.domain.analysis.TimeBand
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

private data class AnalysisInputs(
    val mealsWithIngredients: List<Pair<MealEventEntity, List<Long>>>,
    val outcomes: List<OutcomeEventEntity>,
    val ingredientNames: Map<Long, String>,
    val ingredientGroups: Map<Long, Set<String>>,
    val params: AnalysisParams
)

/** Everything the analysis list screen shows, computed from one load of the diary. */
data class AnalysisOverview(
    val suspects: List<SuspectResult>,
    val pairSuspects: List<PairSuspectResult>,
    val groupSuspects: List<GroupSuspectResult>,
    val symptomTrend: List<TrendPoint>
)

@Singleton
class AnalysisRepository @Inject constructor(
    private val mealDao: MealDao,
    private val outcomeDao: OutcomeDao,
    private val ingredientDao: IngredientDao,
    private val settingsRepository: SettingsRepository,
    private val correlationEngine: CorrelationEngine
) {

    suspend fun runAnalysis(outcomeType: OutcomeAnalysisType): List<SuspectResult> {
        val inputs = loadAnalysisInputs(outcomeType)
        return correlationEngine.analyze(
            inputs.mealsWithIngredients,
            inputs.outcomes,
            inputs.ingredientNames,
            inputs.params
        )
    }

    suspend fun runOverview(outcomeType: OutcomeAnalysisType): AnalysisOverview {
        val inputs = loadAnalysisInputs(outcomeType)
        val meals = inputs.mealsWithIngredients
        return AnalysisOverview(
            suspects = correlationEngine.analyze(meals, inputs.outcomes, inputs.ingredientNames, inputs.params),
            pairSuspects = correlationEngine.analyzePairs(meals, inputs.outcomes, inputs.ingredientNames, inputs.params),
            groupSuspects = correlationEngine.analyzeGroups(
                meals,
                inputs.outcomes,
                inputs.ingredientGroups,
                inputs.params
            ),
            symptomTrend = correlationEngine.computeWeeklySymptomTrend(
                meals.map { it.first },
                inputs.outcomes,
                inputs.params
            )
        )
    }

    suspend fun getMonthlyExposureTrend(
        ingredientId: Long,
        outcomeType: OutcomeAnalysisType,
        trendRange: TrendRange
    ): List<SuspectClearPoint> {
        val inputs = loadAnalysisInputs(outcomeType)
        val months = resolveTrendMonths(trendRange, inputs.outcomes)
        return correlationEngine.computeMonthlyExposureTrend(
            ingredientId,
            inputs.mealsWithIngredients,
            inputs.outcomes,
            inputs.params,
            months
        )
    }

    suspend fun getGasBand(): TimeBand = settingsRepository.getGasBand()

    suspend fun getBristolBands(): Array<TimeBand> = settingsRepository.getBristolBands()

    suspend fun getAnalysisSettingsSnapshot() = settingsRepository.getAnalysisSettingsSnapshot()

    private suspend fun resolveTrendMonths(
        trendRange: TrendRange,
        outcomes: List<OutcomeEventEntity>
    ): Int = when (trendRange) {
        TrendRange.THREE_MONTHS -> 3
        TrendRange.SIX_MONTHS -> 6
        TrendRange.TWELVE_MONTHS -> 12
        TrendRange.ALL -> {
            val earliest = outcomes.minOfOrNull { it.occurredAt } ?: 0L
            correlationEngine.monthsForAllRange(earliest)
        }
    }

    private suspend fun loadAnalysisInputs(outcomeType: OutcomeAnalysisType): AnalysisInputs {
        val gasBand = settingsRepository.getGasBand()
        val bristolBands = settingsRepository.getBristolBands()
        val gasThreshold = settingsRepository.gasThreshold.first()
        val bristolThreshold = settingsRepository.bristolThreshold.first()
        val dateFilter = settingsRepository.dateRangeFilter.first()
        val (from, to) = dateRangeBounds(dateFilter)

        val meals = mealDao.getMealsInRange(from, to)
        val mealIds = meals.map { it.id }
        val ingredientLinks = if (mealIds.isEmpty()) {
            emptyList()
        } else {
            mealDao.getIngredientsForMeals(mealIds)
        }
        val linksByMealId = ingredientLinks.groupBy { it.mealId }
        val mealsWithIngredients = meals.map { meal ->
            val links = linksByMealId[meal.id].orEmpty()
            meal to links.map { it.ingredientId }
        }
        val outcomes = outcomeDao.getInRange(from, to)
        val ingredients = ingredientDao.observeAll().first()
        val names = ingredients.associate { it.id to it.name }
        // Only HIGH/MODERATE ingredients count toward a group, as in IngredientDao.getByFodmapGroupContaining.
        val groups = ingredients
            .filter { it.fodmapLevel in GROUP_LEVELS }
            .associate { ingredient ->
                ingredient.id to ingredient.fodmapGroups.split(',')
                    .mapNotNullTo(HashSet()) { FodmapSubgroupGroups.analysisGroupForTag(it) }
            }
            .filterValues { it.isNotEmpty() }

        val params = AnalysisParams(
            gasBand = gasBand,
            bristolBands = bristolBands,
            outcomeType = outcomeType,
            gasThreshold = gasThreshold,
            bristolThreshold = bristolThreshold,
            fromTimestamp = from,
            toTimestamp = to
        )

        return AnalysisInputs(mealsWithIngredients, outcomes, names, groups, params)
    }

    private fun dateRangeBounds(filter: DateRangeFilter): Pair<Long, Long> {
        val now = System.currentTimeMillis()
        val from = when (filter) {
            DateRangeFilter.ALL -> 0L
            DateRangeFilter.THREE_MONTHS -> now - TimeUnit.DAYS.toMillis(90)
            DateRangeFilter.SIX_MONTHS -> now - TimeUnit.DAYS.toMillis(180)
            DateRangeFilter.TWELVE_MONTHS -> now - TimeUnit.DAYS.toMillis(365)
        }
        return from to now
    }

    private companion object {
        val GROUP_LEVELS = setOf("HIGH", "MODERATE")
    }
}
