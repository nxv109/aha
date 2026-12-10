package com.aha.wealth.domain.amount

import com.aha.wealth.domain.amount.AmountKey.Clear
import com.aha.wealth.domain.amount.AmountKey.Delete
import com.aha.wealth.domain.amount.AmountKey.Digit
import com.aha.wealth.domain.amount.AmountKey.Operator
import com.aha.wealth.domain.amount.AmountKey.TripleZero
import com.aha.wealth.domain.amount.AmountOperator.DIVIDE
import com.aha.wealth.domain.amount.AmountOperator.MINUS
import com.aha.wealth.domain.amount.AmountOperator.PLUS
import com.aha.wealth.domain.amount.AmountOperator.TIMES
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class AmountExpressionTest {
    private fun typed(
        vararg keys: AmountKey,
        from: String = "",
    ): String = keys.fold(from) { text, key -> AmountExpression.type(text, key) }

    private fun value(expression: String): AmountResult = AmountExpression.evaluate(expression)

    @Test
    fun digitsAndOperatorsAreAppendedAtTheEnd() {
        assertEquals("12+3", typed(Digit(1), Digit(2), Operator(PLUS), Digit(3)))
        assertEquals("5000000+2", typed(Operator(PLUS), Digit(2), from = "5000000"))
        assertEquals("50000007", typed(Digit(7), from = "5000000"))
    }

    @Test
    fun anExpressionCannotStartWithAnOperator() {
        listOf(PLUS, MINUS, TIMES, DIVIDE).forEach { assertEquals("", typed(Operator(it))) }
    }

    @Test
    fun aSecondOperatorInARowReplacesTheFirst() {
        assertEquals("1×", typed(Digit(1), Operator(PLUS), Operator(MINUS), Operator(TIMES)))
    }

    @Test
    fun aLeadingZeroIsReplacedByTheNextDigit() {
        assertEquals("7", typed(Digit(0), Digit(7)))
        assertEquals("0", typed(Digit(0), Digit(0)))
        assertEquals("5+8", typed(Digit(5), Operator(PLUS), Digit(0), Digit(8)))
        assertEquals("10", typed(Digit(1), Digit(0)))
    }

    @Test
    fun tripleZeroNeedsANumberThatIsNotZero() {
        assertEquals("", typed(TripleZero))
        assertEquals("0", typed(Digit(0), TripleZero))
        assertEquals("5+", typed(Digit(5), Operator(PLUS), TripleZero))
        assertEquals("5000", typed(Digit(5), TripleZero))
    }

    @Test
    fun aNumberStopsAtFifteenDigits() {
        val fourteen = "1".repeat(14)
        assertEquals("1".repeat(15), typed(Digit(1), Digit(1), from = fourteen))
        assertEquals(fourteen + "0", typed(TripleZero, from = fourteen))
        assertEquals("1".repeat(15) + "+2", typed(Operator(PLUS), Digit(2), from = "1".repeat(15)))
    }

    @Test
    fun deleteRemovesTheLastCharacterAndClearEmptiesTheField() {
        assertEquals("12+", typed(Delete, from = "12+3"))
        assertEquals("12", typed(Delete, Delete, from = "12+3"))
        assertEquals("", typed(Delete))
        assertEquals("", typed(Clear, from = "12+3"))
    }

    @Test
    fun timesAndDivideComeBeforePlusAndMinus() {
        assertEquals(AmountResult.Value(BigDecimal("200000")), value("100000+50000×2"))
        assertEquals(AmountResult.Value(BigDecimal("90")), value("100−20÷2"))
        assertEquals(AmountResult.Value(BigDecimal("15")), value("10÷2×3"))
        assertEquals(AmountResult.Value(BigDecimal("1550000")), value("1200000+350000"))
    }

    @Test
    fun onlyTheFinalResultIsRoundedHalfUpToWholeDong() {
        assertEquals(AmountResult.Value(BigDecimal("33333")), value("100000÷3"))
        assertEquals(AmountResult.Value(BigDecimal("3")), value("5÷2"))
        assertEquals(AmountResult.Value(BigDecimal("5")), value("5÷2×2"))
        assertEquals(AmountResult.Value(BigDecimal("100000")), value("100000÷3×3"))
    }

    @Test
    fun aTrailingOperatorIsDropped() {
        assertEquals(AmountResult.Value(BigDecimal("100000")), value("100000+"))
    }

    @Test
    fun aNegativeResultIsAValue() {
        assertEquals(AmountResult.Value(BigDecimal("-50")), value("50−100"))
    }

    @Test
    fun dividingByZeroIsAnError() {
        assertEquals(AmountResult.DivideByZero, value("100000÷0"))
        assertEquals(AmountResult.DivideByZero, value("1+100÷0×5"))
    }

    @Test
    fun aResultOverFifteenDigitsIsTooLarge() {
        val max = "9".repeat(15)
        assertEquals(AmountResult.Value(BigDecimal(max)), value(max))
        assertEquals(AmountResult.TooLarge, value("$max+1"))
        assertEquals(AmountResult.TooLarge, value("$max×$max"))
    }

    @Test
    fun anEmptyFieldIsEmpty() {
        assertEquals(AmountResult.Empty, value(""))
    }

    @Test
    fun anOperatorTellsAnExpressionFromAPlainNumber() {
        assertTrue(AmountExpression.hasOperator("1+2"))
        assertTrue(AmountExpression.hasOperator("1+"))
        assertFalse(AmountExpression.hasOperator("12"))
    }

    @Test
    fun sanitizeTypesEachCharacterAndReadsAsciiOperators() {
        assertEquals("1200000+350000", AmountExpression.sanitize("1.200.000 + 350.000"))
        assertEquals("8−2×3÷4", AmountExpression.sanitize("8-2*3/4"))
        assertEquals("2×3", AmountExpression.sanitize("2x3"))
        assertEquals("12", AmountExpression.sanitize("+a1b2"))
    }
}
