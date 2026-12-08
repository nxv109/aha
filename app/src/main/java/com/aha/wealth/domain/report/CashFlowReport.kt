package com.aha.wealth.domain.report

import com.aha.wealth.domain.transaction.CashFlow
import com.aha.wealth.domain.transaction.TransactionHistory
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth

/** P2: what T5 counts as money into and out of the invested part during [month]. */
data class MonthlyCashFlow(
    val month: YearMonth,
    val deposits: BigDecimal,
    val withdrawals: BigDecimal,
) {
    val net: BigDecimal get() = deposits - withdrawals
}

/** H-S2's cash-flow card: every month of [period], oldest first, and when the counted data starts (P3). */
data class CashFlowReport(
    val period: ReportPeriod,
    val months: List<MonthlyCashFlow>,
    /** The month of the earliest active deposit or withdrawal ever; null when there is none. */
    val dataSince: YearMonth?,
) {
    val hasAny: Boolean get() = dataSince != null

    /** P3: "Có dữ liệu từ …" shows when the data starts after the period's first month. */
    val showsDataSince: Boolean get() = dataSince != null && dataSince > months.first().month

    val deposits: BigDecimal get() = months.fold(BigDecimal.ZERO) { sum, it -> sum + it.deposits }
    val withdrawals: BigDecimal get() = months.fold(BigDecimal.ZERO) { sum, it -> sum + it.withdrawals }
    val net: BigDecimal get() = deposits - withdrawals

    companion object {
        /** [history] holds every transaction with its T5 flow, by month; canceled ones count as none. */
        fun of(
            history: TransactionHistory,
            period: ReportPeriod,
            today: LocalDate,
        ): CashFlowReport {
            val byMonth = history.months.associateBy { it.month }
            val months =
                period.months(today).map { month ->
                    val counted = byMonth[month]
                    MonthlyCashFlow(
                        month,
                        counted?.deposits ?: BigDecimal.ZERO,
                        counted?.withdrawals ?: BigDecimal.ZERO,
                    )
                }
            // A sell taken out of the invested part may be 0 ₫, so the earliest month is found by flow, not amount.
            val dataSince =
                history.months
                    .filter { month -> month.rows.any { it.cashFlow != CashFlow.NONE } }
                    .minOfOrNull { it.month }
            return CashFlowReport(period, months, dataSince)
        }
    }
}
