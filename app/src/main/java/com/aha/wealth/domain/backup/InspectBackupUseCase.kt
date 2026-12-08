package com.aha.wealth.domain.backup

import com.aha.wealth.data.backup.BackupFileFormat
import javax.inject.Inject

sealed interface InspectResult {
    /** The file is readable so far; [upgrades] says its schema is older and will be upgraded on restore. */
    data class NeedsPassword(
        val header: BackupHeader,
        val upgrades: Boolean,
    ) : InspectResult

    data class Failed(
        val error: BackupError,
    ) : InspectResult
}

class InspectBackupUseCase
    @Inject
    constructor(
        private val format: BackupFileFormat,
        private val schema: SchemaVersionProvider,
    ) {
        /** B3 steps 1 and 2: everything that can be told before asking for the password. */
        operator fun invoke(source: BackupSource): InspectResult {
            val header =
                source.open().use { format.readHeader(it) } ?: return InspectResult.Failed(BackupError.NotAhaFile)
            if (header.schemaVersion > schema.current()) return InspectResult.Failed(BackupError.NewerApp)
            return InspectResult.NeedsPassword(header, upgrades = header.schemaVersion < schema.current())
        }
    }
