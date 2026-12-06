package com.aha.wealth.domain.goal

import com.aha.wealth.domain.asset.fixedAssetClock
import com.aha.wealth.domain.asset.testNow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GoalStatusUseCasesTest {
    private val allocation = GoalAllocation("emergency", "deposit", 60)

    @Test
    fun pausingOrCompletingStampsTheTimeAndKeepsTheAllocations() =
        runTest {
            val repository = InMemoryGoalRepository(listOf(storedGoal()), listOf(allocation))
            val change = ChangeGoalStatusUseCase(repository, fixedAssetClock)

            assertTrue(change("emergency", GoalStatus.COMPLETED))

            assertEquals(GoalStatus.COMPLETED, repository.goals.single().status)
            assertEquals(testNow, repository.goals.single().statusChangedAt)
            assertEquals(testNow, repository.goals.single().updatedAt)
            assertEquals(listOf(allocation), repository.allocationList)
        }

    @Test
    fun resumingClearsTheTime() =
        runTest {
            val repository =
                InMemoryGoalRepository(listOf(storedGoal(status = GoalStatus.PAUSED, statusChangedAt = 5L)))

            assertTrue(ChangeGoalStatusUseCase(repository, fixedAssetClock)("emergency", GoalStatus.ACTIVE))

            assertEquals(GoalStatus.ACTIVE, repository.goals.single().status)
            assertEquals(null, repository.goals.single().statusChangedAt)
        }

    @Test
    fun aChangeThatM3DoesNotAllowOrAMissingGoalChangesNothing() =
        runTest {
            val paused = storedGoal(status = GoalStatus.PAUSED, statusChangedAt = 5L)
            val repository = InMemoryGoalRepository(listOf(paused))
            val change = ChangeGoalStatusUseCase(repository, fixedAssetClock)

            assertFalse(change("emergency", GoalStatus.COMPLETED))
            assertFalse(change("gone", GoalStatus.PAUSED))
            assertEquals(listOf(paused), repository.goals)
        }

    @Test
    fun deletingAGoalDeletesItsAllocations() =
        runTest {
            val repository = InMemoryGoalRepository(listOf(storedGoal()), listOf(allocation))
            val delete = DeleteGoalUseCase(repository)

            assertTrue(delete("emergency"))

            assertTrue(repository.goals.isEmpty())
            assertTrue(repository.allocationList.isEmpty())
            assertFalse(delete("emergency"))
        }
}
