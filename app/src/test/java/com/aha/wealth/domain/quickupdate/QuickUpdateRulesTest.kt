package com.aha.wealth.domain.quickupdate

import com.aha.wealth.domain.asset.AssetError
import com.aha.wealth.domain.asset.ValuationInput
import com.aha.wealth.domain.asset.testToday
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal

/** F-005 U5, U6 and U11 through the F-006 valuation rules. */
class QuickUpdateRulesTest {
    private fun errors(
        row: QuickUpdateRow,
        entry: RowEntry.Edited,
    ) = QuickUpdateRules.errors(row, entry, testToday, testToday)

    private fun value(
        row: QuickUpdateRow,
        entry: RowEntry,
    ) = QuickUpdateRules.newValue(row, entry)

    @Test
    fun anAmountMayBeZeroButNotNegativeOrFractional() {
        val row = depositRow("a")

        assertEquals(emptySet<AssetError>(), errors(row, RowEntry.Edited("0")))
        assertEquals(BigDecimal.ZERO, value(row, RowEntry.Edited("0")))
        assertEquals(setOf(AssetError.ValuationAmountInvalid), errors(row, RowEntry.Edited("-1")))
        assertEquals(setOf(AssetError.ValuationAmountInvalid), errors(row, RowEntry.Edited("1,5")))
        assertNull(value(row, RowEntry.Edited("1,5")))
    }

    @Test
    fun aBlankFieldTakesTheNumberOfTheCurrentValuation() {
        val row = goldRow("sjc")

        assertEquals(
            ValuationInput(quantity = "2,5", unitPrice = "9000000", date = testToday),
            QuickUpdateRules.input(row, RowEntry.Edited("", "9000000"), testToday),
        )
        assertEquals(BigDecimal("22500000"), value(row, RowEntry.Edited("", "9000000")))
        assertEquals(
            ValuationInput(quantity = "3", unitPrice = "8500000", date = testToday),
            QuickUpdateRules.input(row, RowEntry.Edited("3", ""), testToday),
        )
        assertEquals(BigDecimal("25500000"), value(row, RowEntry.Edited("3", "")))
    }

    @Test
    fun aQuantityTakesSixDecimalsAndTheValueIsRoundedHalfUp() {
        val row = stockRow("fpt")

        assertEquals(emptySet<AssetError>(), errors(row, RowEntry.Edited("1,123456")))
        assertEquals(setOf(AssetError.QuantityTooPrecise), errors(row, RowEntry.Edited("1,1234567")))
        assertEquals(BigDecimal("50000"), value(row, RowEntry.Edited("1,5", "33333")))
    }

    @Test
    fun aPriceMustBeAWholeNumberAboveZero() {
        val row = stockRow("fpt")

        assertEquals(setOf(AssetError.PriceInvalid), errors(row, RowEntry.Edited("", "0")))
        assertNull(value(row, RowEntry.Edited("", "0")))
    }

    @Test
    fun anUnchangedRowKeepsTheCurrentValueAndAnUntouchedRowHasNone() {
        val row = depositRow("a")

        assertEquals(BigDecimal("200000000"), value(row, RowEntry.Unchanged))
        assertEquals(
            RowChange(BigDecimal.ZERO, BigDecimal("0.0"), false),
            QuickUpdateRules.change(row, RowEntry.Unchanged),
        )
        assertNull(value(row, RowEntry.Untouched))
        assertNull(QuickUpdateRules.change(row, RowEntry.Untouched))
    }

    @Test
    fun theChangeIsTheNewValueMinusTheCurrentOneWithItsPercent() {
        assertEquals(
            RowChange(BigDecimal("1000000"), BigDecimal("0.5"), false),
            QuickUpdateRules.change(depositRow("a"), RowEntry.Edited("201000000")),
        )
        assertEquals(
            RowChange(BigDecimal("5000000"), null, false),
            QuickUpdateRules.change(depositRow("empty", value = "0"), RowEntry.Edited("5000000")),
        )
        assertNull(QuickUpdateRules.change(depositRow("a"), RowEntry.Edited("1,5")))
    }

    @Test
    fun aChangeOfMoreThanTwentyPercentIsABigJump() {
        val row = depositRow("a")

        assertEquals(false, QuickUpdateRules.change(row, RowEntry.Edited("240000000"))?.isBigJump)
        assertEquals(true, QuickUpdateRules.change(row, RowEntry.Edited("240020000"))?.isBigJump)
    }
}
