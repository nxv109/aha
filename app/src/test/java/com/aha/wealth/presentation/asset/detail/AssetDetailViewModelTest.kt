package com.aha.wealth.presentation.asset.detail

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.ReceiveTurbine
import app.cash.turbine.test
import com.aha.wealth.core.navigation.AssetRoutes
import com.aha.wealth.domain.asset.InMemoryAssetRepository
import com.aha.wealth.domain.asset.ObserveAssetDetailUseCase
import com.aha.wealth.domain.asset.Valuation
import com.aha.wealth.domain.asset.ValuationSource
import com.aha.wealth.domain.asset.storedAsset
import com.aha.wealth.domain.asset.testPlatform
import com.aha.wealth.domain.asset.testToday
import com.aha.wealth.domain.platform.InMemoryPlatformRepository
import com.aha.wealth.testing.MainDispatcherRule
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.math.BigDecimal

class AssetDetailViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val platforms = InMemoryPlatformRepository(listOf(testPlatform()))

    private fun viewModel(assets: InMemoryAssetRepository) =
        AssetDetailViewModel(
            SavedStateHandle(mapOf(AssetRoutes.ARG_ID to "fpt")),
            ObserveAssetDetailUseCase(assets, platforms),
        )

    @Test
    fun startsLoadingThenShowsTheAssetAndItsPlatform() =
        runTest {
            val assets =
                InMemoryAssetRepository(
                    listOf(storedAsset("fpt", "FPT")),
                    listOf(
                        Valuation(
                            "v",
                            "fpt",
                            testToday,
                            null,
                            null,
                            BigDecimal("5"),
                            "VND",
                            ValuationSource.MANUAL,
                            1L,
                        ),
                    ),
                )
            val viewModel = viewModel(assets)

            assertEquals(AssetDetailUiState.Loading, viewModel.uiState.value)
            viewModel.uiState.test {
                val loaded = awaitUntil { it is AssetDetailUiState.Loaded } as AssetDetailUiState.Loaded
                assertEquals("FPT", loaded.detail.asset.name)
                assertEquals("Vietcombank", loaded.detail.platformName)
            }
        }

    @Test
    fun anUnknownIdIsMissing() =
        runTest {
            viewModel(InMemoryAssetRepository()).uiState.test {
                assertEquals(AssetDetailUiState.Missing, awaitUntil { it != AssetDetailUiState.Loading })
            }
        }

    private suspend fun ReceiveTurbine<AssetDetailUiState>.awaitUntil(
        predicate: (AssetDetailUiState) -> Boolean,
    ): AssetDetailUiState {
        while (true) {
            val item = awaitItem()
            if (predicate(item)) return item
        }
    }
}
