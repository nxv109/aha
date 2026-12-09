package com.aha.wealth.data.csv

import android.content.Context
import android.content.pm.ProviderInfo
import android.net.Uri
import android.provider.DocumentsContract
import androidx.test.core.app.ApplicationProvider
import com.aha.wealth.data.backup.FolderProvider
import com.aha.wealth.domain.csvexport.CsvFile
import com.aha.wealth.domain.csvimport.CsvReadResult
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import java.io.File

/** C9 of F-016: the export's files in the folder the owner picked, all of them or none. */
@RunWith(RobolectricTestRunner::class)
class DocumentCsvFolderTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val tree: Uri = DocumentsContract.buildTreeDocumentUri(FolderProvider.AUTHORITY, FolderProvider.ROOT)

    private val files =
        listOf(
            CsvFile("aha-tai-san-2026-12-09.csv", listOf(listOf("Tên", "Ghi chú"), listOf("FPT", "Lướt; sóng"))),
            CsvFile("aha-moc-dinh-gia-2026-12-09.csv", listOf(listOf("Tài sản"), listOf("FPT"))),
            CsvFile("aha-giao-dich-2026-12-09.csv", listOf(listOf("Ngày"), listOf("2026-12-02"))),
        )

    private fun folder(dispatcher: CoroutineDispatcher) = DocumentCsvFolder(context, dispatcher)

    @Before
    fun registerTheProvider() {
        FolderProvider.directory =
            File(context.cacheDir, "csv-folder-provider").apply { deleteRecursively() }.also { it.mkdirs() }
        FolderProvider.failCreate = false
        FolderProvider.failOn = null
        val info =
            ProviderInfo().apply {
                authority = FolderProvider.AUTHORITY
                exported = true
                grantUriPermissions = true
                readPermission = android.Manifest.permission.MANAGE_DOCUMENTS
                writePermission = android.Manifest.permission.MANAGE_DOCUMENTS
            }
        Robolectric.buildContentProvider(FolderProvider::class.java).create(info)
    }

    @After
    fun resetTheProvider() {
        FolderProvider.failOn = null
    }

    @Test
    fun everyFileIsWrittenAsCsvThatReadsBack() =
        runTest {
            assertTrue(folder(StandardTestDispatcher(testScheduler)).write(tree.toString(), files))

            assertEquals(
                files.map { it.name }.sorted(),
                FolderProvider.directory
                    .list()
                    .orEmpty()
                    .sorted(),
            )
            val read = File(FolderProvider.directory, "aha-tai-san-2026-12-09.csv").inputStream().use(CsvReader::read)
            assertEquals(listOf("FPT", "Lướt; sóng"), (read as CsvReadResult.Table).rows[1].cells)
        }

    @Test
    fun aFileThatCannotBeWrittenRemovesTheOnesBeforeIt() =
        runTest {
            FolderProvider.failOn = "aha-giao-dich-2026-12-09.csv"

            assertFalse(folder(StandardTestDispatcher(testScheduler)).write(tree.toString(), files))

            assertEquals(
                emptyList<String>(),
                FolderProvider.directory
                    .list()
                    .orEmpty()
                    .toList(),
            )
        }

    @Test
    fun aFolderThatIsNotATreeFails() =
        runTest {
            assertFalse(folder(StandardTestDispatcher(testScheduler)).write("content://nowhere/x", files))
        }
}
