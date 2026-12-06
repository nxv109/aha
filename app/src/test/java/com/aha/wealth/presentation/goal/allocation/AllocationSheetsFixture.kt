package com.aha.wealth.presentation.goal.allocation

import androidx.lifecycle.SavedStateHandle
import com.aha.wealth.core.navigation.GoalRoutes
import com.aha.wealth.domain.asset.InMemoryAssetRepository
import com.aha.wealth.domain.asset.fixedAssetClock
import com.aha.wealth.domain.goal.GoalAllocation
import com.aha.wealth.domain.goal.GoalSample
import com.aha.wealth.domain.goal.InMemoryGoalRepository
import com.aha.wealth.domain.goal.ObserveAllocationChoicesUseCase
import com.aha.wealth.domain.goal.allocation.AllocateUseCase
import com.aha.wealth.domain.goal.allocation.UpdateAllocationUseCase
import com.aha.wealth.domain.goal.storedGoal
import kotlinx.coroutines.Dispatchers

/** G-S4 and G-S5 on the F-011 sample: "Quỹ khẩn cấp" holds 60% of A and all of B; "Mua xe" is new. */
internal class AllocationSheetsFixture(
    allocations: List<GoalAllocation> = GoalSample.emergencyAllocations,
    val assets: InMemoryAssetRepository = GoalSample.assetRepository(),
) {
    val car = storedGoal(id = "car", name = "Mua xe", month = null)
    val goals = InMemoryGoalRepository(listOf(GoalSample.emergency, car), allocations)

    private fun choices() =
        ObserveAllocationChoicesUseCase(goals, GoalSample.observeAssets(assets), Dispatchers.Unconfined)

    private fun handle(goalId: String) = SavedStateHandle(mapOf(GoalRoutes.ARG_ID to goalId))

    fun allocate(goalId: String) =
        AllocateViewModel(handle(goalId), choices(), AllocateUseCase(goals, assets, fixedAssetClock))

    fun edit(goalId: String) =
        EditAllocationViewModel(handle(goalId), choices(), UpdateAllocationUseCase(goals, assets, fixedAssetClock))
}
