package com.aha.wealth.presentation.dashboard

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.aha.wealth.domain.asset.DefaultAssetCategories
import com.aha.wealth.domain.asset.InMemoryAssetCategoryRepository
import com.aha.wealth.domain.asset.InMemoryAssetRepository
import com.aha.wealth.domain.asset.ObserveAssetsUseCase
import com.aha.wealth.domain.asset.fixedAssetClock
import com.aha.wealth.domain.asset.testZone
import com.aha.wealth.domain.dashboard.DashboardSample
import com.aha.wealth.domain.dashboard.ObserveChangeBaselineUseCase
import com.aha.wealth.domain.dashboard.ObserveDashboardUseCase
import com.aha.wealth.domain.platform.InMemoryPlatformRepository
import com.aha.wealth.domain.quickupdate.InMemoryQuickUpdateRepository
import com.aha.wealth.domain.settings.InMemoryAppSettingsRepository
import com.aha.wealth.testing.MainDispatcherRule
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.math.BigDecimal

class DashboardViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private fun viewModelOver(
        assets: InMemoryAssetRepository,
        handle: SavedStateHandle = SavedStateHandle(),
        settings: InMemoryAppSettingsRepository = InMemoryAppSettingsRepository(),
    ): DashboardViewModel {
        val platforms = InMemoryPlatformRepository(DashboardSample.platforms)
        val observeAssets =
            ObserveAssetsUseCase(
                assets,
                platforms,
                InMemoryAssetCategoryRepository(DefaultAssetCategories.all),
                fixedAssetClock,
                testZone,
            )
        val baseline = ObserveChangeBaselineUseCase(InMemoryQuickUpdateRepository(assets), assets, testZone)
        return DashboardViewModel(
            handle,
            ObserveDashboardUseCase(observeAssets, platforms, baseline, mainDispatcherRule.dispatcher),
            settings,
        )
    }

    @Test
    fun theEyeButtonSavesTheHideSetting() =
        runTest {
            val settings = InMemoryAppSettingsRepository()
            val viewModel = viewModelOver(InMemoryAssetRepository(), settings = settings)

            viewModel.setHideAmounts(true)
            assertTrue(settings.hideAmounts.value)

            viewModel.setHideAmounts(false)
            assertFalse(settings.hideAmounts.value)
        }

    @Test
    fun loadsThenShowsTheTotalWithoutPassingThroughTheEmptyState() =
        runTest {
            val viewModel = viewModelOver(InMemoryAssetRepository(DashboardSample.assets, DashboardSample.valuations))

            assertEquals(DashboardUiState.Loading, viewModel.uiState.value)
            viewModel.uiState.test {
                val first = awaitItem()
                val content = if (first == DashboardUiState.Loading) awaitItem() else first

                assertEquals(BigDecimal("315000000"), (content as DashboardUiState.Content).dashboard.total)
            }
        }

    @Test
    fun noAssetIsEmptyAndTheFirstAddedAssetBringsTheTotal() =
        runTest {
            val assets = InMemoryAssetRepository()
            val viewModel = viewModelOver(assets)

            viewModel.uiState.test {
                assertEquals(DashboardUiState.Empty(stoppedOnly = false), awaitUntilLoaded())

                assets.create(DashboardSample.saving, DashboardSample.valuations.first())

                val content = awaitItem() as DashboardUiState.Content
                assertEquals(BigDecimal("200000000"), content.dashboard.total)
            }
        }

    @Test
    fun onlyStoppedAssetsSaySo() =
        runTest {
            val stopped = DashboardSample.stopped(DashboardSample.saving, 1L)
            val viewModel = viewModelOver(InMemoryAssetRepository(listOf(stopped), DashboardSample.valuations))

            viewModel.uiState.test {
                assertEquals(DashboardUiState.Empty(stoppedOnly = true), awaitUntilLoaded())
            }
        }

    @Test
    fun theGroupTabComesFirstAndAPickedTabOutlivesTheViewModel() =
        runTest {
            val handle = SavedStateHandle()
            val assets = InMemoryAssetRepository(DashboardSample.assets, DashboardSample.valuations)
            val viewModel = viewModelOver(assets, handle)

            viewModel.uiState.test {
                assertEquals(AllocationTab.CATEGORY, (awaitUntilLoaded() as DashboardUiState.Content).tab)

                viewModel.selectTab(AllocationTab.PLATFORM)

                assertEquals(AllocationTab.PLATFORM, (awaitItem() as DashboardUiState.Content).tab)
            }
            viewModelOver(assets, handle).uiState.test {
                assertEquals(AllocationTab.PLATFORM, (awaitUntilLoaded() as DashboardUiState.Content).tab)
            }
        }

    private suspend fun app.cash.turbine.ReceiveTurbine<DashboardUiState>.awaitUntilLoaded(): DashboardUiState {
        var item = awaitItem()
        while (item == DashboardUiState.Loading) item = awaitItem()
        return item
    }
}
