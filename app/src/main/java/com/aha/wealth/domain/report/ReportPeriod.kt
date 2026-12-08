package com.aha.wealth.domain.report

import java.time.LocalDate
import java.time.YearMonth

/** P1: H-S2's periods, in calendar months ending with this month. */
enum class ReportPeriod(
    val monthCount: Int,
) {
    SIX_MONTHS(6),
    TWELVE_MONTHS(12),
    ;

    /** The period's months, oldest first, the last one being [today]'s. */
    fun months(today: LocalDate): List<YearMonth> {
        val last = YearMonth.from(today)
        return (monthCount - 1 downTo 0).map { last.minusMonths(it.toLong()) }
    }
}
