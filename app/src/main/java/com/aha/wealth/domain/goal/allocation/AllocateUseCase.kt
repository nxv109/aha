package com.aha.wealth.domain.goal.allocation

import com.aha.wealth.core.common.Clock
import com.aha.wealth.domain.asset.AssetRepository
import com.aha.wealth.domain.goal.GoalAllocation
import com.aha.wealth.domain.goal.GoalRepository
import com.aha.wealth.domain.goal.GoalStatus
import javax.inject.Inject

/** G-S4: gives [percent] of an asset to an active goal (M5, M6). */
class AllocateUseCase @Inject constructor(
    private val goals: GoalRepository,
    private val assets: AssetRepository,
    private val clock: Clock,
) {
    suspend operator fun invoke(
        goalId: String,
        assetId: String,
        percent: Int,
    ): AllocationResult {
        val goal = goals.get(goalId) ?: return AllocationResult.Missing
        val asset = assets.get(assetId) ?: return AllocationResult.Missing
        if (goal.status != GoalStatus.ACTIVE) return AllocationResult.Invalid(AllocationError.GoalNotActive)
        val allocations = goals.allocations()
        val current = allocations.firstOrNull { it.goalId == goalId && it.assetId == assetId }?.percent ?: 0
        val free = AllocationRules.freePercent(assetId, allocations, exceptGoalId = goalId)
        AllocationRules.check(asset.status, current, percent, free)?.let { return AllocationResult.Invalid(it) }
        goals.setAllocation(GoalAllocation(goalId, assetId, percent), clock.nowMillis())
        return AllocationResult.Saved
    }
}
