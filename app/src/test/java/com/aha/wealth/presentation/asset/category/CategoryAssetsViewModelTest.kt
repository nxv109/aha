package com.aha.wealth.presentation.asset.category

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.ReceiveTurbine
import app.cash.turbine.test
import com.aha.wealth.domain.asset.AssetStatus
import com.aha.wealth.domain.asset.DefaultAssetCategories
import com.aha.wealth.domain.asset.InMemoryAssetCategoryRepository
import com.aha.wealth.domain.asset.InMemoryAssetRepository
import com.aha.wealth.domain.asset.ObserveAssetsUseCase
import com.aha.wealth.domain.asset.customCategory
import com.aha.wealth.domain.asset.fixedAssetClock
import com.aha.wealth.domain.asset.testZone
import com.aha.wealth.domain.dashboard.DashboardSample
import com.aha.wealth.domain.platform.InMemoryPlatformRepository
import com.aha.wealth.testing.MainDispatcherRule
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import java.math.BigDecimal

class CategoryAssetsViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val assets = InMemoryAssetRepository(DashboardSample.assets, DashboardSample.valuations)

    private val categories =
        InMemoryAssetCategoryRepository(DefaultAssetCategories.all + customCategory("crypto", "Tiền điện tử"))

    private fun viewModelFor(categoryId: String) =
        CategoryAssetsViewModel(
            SavedStateHandle(mapOf("categoryId" to categoryId)),
            ObserveAssetsUseCase(
                assets,
                InMemoryPlatformRepository(DashboardSample.platforms),
                categories,
                fixedAssetClock,
                testZone,
            ),
            categories,
        )

    @Test
    fun aGroupShowsItsTrackedAssetsTotalAndShare() =
        runTest {
            viewModelFor("deposit").uiState.test {
                val loaded = awaitLoaded()

                assertEquals("deposit", loaded.category.id)
                assertEquals(BigDecimal("200000000"), loaded.group?.total)
                assertEquals(BigDecimal("63.5"), loaded.group?.sharePercent)
                assertEquals(listOf("Sổ tiết kiệm 12 tháng"), loaded.group?.items?.map { it.asset.name })
            }
        }

    @Test
    fun stoppingTheGroupsLastAssetLeavesItWithNoTrackedAsset() =
        runTest {
            viewModelFor("gold").uiState.test {
                assertEquals(1, awaitLoaded().group?.items?.size)

                assets.update(DashboardSample.stopped(DashboardSample.gold, 1L))

                val emptied = awaitItem() as CategoryAssetsUiState.Loaded
                assertEquals("gold", emptied.category.id)
                assertNull(emptied.group)
                assertEquals(AssetStatus.STOPPED, assets.assets.single { it.id == "gold" }.status)
            }
        }

    @Test
    fun aCustomGroupWithNoAssetStillHasItsName() =
        runTest {
            viewModelFor("crypto").uiState.test {
                val loaded = awaitLoaded()

                assertEquals("Tiền điện tử", loaded.category.name)
                assertNull(loaded.group)
            }
        }

    private suspend fun ReceiveTurbine<CategoryAssetsUiState>.awaitLoaded(): CategoryAssetsUiState.Loaded {
        var item = awaitItem()
        while (item == CategoryAssetsUiState.Loading) item = awaitItem()
        return item as CategoryAssetsUiState.Loaded
    }
}
