package com.aha.wealth.domain.asset

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

/** V1 numbers and date, the new value and V5. */
class ValuationRulesTest {
    private fun quantityPrice(
        quantity: String = "1.000",
        unitPrice: String = "90.000",
    ) = ValuationInput(quantity = quantity, unitPrice = unitPrice, date = testToday)

    private fun total(amount: String) = ValuationInput(amount = amount, date = testToday)

    private fun errors(
        method: ValuationMethod,
        input: ValuationInput,
    ) = ValuationRules.validate(method, input, testToday)

    @Test
    fun aQuantityNeedsAtMostSixDecimalsAndAPriceAWholeNumberAboveZero() {
        val method = ValuationMethod.QUANTITY_PRICE
        assertEquals(emptySet<AssetError>(), errors(method, quantityPrice(quantity = "0,000001", unitPrice = "1")))
        assertEquals(setOf(AssetError.QuantityTooPrecise), errors(method, quantityPrice(quantity = "0,0000001")))
        assertEquals(setOf(AssetError.QuantityInvalid), errors(method, quantityPrice(quantity = "0")))
        assertEquals(setOf(AssetError.PriceInvalid), errors(method, quantityPrice(unitPrice = "0")))
        assertEquals(
            setOf(AssetError.QuantityInvalid, AssetError.PriceInvalid),
            errors(method, quantityPrice(quantity = "", unitPrice = "1,5")),
        )
    }

    @Test
    fun aTotalValueMayBeZeroButNotEmptyNegativeOrFractional() {
        val method = ValuationMethod.TOTAL_VALUE
        assertEquals(emptySet<AssetError>(), errors(method, total("0")))
        assertEquals(emptySet<AssetError>(), errors(method, total("206.000.000")))
        listOf("", "-1", "1,5").forEach {
            assertEquals("'$it'", setOf(AssetError.ValuationAmountInvalid), errors(method, total(it)))
        }
    }

    @Test
    fun theDateMayBeTodayOrAnyEarlierDayButNotTomorrow() {
        val method = ValuationMethod.TOTAL_VALUE
        assertEquals(emptySet<AssetError>(), errors(method, total("1").copy(date = testToday.minusYears(10))))
        assertEquals(setOf(AssetError.DateInFuture), errors(method, total("1").copy(date = testToday.plusDays(1))))
    }

    @Test
    fun theNewValueIsQuantityTimesPriceRoundedOrTheAmountAndNothingWhileInvalid() {
        assertEquals(
            BigDecimal("90000000"),
            ValuationRules.value(ValuationMethod.QUANTITY_PRICE, quantityPrice()),
        )
        assertEquals(
            BigDecimal("5"),
            ValuationRules.value(ValuationMethod.QUANTITY_PRICE, quantityPrice(quantity = "1,5", unitPrice = "3")),
        )
        assertEquals(BigDecimal("0"), ValuationRules.value(ValuationMethod.TOTAL_VALUE, total("0")))
        assertNull(ValuationRules.value(ValuationMethod.QUANTITY_PRICE, quantityPrice(unitPrice = "")))
        assertNull(ValuationRules.value(ValuationMethod.TOTAL_VALUE, total("")))
    }

    @Test
    fun aMoveOfMoreThanTwentyPercentIsReportedAsASignedWholePercent() {
        assertNull(ValuationRules.bigJump(BigDecimal("120"), BigDecimal("100")))
        assertNull(ValuationRules.bigJump(BigDecimal("80"), BigDecimal("100")))
        assertEquals(20, ValuationRules.bigJump(BigDecimal("120010"), BigDecimal("100000")))
        assertEquals(-21, ValuationRules.bigJump(BigDecimal("79000"), BigDecimal("100000")))
        assertEquals(900, ValuationRules.bigJump(BigDecimal("850000000"), BigDecimal("85000000")))
    }

    @Test
    fun nothingIsReportedWhenTheComparedValueIsZero() {
        assertNull(ValuationRules.bigJump(BigDecimal("5000000"), BigDecimal.ZERO))
    }

    @Test
    fun theChangeIsTheNewValueMinusTheComparedOne() {
        assertEquals(BigDecimal("5000000"), ValuationRules.change(BigDecimal("90000000"), BigDecimal("85000000")))
        assertEquals(BigDecimal("-1"), ValuationRules.change(BigDecimal("0"), BigDecimal("1")))
    }

    @Test
    fun aMoveOfExactlyTwentyPercentIsNotBigButOneOfTwentyPointZeroOneIs() {
        assertFalse(ValuationRules.isBigJump(BigDecimal("240000000"), BigDecimal("200000000")))
        assertFalse(ValuationRules.isBigJump(BigDecimal("160000000"), BigDecimal("200000000")))
        assertTrue(ValuationRules.isBigJump(BigDecimal("240020000"), BigDecimal("200000000")))
        assertTrue(ValuationRules.isBigJump(BigDecimal("159980000"), BigDecimal("200000000")))
        assertFalse(ValuationRules.isBigJump(BigDecimal("5000000"), BigDecimal.ZERO))
    }

    @Test
    fun theChangePercentHasOneDecimalRoundedHalfUpAndIsMissingWhenTheComparedValueIsZero() {
        assertEquals(BigDecimal("0.5"), ValuationRules.changePercent(BigDecimal("201000000"), BigDecimal("200000000")))
        assertEquals(BigDecimal("-0.5"), ValuationRules.changePercent(BigDecimal("199000000"), BigDecimal("200000000")))
        assertEquals(BigDecimal("33.3"), ValuationRules.changePercent(BigDecimal("400"), BigDecimal("300")))
        assertEquals(BigDecimal("0.1"), ValuationRules.changePercent(BigDecimal("100050"), BigDecimal("100000")))
        assertEquals(BigDecimal("0.0"), ValuationRules.changePercent(BigDecimal("100"), BigDecimal("100")))
        assertNull(ValuationRules.changePercent(BigDecimal("5000000"), BigDecimal.ZERO))
    }
}
