package com.aha.wealth.domain.history

import com.aha.wealth.domain.asset.AssetTimeline
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

object WealthHistory {
    /** W1–W4: one point per calendar month, the last one at [today]. */
    fun monthly(
        assets: List<AssetTimeline>,
        today: LocalDate,
        zone: ZoneId,
    ): List<MonthlyPoint> {
        val first = assets.mapNotNull { it.valuations.firstOrNull()?.date }.minOrNull() ?: return emptyList()
        val current = YearMonth.from(today)
        return generateSequence(YearMonth.from(first)) { it.plusMonths(1) }
            .takeWhile { it <= current }
            .map { month ->
                val at = if (month == current) today else month.atEndOfMonth()
                val total =
                    assets
                        .filter { it.countedAt(at, zone) }
                        .mapNotNull { it.valueAt(at) }
                        .fold(BigDecimal.ZERO, BigDecimal::add)
                MonthlyPoint(month, total)
            }.toList()
    }
}
