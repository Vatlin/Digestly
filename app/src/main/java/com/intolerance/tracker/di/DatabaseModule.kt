package com.intolerance.tracker.di

import android.content.Context
import androidx.room.Room
import com.intolerance.tracker.data.local.AppDatabase
import com.intolerance.tracker.data.local.dao.FodmapDao
import com.intolerance.tracker.data.local.dao.IngredientDao
import com.intolerance.tracker.data.local.dao.MealDao
import com.intolerance.tracker.data.local.dao.OutcomeDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, "intolerance_tracker.db")
            .addMigrations(
                AppDatabase.MIGRATION_1_2,
                AppDatabase.MIGRATION_2_3,
                AppDatabase.MIGRATION_3_4
            )
            .build()

    @Provides
    fun provideIngredientDao(db: AppDatabase): IngredientDao = db.ingredientDao()

    @Provides
    fun provideMealDao(db: AppDatabase): MealDao = db.mealDao()

    @Provides
    fun provideOutcomeDao(db: AppDatabase): OutcomeDao = db.outcomeDao()

    @Provides
    fun provideFodmapDao(db: AppDatabase): FodmapDao = db.fodmapDao()
}
