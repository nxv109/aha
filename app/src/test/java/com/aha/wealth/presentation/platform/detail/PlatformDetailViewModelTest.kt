package com.aha.wealth.presentation.platform.detail

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.aha.wealth.core.navigation.PlatformRoutes
import com.aha.wealth.data.platform.NoAssetsPlatformUsageReader
import com.aha.wealth.domain.platform.InMemoryPlatformRepository
import com.aha.wealth.domain.platform.ObservePlatformDetailUseCase
import com.aha.wealth.domain.platform.Platform
import com.aha.wealth.domain.platform.PlatformHoldings
import com.aha.wealth.domain.platform.PlatformListItem
import com.aha.wealth.domain.platform.PlatformStatus
import com.aha.wealth.domain.platform.PlatformType
import com.aha.wealth.testing.MainDispatcherRule
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class PlatformDetailViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val momo = Platform("m", "Ví MoMo", PlatformType.E_WALLET, null, PlatformStatus.ACTIVE, null, 1L, 1L)

    private fun viewModel(repository: InMemoryPlatformRepository) =
        PlatformDetailViewModel(
            SavedStateHandle(mapOf(PlatformRoutes.ARG_ID to "m")),
            ObservePlatformDetailUseCase(repository, NoAssetsPlatformUsageReader()),
        )

    @Test
    fun showsThePlatformAndFollowsItsEditsUntilItIsGone() =
        runTest {
            val repository = InMemoryPlatformRepository(listOf(momo))

            viewModel(repository).uiState.test {
                assertEquals(PlatformDetailUiState.Loaded(PlatformListItem(momo, PlatformHoldings.NONE)), awaitItem())

                val renamed = momo.copy(name = "VÍ MOMO")
                repository.update(renamed)
                assertEquals(
                    PlatformDetailUiState.Loaded(PlatformListItem(renamed, PlatformHoldings.NONE)),
                    awaitItem(),
                )

                repository.delete("m")
                assertEquals(PlatformDetailUiState.Missing, awaitItem())
            }
        }
}
