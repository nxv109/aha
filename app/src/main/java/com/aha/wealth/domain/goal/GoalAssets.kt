package com.aha.wealth.domain.goal

import com.aha.wealth.domain.asset.AssetOverview
import com.aha.wealth.domain.goal.allocation.AllocatedAsset

/**
 * The assets of [goalId] valued from [overview]: tracked and stopped assets alike. An allocation whose asset is
 * gone is skipped (Room deletes it with the asset; this keeps one emission in between from failing).
 */
internal fun allocatedAssetsOf(
    goalId: String,
    allocations: List<GoalAllocation>,
    overview: AssetOverview,
): List<AllocatedAsset> {
    val items = (overview.tracked + overview.stopped).associateBy { it.asset.id }
    return allocations
        .filter { it.goalId == goalId }
        .mapNotNull { allocation ->
            items[allocation.assetId]?.let {
                AllocatedAsset(
                    assetId = it.asset.id,
                    name = it.asset.name,
                    platformName = it.platformName,
                    status = it.asset.status,
                    currentValue = it.current.value,
                    percent = allocation.percent,
                )
            }
        }
}
