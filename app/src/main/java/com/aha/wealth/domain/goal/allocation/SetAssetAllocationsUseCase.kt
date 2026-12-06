package com.aha.wealth.domain.goal.allocation

import com.aha.wealth.core.common.Clock
import com.aha.wealth.domain.asset.AssetRepository
import com.aha.wealth.domain.asset.AssetStatus
import com.aha.wealth.domain.goal.GoalRepository
import com.aha.wealth.domain.goal.GoalStatus
import javax.inject.Inject

/** G-S6: [percents] (goal id to percent, 0 to remove) become the asset's allocations, all or nothing. */
class SetAssetAllocationsUseCase @Inject constructor(
    private val goals: GoalRepository,
    private val assets: AssetRepository,
    private val clock: Clock,
) {
    suspend operator fun invoke(
        assetId: String,
        percents: Map<String, Int>,
    ): AllocationResult {
        val asset = assets.get(assetId) ?: return AllocationResult.Missing
        val goalById = percents.keys.associateWith { goals.get(it) ?: return AllocationResult.Missing }
        if (percents.values.any { it !in 0..AllocationRules.MAX_PERCENT }) {
            return AllocationResult.Invalid(AllocationError.NotWhole)
        }
        if (percents.values.sum() >
            AllocationRules.MAX_PERCENT
        ) {
            return AllocationResult.Invalid(AllocationError.TotalExceeds)
        }
        val current = goals.allocations().filter { it.assetId == assetId }.associate { it.goalId to it.percent }
        percents.forEach { (goalId, percent) ->
            val had = current[goalId] ?: 0
            if (percent <= had) return@forEach
            if (had == 0 && goalById.getValue(goalId).status != GoalStatus.ACTIVE) {
                return AllocationResult.Invalid(AllocationError.GoalNotActive)
            }
            if (asset.status == AssetStatus.STOPPED) return AllocationResult.Invalid(AllocationError.StoppedCannotGrow)
        }
        goals.replaceAssetAllocations(assetId, percents.filterValues { it > 0 }, clock.nowMillis())
        return AllocationResult.Saved
    }
}
