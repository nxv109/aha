package com.aha.wealth.domain.goal.allocation

import com.aha.wealth.core.common.Clock
import com.aha.wealth.domain.asset.AssetRepository
import com.aha.wealth.domain.goal.GoalAllocation
import com.aha.wealth.domain.goal.GoalRepository
import javax.inject.Inject

/** G-S5: changes or removes an existing allocation, whatever the goal's status (M5, M6). */
class UpdateAllocationUseCase @Inject constructor(
    private val goals: GoalRepository,
    private val assets: AssetRepository,
    private val clock: Clock,
) {
    suspend operator fun invoke(
        goalId: String,
        assetId: String,
        percent: Int,
    ): AllocationResult {
        val allocations = goals.allocations()
        val current =
            allocations.firstOrNull { it.goalId == goalId && it.assetId == assetId } ?: return AllocationResult.Missing
        val asset = assets.get(assetId) ?: return AllocationResult.Missing
        val free = AllocationRules.freePercent(assetId, allocations, exceptGoalId = goalId)
        AllocationRules.check(asset.status, current.percent, percent, free)?.let { return AllocationResult.Invalid(it) }
        goals.setAllocation(GoalAllocation(goalId, assetId, percent), clock.nowMillis())
        return AllocationResult.Saved
    }

    suspend fun remove(
        goalId: String,
        assetId: String,
    ): AllocationResult {
        goals.allocations().firstOrNull { it.goalId == goalId && it.assetId == assetId }
            ?: return AllocationResult.Missing
        goals.removeAllocation(goalId, assetId)
        return AllocationResult.Saved
    }
}
