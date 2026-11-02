package com.intolerance.tracker.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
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
    version = 3,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun ingredientDao(): IngredientDao
    abstract fun mealDao(): MealDao
    abstract fun outcomeDao(): OutcomeDao
    abstract fun fodmapDao(): FodmapDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE challenge_sessions ADD COLUMN sequenceDay INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE ingredients ADD COLUMN ratingAgreement TEXT NOT NULL DEFAULT ''"
                )
                db.execSQL(
                    "ALTER TABLE ingredients ADD COLUMN classificationsJson TEXT NOT NULL DEFAULT ''"
                )
            }
        }
    }
}
