package com.intolerance.tracker

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.intolerance.tracker.data.local.AppDatabase
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MigrationTest {
    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AppDatabase::class.java
    )

    private val all = arrayOf(
        AppDatabase.MIGRATION_1_2,
        AppDatabase.MIGRATION_2_3,
        AppDatabase.MIGRATION_3_4
    )

    private fun SupportSQLiteDatabase.count(sql: String): Int =
        query(sql).use { it.moveToFirst(); it.getInt(0) }

    private fun SupportSQLiteDatabase.insertIngredientV1(id: Long, externalId: String, favorite: Int = 0) {
        execSQL(
            "INSERT INTO ingredients (id, externalId, name, synonyms, category, fodmapLevel, " +
                "fodmapGroups, servingNote, sources, confidence, isCustom, isFavorite) " +
                "VALUES ($id, '$externalId', 'n$id', '', 'fruit', 'LOW', '', '', '', 'moderate', 0, $favorite)"
        )
    }

    @Test
    fun migrate1To4_preservesRows() {
        helper.createDatabase("test.db", 1).use { db ->
            db.insertIngredientV1(1, "apple", favorite = 1)
            db.execSQL("INSERT INTO meal_events (id, occurredAt, mealType, notes) VALUES (1, 1000, 'LUNCH', 'n')")
            db.execSQL("INSERT INTO meal_ingredients (mealId, ingredientId, quantityNote) VALUES (1, 1, 'q')")
        }
        helper.runMigrationsAndValidate("test.db", 4, true, *all).use { db ->
            assertEquals(1, db.count("SELECT COUNT(*) FROM ingredients WHERE isFavorite = 1"))
            assertEquals(1, db.count("SELECT COUNT(*) FROM meal_events"))
            assertEquals(1, db.count("SELECT COUNT(*) FROM meal_ingredients WHERE quantityNote = 'q'"))
        }
    }

    @Test
    fun migrate2To3_addsColumns() {
        helper.createDatabase("test2.db", 2).close()
        helper.runMigrationsAndValidate("test2.db", 3, true, AppDatabase.MIGRATION_2_3).close()
    }

    @Test
    fun migrate3To4_dedupesExternalIdsAndRepointsLinks() {
        helper.createDatabase("test3.db", 3).use { db ->
            fun ingredient(id: Long, externalId: String, favorite: Int) = db.execSQL(
                "INSERT INTO ingredients (id, externalId, name, synonyms, category, fodmapLevel, " +
                    "fodmapGroups, servingNote, sources, confidence, ratingAgreement, classificationsJson, " +
                    "isCustom, isFavorite) VALUES ($id, '$externalId', 'n$id', '', 'fruit', 'LOW', '', '', " +
                    "'', 'moderate', '', '', 0, $favorite)"
            )
            ingredient(1, "apple", 0)
            ingredient(2, "apple", 1) // duplicate of 1, favourited
            ingredient(3, "pear", 0)
            db.execSQL("INSERT INTO meal_events (id, occurredAt, mealType, notes) VALUES (1, 1000, 'LUNCH', '')")
            db.execSQL("INSERT INTO meal_events (id, occurredAt, mealType, notes) VALUES (2, 2000, 'LUNCH', '')")
            db.execSQL("INSERT INTO meal_ingredients (mealId, ingredientId, quantityNote) VALUES (1, 2, '')")
            // Meal 2 already links both copies: the duplicate link must collapse into one.
            db.execSQL("INSERT INTO meal_ingredients (mealId, ingredientId, quantityNote) VALUES (2, 1, '')")
            db.execSQL("INSERT INTO meal_ingredients (mealId, ingredientId, quantityNote) VALUES (2, 2, '')")
        }
        helper.runMigrationsAndValidate("test3.db", 4, true, AppDatabase.MIGRATION_3_4).use { db ->
            assertEquals(2, db.count("SELECT COUNT(*) FROM ingredients"))
            assertEquals(1, db.count("SELECT COUNT(*) FROM ingredients WHERE externalId = 'apple' AND id = 1"))
            assertEquals(1, db.count("SELECT isFavorite FROM ingredients WHERE id = 1"))
            assertEquals(1, db.count("SELECT COUNT(*) FROM meal_ingredients WHERE mealId = 1 AND ingredientId = 1"))
            assertEquals(1, db.count("SELECT COUNT(*) FROM meal_ingredients WHERE mealId = 2"))
            assertEquals(0, db.count("SELECT COUNT(*) FROM meal_ingredients WHERE ingredientId = 2"))
        }
    }
}
