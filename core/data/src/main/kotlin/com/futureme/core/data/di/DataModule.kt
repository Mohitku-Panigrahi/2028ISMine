package com.futureme.core.data.di

import android.content.Context
import androidx.room.Room
import com.futureme.core.data.db.FutureMeDatabase
import com.futureme.core.data.health.HealthConnectAdapter
import com.futureme.core.data.repository.CuratedTechniqueRepository
import com.futureme.core.data.repository.EventRepositoryImpl
import com.futureme.core.data.repository.ReminderRepositoryImpl
import com.futureme.core.data.repository.TimerRepositoryImpl
import com.futureme.core.domain.ActivityRepository
import com.futureme.core.domain.BackupRepository
import com.futureme.core.domain.BodyAnatomyAnalyzer
import com.futureme.core.domain.BodySorenessAndStatsEngine
import com.futureme.core.domain.BookAndBenchmarksEngine
import com.futureme.core.domain.ChallengeRepository
import com.futureme.core.domain.CharacterEvolutionEngine
import com.futureme.core.domain.CharacterPolicyEngine
import com.futureme.core.domain.DailyBriefingEngine
import com.futureme.core.domain.DuelEngine
import com.futureme.core.domain.DuelProjectionRepository
import com.futureme.core.domain.EventProjectionEngine
import com.futureme.core.domain.EventRepository
import com.futureme.core.domain.HealthConnectPort
import com.futureme.core.domain.HealthSyncDeduplicator
import com.futureme.core.domain.LadderWorkoutCalculator
import com.futureme.core.domain.MuscleBalanceAnalyzer
import com.futureme.core.domain.MuscleRecoveryEstimator
import com.futureme.core.domain.NextActionEngine
import com.futureme.core.domain.PersonalRecordCalculator
import com.futureme.core.domain.RecoveryReadinessCalculator
import com.futureme.core.domain.RecoveryRepository
import com.futureme.core.domain.ReminderPolicyEvaluator
import com.futureme.core.domain.ReminderRepository
import com.futureme.core.domain.ReverseTargetCalculator
import com.futureme.core.domain.TechniqueRepository
import com.futureme.core.domain.TimerReconciler
import com.futureme.core.domain.TimerRepository
import com.futureme.core.domain.WarriorHudUseCase
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DataModule {

    @Provides
    @Singleton
    fun provideFutureMeDatabase(@ApplicationContext context: Context): FutureMeDatabase =
        Room.databaseBuilder(
            context,
            FutureMeDatabase::class.java,
            "future_me.db"
        )
            .addMigrations(
                FutureMeDatabase.MIGRATION_1_2,
                FutureMeDatabase.MIGRATION_2_3,
                FutureMeDatabase.MIGRATION_3_4,
                FutureMeDatabase.MIGRATION_4_5,
                FutureMeDatabase.MIGRATION_5_6
            )
            .build()

    @Provides
    @Singleton
    fun provideEventProjectionEngine(): EventProjectionEngine = EventProjectionEngine()

    @Provides
    @Singleton
    fun provideReverseTargetCalculator(): ReverseTargetCalculator = ReverseTargetCalculator()

    @Provides
    @Singleton
    fun provideTimerReconciler(): TimerReconciler = TimerReconciler()

    @Provides
    @Singleton
    fun providePersonalRecordCalculator(): PersonalRecordCalculator = PersonalRecordCalculator()

    @Provides
    @Singleton
    fun provideMuscleBalanceAnalyzer(): MuscleBalanceAnalyzer = MuscleBalanceAnalyzer()

    @Provides
    @Singleton
    fun provideCharacterPolicyEngine(): CharacterPolicyEngine = CharacterPolicyEngine()

    @Provides
    @Singleton
    fun provideCharacterEvolutionEngine(
        characterPolicyEngine: CharacterPolicyEngine
    ): CharacterEvolutionEngine = CharacterEvolutionEngine(characterPolicyEngine)

    @Provides
    @Singleton
    fun provideHealthSyncDeduplicator(): HealthSyncDeduplicator = HealthSyncDeduplicator()

    @Provides
    @Singleton
    fun provideRecoveryReadinessCalculator(): RecoveryReadinessCalculator = RecoveryReadinessCalculator()

    @Provides
    @Singleton
    fun provideReminderPolicyEvaluator(): ReminderPolicyEvaluator = ReminderPolicyEvaluator()

    @Provides
    @Singleton
    fun provideNextActionEngine(
        reverseTargetCalculator: ReverseTargetCalculator,
        characterPolicyEngine: CharacterPolicyEngine
    ): NextActionEngine = NextActionEngine(reverseTargetCalculator, characterPolicyEngine)

    @Provides
    @Singleton
    fun provideWarriorHudUseCase(): WarriorHudUseCase = WarriorHudUseCase()

    @Provides
    @Singleton
    fun provideMuscleRecoveryEstimator(): MuscleRecoveryEstimator = MuscleRecoveryEstimator()

    @Provides
    @Singleton
    fun provideBodyAnatomyAnalyzer(
        muscleRecoveryEstimator: MuscleRecoveryEstimator,
        personalRecordCalculator: PersonalRecordCalculator
    ): BodyAnatomyAnalyzer = BodyAnatomyAnalyzer(muscleRecoveryEstimator, personalRecordCalculator)

    @Provides
    @Singleton
    fun provideLadderWorkoutCalculator(): LadderWorkoutCalculator = LadderWorkoutCalculator()

    @Provides
    @Singleton
    fun provideDuelEngine(projectionEngine: EventProjectionEngine): DuelEngine =
        DuelEngine(projectionEngine)

    @Provides
    @Singleton
    fun provideDailyBriefingEngine(
        duelEngine: DuelEngine,
        projectionEngine: EventProjectionEngine
    ): DailyBriefingEngine = DailyBriefingEngine(duelEngine, projectionEngine)

    @Provides
    @Singleton
    fun provideBodySorenessAndStatsEngine(): BodySorenessAndStatsEngine = BodySorenessAndStatsEngine()

    @Provides
    @Singleton
    fun provideBookAndBenchmarksEngine(duelEngine: DuelEngine): BookAndBenchmarksEngine =
        BookAndBenchmarksEngine(duelEngine)
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryBindingsModule {

    @Binds
    abstract fun bindEventRepository(impl: EventRepositoryImpl): EventRepository

    @Binds
    abstract fun bindChallengeRepository(impl: EventRepositoryImpl): ChallengeRepository

    @Binds
    abstract fun bindActivityRepository(impl: EventRepositoryImpl): ActivityRepository

    @Binds
    abstract fun bindRecoveryRepository(impl: EventRepositoryImpl): RecoveryRepository

    @Binds
    abstract fun bindBackupRepository(impl: EventRepositoryImpl): BackupRepository

    @Binds
    abstract fun bindTimerRepository(impl: TimerRepositoryImpl): TimerRepository

    @Binds
    abstract fun bindHealthConnectPort(impl: HealthConnectAdapter): HealthConnectPort

    @Binds
    abstract fun bindTechniqueRepository(impl: CuratedTechniqueRepository): TechniqueRepository

    @Binds
    abstract fun bindReminderRepository(impl: ReminderRepositoryImpl): ReminderRepository

    @Binds
    abstract fun bindDuelProjectionRepository(impl: EventRepositoryImpl): DuelProjectionRepository
}
