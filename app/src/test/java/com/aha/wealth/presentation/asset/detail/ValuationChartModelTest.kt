package com.aha.wealth.presentation.asset.detail

import com.aha.wealth.domain.asset.Currencies
import com.aha.wealth.domain.asset.Valuation
import com.aha.wealth.domain.asset.ValuationMethod
import com.aha.wealth.domain.asset.ValuationSource
import com.aha.wealth.domain.asset.testToday
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal

/** The history chart's points, computed before anything is drawn. */
class ValuationChartModelTest {
    private fun valuation(
        daysAgo: Long,
        value: String,
        quantity: String? = null,
        price: String? = null,
    ) = Valuation(
        "v$daysAgo",
        "a",
        testToday.minusDays(daysAgo),
        quantity?.let(::BigDecimal),
        price?.let(::BigDecimal),
        BigDecimal(value),
        Currencies.VND,
        ValuationSource.MANUAL,
        1L,
    )

    private fun xs(model: ValuationChartModel?) = model!!.points.map { it.x }

    private fun ys(model: ValuationChartModel?) = model!!.points.map { it.y }

    @Test
    fun theOldestValuationIsOnTheLeftAndDaysKeepTheirRealSpacing() {
        // Newest first, as S7 holds them.
        val model =
            ValuationChartModel.of(
                listOf(valuation(0, "80"), valuation(8, "90"), valuation(10, "85")),
                ValuationMethod.TOTAL_VALUE,
            )

        assertEquals(listOf(0f, 0.2f, 1f), xs(model))
        assertEquals(listOf(0.5f, 1f, 0f), ys(model))
        assertEquals(testToday.minusDays(10), model!!.firstDate)
        assertEquals(testToday, model.lastDate)
        assertEquals(BigDecimal("85"), model.firstValue)
        assertEquals(BigDecimal("80"), model.lastValue)
    }

    @Test
    fun equalValuesDrawAFlatLineInTheMiddle() {
        val model =
            ValuationChartModel.of(listOf(valuation(0, "200"), valuation(3, "200")), ValuationMethod.TOTAL_VALUE)

        assertEquals(listOf(0.5f, 0.5f), ys(model))
    }

    @Test
    fun aQuantityAssetFollowsItsUnitPriceAndATotalValueAssetItsValue() {
        val valuations =
            listOf(
                valuation(0, "170000000", quantity = "2000", price = "85000"),
                valuation(5, "85000000", quantity = "1000", price = "85000"),
            )

        val byPrice = ValuationChartModel.of(valuations, ValuationMethod.QUANTITY_PRICE)
        assertEquals(listOf(0.5f, 0.5f), ys(byPrice))
        assertEquals(BigDecimal("85000"), byPrice!!.lastValue)

        assertEquals(listOf(0f, 1f), ys(ValuationChartModel.of(valuations, ValuationMethod.TOTAL_VALUE)))
    }

    @Test
    fun oneValuationHasNoChart() {
        assertNull(ValuationChartModel.of(listOf(valuation(0, "1")), ValuationMethod.TOTAL_VALUE))
        assertNull(ValuationChartModel.of(emptyList(), ValuationMethod.TOTAL_VALUE))
    }
}
