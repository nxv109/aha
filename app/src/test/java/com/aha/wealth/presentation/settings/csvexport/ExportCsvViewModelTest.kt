package com.aha.wealth.presentation.settings.csvexport

import app.cash.turbine.test
import com.aha.wealth.core.common.Clock
import com.aha.wealth.domain.asset.InMemoryAssetCategoryRepository
import com.aha.wealth.domain.asset.InMemoryAssetRepository
import com.aha.wealth.domain.asset.testZone
import com.aha.wealth.domain.csvexport.CsvFile
import com.aha.wealth.domain.csvexport.CsvFolder
import com.aha.wealth.domain.csvexport.ExportCsvUseCase
import com.aha.wealth.domain.lock.ExternalFlowGuard
import com.aha.wealth.domain.platform.InMemoryPlatformRepository
import com.aha.wealth.domain.transaction.InMemoryTransactionRepository
import com.aha.wealth.domain.transaction.TransactionType
import com.aha.wealth.domain.transaction.sampleAssets
import com.aha.wealth.domain.transaction.sampleValuations
import com.aha.wealth.domain.transaction.testTransaction
import com.aha.wealth.testing.MainDispatcherRule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ExportCsvViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val assets = InMemoryAssetRepository(sampleAssets, sampleValuations)
    private val folders = mutableListOf<String>()
    private var folderWorks = true
    private val folder =
        object : CsvFolder {
            override suspend fun write(
                folderRef: String,
                files: List<CsvFile>,
            ): Boolean {
                folders += folderRef
                return folderWorks
            }
        }
    private val guard = ExternalFlowGuard()

    private fun viewModel(withTransactions: Boolean = false) =
        ExportCsvViewModel(
            ExportCsvUseCase(
                InMemoryAssetCategoryRepository(),
                InMemoryPlatformRepository(),
                assets,
                InMemoryTransactionRepository(
                    assets,
                    if (withTransactions) listOf(testTransaction(TransactionType.DEPOSIT, "1000")) else emptyList(),
                ),
                folder,
                object : Clock {
                    override fun nowMillis() = 0L
                },
                testZone,
                Dispatchers.Unconfined,
            ),
            guard,
        )

    @Test
    fun theDialogSaysHowManyFilesTheExportWrites() =
        runTest {
            val noTransactions = viewModel()
            noTransactions.start()
            assertEquals(2, noTransactions.uiState.value.confirmFiles)

            val withTransactions = viewModel(withTransactions = true)
            withTransactions.start()
            assertEquals(3, withTransactions.uiState.value.confirmFiles)
        }

    @Test
    fun cancellingClosesTheDialogWithoutAPicker() =
        runTest {
            val viewModel = viewModel()
            viewModel.events.test {
                viewModel.start()
                viewModel.cancel()

                assertNull(viewModel.uiState.value.confirmFiles)
                assertFalse(guard.inProgress)
                expectNoEvents()
            }
        }

    @Test
    fun choosingAFolderOpensThePickerUnderTheLockGuardThenWritesThere() =
        runTest {
            val viewModel = viewModel()
            viewModel.events.test {
                viewModel.start()
                viewModel.chooseFolder()
                assertEquals(ExportCsvEvent.OpenFolder, awaitItem())
                assertNull(viewModel.uiState.value.confirmFiles)
                assertTrue(guard.inProgress)

                viewModel.onFolderPicked("content://tree")

                assertEquals(ExportCsvEvent.Exported(2), awaitItem())
                assertFalse(guard.inProgress)
                assertFalse(viewModel.uiState.value.isExporting)
                assertEquals(listOf("content://tree"), folders)
            }
        }

    @Test
    fun aFolderThatCannotBeWrittenSaysSo() =
        runTest {
            folderWorks = false
            val viewModel = viewModel()
            viewModel.events.test {
                viewModel.chooseFolder()
                awaitItem()
                viewModel.onFolderPicked("content://tree")

                assertEquals(ExportCsvEvent.Failed, awaitItem())
            }
        }

    @Test
    fun noFolderPickedWritesNothing() =
        runTest {
            val viewModel = viewModel()
            viewModel.events.test {
                viewModel.chooseFolder()
                awaitItem()
                viewModel.onFolderPicked(null)

                assertFalse(guard.inProgress)
                assertTrue(folders.isEmpty())
                expectNoEvents()
            }
        }
}
