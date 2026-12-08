package com.aha.wealth.core.database

import android.content.Context
import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.aha.wealth.data.asset.AssetDao
import com.aha.wealth.data.platform.PlatformDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.Dispatchers
import javax.inject.Singleton

/** File name of the database inside the app's database directory. */
const val AHA_DATABASE_NAME = "aha.db"

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context,
    ): AhaDatabase =
        Room
            .databaseBuilder<AhaDatabase>(context, context.getDatabasePath(AHA_DATABASE_NAME).absolutePath)
            .setDriver(BundledSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.IO)
            .withAhaSetup()
            .build()

    @Provides
    fun providePlatformDao(database: AhaDatabase): PlatformDao = database.platformDao()

    @Provides
    fun provideAssetDao(database: AhaDatabase): AssetDao = database.assetDao()
}
