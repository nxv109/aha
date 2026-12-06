package com.aha.wealth.domain.asset

import java.math.BigDecimal

object DecimalInput {
    private val plainNumber = Regex("""\d+(,\d+)?""")

    fun parse(text: String): BigDecimal? {
        val digits = text.trim().replace(".", "")
        if (!plainNumber.matches(digits)) return null
        return BigDecimal(digits.replace(',', '.'))
    }
}

internal fun BigDecimal.isWhole(): Boolean = signum() == 0 || stripTrailingZeros().scale() <= 0

internal fun BigDecimal.normalized(): BigDecimal =
    stripTrailingZeros().let {
        if (it.scale() <
            0
        ) {
            it.setScale(0)
        } else {
            it
        }
    }
