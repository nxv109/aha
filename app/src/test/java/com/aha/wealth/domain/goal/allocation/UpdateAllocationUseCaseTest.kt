package com.aha.wealth.domain.goal.allocation

import com.aha.wealth.domain.asset.fixedAssetClock
import com.aha.wealth.domain.goal.GoalAllocation
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class UpdateAllocationUseCaseTest {
    @Test
    fun anAllocationChangesWithinTheFreePartWhateverTheGoalStatus() =
        runTest {
            val goals =
                allocationGoals(GoalAllocation("emergency", "deposit", 60), GoalAllocation("house", "deposit", 30))
            val update = UpdateAllocationUseCase(goals, allocationAssets(), fixedAssetClock)

            assertEquals(AllocationResult.Invalid(AllocationError.Exceeds(40)), update("house", "deposit", 41))
            assertEquals(AllocationResult.Saved, update("house", "deposit", 40))
            assertEquals(GoalAllocation("house", "deposit", 40), goals.allocationList.single { it.goalId == "house" })
        }

    @Test
    fun aStoppedAssetShrinksButDoesNotGrow() =
        runTest {
            val goals = allocationGoals(GoalAllocation("emergency", "fund", 100))
            val update = UpdateAllocationUseCase(goals, allocationAssets(), fixedAssetClock)

            assertEquals(AllocationResult.Saved, update("emergency", "fund", 50))
            assertEquals(AllocationResult.Invalid(AllocationError.StoppedCannotGrow), update("emergency", "fund", 60))
            assertEquals(listOf(GoalAllocation("emergency", "fund", 50)), goals.allocationList)
        }

    @Test
    fun removingAnAllocationNeedsNoCheckAndAGoneOneIsMissing() =
        runTest {
            val goals = allocationGoals(GoalAllocation("emergency", "fund", 100))
            val update = UpdateAllocationUseCase(goals, allocationAssets(), fixedAssetClock)

            assertEquals(AllocationResult.Saved, update.remove("emergency", "fund"))
            assertEquals(emptyList<GoalAllocation>(), goals.allocationList)
            assertEquals(AllocationResult.Missing, update("emergency", "fund", 10))
        }
}
