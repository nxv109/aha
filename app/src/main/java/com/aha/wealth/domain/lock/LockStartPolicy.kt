package com.aha.wealth.domain.lock

import javax.inject.Inject

/** What the lock state is when the process starts. The only thing a test replaces; nothing in `main` can bypass it. */
interface LockStartPolicy {
    fun initialState(
        hasPin: Boolean,
        lockEnabled: Boolean,
    ): AppLockState
}

/** L1, L5 and L12: without a PIN the first-time screen; with one the lock screen, unless the owner turned the lock off. */
class ProcessStartLockPolicy @Inject constructor() : LockStartPolicy {
    override fun initialState(
        hasPin: Boolean,
        lockEnabled: Boolean,
    ): AppLockState =
        when {
            !hasPin -> AppLockState.NeedsSetup
            !lockEnabled -> AppLockState.Unlocked
            else -> AppLockState.Locked
        }
}
