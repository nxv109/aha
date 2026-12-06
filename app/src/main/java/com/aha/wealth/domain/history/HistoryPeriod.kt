package com.aha.wealth.domain.history

/** W6 of F-010: how many of the last monthly points the chart shows; null is all of them. */
enum class HistoryPeriod(
    private val months: Int?,
) {
    SIX_MONTHS(6),
    ONE_YEAR(12),
    ALL(null),
    ;

    fun slice(points: List<MonthlyPoint>): List<MonthlyPoint> = months?.let(points::takeLast) ?: points

    companion object {
        val DEFAULT = ONE_YEAR
    }
}
