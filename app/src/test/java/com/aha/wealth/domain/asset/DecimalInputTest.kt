package com.aha.wealth.domain.asset

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal

class DecimalInputTest {
    @Test
    fun dotsGroupThousandsAndACommaMarksDecimals() {
        assertEquals(BigDecimal("1234567"), DecimalInput.parse("1.234.567"))
        assertEquals(BigDecimal("1.5"), DecimalInput.parse("1,5"))
        assertEquals(BigDecimal("1234.25"), DecimalInput.parse(" 1.234,25 "))
        assertEquals(BigDecimal("0"), DecimalInput.parse("0"))
    }

    @Test
    fun anythingThatIsNotAPositiveDecimalNumberIsRejected() {
        listOf("", "  ", "abc", "1,2,3", "-5", "1,", ",5", "1e3", "12a").forEach {
            assertNull("'$it'", DecimalInput.parse(it))
        }
    }
}
