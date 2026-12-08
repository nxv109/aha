package com.aha.wealth.domain.lock

sealed interface VerifyResult {
    data object Success : VerifyResult

    /** The PIN pad is locked; nothing was checked. */
    data class LockedOut(
        val remainingMillis: Long,
    ) : VerifyResult

    /** A wrong PIN. [lockedForMillis] is above 0 when this attempt started a lockout. */
    data class Wrong(
        val failedAttempts: Int,
        val lockedForMillis: Long,
    ) : VerifyResult {
        /** Tries left before the next lockout, for the "Còn {n} lần thử" line. */
        val attemptsLeft: Int get() = (LockoutPolicy.FREE_ATTEMPTS - failedAttempts).coerceAtLeast(0)
    }
}
