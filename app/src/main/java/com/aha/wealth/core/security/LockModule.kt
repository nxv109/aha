package com.aha.wealth.core.security

import com.aha.wealth.domain.lock.LockStartPolicy
import com.aha.wealth.domain.lock.ProcessStartLockPolicy
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** Kept apart from [SecurityModule] so a test can replace the start policy and nothing else. */
@Module
@InstallIn(SingletonComponent::class)
abstract class LockModule {
    @Binds
    abstract fun bindLockStartPolicy(policy: ProcessStartLockPolicy): LockStartPolicy
}
