package com.intolerance.tracker.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.intolerance.tracker.data.local.dao.FodmapDao
import com.intolerance.tracker.data.local.dao.IngredientDao
import com.intolerance.tracker.data.local.dao.MealDao
import com.intolerance.tracker.data.local.dao.OutcomeDao
import com.intolerance.tracker.data.local.entity.ChallengeSessionEntity
import com.intolerance.tracker.data.local.entity.FodmapProgressEntity
import com.intolerance.tracker.data.local.entity.IngredientEntity
import com.intolerance.tracker.data.local.entity.MealEventEntity
import com.intolerance.tracker.data.local.entity.MealIngredientEntity
import com.intolerance.tracker.data.local.entity.OutcomeEventEntity

@Database(
    entities = [
        IngredientEntity::class,
        MealEventEntity::class,
        MealIngredientEntity::class,
        OutcomeEventEntity::class,
        FodmapProgressEntity::class,
        ChallengeSessionEntity::class
    ],
    version = 2,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun ingredientDao(): IngredientDao
    abstract fun mealDao(): MealDao
    abstract fun outcomeDao(): OutcomeDao
    abstract fun fodmapDao(): FodmapDao
}
