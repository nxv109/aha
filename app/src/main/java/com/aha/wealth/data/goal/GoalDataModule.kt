package com.aha.wealth.data.goal

import com.aha.wealth.core.database.AhaDatabase
import com.aha.wealth.domain.goal.GoalRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class GoalDataModule {
    @Binds
    abstract fun bindGoalRepository(repository: RoomGoalRepository): GoalRepository

    companion object {
        @Provides
        fun provideGoalDao(database: AhaDatabase): GoalDao = database.goalDao()
    }
}
