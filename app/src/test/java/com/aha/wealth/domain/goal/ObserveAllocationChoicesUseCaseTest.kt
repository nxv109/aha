package com.aha.wealth.domain.goal

import com.aha.wealth.domain.asset.AssetStatus
import com.aha.wealth.domain.asset.InMemoryAssetRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal

class ObserveAllocationChoicesUseCaseTest {
    private val car = storedGoal(id = "car", name = "Mua xe", month = null)

    private fun choices(
        goals: GoalRepository,
        goalId: String,
        assets: InMemoryAssetRepository = GoalSample.assetRepository(),
    ) = ObserveAllocationChoicesUseCase(goals, GoalSample.observeAssets(assets), Dispatchers.Unconfined)(goalId)

    @Test
    fun theEmergencyFundCanOnlyStillTakeFpt() =
        runTest {
            val goals = InMemoryGoalRepository(listOf(GoalSample.emergency), GoalSample.emergencyAllocations)

            val result = checkNotNull(choices(goals, "emergency").first())

            assertEquals(GoalSample.emergency, result.goal)
            assertEquals(BigDecimal("30000000"), result.missing)
            assertEquals(listOf("deposit", "fpt", "fund"), result.assets.map { it.asset.assetId })
            assertEquals(listOf("fpt"), result.candidates.map { it.asset.assetId })
            val deposit = checkNotNull(result.of("deposit"))
            assertEquals(60, deposit.asset.percent)
            assertEquals(100, deposit.free)
        }

    @Test
    fun aNewGoalSeesWhatTheOtherGoalsLeave() =
        runTest {
            val goals = InMemoryGoalRepository(listOf(GoalSample.emergency, car), GoalSample.emergencyAllocations)

            val result = checkNotNull(choices(goals, "car").first())

            assertEquals(0, result.of("deposit")?.asset?.percent)
            assertEquals(listOf("deposit", "fpt"), result.candidates.map { it.asset.assetId })
            val deposit = result.candidates.first()
            assertEquals(40, deposit.free)
            assertEquals(BigDecimal("80000000"), deposit.freeAmount)
            assertEquals(0, result.of("fund")?.free)
        }

    @Test
    fun aStoppedAssetIsNoChoiceButStaysEditable() =
        runTest {
            val assets = GoalSample.assetRepository()
            GoalSample.stopFund(assets)
            val goals = InMemoryGoalRepository(listOf(car), listOf(GoalAllocation("car", "fund", 30)))

            val result = checkNotNull(choices(goals, "car", assets).first())

            assertEquals(listOf("deposit", "fpt"), result.candidates.map { it.asset.assetId })
            val fund = checkNotNull(result.of("fund"))
            assertEquals(AssetStatus.STOPPED, fund.asset.status)
            assertEquals(30, fund.asset.percent)
            assertEquals(BigDecimal.ZERO, fund.asset.amount)
        }

    @Test
    fun aGoalThatHasEnoughMissesNothing() =
        runTest {
            val goals =
                InMemoryGoalRepository(
                    listOf(GoalSample.emergency),
                    listOf(GoalAllocation("emergency", "deposit", 100)),
                )

            assertNull(checkNotNull(choices(goals, "emergency").first()).missing)
        }

    @Test
    fun aGoneGoalHasNoChoices() =
        runTest {
            assertNull(choices(InMemoryGoalRepository(), "emergency").first())
        }
}
