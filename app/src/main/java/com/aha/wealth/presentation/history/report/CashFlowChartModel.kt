package com.aha.wealth.presentation.history.report

import com.aha.wealth.domain.report.MonthlyCashFlow
import java.math.BigDecimal
import java.math.MathContext
import java.time.YearMonth
import java.time.format.DateTimeFormatter

/** One month of H-S2's chart: the deposit above the axis and the withdrawal below it, each in 0..1. */
data class CashFlowBar(
    val month: YearMonth,
    val depositHeight: Float,
    val withdrawalHeight: Float,
    /** "MM", or "MM/yy" for January. */
    val label: String,
)

object CashFlowChartModel {
    private val monthOnly = DateTimeFormatter.ofPattern("MM")
    private val monthAndYear = DateTimeFormatter.ofPattern("MM/yy")

    /** The scale is the period's largest deposit or withdrawal; amounts stay [BigDecimal] until the ratio. */
    fun of(months: List<MonthlyCashFlow>): List<CashFlowBar> {
        val max = months.flatMap { listOf(it.deposits, it.withdrawals) }.maxOrNull() ?: BigDecimal.ZERO
        return months.map {
            CashFlowBar(
                month = it.month,
                depositHeight = ratio(it.deposits, max),
                withdrawalHeight = ratio(it.withdrawals, max),
                label = it.month.format(if (it.month.monthValue == 1) monthAndYear else monthOnly),
            )
        }
    }

    private fun ratio(
        amount: BigDecimal,
        max: BigDecimal,
    ): Float = if (max.signum() == 0) 0f else amount.divide(max, MathContext.DECIMAL64).toFloat()
}
