package com.aha.wealth.data.backup

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import com.aha.wealth.domain.backup.BackupDestination
import com.aha.wealth.domain.backup.BackupSource
import com.aha.wealth.domain.backup.BackupStorage
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import java.io.OutputStream
import javax.inject.Inject

/** [BackupStorage] over the Storage Access Framework: the URI comes from `ACTION_CREATE_DOCUMENT`. */
class DocumentStorage
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) : BackupStorage {
        override fun write(
            destination: BackupDestination,
            block: (OutputStream) -> Unit,
        ) {
            val uri = Uri.parse(destination.value)
            try {
                val stream =
                    context.contentResolver.openOutputStream(uri, "wt") ?: throw IOException("Cannot open file")
                stream.use(block)
            } catch (error: IOException) {
                discard(uri)
                throw error
            }
        }

        override fun source(destination: BackupDestination): BackupSource {
            val uri = Uri.parse(destination.value)
            return BackupSource {
                context.contentResolver.openInputStream(
                    uri,
                ) ?: throw IOException("Cannot open file")
            }
        }

        override fun displayName(destination: BackupDestination): String? {
            val uri = Uri.parse(destination.value)
            val fromProvider =
                try {
                    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
                        if (it.moveToFirst()) it.getString(0) else null
                    }
                } catch (_: RuntimeException) {
                    null
                }
            return fromProvider ?: uri.lastPathSegment
        }

        /** A half-written file is worse than none; removing it is best effort and never hides the real error. */
        private fun discard(uri: Uri) {
            try {
                DocumentsContract.deleteDocument(context.contentResolver, uri)
            } catch (_: Exception) {
                // Not a document URI, or the provider refuses.
            }
        }
    }
