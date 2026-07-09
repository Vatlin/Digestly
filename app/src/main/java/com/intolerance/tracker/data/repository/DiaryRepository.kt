package com.intolerance.tracker.data.repository

import com.intolerance.tracker.data.local.dao.MealDao
import com.intolerance.tracker.data.local.dao.OutcomeDao
import com.intolerance.tracker.data.local.entity.IngredientEntity
import com.intolerance.tracker.data.local.entity.MealEventEntity
import com.intolerance.tracker.data.local.entity.MealIngredientEntity
import com.intolerance.tracker.data.local.entity.MealType
import com.intolerance.tracker.data.local.entity.OutcomeEventEntity
import com.intolerance.tracker.data.local.entity.OutcomeLogMode
import com.intolerance.tracker.domain.model.GasSeverity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

data class DiaryEntry(
    val id: Long,
    val occurredAt: Long,
    val type: DiaryEntryType,
    val title: String,
    val subtitle: String,
    val mealId: Long? = null,
    val outcomeId: Long? = null
)

enum class DiaryEntryType {
    MEAL, OUTCOME
}

@Singleton
class DiaryRepository @Inject constructor(
    private val mealDao: MealDao,
    private val outcomeDao: OutcomeDao,
    private val ingredientRepository: IngredientRepository
) {
    val meals: Flow<List<MealEventEntity>> = mealDao.observeAllMeals()
    val outcomes: Flow<List<OutcomeEventEntity>> = outcomeDao.observeAll()

    suspend fun logMeal(
        occurredAt: Long,
        mealType: MealType,
        ingredientIds: List<Long>,
        notes: String = "",
        quantityNotes: Map<Long, String> = emptyMap()
    ): Long = mealDao.insertMealWithIngredients(
        MealEventEntity(
            occurredAt = occurredAt,
            mealType = mealType.name,
            notes = notes
        ),
        ingredientIds,
        quantityNotes
    )

    suspend fun importMeal(
        id: Long,
        occurredAt: Long,
        mealType: MealType,
        ingredientIds: List<Long>,
        notes: String = "",
        quantityNotes: Map<Long, String> = emptyMap()
    ): Long = mealDao.insertMealWithIngredients(
        MealEventEntity(
            id = id,
            occurredAt = occurredAt,
            mealType = mealType.name,
            notes = notes
        ),
        ingredientIds,
        quantityNotes
    )

    suspend fun updateMeal(
        mealId: Long,
        occurredAt: Long,
        mealType: MealType,
        ingredientIds: List<Long>,
        notes: String = ""
    ) {
        mealDao.updateMealWithIngredients(
            MealEventEntity(
                id = mealId,
                occurredAt = occurredAt,
                mealType = mealType.name,
                notes = notes
            ),
            ingredientIds
        )
    }

    suspend fun getMealForEdit(mealId: Long): Pair<MealEventEntity, List<IngredientEntity>> {
        val meal = mealDao.getMealById(mealId) ?: error("Meal not found")
        val ingredients = mealDao.getIngredientsForMeal(mealId)
            .mapNotNull { link -> ingredientRepository.getById(link.ingredientId) }
        return meal to ingredients
    }

    suspend fun logOutcome(
        occurredAt: Long,
        gasLevel: Int?,
        bristolType: Int?,
        logMode: OutcomeLogMode,
        notes: String = ""
    ): Long = outcomeDao.insert(
        OutcomeEventEntity(
            occurredAt = occurredAt,
            gasLevel = gasLevel,
            bristolType = bristolType,
            logMode = logMode.name,
            notes = notes
        )
    )

    suspend fun importOutcome(
        id: Long,
        occurredAt: Long,
        gasLevel: Int?,
        bristolType: Int?,
        logMode: OutcomeLogMode,
        notes: String = ""
    ): Long = outcomeDao.insert(
        OutcomeEventEntity(
            id = id,
            occurredAt = occurredAt,
            gasLevel = gasLevel,
            bristolType = bristolType,
            logMode = logMode.name,
            notes = notes
        )
    )

    suspend fun deleteMeal(id: Long) {
        mealDao.deleteIngredientsForMeal(id)
        mealDao.deleteMeal(id)
    }

    suspend fun deleteAllMeals() {
        mealDao.deleteAllMealsWithIngredients()
    }

    suspend fun countMeals(): Int = mealDao.countMeals()

    suspend fun deleteOutcome(id: Long) = outcomeDao.delete(id)

    suspend fun getOutcomeForEdit(outcomeId: Long): OutcomeEventEntity =
        outcomeDao.getById(outcomeId) ?: error("Outcome not found")

    suspend fun updateOutcome(
        outcomeId: Long,
        occurredAt: Long,
        gasLevel: Int?,
        bristolType: Int?,
        logMode: OutcomeLogMode,
        notes: String = ""
    ) {
        outcomeDao.insert(
            OutcomeEventEntity(
                id = outcomeId,
                occurredAt = occurredAt,
                gasLevel = gasLevel,
                bristolType = bristolType,
                logMode = logMode.name,
                notes = notes
            )
        )
    }

    suspend fun deleteAllOutcomes() = outcomeDao.deleteAll()

    suspend fun getMealsInRange(from: Long, to: Long): List<MealEventEntity> =
        mealDao.getMealsInRange(from, to)

    suspend fun getOutcomesInRange(from: Long, to: Long): List<OutcomeEventEntity> =
        outcomeDao.getInRange(from, to)

    suspend fun getMealIngredients(mealId: Long) = mealDao.getIngredientsForMeal(mealId)

    suspend fun getMealIngredientsForMeals(mealIds: List<Long>): List<MealIngredientEntity> =
        if (mealIds.isEmpty()) emptyList() else mealDao.getIngredientsForMeals(mealIds)

    suspend fun buildTimeline(): List<DiaryEntry> {
        val meals = mealDao.observeAllMeals()
        return emptyList()
    }

    suspend fun getMealWithIngredientNames(mealId: Long): Pair<MealEventEntity, List<String>> {
        val meal = mealDao.getMealById(mealId) ?: error("Meal not found")
        val links = mealDao.getIngredientsForMeal(mealId)
        val names = links.mapNotNull { ingredientRepository.getById(it.ingredientId)?.name }
        return meal to names
    }

    suspend fun getAllMealsWithIngredients(): List<Pair<MealEventEntity, List<Long>>> {
        val allMeals = mealDao.getMealsInRange(0, Long.MAX_VALUE)
        return allMeals.map { meal ->
            val ids = mealDao.getIngredientsForMeal(meal.id).map { it.ingredientId }
            meal to ids
        }
    }

    suspend fun migrateGasScaleIfNeeded() {
        outcomeDao.getLegacyGasOutcomes().forEach { outcome ->
            val gas = outcome.gasLevel ?: return@forEach
            outcomeDao.insert(outcome.copy(gasLevel = GasSeverity.migrateFromLegacy10(gas)))
        }
    }
}
