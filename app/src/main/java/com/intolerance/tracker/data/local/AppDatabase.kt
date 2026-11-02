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
    version = 4,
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

        /** Dedupes `ingredients.externalId` (keeping the lowest id), then enforces uniqueness. */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val duplicateIds =
                    "SELECT id FROM ingredients WHERE id NOT IN (SELECT MIN(id) FROM ingredients GROUP BY externalId)"
                db.execSQL(
                    "UPDATE ingredients SET isFavorite = 1 WHERE id IN " +
                        "(SELECT MIN(id) FROM ingredients GROUP BY externalId) " +
                        "AND externalId IN (SELECT externalId FROM ingredients WHERE isFavorite = 1)"
                )
                db.execSQL(
                    "UPDATE OR IGNORE meal_ingredients SET ingredientId = (" +
                        "SELECT MIN(k.id) FROM ingredients k WHERE k.externalId = " +
                        "(SELECT d.externalId FROM ingredients d WHERE d.id = meal_ingredients.ingredientId)) " +
                        "WHERE ingredientId IN ($duplicateIds)"
                )
                db.execSQL("DELETE FROM meal_ingredients WHERE ingredientId IN ($duplicateIds)")
                db.execSQL("DELETE FROM ingredients WHERE id IN ($duplicateIds)")
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_ingredients_externalId` " +
                        "ON `ingredients` (`externalId`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_meal_ingredients_ingredientId` " +
                        "ON `meal_ingredients` (`ingredientId`)"
                )
            }
        }
    }
}
