package com.aha.wealth.domain.goal

import app.cash.turbine.test
import com.aha.wealth.domain.asset.InMemoryAssetRepository
import com.aha.wealth.domain.asset.fixedAssetClock
import com.aha.wealth.domain.asset.testZone
import com.aha.wealth.domain.history.MonthlyPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal
import java.time.YearMonth

class ObserveGoalDetailUseCaseTest {
    private fun detail(
        goals: GoalRepository,
        assets: InMemoryAssetRepository = GoalSample.assetRepository(),
        id: String = "emergency",
    ) = ObserveGoalDetailUseCase(
        goals,
        assets,
        GoalSample.observeAssets(assets),
        fixedAssetClock,
        testZone,
        Dispatchers.Unconfined,
    )(id)

    @Test
    fun theSampleListsItsAssetsLargestFirstWithSixMonthsOfHistory() =
        runTest {
            val goals = InMemoryGoalRepository(listOf(GoalSample.emergency), GoalSample.emergencyAllocations)

            val result = checkNotNull(detail(goals).first())

            assertEquals(BigDecimal("170000000"), result.summary.progress.held)
            assertEquals(
                listOf("deposit" to BigDecimal("120000000"), "fund" to BigDecimal("50000000")),
                result.assets.map {
                    it.assetId to
                        it.amount
                },
            )
            assertEquals("Fmarket", result.assets.last().platformName)
            assertEquals(listOf(MonthlyPoint(YearMonth.of(2026, 12), BigDecimal("170000000"))), result.history)
        }

    @Test
    fun aDeletedAssetLeavesTheListAndADeletedGoalGivesNull() =
        runTest {
            val assets = GoalSample.assetRepository()
            val goals = InMemoryGoalRepository(listOf(GoalSample.emergency), GoalSample.emergencyAllocations)

            detail(goals, assets).test {
                assertEquals(2, awaitItem()?.assets?.size)

                assets.delete("deposit")
                val remaining = checkNotNull(expectMostRecentItem())
                assertEquals(listOf("fund"), remaining.assets.map { it.assetId })
                assertEquals(BigDecimal("50000000"), remaining.summary.progress.held)
                cancelAndIgnoreRemainingEvents()
            }

            goals.delete("emergency")
            assertNull(detail(goals, assets).first())
        }
}
