package com.aha.wealth.data.settings

import com.aha.wealth.core.database.AhaDatabase
import com.aha.wealth.domain.settings.AppSettingsRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class SettingsDataModule {
    @Binds
    abstract fun bindAppSettingsRepository(repository: RoomAppSettingsRepository): AppSettingsRepository

    companion object {
        @Provides
        fun provideAppSettingDao(database: AhaDatabase): AppSettingDao = database.appSettingDao()
    }
}
