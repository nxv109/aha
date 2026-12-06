package com.aha.wealth.domain.history

import com.aha.wealth.domain.history.WealthHistorySample.point
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.YearMonth

/** W6 of F-010: the last 6 or 12 points, or all of them. */
class HistoryPeriodTest {
    private val fifteen =
        (0 until 15)
            .map { i ->
                YearMonth.of(2025, 10).plusMonths(i.toLong())
            }.map { point(it.year, it.monthValue, "1") }

    @Test
    fun sixMonthsIsTheLastSixPointsAndOneYearTheLastTwelve() {
        assertEquals(fifteen.takeLast(6), HistoryPeriod.SIX_MONTHS.slice(fifteen))
        assertEquals(fifteen.takeLast(12), HistoryPeriod.ONE_YEAR.slice(fifteen))
        assertEquals(fifteen, HistoryPeriod.ALL.slice(fifteen))
    }

    @Test
    fun fewerPointsThanThePeriodShowsThePointsThereAre() {
        assertEquals(WealthHistorySample.expected, HistoryPeriod.SIX_MONTHS.slice(WealthHistorySample.expected))
        assertEquals(WealthHistorySample.expected, HistoryPeriod.ONE_YEAR.slice(WealthHistorySample.expected))
        assertEquals(emptyList<MonthlyPoint>(), HistoryPeriod.ONE_YEAR.slice(emptyList()))
    }

    @Test
    fun oneYearIsTheDefault() {
        assertEquals(HistoryPeriod.ONE_YEAR, HistoryPeriod.DEFAULT)
    }
}
