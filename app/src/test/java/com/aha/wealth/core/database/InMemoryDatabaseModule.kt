package com.aha.wealth.core.database

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.aha.wealth.data.asset.AssetDao
import com.aha.wealth.data.platform.PlatformDao
import dagger.Module
import dagger.Provides
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import kotlinx.coroutines.Dispatchers
import javax.inject.Singleton

@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [DatabaseModule::class])
object InMemoryDatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(): AhaDatabase =
        Room
            .inMemoryDatabaseBuilder<AhaDatabase>()
            .setDriver(BundledSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.IO)
            .withAhaSetup()
            .build()

    @Provides
    fun providePlatformDao(database: AhaDatabase): PlatformDao = database.platformDao()

    @Provides
    fun provideAssetDao(database: AhaDatabase): AssetDao = database.assetDao()
}
