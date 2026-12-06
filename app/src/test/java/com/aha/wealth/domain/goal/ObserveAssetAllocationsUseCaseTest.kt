package com.aha.wealth.domain.goal

import com.aha.wealth.domain.asset.fixedAssetClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal

class ObserveAssetAllocationsUseCaseTest {
    private fun allocations(
        goals: GoalRepository,
        assetId: String,
    ) = ObserveAssetAllocationsUseCase(goals, GoalSample.observeAssets(), Dispatchers.Unconfined)(assetId)

    @Test
    fun theDepositIsSixtyPercentInTheEmergencyFundAndFortyPercentFree() =
        runTest {
            val goals = InMemoryGoalRepository(listOf(GoalSample.emergency), GoalSample.emergencyAllocations)

            val result = checkNotNull(allocations(goals, "deposit").first())

            assertEquals(listOf(AssetGoalShare(GoalSample.emergency, 60, BigDecimal("120000000"))), result.shares)
            assertEquals(40, result.freePercent)
            assertEquals(BigDecimal("80000000"), result.freeAmount)
        }

    @Test
    fun anUnallocatedAssetIsAllFree() =
        runTest {
            val result = checkNotNull(allocations(InMemoryGoalRepository(listOf(GoalSample.emergency)), "fpt").first())

            assertEquals(emptyList<AssetGoalShare>(), result.shares)
            assertEquals(100, result.freePercent)
            assertEquals(BigDecimal("85000000"), result.freeAmount)
        }

    @Test
    fun theSheetOffersActiveGoalsAndEveryGoalAlreadyHoldingTheAsset() =
        runTest {
            val paused = storedGoal(id = "house", name = "Nhà", status = GoalStatus.PAUSED, statusChangedAt = 5L)
            val pausedEmpty =
                storedGoal(id = "trip", name = "Du lịch", status = GoalStatus.PAUSED, statusChangedAt = 6L)
            val car = storedGoal(id = "car", name = "Mua xe", month = null)
            val goals =
                InMemoryGoalRepository(
                    listOf(GoalSample.emergency, paused, pausedEmpty, car),
                    listOf(GoalAllocation("emergency", "deposit", 60), GoalAllocation("house", "deposit", 10)),
                )

            val result = checkNotNull(allocations(goals, "deposit").first())

            assertEquals(listOf("emergency", "car", "house"), result.editableGoals.map { it.id })
            assertEquals(listOf("emergency", "house"), result.shares.map { it.goal.id })
        }

    @Test
    fun aGoneAssetGivesNull() =
        runTest {
            assertNull(allocations(InMemoryGoalRepository(), "gone").first())
        }
}
