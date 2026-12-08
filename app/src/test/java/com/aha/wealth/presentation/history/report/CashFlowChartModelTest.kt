package com.aha.wealth.presentation.history.report

import com.aha.wealth.domain.report.MonthlyCashFlow
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal
import java.time.YearMonth

class CashFlowChartModelTest {
    private fun month(
        year: Int,
        month: Int,
        deposits: String = "0",
        withdrawals: String = "0",
    ) = MonthlyCashFlow(YearMonth.of(year, month), BigDecimal(deposits), BigDecimal(withdrawals))

    @Test
    fun barsScaleToTheLargestDepositOrWithdrawalOfThePeriod() {
        val bars =
            CashFlowChartModel.of(
                listOf(
                    month(2026, 10, deposits = "30000000"),
                    month(2026, 11, deposits = "29013500", withdrawals = "5000000"),
                    month(2026, 12),
                ),
            )

        assertEquals(1f, bars[0].depositHeight, 0.0001f)
        assertEquals(0f, bars[0].withdrawalHeight, 0.0001f)
        assertEquals(0.96711f, bars[1].depositHeight, 0.0001f)
        assertEquals(0.16667f, bars[1].withdrawalHeight, 0.0001f)
        assertEquals(0f, bars[2].depositHeight, 0.0001f)
    }

    @Test
    fun aWithdrawalCanSetTheScale() {
        val bars = CashFlowChartModel.of(listOf(month(2026, 11, deposits = "1000000", withdrawals = "4000000")))

        assertEquals(0.25f, bars.single().depositHeight, 0.0001f)
        assertEquals(1f, bars.single().withdrawalHeight, 0.0001f)
    }

    @Test
    fun aPeriodOfZerosHasFlatBars() {
        val bars = CashFlowChartModel.of(listOf(month(2026, 11), month(2026, 12)))

        assertEquals(listOf(0f, 0f), bars.map { it.depositHeight })
        assertEquals(listOf(0f, 0f), bars.map { it.withdrawalHeight })
    }

    @Test
    fun labelsAreTheMonthAndJanuaryCarriesItsYear() {
        val bars = CashFlowChartModel.of(listOf(month(2026, 11), month(2026, 12), month(2027, 1)))

        assertEquals(listOf("11", "12", "01/27"), bars.map { it.label })
    }
}
