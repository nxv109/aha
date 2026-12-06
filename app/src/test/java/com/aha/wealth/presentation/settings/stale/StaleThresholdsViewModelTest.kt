package com.aha.wealth.presentation.settings.stale

import app.cash.turbine.test
import com.aha.wealth.domain.asset.DefaultAssetCategories
import com.aha.wealth.domain.asset.InMemoryAssetCategoryRepository
import com.aha.wealth.domain.asset.InMemoryAssetRepository
import com.aha.wealth.domain.asset.ObserveAssetsUseCase
import com.aha.wealth.domain.asset.Valuation
import com.aha.wealth.domain.asset.ValuationSource
import com.aha.wealth.domain.asset.customCategory
import com.aha.wealth.domain.asset.fixedAssetClock
import com.aha.wealth.domain.asset.storedAsset
import com.aha.wealth.domain.asset.testPlatform
import com.aha.wealth.domain.asset.testZone
import com.aha.wealth.domain.platform.InMemoryPlatformRepository
import com.aha.wealth.domain.stale.ObserveStaleThresholdsUseCase
import com.aha.wealth.domain.stale.ResetStaleThresholdsUseCase
import com.aha.wealth.domain.stale.SetStaleThresholdUseCase
import com.aha.wealth.testing.MainDispatcherRule
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate

class StaleThresholdsViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val categories =
        InMemoryAssetCategoryRepository(DefaultAssetCategories.all + customCategory("c1", "Bảo hiểm"))

    private fun viewModel() =
        StaleThresholdsViewModel(
            ObserveStaleThresholdsUseCase(categories),
            SetStaleThresholdUseCase(categories, fixedAssetClock),
            ResetStaleThresholdsUseCase(categories, fixedAssetClock),
        )

    private fun daysOf(id: String) = categories.categories.first { it.id == id }.staleAfterDays

    @Test
    fun theListHasEveryActiveGroupBySortOrder() =
        runTest {
            val viewModel = viewModel()
            viewModel.uiState.launchIn(backgroundScope)

            val state = viewModel.uiState.first { !it.isLoading }

            assertEquals(DefaultAssetCategories.all.map { it.id } + "c1", state.thresholds.map { it.category.id })
        }

    @Test
    fun aRowOpensItsPickerAndSavingWritesTheThreshold() =
        runTest {
            val viewModel = viewModel()
            viewModel.uiState.launchIn(backgroundScope)
            viewModel.uiState.first { !it.isLoading }

            viewModel.open("bond")
            assertEquals(
                "bond" to 365,
                (viewModel.dialog.value as StaleThresholdsDialog.Pick).threshold.let {
                    it.category.id to
                        it.days
                },
            )

            viewModel.save("bond", 35)

            assertEquals(35, daysOf("bond"))
            assertNull(viewModel.dialog.value)
        }

    @Test
    fun resetAsksFirstThenBringsTheDefaultsBackAndSaysSo() =
        runTest {
            val viewModel = viewModel()
            viewModel.save("bond", 35)

            viewModel.requestReset()
            assertEquals(StaleThresholdsDialog.ConfirmReset, viewModel.dialog.value)
            viewModel.confirmReset()

            assertEquals(365, daysOf("bond"))
            assertNull(viewModel.dialog.value)
            assertTrue(viewModel.resetDone.value)
            viewModel.onMessageShown()
            assertFalse(viewModel.resetDone.value)
        }

    @Test
    fun aNewThresholdMarksTheAssetListAtOnce() =
        runTest {
            val assets =
                InMemoryAssetRepository(
                    listOf(storedAsset("bondE", "Trái phiếu E").copy(categoryId = "bond")),
                    listOf(
                        Valuation(
                            "bondE-1",
                            "bondE",
                            LocalDate.of(2026, 10, 20),
                            null,
                            null,
                            BigDecimal("75000000"),
                            "VND",
                            ValuationSource.MANUAL,
                            1L,
                        ),
                    ),
                )
            val overview =
                ObserveAssetsUseCase(
                    assets,
                    InMemoryPlatformRepository(listOf(testPlatform())),
                    categories,
                    fixedAssetClock,
                    testZone,
                )
            val viewModel = viewModel()

            overview().test {
                assertNull(awaitItem().tracked.single().staleDays)
                viewModel.save("bond", 35)
                assertEquals(47, awaitItem().tracked.single().staleDays)
            }
        }
}
