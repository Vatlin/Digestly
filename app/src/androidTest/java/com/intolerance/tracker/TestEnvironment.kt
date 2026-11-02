package com.intolerance.tracker

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.intolerance.tracker.data.local.AppDatabase
import com.intolerance.tracker.data.preferences.SettingsRepository
import com.intolerance.tracker.data.repository.DiaryRepository
import com.intolerance.tracker.data.repository.FodmapRepository
import com.intolerance.tracker.data.repository.ImportRepository
import com.intolerance.tracker.data.repository.IngredientRepository
import com.intolerance.tracker.data.repository.FodmapNotificationScheduler
import com.intolerance.tracker.notification.FodmapNotificationHelper
import kotlinx.coroutines.runBlocking

/**
 * Real repositories on an in-memory Room database, wired the way Hilt wires them in the app.
 * Settings live in the app's DataStore, so tests reset what they depend on.
 */
internal class TestEnvironment {
    val context: Context = ApplicationProvider.getApplicationContext()
    val db: AppDatabase = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
    val settings = SettingsRepository(context)
    val ingredients = IngredientRepository(context, db.ingredientDao(), db.mealDao(), settings, db)
    val diary = DiaryRepository(db.mealDao(), db.outcomeDao(), ingredients)
    val scheduler = FodmapNotificationScheduler(context, db.fodmapDao(), FodmapNotificationHelper(context), settings)
    val fodmap = FodmapRepository(context, db.fodmapDao(), scheduler, settings, db)
    val importer = ImportRepository(context, diary, ingredients, db.fodmapDao(), db)

    /** Loads the bundled ingredient list into the empty database. */
    fun seedIngredients() = runBlocking {
        settings.setIngredientSeedVersion(0)
        ingredients.ensureSeeded()
    }

    fun close() {
        // A test may have closed the database on purpose; cancelling then has nothing to read.
        runCatching { runBlocking { scheduler.cancelChallengeReminders() } }
        if (db.isOpen) db.close()
    }
}
