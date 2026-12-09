package com.aha.wealth.presentation.csvimport

import app.cash.turbine.test
import com.aha.wealth.domain.asset.Asset
import com.aha.wealth.domain.asset.InMemoryAssetCategoryRepository
import com.aha.wealth.domain.asset.InMemoryAssetRepository
import com.aha.wealth.domain.asset.Valuation
import com.aha.wealth.domain.asset.fixedAssetClock
import com.aha.wealth.domain.asset.sequentialIds
import com.aha.wealth.domain.asset.testZone
import com.aha.wealth.domain.csvimport.CommitImportUseCase
import com.aha.wealth.domain.csvimport.CsvDocuments
import com.aha.wealth.domain.csvimport.CsvReadResult
import com.aha.wealth.domain.csvimport.CsvRow
import com.aha.wealth.domain.csvimport.FileError
import com.aha.wealth.domain.csvimport.ImportRepository
import com.aha.wealth.domain.csvimport.PreviewImportUseCase
import com.aha.wealth.domain.csvimport.TemplateRows
import com.aha.wealth.domain.lock.ExternalFlowGuard
import com.aha.wealth.domain.platform.InMemoryPlatformRepository
import com.aha.wealth.domain.platform.Platform
import com.aha.wealth.testing.MainDispatcherRule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ImportCsvViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val template = CsvReadResult.Table(TemplateRows.rows.mapIndexed { i, cells -> CsvRow(i + 1, cells) })

    private val documents =
        object : CsvDocuments {
            var file: CsvReadResult = template
            var templateWritten = true
            val writes = mutableListOf<String>()

            override suspend fun read(ref: String) = file

            override suspend fun displayName(ref: String) = "tai-san.csv"

            override suspend fun writeTemplate(ref: String) = templateWritten.also { writes += ref }
        }

    private val saved = mutableListOf<Asset>()
    private val repository =
        object : ImportRepository {
            var fails = false

            override suspend fun saveAll(
                platforms: List<Platform>,
                assets: List<Asset>,
                valuations: List<Valuation>,
            ) {
                check(!fails) { "disk full" }
                saved += assets
            }
        }
    private val guard = ExternalFlowGuard()
    private val viewModel =
        ImportCsvViewModel(
            documents,
            PreviewImportUseCase(
                InMemoryAssetCategoryRepository(),
                InMemoryPlatformRepository(),
                InMemoryAssetRepository(),
                fixedAssetClock,
                testZone,
                Dispatchers.Unconfined,
            ),
            CommitImportUseCase(repository, sequentialIds(), fixedAssetClock),
            guard,
        )

    @Test
    fun pickingAFileHoldsTheLockGuardUntilThePickerAnswers() =
        runTest {
            viewModel.events.test {
                viewModel.pickFile()
                assertEquals(ImportCsvEvent.OpenFile, awaitItem())
                assertTrue(guard.inProgress)

                viewModel.onFilePicked(null)

                assertFalse(guard.inProgress)
                assertEquals(ImportStep.Guide, viewModel.uiState.value.step)
            }
        }

    @Test
    fun aGoodFileGoesToItsPreviewReadyToImport() =
        runTest {
            viewModel.onFilePicked("content://picked")

            val step = viewModel.uiState.value.step as ImportStep.Preview
            assertEquals("tai-san.csv", step.fileName)
            assertTrue(step.preview.isReady)
            assertEquals(3, step.preview.rows.size)
            assertFalse(viewModel.uiState.value.isBusy)
        }

    @Test
    fun aFileThatCannotBeUsedShowsOneErrorAndKeepsTheSteps() =
        runTest {
            documents.file = CsvReadResult.NotUtf8

            viewModel.onFilePicked("content://picked")

            assertEquals(FileError.NotUtf8, viewModel.uiState.value.fileError)
            assertEquals(ImportStep.Guide, viewModel.uiState.value.step)
            viewModel.dismissFileError()
            assertNull(viewModel.uiState.value.fileError)
        }

    @Test
    fun importingSavesEveryRowAndSaysHowMany() =
        runTest {
            viewModel.onFilePicked("content://picked")

            viewModel.events.test {
                viewModel.importAll()
                assertEquals(ImportCsvEvent.Imported(3), awaitItem())
            }
            assertEquals(3, saved.size)
        }

    @Test
    fun aSecondTapAfterTheImportSavedNothingMoreWhileTheScreenCloses() =
        runTest {
            viewModel.onFilePicked("content://picked")

            viewModel.events.test {
                viewModel.importAll()
                assertEquals(ImportCsvEvent.Imported(3), awaitItem())
                viewModel.importAll()
                expectNoEvents()
            }
            assertEquals(3, saved.size)
            assertTrue(viewModel.uiState.value.isBusy)
        }

    @Test
    fun aPreviewWithErrorsIsNotImported() =
        runTest {
            documents.file = CsvReadResult.Table(template.rows.take(1) + CsvRow(2, listOf("FPT", "Crypto", "TCBS")))
            viewModel.onFilePicked("content://picked")

            viewModel.importAll()

            assertTrue(saved.isEmpty())
            assertFalse((viewModel.uiState.value.step as ImportStep.Preview).preview.isReady)
        }

    @Test
    fun aFailedSaveSaysSoAndKeepsThePreview() =
        runTest {
            repository.fails = true
            viewModel.onFilePicked("content://picked")

            viewModel.events.test {
                viewModel.importAll()
                assertEquals(ImportCsvEvent.ImportFailed, awaitItem())
            }
            assertTrue(viewModel.uiState.value.step is ImportStep.Preview)
            assertFalse(viewModel.uiState.value.isBusy)
        }

    @Test
    fun theTemplateIsSavedWhereThePickerSays() =
        runTest {
            viewModel.events.test {
                viewModel.saveTemplate()
                assertEquals(ImportCsvEvent.SaveTemplate, awaitItem())
                assertTrue(guard.inProgress)

                viewModel.onTemplateTarget("content://chosen")
                assertEquals(ImportCsvEvent.TemplateSaved, awaitItem())
                assertFalse(guard.inProgress)
                assertEquals(listOf("content://chosen"), documents.writes)

                documents.templateWritten = false
                viewModel.saveTemplate()
                awaitItem()
                viewModel.onTemplateTarget("content://elsewhere")
                assertEquals(ImportCsvEvent.TemplateFailed, awaitItem())

                viewModel.saveTemplate()
                awaitItem()
                viewModel.onTemplateTarget(null)
                expectNoEvents()
            }
        }
}
