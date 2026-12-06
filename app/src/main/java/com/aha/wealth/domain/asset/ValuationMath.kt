package com.aha.wealth.domain.asset

import java.math.BigDecimal
import java.math.RoundingMode

object ValuationMath {
    fun value(
        quantity: BigDecimal,
        unitPrice: BigDecimal,
    ): BigDecimal = quantity.multiply(unitPrice).setScale(0, RoundingMode.HALF_UP)
}
