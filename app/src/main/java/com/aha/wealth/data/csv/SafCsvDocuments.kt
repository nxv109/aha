package com.aha.wealth.data.csv

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.aha.wealth.core.common.DefaultDispatcher
import com.aha.wealth.domain.csvimport.CsvDocuments
import com.aha.wealth.domain.csvimport.CsvReadResult
import com.aha.wealth.domain.csvimport.TemplateRows
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.IOException
import javax.inject.Inject

/** C1, C11: picked files through the content resolver; content is never logged. */
class SafCsvDocuments @Inject constructor(
    @ApplicationContext private val context: Context,
    @DefaultDispatcher private val dispatcher: CoroutineDispatcher,
) : CsvDocuments {
    override suspend fun read(ref: String): CsvReadResult =
        withContext(dispatcher) {
            try {
                context.contentResolver.openInputStream(Uri.parse(ref))?.use(CsvReader::read)
                    ?: CsvReadResult.Unreadable
            } catch (_: IOException) {
                CsvReadResult.Unreadable
            } catch (_: SecurityException) {
                CsvReadResult.Unreadable
            }
        }

    override suspend fun displayName(ref: String): String? =
        withContext(dispatcher) {
            val uri = Uri.parse(ref)
            val fromProvider =
                try {
                    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
                        if (it.moveToFirst()) it.getString(0) else null
                    }
                } catch (_: RuntimeException) {
                    null
                }
            fromProvider ?: uri.lastPathSegment
        }

    override suspend fun writeTemplate(ref: String): Boolean =
        withContext(dispatcher) {
            try {
                context.contentResolver
                    .openOutputStream(
                        Uri.parse(ref),
                        "wt",
                    )?.use { CsvWriter.write(it, TemplateRows.rows) } !=
                    null
            } catch (_: IOException) {
                false
            } catch (_: SecurityException) {
                false
            }
        }
}
