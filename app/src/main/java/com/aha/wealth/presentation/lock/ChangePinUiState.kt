package com.aha.wealth.presentation.lock

enum class ChangePinStep { CURRENT, NEW, CONFIRM }

/** The state of the change-PIN screen (L3). Like the other PIN screens, it never holds a PIN, only how many digits are typed. */
data class ChangePinUiState(
    val step: ChangePinStep = ChangePinStep.CURRENT,
    val entered: Int = 0,
    /** After a wrong or after a lockout on the current-PIN step, as on the lock screen (L2). */
    val message: UnlockMessage? = null,
    /** The two entries of the new PIN differed; shown on the new-PIN step until it is completed again. */
    val mismatch: Boolean = false,
    /** Grows with every error so the dots shake once per error. */
    val errorCount: Int = 0,
    /** Seconds left of a lockout (rounded up); 0 when the pad can be used (L4). */
    val lockedSeconds: Int = 0,
    val isDone: Boolean = false,
)
