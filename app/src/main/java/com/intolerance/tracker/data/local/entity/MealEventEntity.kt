package com.intolerance.tracker.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class MealType {
    BREAKFAST, LUNCH, DINNER, OTHER;

    companion object {
        val logMealOptions = listOf(BREAKFAST, LUNCH, DINNER, OTHER)

        fun fromStored(value: String): MealType = when (value) {
            "SNACK", "DRINK" -> OTHER
            else -> entries.find { it.name == value } ?: LUNCH
        }
    }
}

@Entity(tableName = "meal_events")
data class MealEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val occurredAt: Long,
    val mealType: String,
    val notes: String = ""
)

@Entity(
    tableName = "meal_ingredients",
    primaryKeys = ["mealId", "ingredientId"],
    indices = [Index(value = ["ingredientId"])]
)
data class MealIngredientEntity(
    val mealId: Long,
    val ingredientId: Long,
    val quantityNote: String = ""
)
