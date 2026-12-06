package com.aha.wealth.core.common

import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import java.time.ZoneId

@Module
@InstallIn(SingletonComponent::class)
abstract class CoreModule {
    @Binds
    abstract fun bindClock(clock: SystemClock): Clock

    @Binds
    abstract fun bindIdGenerator(generator: UuidIdGenerator): IdGenerator

    companion object {
        @Provides
        fun provideZoneId(): ZoneId = ZoneId.systemDefault()

        @Provides
        @DefaultDispatcher
        fun provideDefaultDispatcher(): CoroutineDispatcher = Dispatchers.Default
    }
}
