package com.aha.wealth.data.asset

import com.aha.wealth.core.database.AhaDatabase
import com.aha.wealth.domain.asset.AssetRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class AssetDataModule {
    @Binds
    abstract fun bindAssetRepository(repository: RoomAssetRepository): AssetRepository

    companion object {
        @Provides
        fun provideCategoryDao(database: AhaDatabase): CategoryDao = database.categoryDao()
    }
}
