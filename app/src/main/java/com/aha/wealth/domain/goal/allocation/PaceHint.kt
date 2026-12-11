package com.aha.wealth.domain.goal.allocation

import com.aha.wealth.domain.goal.Goal
import com.aha.wealth.domain.goal.GoalDeadline
import com.aha.wealth.domain.goal.GoalStatus
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.YearMonth

/** M9: how much to add each month to make the deadline, or that it has passed. */
sealed interface PaceHint {
    data class PerMonth(
        val amount: BigDecimal,
    ) : PaceHint

    data object Overdue : PaceHint

    companion object {
        private val THOUSAND = BigDecimal(1000)

        /** Only for an active goal with a deadline that still misses some money. */
        fun of(
            goal: Goal,
            progress: Progress,
            today: LocalDate,
        ): PaceHint? {
            val month = goal.targetMonth ?: return null
            val missing = progress.missing ?: return null
            if (goal.status != GoalStatus.ACTIVE) return null
            return ofMissing(missing, month, today)
        }

        /** The same hint for [missing] money by [month], e.g. a typed target before the goal exists. */
        fun ofMissing(
            missing: BigDecimal,
            month: YearMonth,
            today: LocalDate,
        ): PaceHint {
            val monthsLeft = GoalDeadline.monthsLeft(month, YearMonth.from(today)) + 1
            if (monthsLeft < 1) return Overdue
            val thousands = missing.divide(THOUSAND * monthsLeft.toBigDecimal(), 0, RoundingMode.CEILING)
            return PerMonth(thousands * THOUSAND)
        }
    }
}
