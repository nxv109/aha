package com.aha.wealth.domain.goal.allocation

import com.aha.wealth.domain.asset.AssetStatus
import com.aha.wealth.domain.asset.InMemoryAssetRepository
import com.aha.wealth.domain.asset.storedAsset
import com.aha.wealth.domain.goal.GoalAllocation
import com.aha.wealth.domain.goal.GoalStatus
import com.aha.wealth.domain.goal.InMemoryGoalRepository
import com.aha.wealth.domain.goal.storedGoal

/** Sổ tiết kiệm A is 60% in "Quỹ khẩn cấp"; "Mua xe" is active and empty, "Nhà" is paused; Quỹ mở B is stopped. */
fun allocationGoals(vararg allocations: GoalAllocation = arrayOf(GoalAllocation("emergency", "deposit", 60))) =
    InMemoryGoalRepository(
        listOf(
            storedGoal(),
            storedGoal(id = "car", name = "Mua xe"),
            storedGoal(id = "house", name = "Nhà", status = GoalStatus.PAUSED, statusChangedAt = 5L),
        ),
        allocations.toList(),
    )

fun allocationAssets() =
    InMemoryAssetRepository(
        listOf(storedAsset("deposit", "Sổ tiết kiệm A"), storedAsset("fund", "Quỹ mở B", status = AssetStatus.STOPPED)),
        emptyList(),
    )
