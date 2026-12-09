package com.aha.wealth.data.csv

import com.aha.wealth.domain.csvexport.CsvFolder
import com.aha.wealth.domain.csvimport.CsvDocuments
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class CsvDataModule {
    @Binds
    abstract fun bindCsvDocuments(documents: SafCsvDocuments): CsvDocuments

    @Binds
    abstract fun bindCsvFolder(folder: DocumentCsvFolder): CsvFolder
}
