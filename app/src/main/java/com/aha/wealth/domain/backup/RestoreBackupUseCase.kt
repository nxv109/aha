package com.aha.wealth.domain.backup

import com.aha.wealth.core.common.Clock
import com.aha.wealth.core.common.DefaultDispatcher
import com.aha.wealth.data.backup.BackupCounter
import com.aha.wealth.data.backup.BackupPaths
import com.aha.wealth.data.backup.BackupVerifier
import com.aha.wealth.data.backup.DatabaseSnapshotter
import com.aha.wealth.data.backup.DatabaseSwapper
import com.aha.wealth.data.backup.SnapshotFailedException
import com.aha.wealth.data.backup.VerifyResult
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import javax.inject.Inject

/** A backup that passed every check and waits for the user's yes (B4). [verifiedFile] is a scratch copy. */
class RestoreCandidate(
    val header: BackupHeader,
    val fileCounts: BackupCounts,
    val currentCounts: BackupCounts,
    internal val verifiedFile: File,
)

sealed interface PrepareResult {
    class Ready(
        val candidate: RestoreCandidate,
    ) : PrepareResult

    data class Failed(
        val error: BackupError,
    ) : PrepareResult
}

sealed interface ConfirmResult {
    /** Everything is staged and the restart was requested; in the app the process ends right after. */
    data object Staged : ConfirmResult

    /** The self-backup or the staging failed: nothing was replaced. */
    data object Failed : ConfirmResult
}

class RestoreBackupUseCase
    @Inject
    constructor(
        private val verifier: BackupVerifier,
        private val counter: BackupCounter,
        private val snapshotter: DatabaseSnapshotter,
        private val swapper: DatabaseSwapper,
        private val paths: BackupPaths,
        private val settings: BackupSettings,
        private val clock: Clock,
        private val restarter: AppRestarter,
        @DefaultDispatcher private val dispatcher: CoroutineDispatcher,
    ) {
        /** B3 steps 3 to 5, then the counts for the confirmation dialog. Nothing on the device is touched. */
        suspend fun prepare(
            source: BackupSource,
            password: String,
        ): PrepareResult =
            when (val verified = verifier.verify(source, password)) {
                is VerifyResult.Failed -> {
                    PrepareResult.Failed(verified.error)
                }

                is VerifyResult.Verified -> {
                    PrepareResult.Ready(
                        RestoreCandidate(
                            header = verified.header,
                            fileCounts = verified.counts,
                            currentCounts = withContext(dispatcher) { counter.count(paths.databaseFile) },
                            verifiedFile = verified.file,
                        ),
                    )
                }
            }

        /** B5 then B6: save the current data, stage the verified file, leave the notice and restart. */
        suspend fun confirm(
            candidate: RestoreCandidate,
            fileName: String,
        ): ConfirmResult {
            val saved =
                withContext(dispatcher) {
                    val partial = paths.filesFile("pre-restore.db.partial")
                    try {
                        snapshotter.snapshot(paths.databaseFile, partial)
                        Files.move(
                            partial.toPath(),
                            paths.preRestoreFile.toPath(),
                            StandardCopyOption.ATOMIC_MOVE,
                        )
                        settings.preRestoreSnapshotAt = clock.nowMillis()
                        swapper.stage(candidate.verifiedFile)
                        settings.restoreNotice = RestoreNotice.Restored(fileName)
                        true
                    } catch (_: SnapshotFailedException) {
                        false
                    } catch (_: IOException) {
                        false
                    } finally {
                        partial.delete()
                        candidate.verifiedFile.delete()
                    }
                }
            if (!saved) return ConfirmResult.Failed
            restarter.restart()
            return ConfirmResult.Staged
        }

        /** The user said no to the dialog: drop the scratch copy. */
        fun cancel(candidate: RestoreCandidate) {
            candidate.verifiedFile.delete()
        }
    }
