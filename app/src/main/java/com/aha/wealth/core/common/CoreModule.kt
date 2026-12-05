package com.aha.wealth.core.common

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class CoreModule {
    @Binds
    abstract fun bindClock(clock: SystemClock): Clock

    @Binds
    abstract fun bindIdGenerator(generator: UuidIdGenerator): IdGenerator
}
