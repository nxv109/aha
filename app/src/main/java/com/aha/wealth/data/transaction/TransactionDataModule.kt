package com.aha.wealth.data.transaction

import com.aha.wealth.core.database.AhaDatabase
import com.aha.wealth.domain.transaction.TransactionRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class TransactionDataModule {
    @Binds
    abstract fun bindTransactionRepository(repository: RoomTransactionRepository): TransactionRepository

    companion object {
        @Provides
        fun provideTransactionDao(database: AhaDatabase): TransactionDao = database.transactionDao()
    }
}
