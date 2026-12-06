package com.aha.wealth.presentation.asset.list

import app.cash.turbine.ReceiveTurbine
import app.cash.turbine.test
import com.aha.wealth.domain.asset.InMemoryAssetCategoryRepository
import com.aha.wealth.domain.asset.InMemoryAssetRepository
import com.aha.wealth.domain.asset.ObserveAssetsUseCase
import com.aha.wealth.domain.asset.Valuation
import com.aha.wealth.domain.asset.ValuationSource
import com.aha.wealth.domain.asset.fixedAssetClock
import com.aha.wealth.domain.asset.storedAsset
import com.aha.wealth.domain.asset.testPlatform
import com.aha.wealth.domain.asset.testToday
import com.aha.wealth.domain.asset.testZone
import com.aha.wealth.domain.platform.InMemoryPlatformRepository
import com.aha.wealth.testing.MainDispatcherRule
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.math.BigDecimal

class AssetListViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val assets = InMemoryAssetRepository()
    private val viewModel =
        AssetListViewModel(
            ObserveAssetsUseCase(
                assets,
                InMemoryPlatformRepository(listOf(testPlatform())),
                InMemoryAssetCategoryRepository(),
                fixedAssetClock,
                testZone,
            ),
        )

    @Test
    fun startsWithoutAnOverviewThenShowsEmptyThenTheAddedAsset() =
        runTest {
            assertNull(viewModel.uiState.value.overview)

            viewModel.uiState.test {
                assertTrue(awaitUntil { it.overview != null }.overview!!.isEmpty)

                assets.create(
                    storedAsset("fpt", "FPT"),
                    Valuation("v", "fpt", testToday, null, null, BigDecimal("5"), "VND", ValuationSource.MANUAL, 1L),
                )

                assertEquals(
                    listOf("FPT"),
                    awaitItem()
                        .overview!!
                        .groups
                        .single()
                        .items
                        .map { it.asset.name },
                )
            }
        }

    @Test
    fun theStoppedGroupStartsFoldedAndToggles() =
        runTest {
            viewModel.uiState.test {
                assertFalse(awaitUntil { it.overview != null }.stoppedExpanded)
                viewModel.toggleStopped()
                assertTrue(awaitUntil { it.stoppedExpanded }.stoppedExpanded)
            }
        }

    private suspend fun ReceiveTurbine<AssetListUiState>.awaitUntil(
        predicate: (AssetListUiState) -> Boolean,
    ): AssetListUiState {
        while (true) {
            val item = awaitItem()
            if (predicate(item)) return item
        }
    }
}
