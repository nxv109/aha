package com.aha.wealth.presentation.lock

/** The line under the dots after a wrong PIN, when the pad is not locked (L2). */
sealed interface UnlockMessage {
    /** One of the free tries is gone; [left] remain before the first lockout. */
    data class AttemptsLeft(
        val left: Int,
    ) : UnlockMessage

    /** The plain "wrong PIN" once the free tries are used up. */
    data object Wrong : UnlockMessage
}

data class UnlockUiState(
    val entered: Int = 0,
    val message: UnlockMessage? = null,
    /** Grows with every wrong PIN so the dots shake once per error. */
    val errorCount: Int = 0,
    /** Seconds left of a lockout (rounded up); 0 when the pad can be used (L4). */
    val lockedSeconds: Int = 0,
    /** The owner turned the fingerprint on and the phone can read one now (L9); the key and the prompt depend on it. */
    val biometricAvailable: Boolean = false,
    val isUnlocked: Boolean = false,
)
