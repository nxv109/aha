package com.aha.wealth.domain.goal.allocation

import com.aha.wealth.domain.asset.AssetTimeline
import com.aha.wealth.domain.history.MonthlyPoint
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

/** M10: what a goal held at the end of each of the last six months, valued with today's shares. */
object GoalHistory {
    private const val MONTHS = 6L

    /** [percents] maps an asset id to its share in the goal now. */
    fun lastSixMonths(
        percents: Map<String, Int>,
        timelines: List<AssetTimeline>,
        today: LocalDate,
        zone: ZoneId,
    ): List<MonthlyPoint> {
        val allocated = timelines.filter { it.assetId in percents }
        val first = allocated.mapNotNull { it.valuations.firstOrNull()?.date }.minOrNull() ?: return emptyList()
        val current = YearMonth.from(today)
        val start = maxOf(current.minusMonths(MONTHS - 1), YearMonth.from(first))
        return generateSequence(start) { it.plusMonths(1) }
            .takeWhile { it <= current }
            .map { month ->
                val at = if (month == current) today else month.atEndOfMonth()
                val held =
                    allocated
                        .filter { it.countedAt(at, zone) }
                        .mapNotNull { timeline ->
                            timeline
                                .valueAt(
                                    at,
                                )?.times(percents.getValue(timeline.assetId).toBigDecimal().movePointLeft(2))
                        }.fold(BigDecimal.ZERO, BigDecimal::add)
                MonthlyPoint(month, held.toWholeDong())
            }.toList()
    }
}
