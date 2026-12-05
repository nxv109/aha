package com.aha.wealth.presentation.platform.detail

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.aha.wealth.core.common.Clock
import com.aha.wealth.core.navigation.PlatformRoutes
import com.aha.wealth.domain.platform.ArchivePlatformUseCase
import com.aha.wealth.domain.platform.DeletePlatformUseCase
import com.aha.wealth.domain.platform.FakePlatformUsageReader
import com.aha.wealth.domain.platform.InMemoryPlatformRepository
import com.aha.wealth.domain.platform.ObservePlatformDetailUseCase
import com.aha.wealth.domain.platform.Platform
import com.aha.wealth.domain.platform.PlatformDetail
import com.aha.wealth.domain.platform.PlatformHoldings
import com.aha.wealth.domain.platform.PlatformListItem
import com.aha.wealth.domain.platform.PlatformStatus
import com.aha.wealth.domain.platform.PlatformType
import com.aha.wealth.domain.platform.PlatformUsageReader
import com.aha.wealth.domain.platform.RestorePlatformUseCase
import com.aha.wealth.testing.MainDispatcherRule
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class PlatformDetailViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val now = 7_000L
    private val clock =
        object : Clock {
            override fun nowMillis() = now
        }
    private val momo = Platform("m", "Ví MoMo", PlatformType.E_WALLET, null, PlatformStatus.ACTIVE, null, 1L, 1L)

    private fun viewModel(
        repository: InMemoryPlatformRepository,
        reader: PlatformUsageReader = FakePlatformUsageReader(),
    ) = PlatformDetailViewModel(
        SavedStateHandle(mapOf(PlatformRoutes.ARG_ID to "m")),
        ObservePlatformDetailUseCase(repository, reader),
        ArchivePlatformUseCase(repository, reader, clock),
        RestorePlatformUseCase(repository, clock),
        DeletePlatformUseCase(repository, reader),
    )

    private fun TestScope.watching(viewModel: PlatformDetailViewModel) =
        viewModel.also { backgroundScope.launch(mainDispatcherRule.dispatcher) { it.uiState.collect {} } }

    @Test
    fun showsThePlatformAndFollowsItsEditsUntilItIsGone() =
        runTest {
            val repository = InMemoryPlatformRepository(listOf(momo))

            viewModel(repository).uiState.test {
                assertEquals(
                    PlatformDetailUiState.Loaded(
                        PlatformDetail(PlatformListItem(momo, PlatformHoldings.NONE), 0, true),
                    ),
                    awaitItem(),
                )

                val renamed = momo.copy(name = "VÍ MOMO")
                repository.update(renamed)
                assertEquals(
                    PlatformDetailUiState.Loaded(
                        PlatformDetail(PlatformListItem(renamed, PlatformHoldings.NONE), 0, true),
                    ),
                    awaitItem(),
                )

                repository.delete("m")
                assertEquals(PlatformDetailUiState.Missing, awaitItem())
            }
        }

    @Test
    fun archivingAsksFirstThenArchives() =
        runTest {
            val repository = InMemoryPlatformRepository(listOf(momo))
            val viewModel = watching(viewModel(repository))

            viewModel.requestArchive()
            assertEquals(PlatformDetailDialog.ConfirmArchive, viewModel.dialog.value)
            assertEquals(PlatformStatus.ACTIVE, repository.all.single().status)

            viewModel.confirmArchive()

            assertNull(viewModel.dialog.value)
            assertEquals(PlatformStatus.ARCHIVED, repository.all.single().status)
            assertEquals(now, repository.all.single().archivedAt)
            assertFalse(viewModel.exitRequested.value)
        }

    @Test
    fun trackedAssetsShowTheBlockInsteadOfAsking() =
        runTest {
            val repository = InMemoryPlatformRepository(listOf(momo))
            val viewModel = watching(viewModel(repository, FakePlatformUsageReader(activeAssets = mapOf("m" to 3))))

            viewModel.requestArchive()

            assertEquals(PlatformDetailDialog.ArchiveBlocked(3), viewModel.dialog.value)
            assertEquals(listOf(momo), repository.all)
        }

    @Test
    fun dismissingADialogChangesNothing() =
        runTest {
            val repository = InMemoryPlatformRepository(listOf(momo))
            val viewModel = watching(viewModel(repository))

            viewModel.requestArchive()
            viewModel.dismissDialog()

            assertNull(viewModel.dialog.value)
            assertEquals(listOf(momo), repository.all)
        }

    @Test
    fun restoringBringsAnArchivedPlatformBack() =
        runTest {
            val archived = momo.copy(status = PlatformStatus.ARCHIVED, archivedAt = 5L)
            val repository = InMemoryPlatformRepository(listOf(archived))
            val viewModel = watching(viewModel(repository))

            viewModel.restore()

            assertEquals(PlatformStatus.ACTIVE, repository.all.single().status)
            assertNull(repository.all.single().archivedAt)
        }

    @Test
    fun deletingAsksFirstThenRemovesAndLeaves() =
        runTest {
            val repository = InMemoryPlatformRepository(listOf(momo))
            val viewModel = watching(viewModel(repository))

            viewModel.requestDelete()
            assertEquals(PlatformDetailDialog.ConfirmDelete, viewModel.dialog.value)
            assertEquals(listOf(momo), repository.all)

            viewModel.confirmDelete()

            assertNull(viewModel.dialog.value)
            assertEquals(emptyList<Platform>(), repository.all)
            assertTrue(viewModel.exitRequested.value)
        }

    @Test
    fun deletionRefusedByAssetHistoryKeepsThePlatformAndStays() =
        runTest {
            val repository = InMemoryPlatformRepository(listOf(momo))
            val viewModel = watching(viewModel(repository, FakePlatformUsageReader(withAssetHistory = setOf("m"))))

            viewModel.requestDelete()
            viewModel.confirmDelete()

            assertEquals(listOf(momo), repository.all)
            assertFalse(viewModel.exitRequested.value)
        }
}
