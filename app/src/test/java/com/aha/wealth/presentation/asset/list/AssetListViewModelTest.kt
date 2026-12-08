package com.aha.wealth.presentation.asset.list

import androidx.lifecycle.SavedStateHandle
import com.aha.wealth.domain.asset.InMemoryAssetCategoryRepository
import com.aha.wealth.domain.asset.InMemoryAssetRepository
import com.aha.wealth.domain.asset.ObserveAssetsUseCase
import com.aha.wealth.domain.asset.Valuation
import com.aha.wealth.domain.asset.ValuationSource
import com.aha.wealth.domain.asset.filter.AssetQuery
import com.aha.wealth.domain.asset.filter.AssetSort
import com.aha.wealth.domain.asset.filter.FilterAssetsUseCase
import com.aha.wealth.domain.asset.filter.FilterSampleData
import com.aha.wealth.domain.asset.filter.GoalFilter
import com.aha.wealth.domain.asset.filter.StatusFilter
import com.aha.wealth.domain.asset.fixedAssetClock
import com.aha.wealth.domain.asset.storedAsset
import com.aha.wealth.domain.asset.testPlatform
import com.aha.wealth.domain.asset.testToday
import com.aha.wealth.domain.asset.testZone
import com.aha.wealth.domain.goal.InMemoryGoalRepository
import com.aha.wealth.domain.platform.InMemoryPlatformRepository
import com.aha.wealth.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.math.BigDecimal

/** S4 of F-015: the query lives in the saved state (F11); the search waits 300 ms after the last key (F3). */
@OptIn(ExperimentalCoroutinesApi::class)
class AssetListViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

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

    private fun newViewModel(
        saved: SavedStateHandle = SavedStateHandle(),
        assetRepository: InMemoryAssetRepository = assets,
    ) = AssetListViewModel(
        saved,
        FilterAssetsUseCase(
            ObserveAssetsUseCase(assetRepository, platforms, categories, fixedAssetClock, testZone),
            categories,
            InMemoryGoalRepository(initialAllocations = FilterSampleData.allocations),
            mainDispatcherRule.dispatcher,
        ),
    )

    private fun AssetListUiState.names() =
        result!!.filtered.groups.flatMap { group -> group.items.map { it.asset.name } }

    /** Keeps the state collected, as the screen does, and records every state. */
    private fun TestScope.watch(viewModel: AssetListViewModel): MutableList<AssetListUiState> {
        val states = mutableListOf<AssetListUiState>()
        backgroundScope.launch { viewModel.uiState.collect { states += it } }
        runCurrent()
        return states
    }

    @Test
    fun anEmptyListSaysSoAndAnAddedAssetShows() =
        runTest {
            val empty = InMemoryAssetRepository()
            val viewModel = newViewModel(assetRepository = empty)
            val states = watch(viewModel)
            assertTrue(
                states
                    .last()
                    .result!!
                    .overview.isEmpty,
            )

            empty.create(
                storedAsset("fpt", "FPT"),
                Valuation("v", "fpt", testToday, null, null, BigDecimal("5"), "VND", ValuationSource.MANUAL, 1L),
            )
            runCurrent()

            assertEquals(listOf("FPT"), states.last().names())
        }

    @Test
    fun typingShowsEachKeyAtOnceButFiltersOnce300msAfterTheLast() =
        runTest {
            val viewModel = newViewModel()
            val states = watch(viewModel)

            viewModel.onSearchChange("t")
            viewModel.onSearchChange("ti")
            viewModel.onSearchChange("tiet kiem")
            runCurrent()
            assertEquals("tiet kiem", states.last().searchText)
            advanceTimeBy(299)
            runCurrent()
            assertEquals(4, states.last().names().size)

            advanceTimeBy(2)
            runCurrent()

            assertEquals(listOf("Sổ tiết kiệm 12 tháng", "Sổ tiết kiệm online"), states.last().names())
            assertEquals(listOf("", "tiet kiem"), states.map { it.query.text }.distinct())
        }

    @Test
    fun theSheetChoicesApplyAtOnceAndAreCounted() =
        runTest {
            val viewModel = newViewModel()
            val states = watch(viewModel)

            viewModel.onPlatform("tcbs")
            viewModel.onSort(AssetSort.NAME)
            runCurrent()

            // Groups stay ordered by their total; the order applies inside each group.
            assertEquals(listOf("FPT", "E1VFVN30"), states.last().names())
            assertEquals(2, states.last().filterCount)
        }

    @Test
    fun aSavedStateComesBackAsItWas() =
        runTest {
            val saved = SavedStateHandle()
            val first = newViewModel(saved)
            first.onSearchChange("tcbs")
            first.onCategory("stock")
            first.onGoal(GoalFilter.Goal("house"))
            first.onStatus(StatusFilter.ALL)
            first.onSort(AssetSort.OLDEST_UPDATE)
            first.onPlatform("tcbs")

            val again = newViewModel(saved)
            val states = watch(again)
            advanceTimeBy(301)
            runCurrent()

            assertEquals("tcbs", states.last().searchText)
            assertEquals(
                AssetQuery(
                    "tcbs",
                    "stock",
                    "tcbs",
                    GoalFilter.Goal("house"),
                    StatusFilter.ALL,
                    AssetSort.OLDEST_UPDATE,
                ),
                states.last().query,
            )
            assertEquals(listOf("FPT"), states.last().names())
        }

    @Test
    fun theUnallocatedChoiceSurvivesTheSavedStateToo() =
        runTest {
            val saved = SavedStateHandle()
            newViewModel(saved).onGoal(GoalFilter.Unallocated)

            val states = watch(newViewModel(saved))

            assertEquals(GoalFilter.Unallocated, states.last().query.goal)
        }

    @Test
    fun resetKeepsTheSearchAndTheGroupWhileClearAllResetsEverything() =
        runTest {
            val viewModel = newViewModel()
            val states = watch(viewModel)
            viewModel.onSearchChange("tcbs")
            viewModel.onCategory("stock")
            viewModel.onPlatform("tcbs")
            viewModel.onStatus(StatusFilter.ALL)
            advanceTimeBy(301)
            runCurrent()

            viewModel.resetSheet()
            runCurrent()
            assertEquals(AssetQuery(text = "tcbs", categoryId = "stock"), states.last().query)

            viewModel.clearAll()
            runCurrent()
            assertEquals("", states.last().searchText)
            assertEquals(AssetQuery(), states.last().query)
            assertEquals(4, states.last().names().size)
        }

    @Test
    fun aGroupWithNoAssetInTheNewStatusIsLetGo() =
        runTest {
            val viewModel = newViewModel()
            val states = watch(viewModel)
            viewModel.onCategory("deposit")

            viewModel.onStatus(StatusFilter.STOPPED)
            runCurrent()
            assertNull(states.last().query.categoryId)

            viewModel.onStatus(StatusFilter.TRACKED)
            runCurrent()
            assertEquals(4, states.last().names().size)
        }
}
