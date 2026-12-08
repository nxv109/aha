package com.aha.wealth.domain.backup

import com.aha.wealth.core.common.DefaultDispatcher
import com.aha.wealth.data.backup.BackupPaths
import com.aha.wealth.data.backup.DatabaseSwapper
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.IOException
import javax.inject.Inject

sealed interface UndoResult {
    data object NothingToUndo : UndoResult

    data object Undone : UndoResult

    data object Failed : UndoResult
}

/**
 * B8: puts the data from just before the last restore back. The self-backup is staged as a copy first, so it can be
 * removed at once: the staged copy and its flag are what the next start swaps in. No new self-backup is made.
 */
class UndoRestoreUseCase
    @Inject
    constructor(
        private val swapper: DatabaseSwapper,
        private val paths: BackupPaths,
        private val settings: BackupSettings,
        private val restarter: AppRestarter,
        @DefaultDispatcher private val dispatcher: CoroutineDispatcher,
    ) {
        suspend operator fun invoke(): UndoResult {
            val preRestore = paths.preRestoreFile
            val staged =
                withContext(dispatcher) {
                    if (!preRestore.exists()) return@withContext null
                    try {
                        swapper.stage(preRestore)
                        preRestore.delete()
                        settings.preRestoreSnapshotAt = 0
                        settings.restoreNotice = RestoreNotice.Undone
                        true
                    } catch (_: IOException) {
                        false
                    }
                }
            return when (staged) {
                null -> {
                    UndoResult.NothingToUndo
                }

                false -> {
                    UndoResult.Failed
                }

                true -> {
                    restarter.restart()
                    UndoResult.Undone
                }
            }
        }
    }
