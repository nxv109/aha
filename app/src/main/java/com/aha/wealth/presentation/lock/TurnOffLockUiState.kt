package com.aha.wealth.presentation.lock

/** The state of the turn-off-lock screen (L12). Like the other PIN screens, it never holds a PIN, only how many digits are typed. */
data class TurnOffLockUiState(
    val entered: Int = 0,
    val message: UnlockMessage? = null,
    /** Grows with every wrong PIN so the dots shake once per error. */
    val errorCount: Int = 0,
    /** Seconds left of a lockout (rounded up); 0 when the pad can be used (L4). */
    val lockedSeconds: Int = 0,
    val isDone: Boolean = false,
)
