package com.aha.wealth.presentation.platform.list

import app.cash.turbine.test
import com.aha.wealth.data.platform.NoAssetsPlatformUsageReader
import com.aha.wealth.domain.platform.InMemoryPlatformRepository
import com.aha.wealth.domain.platform.ObservePlatformsUseCase
import com.aha.wealth.domain.platform.Platform
import com.aha.wealth.domain.platform.PlatformStatus
import com.aha.wealth.domain.platform.PlatformType
import com.aha.wealth.testing.MainDispatcherRule
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class PlatformListViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private fun platform(
        id: String,
        name: String,
        status: PlatformStatus = PlatformStatus.ACTIVE,
    ) = Platform(id, name, PlatformType.BANK, null, status, null, 1L, 1L)

    private fun viewModel(repository: InMemoryPlatformRepository) =
        PlatformListViewModel(ObservePlatformsUseCase(repository, NoAssetsPlatformUsageReader()))

    @Test
    fun startsLoadingThenShowsEmptyThenShowsAddedPlatform() =
        runTest {
            val repository = InMemoryPlatformRepository()
            val viewModel = viewModel(repository)
            assertTrue(viewModel.uiState.value.isLoading)

            viewModel.uiState.test {
                assertTrue(awaitItem().isEmpty)

                repository.insert(platform("v", "Vietcombank"))

                val state = awaitItem()
                assertFalse(state.isEmpty)
                assertEquals(listOf("Vietcombank"), state.active.map { it.platform.name })
            }
        }

    @Test
    fun archivedGroupStartsCollapsedAndToggles() =
        runTest {
            val repository =
                InMemoryPlatformRepository(
                    listOf(platform("v", "Vietcombank"), platform("m", "MoMo", PlatformStatus.ARCHIVED)),
                )
            val viewModel = viewModel(repository)

            viewModel.uiState.test {
                val initial = awaitItem()
                assertEquals(listOf("MoMo"), initial.archived.map { it.platform.name })
                assertFalse(initial.archivedExpanded)

                viewModel.toggleArchived()
                assertTrue(awaitItem().archivedExpanded)

                viewModel.toggleArchived()
                assertFalse(awaitItem().archivedExpanded)
            }
        }
}
