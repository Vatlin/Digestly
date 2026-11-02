package com.intolerance.tracker

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.intolerance.tracker.data.local.AppDatabase
import com.intolerance.tracker.data.local.entity.MealEventEntity
import com.intolerance.tracker.data.local.entity.MealIngredientEntity
import com.intolerance.tracker.data.preferences.SettingsRepository
import com.intolerance.tracker.data.repository.IngredientRepository
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Runs the real reseed against an in-memory database. The stored seed version lives in the app's
 * DataStore, so each test resets it to force a reseed.
 */
@RunWith(AndroidJUnit4::class)
class IngredientReseedTest {
    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var settings: SettingsRepository
    private lateinit var repository: IngredientRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        settings = SettingsRepository(context)
        repository = IngredientRepository(context, db.ingredientDao(), db.mealDao(), settings, db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun forceReseed() = runBlocking { settings.setIngredientSeedVersion(0) }

    @Test
    fun reseed_keepsMealLinksAndFavoritesAcrossNewRowIds() = runBlocking {
        forceReseed()
        repository.ensureSeeded()
        val apple = checkNotNull(db.ingredientDao().getByExternalId("apple"))
        db.ingredientDao().setFavorite(apple.id, true)
        val mealId = db.mealDao().insertMeal(MealEventEntity(occurredAt = 1_000L, mealType = "LUNCH"))
        db.mealDao().insertMealIngredients(listOf(MealIngredientEntity(mealId, apple.id, "half")))

        forceReseed()
        repository.ensureSeeded()

        val reseeded = checkNotNull(db.ingredientDao().getByExternalId("apple"))
        assertTrue("Room ids change on reseed", reseeded.id != apple.id)
        assertTrue("Favourite is kept", reseeded.isFavorite)
        val links = db.mealDao().getIngredientsForMeal(mealId)
        assertEquals(1, links.size)
        assertEquals(reseeded.id, links.single().ingredientId)
        assertEquals("half", links.single().quantityNote)
    }

    @Test
    fun reseed_followsAliasesForRenamedIds() = runBlocking {
        forceReseed()
        repository.ensureSeeded()
        val pear = checkNotNull(db.ingredientDao().getByExternalId("pear"))
        // A link written by an old build under the retired id "pears" (alias of "pear").
        val old = db.ingredientDao().getByExternalId("pear")!!.copy(id = 0, externalId = "pears")
        val oldId = db.ingredientDao().insert(old)
        val mealId = db.mealDao().insertMeal(MealEventEntity(occurredAt = 2_000L, mealType = "DINNER"))
        db.mealDao().insertMealIngredients(listOf(MealIngredientEntity(mealId, oldId, "")))

        forceReseed()
        repository.ensureSeeded()

        val links = db.mealDao().getIngredientsForMeal(mealId)
        assertEquals(1, links.size)
        assertEquals(db.ingredientDao().getByExternalId("pear")!!.id, links.single().ingredientId)
        assertNotNull(pear)
    }

    @Test
    fun reseed_dropsLinksOfRetiredIdsWithoutFailing() = runBlocking {
        forceReseed()
        repository.ensureSeeded()
        val retired = db.ingredientDao().getByExternalId("apple")!!.copy(id = 0, externalId = "stevia")
        val retiredId = db.ingredientDao().insert(retired)
        val mealId = db.mealDao().insertMeal(MealEventEntity(occurredAt = 3_000L, mealType = "LUNCH"))
        db.mealDao().insertMealIngredients(listOf(MealIngredientEntity(mealId, retiredId, "")))

        forceReseed()
        repository.ensureSeeded()

        assertTrue(db.mealDao().getIngredientsForMeal(mealId).isEmpty())
    }

    @Test
    fun reseed_keepsCustomIngredientsAndTheirLinks() = runBlocking {
        forceReseed()
        repository.ensureSeeded()
        val customExternalId = repository.addCustomIngredient("My food", "condiment", "LOW")
        val custom = checkNotNull(db.ingredientDao().getByExternalId(customExternalId))
        val mealId = db.mealDao().insertMeal(MealEventEntity(occurredAt = 4_000L, mealType = "LUNCH"))
        db.mealDao().insertMealIngredients(listOf(MealIngredientEntity(mealId, custom.id, "")))

        forceReseed()
        repository.ensureSeeded()

        val links = db.mealDao().getIngredientsForMeal(mealId)
        assertEquals(1, links.size)
        assertEquals(customExternalId, db.ingredientDao().getById(links.single().ingredientId)?.externalId)
    }
}
