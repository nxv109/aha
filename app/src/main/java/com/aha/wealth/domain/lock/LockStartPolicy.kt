package com.aha.wealth.domain.lock

import javax.inject.Inject

/** What the lock state is when the process starts. The only thing a test replaces; nothing in `main` can bypass it. */
interface LockStartPolicy {
    fun initialState(hasPin: Boolean): AppLockState
}

/** L1 and L5a: without a PIN the first-time screen, with one the lock screen, on every new process. */
class ProcessStartLockPolicy @Inject constructor() : LockStartPolicy {
    override fun initialState(hasPin: Boolean): AppLockState =
        if (hasPin) AppLockState.Locked else AppLockState.NeedsSetup
}
