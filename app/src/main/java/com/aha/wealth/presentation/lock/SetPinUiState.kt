package com.aha.wealth.presentation.lock

enum class SetPinStep { ENTER, CONFIRM }

/** The state of the first-time PIN screen (L1). The PIN itself never appears here, only how many digits are typed. */
data class SetPinUiState(
    val step: SetPinStep = SetPinStep.ENTER,
    val entered: Int = 0,
    /** The two entries differed; shown on the first step until it is completed again or reset. */
    val mismatch: Boolean = false,
    /** Grows with every mismatch so the dots shake once per error. */
    val errorCount: Int = 0,
    val isDone: Boolean = false,
)
