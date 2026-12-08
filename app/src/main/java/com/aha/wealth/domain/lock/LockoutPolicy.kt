package com.aha.wealth.domain.lock

object LockoutPolicy {
    const val FREE_ATTEMPTS = 5
    private const val FIRST_LOCK_MS = 30_000L
    private const val MAX_LOCK_MS = 15 * 60_000L
    private const val MAX_DOUBLINGS = 5

    /** L4: how long to lock after [failedAttempts] consecutive wrong PINs; 0 means no lock. */
    fun lockMillis(failedAttempts: Int): Long {
        if (failedAttempts < FREE_ATTEMPTS) return 0
        val doublings = failedAttempts - FREE_ATTEMPTS
        return (FIRST_LOCK_MS shl doublings.coerceAtMost(MAX_DOUBLINGS)).coerceAtMost(MAX_LOCK_MS)
    }
}
