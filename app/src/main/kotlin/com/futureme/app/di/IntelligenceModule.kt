package com.futureme.app.di

import com.futureme.core.intelligence.ForecastEvaluator
import com.futureme.core.intelligence.GoalForecastEngine
import com.futureme.core.intelligence.IntelligenceOrchestrator
import com.futureme.core.intelligence.PatternInsightEngine
import com.futureme.core.intelligence.PersonalizedTechniqueRanker
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object IntelligenceModule {

    @Provides
    @Singleton
    fun provideGoalForecastEngine(): GoalForecastEngine = GoalForecastEngine()

    @Provides
    @Singleton
    fun providePatternInsightEngine(): PatternInsightEngine = PatternInsightEngine()

    @Provides
    @Singleton
    fun providePersonalizedTechniqueRanker(): PersonalizedTechniqueRanker = PersonalizedTechniqueRanker()

    @Provides
    @Singleton
    fun provideForecastEvaluator(): ForecastEvaluator = ForecastEvaluator()

    @Provides
    @Singleton
    fun provideIntelligenceOrchestrator(
        goalForecastEngine: GoalForecastEngine,
        patternInsightEngine: PatternInsightEngine,
        techniqueRanker: PersonalizedTechniqueRanker,
        forecastEvaluator: ForecastEvaluator
    ): IntelligenceOrchestrator = IntelligenceOrchestrator(
        goalForecastEngine = goalForecastEngine,
        patternInsightEngine = patternInsightEngine,
        techniqueRanker = techniqueRanker,
        forecastEvaluator = forecastEvaluator
    )
}
