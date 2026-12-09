package com.aha.wealth.data.csv

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import com.aha.wealth.core.common.DefaultDispatcher
import com.aha.wealth.domain.csvexport.CsvFile
import com.aha.wealth.domain.csvexport.CsvFolder
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.IOException
import javax.inject.Inject

/** C9: the export's files in the folder from `ACTION_OPEN_DOCUMENT_TREE`, used once and never kept. */
class DocumentCsvFolder @Inject constructor(
    @ApplicationContext private val context: Context,
    @DefaultDispatcher private val dispatcher: CoroutineDispatcher,
) : CsvFolder {
    private val resolver get() = context.contentResolver

    override suspend fun write(
        folderRef: String,
        files: List<CsvFile>,
    ): Boolean =
        withContext(dispatcher) {
            val written = mutableListOf<Uri>()
            try {
                val tree = Uri.parse(folderRef)
                val parent =
                    DocumentsContract.buildDocumentUriUsingTree(
                        tree,
                        DocumentsContract.getTreeDocumentId(tree),
                    )
                files.forEach { file ->
                    val document =
                        DocumentsContract.createDocument(resolver, parent, MIME_TYPE, file.name)
                            ?: throw IOException("Cannot create file")
                    written += document
                    resolver.openOutputStream(document, "wt")?.use { CsvWriter.write(it, file.rows) }
                        ?: throw IOException("Cannot open file")
                }
                true
            } catch (_: IOException) {
                discard(written)
                false
            } catch (_: RuntimeException) {
                // Not a folder, the permission is gone, or the provider failed.
                discard(written)
                false
            }
        }

    /** A half export is worse than none; removing it is best effort and never hides the failure. */
    private fun discard(documents: List<Uri>) {
        documents.forEach {
            try {
                DocumentsContract.deleteDocument(resolver, it)
            } catch (_: Exception) {
                // Already gone, or the provider refuses.
            }
        }
    }

    private companion object {
        const val MIME_TYPE = "text/csv"
    }
}
