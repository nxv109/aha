package com.aha.wealth.domain.goal.allocation

import com.aha.wealth.domain.asset.fixedAssetClock
import com.aha.wealth.domain.goal.GoalAllocation
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class AllocateUseCaseTest {
    @Test
    fun anActiveGoalTakesUpToTheFreePartOfATrackedAsset() =
        runTest {
            val goals = allocationGoals()
            val allocate = AllocateUseCase(goals, allocationAssets(), fixedAssetClock)

            assertEquals(AllocationResult.Invalid(AllocationError.Exceeds(40)), allocate("car", "deposit", 50))
            assertEquals(AllocationResult.Saved, allocate("car", "deposit", 40))

            assertEquals(
                setOf(GoalAllocation("emergency", "deposit", 60), GoalAllocation("car", "deposit", 40)),
                goals.allocationList.toSet(),
            )
        }

    @Test
    fun aPausedGoalOrAStoppedAssetTakesNoNewAllocation() =
        runTest {
            val goals = allocationGoals()
            val allocate = AllocateUseCase(goals, allocationAssets(), fixedAssetClock)

            assertEquals(AllocationResult.Invalid(AllocationError.GoalNotActive), allocate("house", "deposit", 10))
            assertEquals(AllocationResult.Invalid(AllocationError.StoppedCannotGrow), allocate("car", "fund", 10))
            assertEquals(AllocationResult.Invalid(AllocationError.NotWhole), allocate("car", "deposit", 0))
            assertEquals(listOf(GoalAllocation("emergency", "deposit", 60)), goals.allocationList)
        }

    @Test
    fun aGoneGoalOrAssetIsMissing() =
        runTest {
            val allocate = AllocateUseCase(allocationGoals(), allocationAssets(), fixedAssetClock)

            assertEquals(AllocationResult.Missing, allocate("gone", "deposit", 10))
            assertEquals(AllocationResult.Missing, allocate("car", "gone", 10))
        }
}
