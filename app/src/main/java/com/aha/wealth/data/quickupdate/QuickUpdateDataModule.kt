package com.aha.wealth.data.quickupdate

import com.aha.wealth.core.database.AhaDatabase
import com.aha.wealth.domain.quickupdate.QuickUpdateRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class QuickUpdateDataModule {
    @Binds
    abstract fun bindQuickUpdateRepository(repository: RoomQuickUpdateRepository): QuickUpdateRepository

    companion object {
        @Provides
        fun provideQuickUpdateDao(database: AhaDatabase): QuickUpdateDao = database.quickUpdateDao()
    }
}
