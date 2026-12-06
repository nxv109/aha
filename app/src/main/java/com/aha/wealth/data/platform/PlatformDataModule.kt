package com.aha.wealth.data.platform

import com.aha.wealth.data.asset.RoomPlatformUsageReader
import com.aha.wealth.domain.platform.PlatformRepository
import com.aha.wealth.domain.platform.PlatformUsageReader
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class PlatformDataModule {
    @Binds
    abstract fun bindPlatformRepository(repository: RoomPlatformRepository): PlatformRepository

    @Binds
    abstract fun bindPlatformUsageReader(reader: RoomPlatformUsageReader): PlatformUsageReader
}
