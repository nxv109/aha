package com.aha.wealth.domain.backup

import com.aha.wealth.core.common.Clock
import java.io.IOException
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import javax.inject.Inject

sealed interface AutoBackupOutcome {
    data object Saved : AutoBackupOutcome

    data class Failed(
        val error: AutoBackupError,
    ) : AutoBackupOutcome
}

/**
 * B11 of F-017: one automatic backup. It opens the sealed password, writes an `aha-auto-…` file into the chosen
 * folder the way an export does, prunes the old ones, and records the result. It does not need the app unlocked.
 */
class RunAutoBackupUseCase
    @Inject
    constructor(
        private val settings: AutoBackupSettings,
        private val vault: PasswordVault,
        private val folder: BackupFolder,
        private val export: ExportBackupUseCase,
        private val clock: Clock,
        private val zone: ZoneId,
    ) {
        suspend operator fun invoke(): AutoBackupOutcome {
            val error = run()
            if (error == null) {
                settings.lastAt = clock.nowMillis()
                settings.lastError = null
                return AutoBackupOutcome.Saved
            }
            settings.lastError = error
            return AutoBackupOutcome.Failed(error)
        }

        private suspend fun run(): AutoBackupError? {
            val tree = settings.treeUri
            if (tree == null || !folder.hasAccess(tree)) return AutoBackupError.NO_FOLDER_ACCESS
            val password =
                settings.sealedPassword?.let(vault::open)?.takeIf(PasswordRules::isValid)
                    ?: return AutoBackupError.KEY_INVALID
            val file =
                try {
                    folder.create(tree, fileName())
                } catch (_: IOException) {
                    return AutoBackupError.WRITE_FAILED
                }
            if (export(file, password) != ExportResult.Saved) {
                folder.delete(file)
                return AutoBackupError.WRITE_FAILED
            }
            prune(tree)
            return null
        }

        /** Pruning is a courtesy: a folder that cannot be listed now is pruned on the next run. */
        private fun prune(tree: String) {
            val files =
                try {
                    folder.list(tree)
                } catch (_: IOException) {
                    return
                }
            val doomed = BackupRetention.toDelete(files.map { it.name }).toSet()
            files.filter { it.name in doomed }.forEach { folder.delete(it.destination) }
        }

        private fun fileName(): String =
            "aha-auto-${NAME_TIME.format(Instant.ofEpochMilli(clock.nowMillis()).atZone(zone))}.aha"

        private companion object {
            val NAME_TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd-HHmm")
        }
    }
