package com.aha.wealth.data.backup

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.DocumentsContract
import com.aha.wealth.domain.backup.BackupDestination
import com.aha.wealth.domain.backup.BackupFolder
import com.aha.wealth.domain.backup.FolderFile
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import javax.inject.Inject

/** [BackupFolder] over the Storage Access Framework: the URI comes from `ACTION_OPEN_DOCUMENT_TREE`. */
class DocumentFolder
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) : BackupFolder {
        private val resolver get() = context.contentResolver

        override fun hasAccess(treeUri: String): Boolean {
            val tree = Uri.parse(treeUri)
            return resolver.persistedUriPermissions.any {
                it.uri == tree && it.isReadPermission && it.isWritePermission
            }
        }

        override fun create(
            treeUri: String,
            name: String,
        ): BackupDestination {
            val tree = Uri.parse(treeUri)
            val created =
                try {
                    DocumentsContract.createDocument(resolver, folderOf(tree), MIME_TYPE, name)
                } catch (error: RuntimeException) {
                    throw IOException("Cannot create file", error)
                } ?: throw IOException("Cannot create file")
            return BackupDestination(created.toString())
        }

        override fun list(treeUri: String): List<FolderFile> {
            val tree = Uri.parse(treeUri)
            val children =
                DocumentsContract.buildChildDocumentsUriUsingTree(
                    tree,
                    DocumentsContract.getTreeDocumentId(tree),
                )
            val columns =
                arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME, DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            try {
                resolver.query(children, columns, Bundle.EMPTY, null)?.use { cursor ->
                    return buildList {
                        while (cursor.moveToNext()) {
                            val file = DocumentsContract.buildDocumentUriUsingTree(tree, cursor.getString(1))
                            add(FolderFile(cursor.getString(0), BackupDestination(file.toString())))
                        }
                    }
                }
            } catch (error: RuntimeException) {
                throw IOException("Cannot list folder", error)
            }
            throw IOException("Cannot list folder")
        }

        override fun delete(file: BackupDestination) {
            try {
                DocumentsContract.deleteDocument(resolver, Uri.parse(file.value))
            } catch (_: Exception) {
                // Already gone, or the provider refuses; the next run prunes again.
            }
        }

        override fun release(treeUri: String) {
            try {
                resolver.releasePersistableUriPermission(
                    Uri.parse(treeUri),
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                )
            } catch (_: SecurityException) {
                // The permission was already gone; there is nothing left to release.
            }
        }

        private fun folderOf(tree: Uri): Uri =
            DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))

        private companion object {
            const val MIME_TYPE = "application/octet-stream"
        }
    }
