package com.aha.wealth.domain.amount

/** A key of the amount keypad (F-027). */
sealed interface AmountKey {
    data class Digit(
        val value: Int,
    ) : AmountKey

    data object TripleZero : AmountKey

    data class Operator(
        val operator: AmountOperator,
    ) : AmountKey

    data object Delete : AmountKey

    data object Clear : AmountKey
}

enum class AmountOperator(
    val symbol: Char,
) {
    PLUS('+'),
    MINUS('−'),
    TIMES('×'),
    DIVIDE('÷'),
}
