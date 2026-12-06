package com.aha.wealth.presentation.dashboard

import com.aha.wealth.domain.history.WealthHistorySample
import com.aha.wealth.domain.history.WealthHistorySample.point
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal

/** The S0 history chart: months evenly across, values from the lowest to the highest of the period. */
class WealthHistoryChartModelTest {
    @Test
    fun theSampleSpreadsItsMonthsEvenlyAndScalesFromLowestToHighest() {
        val model = WealthHistoryChartModel.of(WealthHistorySample.expected)!!

        assertEquals(listOf(0f, 1f / 3, 2f / 3, 1f), model.points.map { it.x })
        // 215 → 0, 295 → 1, 284 → 69 / 80, 294 → 79 / 80.
        assertEquals(listOf(0f, 1f, 0.8625f, 0.9875f), model.points.map { it.y })
        assertEquals(BigDecimal("215000000"), model.min)
        assertEquals(BigDecimal("295000000"), model.max)
        assertEquals(WealthHistorySample.expected.first(), model.first)
        assertEquals(WealthHistorySample.expected.last(), model.last)
    }

    @Test
    fun equalValuesDrawALineAcrossTheMiddle() {
        val model = WealthHistoryChartModel.of(listOf(point(2026, 11, "100"), point(2026, 12, "100")))!!

        assertEquals(listOf(0.5f, 0.5f), model.points.map { it.y })
    }

    @Test
    fun fewerThanTwoPointsHaveNoChart() {
        assertNull(WealthHistoryChartModel.of(emptyList()))
        assertNull(WealthHistoryChartModel.of(listOf(point(2026, 12, "100"))))
    }
}
