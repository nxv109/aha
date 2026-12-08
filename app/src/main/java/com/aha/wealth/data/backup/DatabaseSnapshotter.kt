package com.aha.wealth.data.backup

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import java.io.File
import javax.inject.Inject

/** A snapshot could not be taken. The message carries no path, name or amount (B13). */
class SnapshotFailedException(
    cause: Throwable,
) : Exception("Database snapshot failed", cause)

/**
 * B1: copies the live database into one consistent file with `VACUUM INTO` over a second connection.
 * The result is a single file at the current schema version, with no WAL or SHM beside it.
 */
class DatabaseSnapshotter
    @Inject
    constructor() {
        /** Writes a snapshot of [source] to [target], replacing [target]. Leaves no [target] behind on failure. */
        fun snapshot(
            source: File,
            target: File,
        ) {
            try {
                target.delete()
                withConnection(source) { connection ->
                    connection.prepare("VACUUM INTO '${target.absolutePath.replace("'", "''")}'").use { it.step() }
                }
            } catch (error: Exception) {
                target.delete()
                throw SnapshotFailedException(error)
            }
        }

        /** True when `PRAGMA integrity_check` says `ok` and `PRAGMA foreign_key_check` finds no orphan row. */
        fun isIntact(file: File): Boolean =
            try {
                withConnection(file) { connection ->
                    firstText(connection, "PRAGMA integrity_check") == "ok" &&
                        !connection.prepare("PRAGMA foreign_key_check").use { it.step() }
                }
            } catch (_: Exception) {
                false
            }

        private fun firstText(
            connection: SQLiteConnection,
            sql: String,
        ): String? = connection.prepare(sql).use { if (it.step()) it.getText(0) else null }

        private fun <T> withConnection(
            file: File,
            block: (SQLiteConnection) -> T,
        ): T = BundledSQLiteDriver().open(file.absolutePath).use(block)
    }
