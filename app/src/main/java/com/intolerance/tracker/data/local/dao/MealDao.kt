package com.intolerance.tracker.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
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

    @Query("SELECT * FROM meal_ingredients WHERE ingredientId = :ingredientId")
    suspend fun getMealsWithIngredient(ingredientId: Long): List<MealIngredientEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMeal(meal: MealEventEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMealIngredients(ingredients: List<MealIngredientEntity>)

    @Query("DELETE FROM meal_ingredients WHERE mealId = :mealId")
    suspend fun deleteIngredientsForMeal(mealId: Long)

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
