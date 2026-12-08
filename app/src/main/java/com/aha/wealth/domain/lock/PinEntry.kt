package com.aha.wealth.domain.lock

/** The digits typed so far on a PIN pad. Stops at six, so a completed entry is reported once (L2). */
data class PinEntry(
    val digits: String = "",
) {
    val length: Int get() = digits.length
    val isComplete: Boolean get() = length == PinRules.LENGTH

    fun add(digit: Int): PinEntry {
        require(digit in 0..9) { "A PIN digit is 0 to 9" }
        return if (isComplete) this else copy(digits = digits + digit)
    }

    fun delete(): PinEntry = copy(digits = digits.dropLast(1))
}
