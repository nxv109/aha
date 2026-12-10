package com.aha.wealth.presentation.asset.detail

import org.junit.Assert.assertEquals
import org.junit.Test

class AmountDigitsTest {
    @Test
    fun onlyDigitsAreKept() {
        assertEquals("10000000", "10.000.000 ₫".amountDigits())
        assertEquals("", "abc".amountDigits())
    }

    @Test
    fun aLeadingMinusFromANegativeKeypadResultIsKeptSoTheFieldFailsItsCheck() {
        assertEquals("-50", "-50".amountDigits())
        assertEquals("50", "5-0".amountDigits())
    }
}
