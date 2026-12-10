package com.aha.wealth.domain.amount

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/**
 * An arithmetic expression typed into a money field (F-027): digits and the four
 * [AmountOperator] symbols, no grouping dots, no spaces.
 */
object AmountExpression {
    const val MAX_DIGITS = 15

    private val upperBound = BigDecimal.TEN.pow(MAX_DIGITS)
    private val operators = AmountOperator.entries.associateBy { it.symbol }

    /** Applies one key press, always at the end of [current] (K4, K5). */
    fun type(
        current: String,
        key: AmountKey,
    ): String =
        when (key) {
            is AmountKey.Digit -> appendDigits(current, key.value.toString())
            AmountKey.TripleZero -> appendDigits(current, "000")
            is AmountKey.Operator -> appendOperator(current, key.operator.symbol)
            AmountKey.Delete -> current.dropLast(1)
            AmountKey.Clear -> ""
        }

    /** Times and divide before plus and minus; only the final result is rounded half-up to whole dong (K2, K3, K7). */
    fun evaluate(expression: String): AmountResult {
        val text = expression.trimEnd { it in operators }
        if (text.isEmpty()) return AmountResult.Empty
        val numbers = text.split(*operators.keys.toCharArray()).map(::BigDecimal)
        val signs = text.filter { it in operators }.map { operators.getValue(it) }
        var total = BigDecimal.ZERO
        var term = numbers.first()
        var termSign = AmountOperator.PLUS
        signs.forEachIndexed { index, operator ->
            val next = numbers[index + 1]
            when (operator) {
                AmountOperator.TIMES -> {
                    term = term.multiply(next)
                }

                AmountOperator.DIVIDE -> {
                    if (next.signum() == 0) return AmountResult.DivideByZero
                    term = term.divide(next, MathContext.DECIMAL128)
                }

                else -> {
                    total = total.plus(term, termSign)
                    term = next
                    termSign = operator
                }
            }
        }
        val result = total.plus(term, termSign).setScale(0, RoundingMode.HALF_UP)
        return if (result.abs() >= upperBound) AmountResult.TooLarge else AmountResult.Value(result)
    }

    fun hasOperator(expression: String): Boolean = expression.any { it in operators }

    /** Types [text] key by key, so text set by tests or accessibility services follows the same rules. */
    fun sanitize(text: String): String = text.mapNotNull(::keyFor).fold("") { current, key -> type(current, key) }

    private fun keyFor(char: Char): AmountKey? =
        when (char) {
            in '0'..'9' -> AmountKey.Digit(char.digitToInt())
            '+' -> AmountKey.Operator(AmountOperator.PLUS)
            '-', AmountOperator.MINUS.symbol -> AmountKey.Operator(AmountOperator.MINUS)
            '*', 'x', 'X', AmountOperator.TIMES.symbol -> AmountKey.Operator(AmountOperator.TIMES)
            '/', AmountOperator.DIVIDE.symbol -> AmountKey.Operator(AmountOperator.DIVIDE)
            else -> null
        }

    private fun appendDigits(
        current: String,
        digits: String,
    ): String {
        val number = current.takeLastWhile(Char::isDigit)
        if (digits.length > 1 && number.trimStart('0').isEmpty()) return current
        val merged = (number + digits).trimStart('0').ifEmpty { "0" }
        return current.dropLast(number.length) + merged.take(maxOf(MAX_DIGITS, number.length))
    }

    private fun appendOperator(
        current: String,
        symbol: Char,
    ): String =
        when {
            current.isEmpty() -> current
            current.last() in operators -> current.dropLast(1) + symbol
            else -> current + symbol
        }

    private fun BigDecimal.plus(
        term: BigDecimal,
        sign: AmountOperator,
    ): BigDecimal = if (sign == AmountOperator.MINUS) subtract(term) else add(term)
}
