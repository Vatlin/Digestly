package com.intolerance.tracker.di

import com.intolerance.tracker.domain.analysis.CorrelationEngine
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DomainModule {

    @Provides
    @Singleton
    fun provideCorrelationEngine(): CorrelationEngine = CorrelationEngine()
}
