package com.aha.wealth.data.backup

import android.content.Context
import androidx.room3.Room
import androidx.room3.useReaderConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.aha.wealth.core.common.DefaultDispatcher
import com.aha.wealth.core.database.AhaDatabase
import com.aha.wealth.core.database.withAhaSetup
import com.aha.wealth.domain.backup.BackupCounts
import com.aha.wealth.domain.backup.BackupError
import com.aha.wealth.domain.backup.BackupHeader
import com.aha.wealth.domain.backup.BackupSource
import com.aha.wealth.domain.backup.SchemaVersionProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject

sealed interface VerifyResult {
    /** [file] is a single, checked database at the current schema version, ready for the swap. The caller deletes it. */
    class Verified(
        val header: BackupHeader,
        val counts: BackupCounts,
        val file: File,
    ) : VerifyResult

    data class Failed(
        val error: BackupError,
    ) : VerifyResult
}

/**
 * B3 steps 3 to 5: decrypts the file, writes the body to a scratch database, opens it with Room and the app's own
 * migrations, then checks integrity and foreign keys. It stops at the first error and never touches the live database.
 */
class BackupVerifier
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val format: BackupFileFormat,
        private val snapshotter: DatabaseSnapshotter,
        private val counter: BackupCounter,
        private val paths: BackupPaths,
        private val schema: SchemaVersionProvider,
        @DefaultDispatcher private val dispatcher: CoroutineDispatcher,
    ) {
        suspend fun verify(
            source: BackupSource,
            password: String,
        ): VerifyResult =
            withContext(dispatcher) {
                val scratch = paths.workFile("verify-scratch.db")
                val result = paths.workFile("verified-restore.db")
                try {
                    when (val read = source.open().use { format.read(it, password) }) {
                        is BackupReadResult.Failed -> VerifyResult.Failed(read.error)
                        is BackupReadResult.Opened -> verified(read, scratch, result)
                    }
                } finally {
                    deleteDatabase(scratch)
                }
            }

        private suspend fun verified(
            opened: BackupReadResult.Opened,
            scratch: File,
            result: File,
        ): VerifyResult {
            if (opened.header.schemaVersion > schema.current()) return VerifyResult.Failed(BackupError.NewerApp)
            return try {
                deleteDatabase(scratch)
                scratch.writeBytes(opened.body)
                migrate(scratch)
                if (!snapshotter.isIntact(scratch)) return VerifyResult.Failed(BackupError.Corrupt)
                val counts = counter.count(scratch)
                snapshotter.snapshot(scratch, result)
                VerifyResult.Verified(opened.header, counts, result)
            } catch (_: Exception) {
                result.delete()
                VerifyResult.Failed(BackupError.Corrupt)
            }
        }

        /** Opens [file] with Room and the app's migrations, so an older backup is upgraded in place. */
        private suspend fun migrate(file: File) {
            val database =
                Room
                    .databaseBuilder<AhaDatabase>(context, file.absolutePath)
                    .setDriver(BundledSQLiteDriver())
                    .withAhaSetup()
                    .build()
            try {
                database.useReaderConnection { }
            } finally {
                database.close()
            }
        }

        private fun deleteDatabase(file: File) {
            file.delete()
            File(file.path + "-wal").delete()
            File(file.path + "-shm").delete()
            File(file.path + ".lck").delete()
        }
    }
