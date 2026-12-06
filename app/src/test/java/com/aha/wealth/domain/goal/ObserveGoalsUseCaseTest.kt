package com.aha.wealth.domain.goal

import app.cash.turbine.test
import com.aha.wealth.domain.asset.InMemoryAssetRepository
import com.aha.wealth.domain.asset.fixedAssetClock
import com.aha.wealth.domain.asset.testZone
import com.aha.wealth.domain.dashboard.DashboardSample
import com.aha.wealth.domain.goal.allocation.PaceHint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth

class ObserveGoalsUseCaseTest {
    private fun useCase(
        goals: GoalRepository,
        assets: InMemoryAssetRepository = GoalSample.assetRepository(),
    ) = ObserveGoalsUseCase(goals, GoalSample.observeAssets(assets), fixedAssetClock, testZone, Dispatchers.Unconfined)

    @Test
    fun theSampleHoldsEightyFivePercentAndHalfOfTheTotal() =
        runTest {
            val goals = InMemoryGoalRepository(listOf(GoalSample.emergency), GoalSample.emergencyAllocations)

            val overview = useCase(goals)().first()

            assertEquals(BigDecimal("335000000"), overview.total)
            assertEquals(BigDecimal("50.7"), overview.allocatedShare)
            assertEquals(BigDecimal("165000000"), overview.unallocated)
            val emergency = overview.active.single()
            assertEquals(BigDecimal("170000000"), emergency.progress.held)
            assertEquals(85, emergency.progress.percent)
            assertEquals(PaceHint.PerMonth(BigDecimal("4286000")), emergency.pace)
            assertEquals(6, emergency.monthsLeft)
        }

    @Test
    fun aNewValueOrAStoppedAssetChangesTheProgress() =
        runTest {
            val assets = GoalSample.assetRepository()
            val goals = InMemoryGoalRepository(listOf(GoalSample.emergency), GoalSample.emergencyAllocations)

            useCase(goals, assets)().test {
                assertEquals(
                    85,
                    awaitItem()
                        .active
                        .single()
                        .progress.percent,
                )

                assets.addValuation(
                    DashboardSample.valuation("deposit-2", "deposit", LocalDate.of(2026, 12, 6), "210000000"),
                    replacingId = null,
                )
                val updated = awaitItem().active.single().progress
                assertEquals(BigDecimal("176000000"), updated.held)
                assertEquals(88, updated.percent)

                GoalSample.stopFund(assets)
                val stopped = awaitItem()
                assertEquals(
                    BigDecimal("126000000"),
                    stopped.active
                        .single()
                        .progress.held,
                )
                assertEquals(BigDecimal("295000000"), stopped.total)
            }
        }

    @Test
    fun goalsAreSplitByStatusInOrder() =
        runTest {
            val goals =
                InMemoryGoalRepository(
                    listOf(
                        storedGoal(id = "free", name = "Tự do", month = null),
                        GoalSample.emergency,
                        storedGoal(id = "car", name = "Mua xe", month = YearMonth.of(2027, 1)),
                        storedGoal(id = "old", name = "Cũ", status = GoalStatus.PAUSED, statusChangedAt = 1L),
                        storedGoal(id = "new", name = "Mới", status = GoalStatus.PAUSED, statusChangedAt = 9L),
                        storedGoal(id = "done", name = "Xong", status = GoalStatus.COMPLETED, statusChangedAt = 3L),
                    ),
                )

            val overview = useCase(goals)().first()

            assertEquals(listOf("car", "emergency", "free"), overview.active.map { it.goal.id })
            assertEquals(listOf("new", "old"), overview.paused.map { it.goal.id })
            assertEquals(listOf("done"), overview.completed.map { it.goal.id })
            assertNull(overview.active.last().monthsLeft)
            assertNull(overview.paused.first().pace)
        }

    @Test
    fun noAssetMeansNoShareAndAnAllocationToAGoneAssetCountsNothing() =
        runTest {
            val goals =
                InMemoryGoalRepository(listOf(GoalSample.emergency), listOf(GoalAllocation("emergency", "gone", 50)))

            val overview = useCase(goals, InMemoryAssetRepository(emptyList(), emptyList()))().first()

            assertNull(overview.allocatedShare)
            assertEquals(
                BigDecimal.ZERO,
                overview.active
                    .single()
                    .progress.held,
            )
            assertTrue(useCase(InMemoryGoalRepository())().first().isEmpty)
        }
}
