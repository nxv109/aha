package com.aha.wealth.data.csv

import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.aha.wealth.domain.asset.InMemoryAssetCategoryRepository
import com.aha.wealth.domain.asset.InMemoryAssetRepository
import com.aha.wealth.domain.asset.fixedAssetClock
import com.aha.wealth.domain.asset.testZone
import com.aha.wealth.domain.csvimport.CsvReadResult
import com.aha.wealth.domain.csvimport.ImportPreview
import com.aha.wealth.domain.csvimport.PreviewImportUseCase
import com.aha.wealth.domain.platform.InMemoryPlatformRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@RunWith(RobolectricTestRunner::class)
class SafCsvDocumentsTest {
    @get:Rule
    val folder = TemporaryFolder()

    private fun documents(dispatcher: CoroutineDispatcher) =
        SafCsvDocuments(ApplicationProvider.getApplicationContext(), dispatcher)

    @Test
    fun theTemplateWrittenToAFileReadsBackAsThreeValidRows() =
        runTest {
            val documents = documents(StandardTestDispatcher(testScheduler))
            val file = File(folder.root, "aha-mau-tai-san.csv")
            val ref = Uri.fromFile(file).toString()

            assertTrue(documents.writeTemplate(ref))
            val read = documents.read(ref) as CsvReadResult.Table

            assertEquals(4, read.rows.size)
            assertEquals(
                12,
                read.rows
                    .first()
                    .cells.size,
            )
            assertEquals(
                "Tên",
                read.rows
                    .first()
                    .cells
                    .first(),
            )
            val preview =
                PreviewImportUseCase(
                    InMemoryAssetCategoryRepository(),
                    InMemoryPlatformRepository(),
                    InMemoryAssetRepository(),
                    fixedAssetClock,
                    testZone,
                    Dispatchers.Unconfined,
                )(read) as ImportPreview.Rows
            assertTrue(preview.isReady)
            assertEquals(3, preview.rows.size)
            assertEquals(3, preview.newPlatforms.size)
        }

    @Test
    fun aDocumentThatCannotBeOpenedIsUnreadable() =
        runTest {
            val documents = documents(StandardTestDispatcher(testScheduler))

            assertEquals(
                CsvReadResult.Unreadable,
                documents.read(Uri.fromFile(File(folder.root, "missing.csv")).toString()),
            )
            assertFalse(documents.writeTemplate(Uri.fromFile(File(folder.root, "no/such/folder/x.csv")).toString()))
        }

    @Test
    fun aFileWithoutAProviderNameIsCalledByItsLastPathSegment() =
        runTest {
            val documents = documents(StandardTestDispatcher(testScheduler))

            assertEquals(
                "tai-san.csv",
                documents.displayName(Uri.fromFile(File(folder.root, "tai-san.csv")).toString()),
            )
        }
}
