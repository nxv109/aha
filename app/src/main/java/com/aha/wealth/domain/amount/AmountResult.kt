package com.aha.wealth.domain.amount

import java.math.BigDecimal

sealed interface AmountResult {
    data object Empty : AmountResult

    data class Value(
        val amount: BigDecimal,
    ) : AmountResult

    data object DivideByZero : AmountResult

    data object TooLarge : AmountResult
}
