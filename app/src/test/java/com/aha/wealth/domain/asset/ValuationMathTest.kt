package com.aha.wealth.domain.asset

import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal

class ValuationMathTest {
    @Test
    fun quantityTimesPriceIsRoundedHalfUpToWholeDong() {
        assertEquals(BigDecimal("5"), ValuationMath.value(BigDecimal("1.5"), BigDecimal("3")))
        assertEquals(BigDecimal("4"), ValuationMath.value(BigDecimal("1.4"), BigDecimal("3")))
        assertEquals(BigDecimal("85000000"), ValuationMath.value(BigDecimal("1000"), BigDecimal("85000")))
        assertEquals(BigDecimal("12346"), ValuationMath.value(BigDecimal("0.123456"), BigDecimal("100000")))
    }
}
