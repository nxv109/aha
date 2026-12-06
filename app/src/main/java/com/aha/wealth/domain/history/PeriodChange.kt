package com.aha.wealth.domain.history

import com.aha.wealth.domain.asset.SharePercent
import java.math.BigDecimal

/** W7 of F-010: the last point minus the first; [percent] is null when the first point is 0. */
data class PeriodChange(
    val amount: BigDecimal,
    val percent: BigDecimal?,
) {
    companion object {
        /** Null below 2 points. */
        fun of(points: List<MonthlyPoint>): PeriodChange? {
            if (points.size < 2) return null
            val first = points.first().value
            val amount = points.last().value - first
            return PeriodChange(amount, SharePercent.of(amount, first))
        }
    }
}
