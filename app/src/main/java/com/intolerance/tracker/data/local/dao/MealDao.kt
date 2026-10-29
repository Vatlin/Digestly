package com.intolerance.tracker.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.intolerance.tracker.data.local.entity.IngredientEntity
import com.intolerance.tracker.data.local.entity.MealEventEntity
import com.intolerance.tracker.data.local.entity.MealIngredientEntity
import kotlinx.coroutines.flow.Flow

data class MealWithIngredients(
    val meal: MealEventEntity,
    val ingredients: List<MealIngredientEntity>
)

@Dao
interface MealDao {
    @Query("SELECT * FROM meal_events ORDER BY occurredAt DESC")
    fun observeAllMeals(): Flow<List<MealEventEntity>>

    @Query("SELECT * FROM meal_events WHERE occurredAt >= :from AND occurredAt <= :to ORDER BY occurredAt ASC")
    suspend fun getMealsInRange(from: Long, to: Long): List<MealEventEntity>

    @Query("SELECT * FROM meal_events WHERE id = :id")
    suspend fun getMealById(id: Long): MealEventEntity?

    @Query("SELECT * FROM meal_ingredients WHERE mealId = :mealId")
    suspend fun getIngredientsForMeal(mealId: Long): List<MealIngredientEntity>

    @Query("SELECT * FROM meal_ingredients WHERE mealId IN (:mealIds)")
    suspend fun getIngredientsForMeals(mealIds: List<Long>): List<MealIngredientEntity>

    /** Ingredients ordered by when they were last logged in a meal, most recent first. */
    @Query(
        """
        SELECT i.* FROM ingredients i
        JOIN (
            SELECT mi.ingredientId AS ingredientId, MAX(me.occurredAt) AS lastUsed
            FROM meal_ingredients mi
            JOIN meal_events me ON me.id = mi.mealId
            GROUP BY mi.ingredientId
        ) recent ON recent.ingredientId = i.id
        ORDER BY recent.lastUsed DESC
        LIMIT :limit
        """
    )
    suspend fun getRecentIngredients(limit: Int): List<IngredientEntity>

    @Query("SELECT * FROM meal_ingredients WHERE ingredientId = :ingredientId")
    suspend fun getMealsWithIngredient(ingredientId: Long): List<MealIngredientEntity>

    @Query("DELETE FROM meal_ingredients WHERE mealId = :mealId AND ingredientId = :ingredientId")
    suspend fun deleteMealIngredient(mealId: Long, ingredientId: Long)

    @Query("DELETE FROM meal_ingredients WHERE ingredientId = :ingredientId")
    suspend fun deleteMealIngredientsByIngredientId(ingredientId: Long)

    @Query(
        """
        UPDATE meal_ingredients
        SET ingredientId = :newId
        WHERE mealId = :mealId AND ingredientId = :oldId
        """
    )
    suspend fun remapMealIngredient(mealId: Long, oldId: Long, newId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMeal(meal: MealEventEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMealIngredients(ingredients: List<MealIngredientEntity>)

    @Query("DELETE FROM meal_ingredients WHERE mealId = :mealId")
    suspend fun deleteIngredientsForMeal(mealId: Long)

    /** Links whose meal no longer exists; they would attach to any later meal reusing that id. */
    @Query("DELETE FROM meal_ingredients WHERE mealId NOT IN (SELECT id FROM meal_events)")
    suspend fun deleteOrphanMealIngredients()

    @Query("DELETE FROM meal_events WHERE id = :id")
    suspend fun deleteMeal(id: Long)

    @Query("DELETE FROM meal_ingredients")
    suspend fun deleteAllMealIngredients()

    @Query("DELETE FROM meal_events")
    suspend fun deleteAllMeals()

    @Query("SELECT COUNT(*) FROM meal_events")
    suspend fun countMeals(): Int

    @Query("SELECT COUNT(*) FROM meal_events WHERE occurredAt >= :dayStart AND occurredAt < :dayEnd")
    suspend fun countMealsBetween(dayStart: Long, dayEnd: Long): Int

    @Transaction
    suspend fun deleteAllMealsWithIngredients() {
        deleteAllMealIngredients()
        deleteAllMeals()
    }

    @Transaction
    suspend fun insertMealWithIngredients(
        meal: MealEventEntity,
        ingredientIds: List<Long>,
        quantityNotes: Map<Long, String> = emptyMap()
    ): Long {
        // An imported meal can reuse an existing id; REPLACE only swaps the meal row, so stale
        // links from the previous owner of that id would otherwise merge into the new meal.
        if (meal.id != 0L) deleteIngredientsForMeal(meal.id)
        val mealId = insertMeal(meal)
        if (ingredientIds.isNotEmpty()) {
            insertMealIngredients(
                ingredientIds.map { id ->
                    MealIngredientEntity(
                        mealId = mealId,
                        ingredientId = id,
                        quantityNote = quantityNotes[id].orEmpty()
                    )
                }
            )
        }
        return mealId
    }

    @Transaction
    suspend fun updateMealWithIngredients(
        meal: MealEventEntity,
        ingredientIds: List<Long>,
        quantityNotes: Map<Long, String> = emptyMap()
    ) {
        insertMeal(meal)
        deleteIngredientsForMeal(meal.id)
        if (ingredientIds.isNotEmpty()) {
            insertMealIngredients(
                ingredientIds.map { id ->
                    MealIngredientEntity(
                        mealId = meal.id,
                        ingredientId = id,
                        quantityNote = quantityNotes[id].orEmpty()
                    )
                }
            )
        }
    }
}
