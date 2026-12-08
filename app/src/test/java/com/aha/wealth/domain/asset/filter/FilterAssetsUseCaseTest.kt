package com.aha.wealth.domain.asset.filter

import com.aha.wealth.domain.asset.InMemoryAssetCategoryRepository
import com.aha.wealth.domain.asset.InMemoryAssetRepository
import com.aha.wealth.domain.asset.ObserveAssetsUseCase
import com.aha.wealth.domain.asset.fixedAssetClock
import com.aha.wealth.domain.asset.testPlatform
import com.aha.wealth.domain.asset.testZone
import com.aha.wealth.domain.goal.GoalAllocation
import com.aha.wealth.domain.goal.InMemoryGoalRepository
import com.aha.wealth.domain.platform.InMemoryPlatformRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

/** F12 of F-015: the filtered list follows both the query and the data. */
class FilterAssetsUseCaseTest {
    private val assets =
        InMemoryAssetRepository(FilterSampleData.all.map { it.asset }, FilterSampleData.all.map { it.current })
    private val platforms =
        InMemoryPlatformRepository(
            listOf(
                testPlatform("vcb", "Vietcombank"),
                testPlatform("tcb", "Techcombank"),
                testPlatform("tcbs", "TCBS"),
                testPlatform("home", "Két nhà"),
            ),
        )
    private val categories = InMemoryAssetCategoryRepository()
    private val goals = InMemoryGoalRepository(initialAllocations = FilterSampleData.allocations)

    private fun names(result: AssetSearchResult) = result.filtered.groups.flatMap { g -> g.items.map { it.asset.name } }

    @Test
    fun aNewQueryAndNewDataBothGiveANewResult() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val query = MutableStateFlow(AssetQuery(goal = GoalFilter.Unallocated))
            val useCase =
                FilterAssetsUseCase(
                    ObserveAssetsUseCase(assets, platforms, categories, fixedAssetClock, testZone),
                    categories,
                    goals,
                    dispatcher,
                )
            val results = mutableListOf<AssetSearchResult>()
            val job = launch { useCase(query).collect { results += it } }
            testScheduler.advanceUntilIdle()
            assertEquals(listOf("Sổ tiết kiệm online", "E1VFVN30"), names(results.last()))
            assertEquals(
                4,
                results
                    .last()
                    .options.platforms.size,
            )
            assertEquals(4, results.last().overview.trackedCount)

            goals.setAllocation(GoalAllocation(goalId = "house", assetId = "e1", percent = 20), now = 1L)
            testScheduler.advanceUntilIdle()
            assertEquals(listOf("Sổ tiết kiệm online"), names(results.last()))

            query.value = AssetQuery("fpt")
            testScheduler.advanceUntilIdle()
            assertEquals(listOf("FPT"), names(results.last()))
            job.cancel()
        }
}
