package com.aha.wealth.domain.lock

object PinRules {
    const val LENGTH = 6

    /** L2: exactly six ASCII digits. */
    fun isValid(pin: String): Boolean = pin.length == LENGTH && pin.all { it in '0'..'9' }
}
