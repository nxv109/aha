package com.aha.wealth.domain.goal.allocation

import com.aha.wealth.domain.asset.fixedAssetClock
import com.aha.wealth.domain.goal.GoalAllocation
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class SetAssetAllocationsUseCaseTest {
    @Test
    fun theTypedSharesReplaceTheAssetsAllocationsAndZeroRemovesOne() =
        runTest {
            val goals =
                allocationGoals(GoalAllocation("emergency", "deposit", 60), GoalAllocation("house", "deposit", 30))
            val set = SetAssetAllocationsUseCase(goals, allocationAssets(), fixedAssetClock)

            val result = set("deposit", mapOf("emergency" to 50, "car" to 20, "house" to 0))

            assertEquals(AllocationResult.Saved, result)
            assertEquals(
                setOf(GoalAllocation("emergency", "deposit", 50), GoalAllocation("car", "deposit", 20)),
                goals.allocationList.toSet(),
            )
        }

    @Test
    fun aTotalAboveOneHundredWritesNothing() =
        runTest {
            val goals = allocationGoals()
            val set = SetAssetAllocationsUseCase(goals, allocationAssets(), fixedAssetClock)

            assertEquals(
                AllocationResult.Invalid(AllocationError.TotalExceeds),
                set("deposit", mapOf("emergency" to 60, "car" to 41)),
            )
            assertEquals(listOf(GoalAllocation("emergency", "deposit", 60)), goals.allocationList)
        }

    @Test
    fun aStoppedAssetOnlyShrinksAndAPausedGoalOnlyKeepsWhatItHas() =
        runTest {
            val goals = allocationGoals(GoalAllocation("emergency", "fund", 60), GoalAllocation("house", "deposit", 30))
            val set = SetAssetAllocationsUseCase(goals, allocationAssets(), fixedAssetClock)

            assertEquals(
                AllocationResult.Invalid(AllocationError.StoppedCannotGrow),
                set("fund", mapOf("emergency" to 70)),
            )
            assertEquals(
                AllocationResult.Invalid(AllocationError.GoalNotActive),
                set("fund", mapOf("emergency" to 60, "house" to 10)),
            )
            assertEquals(AllocationResult.Saved, set("deposit", mapOf("house" to 40)))
            assertEquals(AllocationResult.Invalid(AllocationError.NotWhole), set("deposit", mapOf("car" to 101)))
        }

    @Test
    fun aGoneAssetOrGoalIsMissing() =
        runTest {
            val set = SetAssetAllocationsUseCase(allocationGoals(), allocationAssets(), fixedAssetClock)

            assertEquals(AllocationResult.Missing, set("gone", mapOf("car" to 10)))
            assertEquals(AllocationResult.Missing, set("deposit", mapOf("gone" to 10)))
        }
}
