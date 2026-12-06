package com.aha.wealth.domain.goal

import java.time.YearMonth

/** What the goal form sends: the target amount as typed, the deadline as picked. */
data class GoalInput(
    val name: String,
    val targetAmount: String,
    val targetMonth: YearMonth?,
    val description: String,
)
