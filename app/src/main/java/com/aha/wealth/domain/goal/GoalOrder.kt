package com.aha.wealth.domain.goal

import java.text.Collator
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import java.util.Locale

/** M12: the order of goals on the goals tab. */
object GoalOrder {
    private val collator = Collator.getInstance(Locale.forLanguageTag("vi-VN"))

    /** Active goals: by deadline, those without one last, then by name. */
    fun active(goals: List<Goal>): List<Goal> =
        goals.sortedWith(
            compareBy<Goal, YearMonth?>(nullsLast()) { it.targetMonth }.thenBy(collator) { it.name },
        )

    /** Paused or completed goals: the latest status change first. */
    fun byLatestChange(goals: List<Goal>): List<Goal> = goals.sortedByDescending { it.statusChangedAt ?: 0L }
}

object GoalDeadline {
    /** Whole months from [now] to [targetMonth]: 0 for this month, negative once passed. */
    fun monthsLeft(
        targetMonth: YearMonth,
        now: YearMonth,
    ): Int = ChronoUnit.MONTHS.between(now, targetMonth).toInt()
}
