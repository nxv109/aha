package com.aha.wealth.core.designsystem

import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal

class MoneyFormatterTest {
    private fun vnd(value: String) = MoneyFormatter.formatVnd(BigDecimal(value))

    @Test
    fun zero() {
        assertEquals("0 ₫", vnd("0"))
    }

    @Test
    fun groupsThousandsWithDots() {
        assertEquals("1.234.567 ₫", vnd("1234567"))
    }

    @Test
    fun belowOneThousandHasNoSeparator() {
        assertEquals("999 ₫", vnd("999"))
    }

    @Test
    fun negativeAmountKeepsMinusSign() {
        assertEquals("-1.234.567 ₫", vnd("-1234567"))
    }

    @Test
    fun roundsHalfUpToWholeDong() {
        assertEquals("1.235 ₫", vnd("1234.5"))
        assertEquals("1.234 ₫", vnd("1234.49"))
    }

    @Test
    fun negativeAmountThatRoundsToZeroShowsPlainZero() {
        assertEquals("0 ₫", vnd("-0.4"))
    }

    @Test
    fun largeAmountKeepsEveryDigit() {
        assertEquals("12.345.678.901.234 ₫", vnd("12345678901234"))
    }
}
