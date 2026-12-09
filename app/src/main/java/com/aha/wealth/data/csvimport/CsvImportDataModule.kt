package com.aha.wealth.data.csvimport

import com.aha.wealth.core.database.AhaDatabase
import com.aha.wealth.domain.csvimport.ImportRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class CsvImportDataModule {
    @Binds
    abstract fun bindImportRepository(repository: RoomImportRepository): ImportRepository

    companion object {
        @Provides
        fun provideImportDao(database: AhaDatabase): ImportDao = database.importDao()
    }
}
