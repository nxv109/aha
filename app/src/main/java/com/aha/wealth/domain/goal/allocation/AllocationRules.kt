package com.aha.wealth.domain.goal.allocation

import com.aha.wealth.domain.asset.AssetStatus
import com.aha.wealth.domain.goal.GoalAllocation
import java.math.BigDecimal
import java.math.RoundingMode

sealed interface AllocationError {
    data object NotWhole : AllocationError

    data class Exceeds(
        val free: Int,
    ) : AllocationError

    data object StoppedCannotGrow : AllocationError

    /** G-S6: the shares typed for one asset add up to more than 100. */
    data object TotalExceeds : AllocationError

    /** Only an active goal takes a new allocation (M6). */
    data object GoalNotActive : AllocationError
}

/** M5 and M6: whole percents, at most 100 per asset across every goal, a stopped asset only shrinks. */
object AllocationRules {
    const val MAX_PERCENT = 100
    private val wholeNumber = Regex("""\d{1,3}""")

    /** What is left of [assetId] once every goal but [exceptGoalId] has taken its share. */
    fun freePercent(
        assetId: String,
        allocations: List<GoalAllocation>,
        exceptGoalId: String? = null,
    ): Int =
        MAX_PERCENT - allocations.filter { it.assetId == assetId && it.goalId != exceptGoalId }.sumOf { it.percent }

    /** [current] is the goal's share now (0 when none), [free] what the other goals leave. */
    fun check(
        status: AssetStatus,
        current: Int,
        wanted: Int,
        free: Int,
    ): AllocationError? =
        when {
            wanted !in 1..MAX_PERCENT -> AllocationError.NotWhole
            status == AssetStatus.STOPPED && wanted > current -> AllocationError.StoppedCannotGrow
            wanted > free -> AllocationError.Exceeds(free)
            else -> null
        }

    fun parsePercent(text: String): Int? =
        text
            .trim()
            .takeIf { wholeNumber.matches(it) }
            ?.toInt()
            ?.takeIf { it in 1..MAX_PERCENT }

    /** G-S4: enough of [value] to cover [missing], within [free]; nothing when the goal has enough. */
    fun suggestedPercent(
        free: Int,
        missing: BigDecimal?,
        value: BigDecimal,
    ): Int? {
        if (missing == null || value.signum() <= 0) return null
        val needed = (missing * BigDecimal(MAX_PERCENT)).divide(value, 0, RoundingMode.CEILING).toInt()
        return minOf(free, needed)
    }
}
