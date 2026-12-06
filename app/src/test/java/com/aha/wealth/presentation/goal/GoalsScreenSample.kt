package com.aha.wealth.presentation.goal

import com.aha.wealth.domain.asset.AssetStatus
import com.aha.wealth.domain.asset.testToday
import com.aha.wealth.domain.goal.Goal
import com.aha.wealth.domain.goal.GoalSummary
import com.aha.wealth.domain.goal.GoalsOverview
import com.aha.wealth.domain.goal.allocation.AllocatedAsset
import com.aha.wealth.domain.goal.storedGoal
import java.math.BigDecimal
import java.time.Instant

/** G-S1 states for screen tests, from the F-011 sample (today 06/12/2026). */
object GoalsScreenSample {
    val deposit =
        AllocatedAsset("deposit", "Sổ tiết kiệm A", "Vietcombank", AssetStatus.TRACKED, BigDecimal("200000000"), 60)
    val fund = AllocatedAsset("fund", "Quỹ mở B", "Fmarket", AssetStatus.TRACKED, BigDecimal("50000000"), 100)

    /** Noon on 01/12/2026 in Hồ Chí Minh, the same day in UTC. */
    val firstOfDecember: Long = Instant.parse("2026-12-01T05:00:00Z").toEpochMilli()

    fun summary(
        goal: Goal,
        vararg assets: AllocatedAsset,
    ) = GoalSummary.of(goal, assets.toList(), testToday)

    val emergency = summary(storedGoal(), deposit, fund)

    fun overview(
        active: List<GoalSummary> = listOf(emergency),
        paused: List<GoalSummary> = emptyList(),
        completed: List<GoalSummary> = emptyList(),
        total: String = "335000000",
    ) = GoalsOverview(
        total = BigDecimal(total),
        allocatedShare = BigDecimal("50.7"),
        unallocated = BigDecimal("165000000"),
        active = active,
        paused = paused,
        completed = completed,
    )
}
