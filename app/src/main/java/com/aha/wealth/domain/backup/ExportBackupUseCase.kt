package com.aha.wealth.domain.backup

import com.aha.wealth.core.common.Clock
import com.aha.wealth.core.common.DefaultDispatcher
import com.aha.wealth.core.database.AHA_DATABASE_VERSION
import com.aha.wealth.data.backup.BackupFileFormat
import com.aha.wealth.data.backup.BackupPaths
import com.aha.wealth.data.backup.DatabaseSnapshotter
import com.aha.wealth.data.backup.SnapshotFailedException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.IOException
import javax.inject.Inject

sealed interface ExportResult {
    data object Saved : ExportResult

    /** The snapshot or the write failed. The reason is not kept: the screen asks for another place (B13). */
    data object Failed : ExportResult
}

class ExportBackupUseCase
    @Inject
    constructor(
        private val snapshotter: DatabaseSnapshotter,
        private val format: BackupFileFormat,
        private val storage: BackupStorage,
        private val paths: BackupPaths,
        private val settings: BackupSettings,
        private val clock: Clock,
        @DefaultDispatcher private val dispatcher: CoroutineDispatcher,
    ) {
        /**
         * B1: snapshot the open database, encrypt it with [password] and write it to [destination]. The password is
         * used here and kept nowhere (B2). The temporary snapshot is removed on every path.
         */
        suspend operator fun invoke(
            destination: BackupDestination,
            password: String,
        ): ExportResult {
            require(
                PasswordRules.isValid(password),
            ) { "A backup password has at least ${PasswordRules.MIN_LENGTH} characters" }
            return withContext(dispatcher) {
                val snapshot = paths.workFile("export-snapshot.db")
                try {
                    snapshotter.snapshot(paths.databaseFile, snapshot)
                    val body = snapshot.readBytes()
                    val createdAt = clock.nowMillis()
                    storage.write(destination) { out ->
                        format.write(out, body, password, AHA_DATABASE_VERSION, createdAt)
                    }
                    settings.lastBackupAt = createdAt
                    ExportResult.Saved
                } catch (_: SnapshotFailedException) {
                    ExportResult.Failed
                } catch (_: IOException) {
                    ExportResult.Failed
                } finally {
                    snapshot.delete()
                }
            }
        }
    }
