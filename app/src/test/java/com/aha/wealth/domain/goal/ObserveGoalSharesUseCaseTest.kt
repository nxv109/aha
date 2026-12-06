package com.aha.wealth.domain.goal

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal

class ObserveGoalSharesUseCaseTest {
    private fun shares(goals: GoalRepository) =
        ObserveGoalSharesUseCase(goals, GoalSample.observeAssets(), Dispatchers.Unconfined)()

    @Test
    fun theSampleSplitsTheTotalBetweenTheGoalAndTheUnallocatedPart() =
        runTest {
            val goals = InMemoryGoalRepository(listOf(GoalSample.emergency), GoalSample.emergencyAllocations)

            val result = shares(goals).first()

            val emergency = result.goals.single()
            assertEquals("emergency", emergency.goal.id)
            assertEquals(BigDecimal("170000000"), emergency.progress.held)
            assertEquals(BigDecimal("50.7"), emergency.sharePercent)
            assertEquals(BigDecimal("165000000"), result.unallocated)
            assertEquals(BigDecimal("49.3"), result.unallocatedShare)
        }

    @Test
    fun goalsOfAnyStatusThatHoldSomethingComeLargestFirstThenByName() =
        runTest {
            val goals =
                InMemoryGoalRepository(
                    listOf(
                        storedGoal(id = "b", name = "Bé đi học", status = GoalStatus.COMPLETED, statusChangedAt = 1L),
                        storedGoal(id = "a", name = "Ăn Tết", status = GoalStatus.PAUSED, statusChangedAt = 1L),
                        storedGoal(id = "big", name = "Lớn"),
                        storedGoal(id = "empty", name = "Trống"),
                    ),
                    listOf(
                        GoalAllocation("b", "fund", 100),
                        GoalAllocation("a", "deposit", 25),
                        GoalAllocation("big", "fpt", 100),
                    ),
                )

            assertEquals(listOf("big", "a", "b"), shares(goals).first().goals.map { it.goal.id })
        }

    @Test
    fun withoutAllocationsEverythingIsUnallocated() =
        runTest {
            val result = shares(InMemoryGoalRepository(listOf(GoalSample.emergency))).first()

            assertEquals(emptyList<GoalShare>(), result.goals)
            assertEquals(BigDecimal("335000000"), result.unallocated)
            assertEquals(BigDecimal("100.0"), result.unallocatedShare)
        }
}
