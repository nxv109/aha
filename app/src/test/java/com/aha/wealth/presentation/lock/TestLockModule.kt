package com.aha.wealth.presentation.lock

import com.aha.wealth.core.security.LockModule
import com.aha.wealth.domain.lock.AppLockState
import com.aha.wealth.domain.lock.LockStartPolicy
import com.aha.wealth.domain.lock.MonotonicClock
import com.aha.wealth.domain.lock.ProcessStartLockPolicy
import dagger.Binds
import dagger.Module
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Every Hilt test starts with the app already open, so the flows that are not about the lock stay as they are.
 * A test of the lock itself sets [realLock] before it launches the activity.
 */
@Singleton
class TestLockStart @Inject constructor() : LockStartPolicy {
    var realLock = false

    override fun initialState(
        hasPin: Boolean,
        lockEnabled: Boolean,
    ): AppLockState =
        if (realLock) ProcessStartLockPolicy().initialState(hasPin, lockEnabled) else AppLockState.Unlocked
}

/** The time the app has spent in the background, set by the test instead of waited for. */
@Singleton
class TestMonotonicClock @Inject constructor() : MonotonicClock {
    var now = 0L

    override fun elapsedMillis() = now
}

@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [LockModule::class])
abstract class TestLockModule {
    @Binds
    abstract fun bindLockStartPolicy(policy: TestLockStart): LockStartPolicy

    @Binds
    abstract fun bindMonotonicClock(clock: TestMonotonicClock): MonotonicClock
}
