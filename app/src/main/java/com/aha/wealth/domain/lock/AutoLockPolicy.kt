package com.aha.wealth.domain.lock

object AutoLockPolicy {
    /** L5: lock when the app was away for at least the chosen time. */
    fun shouldLock(
        autoLock: AutoLock,
        backgroundMillis: Long,
    ): Boolean = backgroundMillis >= autoLock.thresholdMillis
}
