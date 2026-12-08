package com.aha.wealth.domain.report

import com.aha.wealth.domain.asset.testToday
import com.aha.wealth.domain.transaction.CashFlow
import com.aha.wealth.domain.transaction.TransactionHistory
import com.aha.wealth.domain.transaction.TransactionMonth
import com.aha.wealth.domain.transaction.TransactionRow
import com.aha.wealth.domain.transaction.TransactionType
import com.aha.wealth.domain.transaction.testTransaction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth

class CashFlowReportTest {
    private fun month(
        month: Int,
        year: Int = 2026,
    ) = YearMonth.of(year, month)

    private fun row(
        amount: String,
        flow: CashFlow,
        date: LocalDate,
    ) = TransactionRow(
        transaction = testTransaction(TransactionType.DEPOSIT, amount, id = "$date-$amount", date = date),
        assetName = "Quỹ mở B",
        unit = null,
        platformName = "Vietcombank",
        targetName = null,
        cashFlow = flow,
    )

    /** Groups [rows] the way H-S1 does: newest month first, T5 totals per month. */
    private fun history(vararg rows: TransactionRow) =
        TransactionHistory(
            months =
                rows.groupBy { YearMonth.from(it.transaction.date) }.toSortedMap(reverseOrder()).map { (m, list) ->
                    TransactionMonth(
                        m,
                        list.filter { it.cashFlow == CashFlow.IN }.sumOf { it.transaction.amount },
                        list.filter { it.cashFlow == CashFlow.OUT }.sumOf { it.transaction.amount },
                        list,
                    )
                },
            platforms = emptyList(),
            hasAny = rows.isNotEmpty(),
        )

    @Test
    fun sixMonthsAreThisMonthAndTheFiveBeforeOldestFirst() {
        assertEquals((7..12).map { month(it) }, ReportPeriod.SIX_MONTHS.months(testToday))
    }

    @Test
    fun twelveMonthsCrossTheYear() {
        assertEquals((1..12).map { month(it) }, ReportPeriod.TWELVE_MONTHS.months(testToday))
        val february = LocalDate.of(2027, 2, 10)
        assertEquals(
            listOf(month(9), month(10), month(11), month(12), month(1, 2027), month(2, 2027)),
            ReportPeriod.SIX_MONTHS.months(february),
        )
    }

    @Test
    fun theLastAndFirstDayOfAMonthLandInTheirOwnMonth() {
        val report =
            CashFlowReport.of(
                history(
                    row("1000000", CashFlow.IN, LocalDate.of(2026, 10, 31)),
                    row("2000000", CashFlow.OUT, LocalDate.of(2026, 11, 1)),
                ),
                ReportPeriod.SIX_MONTHS,
                testToday,
            )

        val byMonth = report.months.associateBy { it.month }
        assertEquals(BigDecimal("1000000"), byMonth.getValue(month(10)).deposits)
        assertEquals(BigDecimal.ZERO, byMonth.getValue(month(10)).withdrawals)
        assertEquals(BigDecimal("2000000"), byMonth.getValue(month(11)).withdrawals)
        assertEquals(BigDecimal("-2000000"), byMonth.getValue(month(11)).net)
    }

    @Test
    fun monthsWithoutTransactionsCountZeroAndTheTotalsSumThePeriod() {
        val report =
            CashFlowReport.of(
                history(
                    row("30000000", CashFlow.IN, LocalDate.of(2026, 10, 10)),
                    row("5000000", CashFlow.OUT, LocalDate.of(2026, 11, 25)),
                    row("9000000", CashFlow.IN, LocalDate.of(2026, 5, 2)),
                ),
                ReportPeriod.SIX_MONTHS,
                testToday,
            )

        assertEquals((7..12).map { month(it) }, report.months.map { it.month })
        assertEquals(BigDecimal.ZERO, report.months.last().deposits)
        assertEquals(BigDecimal("30000000"), report.deposits)
        assertEquals(BigDecimal("5000000"), report.withdrawals)
        assertEquals(BigDecimal("25000000"), report.net)
    }

    @Test
    fun theDataStartsAtTheEarliestCountedMonthAndIsShownWhenAfterThePeriodStart() {
        val report =
            CashFlowReport.of(
                history(
                    row("100000", CashFlow.NONE, LocalDate.of(2026, 8, 15)),
                    row("30000000", CashFlow.IN, LocalDate.of(2026, 10, 10)),
                ),
                ReportPeriod.SIX_MONTHS,
                testToday,
            )

        assertEquals(month(10), report.dataSince)
        assertTrue(report.hasAny)
        assertTrue(report.showsDataSince)
    }

    @Test
    fun noDataSinceLineWhenTheDataCoversThePeriodStart() {
        val fromFirstMonth =
            CashFlowReport.of(
                history(row("1", CashFlow.OUT, LocalDate.of(2026, 7, 1))),
                ReportPeriod.SIX_MONTHS,
                testToday,
            )
        val fromBefore =
            CashFlowReport.of(
                history(row("1", CashFlow.IN, LocalDate.of(2025, 3, 1))),
                ReportPeriod.SIX_MONTHS,
                testToday,
            )

        assertFalse(fromFirstMonth.showsDataSince)
        assertFalse(fromBefore.showsDataSince)
        assertEquals(month(3, 2025), fromBefore.dataSince)
    }

    @Test
    fun withoutAnyDepositOrWithdrawalThereIsNoData() {
        val report =
            CashFlowReport.of(
                history(row("1000000", CashFlow.NONE, LocalDate.of(2026, 12, 1))),
                ReportPeriod.SIX_MONTHS,
                testToday,
            )

        assertNull(report.dataSince)
        assertFalse(report.hasAny)
        assertFalse(report.showsDataSince)
        assertEquals(BigDecimal.ZERO, report.deposits)
    }
}
