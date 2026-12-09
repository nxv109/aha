package com.aha.wealth.data.backup

import android.content.Context
import android.content.pm.ProviderInfo
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import android.provider.DocumentsProvider
import androidx.test.core.app.ApplicationProvider
import com.aha.wealth.domain.backup.BackupDestination
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException

/** A one-folder document provider over a directory: just what the automatic backup asks of Drive or local storage. */
class FolderProvider : DocumentsProvider() {
    override fun onCreate(): Boolean = true

    override fun queryRoots(projection: Array<out String>?): Cursor =
        MatrixCursor(arrayOf(DocumentsContract.Root.COLUMN_ROOT_ID))

    override fun queryDocument(
        documentId: String,
        projection: Array<out String>?,
    ): Cursor = MatrixCursor(COLUMNS).also { addRow(it, documentId) }

    override fun queryChildDocuments(
        parentDocumentId: String,
        projection: Array<out String>?,
        sortOrder: String?,
    ): Cursor {
        if (failListing) throw IllegalStateException("provider offline")
        return MatrixCursor(COLUMNS).also { cursor ->
            directory
                .list()
                .orEmpty()
                .sorted()
                .forEach { addRow(cursor, it) }
        }
    }

    override fun openDocument(
        documentId: String,
        mode: String,
        signal: CancellationSignal?,
    ): ParcelFileDescriptor =
        ParcelFileDescriptor.open(File(directory, documentId), ParcelFileDescriptor.parseMode(mode))

    override fun createDocument(
        parentDocumentId: String,
        mimeType: String,
        displayName: String,
    ): String {
        if (failCreate || displayName == failOn) throw FileNotFoundException("no space")
        File(directory, displayName).createNewFile()
        return displayName
    }

    override fun deleteDocument(documentId: String) {
        File(directory, documentId).delete()
    }

    override fun isChildDocument(
        parentDocumentId: String,
        documentId: String,
    ): Boolean = true

    private fun addRow(
        cursor: MatrixCursor,
        id: String,
    ) {
        val isRoot = id == ROOT
        cursor
            .newRow()
            .add(Document.COLUMN_DOCUMENT_ID, id)
            .add(Document.COLUMN_DISPLAY_NAME, if (isRoot) "backups" else id)
            .add(Document.COLUMN_MIME_TYPE, if (isRoot) Document.MIME_TYPE_DIR else "application/octet-stream")
            .add(Document.COLUMN_FLAGS, Document.FLAG_DIR_SUPPORTS_CREATE or Document.FLAG_SUPPORTS_DELETE)
            .add(Document.COLUMN_SIZE, 0L)
            .add(Document.COLUMN_LAST_MODIFIED, 0L)
    }

    companion object {
        const val AUTHORITY = "com.aha.test.folder"
        const val ROOT = "root"
        private val COLUMNS =
            arrayOf(
                Document.COLUMN_DOCUMENT_ID,
                Document.COLUMN_DISPLAY_NAME,
                Document.COLUMN_MIME_TYPE,
                Document.COLUMN_FLAGS,
                Document.COLUMN_SIZE,
                Document.COLUMN_LAST_MODIFIED,
            )
        lateinit var directory: File
        var failCreate = false

        /** The one file name that cannot be created, for a write that breaks halfway (C9 of F-016). */
        var failOn: String? = null
        var failListing = false
    }
}

/** B11 of F-017: the folder the user chose, reached through `DocumentsContract`. */
@RunWith(RobolectricTestRunner::class)
class DocumentFolderTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val folder = DocumentFolder(context)
    private val tree: Uri = DocumentsContract.buildTreeDocumentUri(FolderProvider.AUTHORITY, FolderProvider.ROOT)

    @Before
    fun registerTheProvider() {
        FolderProvider.directory =
            File(context.cacheDir, "folder-provider").apply { deleteRecursively() }.also { it.mkdirs() }
        FolderProvider.failCreate = false
        FolderProvider.failListing = false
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

    @Test
    fun aFileIsCreatedInTheFolderUnderTheNameGiven() {
        val file = folder.create(tree.toString(), "aha-auto-2026-12-08-0307.aha")

        assertTrue(File(FolderProvider.directory, "aha-auto-2026-12-08-0307.aha").exists())
        assertTrue(file.value.contains("aha-auto-2026-12-08-0307.aha"))
    }

    @Test
    fun aFileThatCannotBeCreatedIsAnIoError() {
        FolderProvider.failCreate = true

        try {
            folder.create(tree.toString(), "x.aha")
            fail("expected IOException")
        } catch (expected: IOException) {
            assertTrue(FolderProvider.directory.list().isNullOrEmpty())
        }
    }

    @Test
    fun theListHasTheNameOfEveryFileAndAWayToReachIt() {
        File(FolderProvider.directory, "ghi-chu.txt").writeText("x")
        File(FolderProvider.directory, "aha-auto-2026-12-08-0307.aha").writeText("x")

        val files = folder.list(tree.toString())

        assertEquals(listOf("aha-auto-2026-12-08-0307.aha", "ghi-chu.txt"), files.map { it.name })
        folder.delete(files.first().destination)
        assertEquals(listOf("ghi-chu.txt"), folder.list(tree.toString()).map { it.name })
    }

    @Test
    fun aFolderThatCannotBeReadIsAnIoError() {
        FolderProvider.failListing = true

        try {
            folder.list(tree.toString())
            fail("expected IOException")
        } catch (expected: IOException) {
            // The use case treats it as "prune next time".
        }
    }

    @Test
    fun deletingAFileThatIsGoneDoesNotThrow() {
        folder.delete(BackupDestination(DocumentsContract.buildDocumentUriUsingTree(tree, "missing.aha").toString()))
    }

    @Test
    fun theFolderNameComesFromTheProvider() {
        assertEquals("backups", folder.displayName(tree.toString()))
    }

    @Test
    fun withoutAProviderTheFolderNameIsTheLastPartOfItsId() {
        val primary =
            DocumentsContract.buildTreeDocumentUri(
                "com.android.externalstorage.documents",
                "primary:Documents/Aha",
            )

        assertEquals("Aha", folder.displayName(primary.toString()))
    }

    @Test
    fun keptAccessIsThenReportedAsAccessAndReleasingTakesItAway() {
        assertTrue(folder.keepAccess(tree.toString()))
        assertTrue(folder.hasAccess(tree.toString()))

        folder.release(tree.toString())

        assertFalse(folder.hasAccess(tree.toString()))
    }

    @Test
    fun withoutAPersistedPermissionThereIsNoAccessAndReleasingIsHarmless() {
        assertFalse(folder.hasAccess(tree.toString()))

        folder.release(tree.toString())
    }
}
