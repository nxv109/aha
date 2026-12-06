package com.aha.wealth.presentation.dashboard

import com.aha.wealth.core.designsystem.ChartPoint
import com.aha.wealth.domain.history.MonthlyPoint
import java.math.BigDecimal
import java.math.MathContext

/** The S0 history chart of F-010: points in 0..1 (x evenly by month, y by value), its ends, lowest and highest. */
data class WealthHistoryChartModel(
    val points: List<ChartPoint>,
    val first: MonthlyPoint,
    val last: MonthlyPoint,
    val min: BigDecimal,
    val max: BigDecimal,
) {
    companion object {
        private const val MIDDLE = 0.5f

        /** Null below 2 points. Values stay [BigDecimal] until the last step; only the 0..1 ratio becomes `Float`. */
        fun of(points: List<MonthlyPoint>): WealthHistoryChartModel? {
            if (points.size < 2) return null
            val values = points.map { it.value }
            val min = values.min()
            val max = values.max()
            val range = max - min
            val steps = (points.size - 1).toFloat()
            val chartPoints =
                values.mapIndexed { i, value ->
                    val y =
                        if (range.signum() ==
                            0
                        ) {
                            MIDDLE
                        } else {
                            (value - min).divide(range, MathContext.DECIMAL64).toFloat()
                        }
                    ChartPoint(i / steps, y)
                }
            return WealthHistoryChartModel(chartPoints, points.first(), points.last(), min, max)
        }
    }
}
