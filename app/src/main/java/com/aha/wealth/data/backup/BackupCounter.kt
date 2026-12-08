package com.aha.wealth.data.backup

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.aha.wealth.domain.backup.BackupCounts
import java.io.File
import javax.inject.Inject

/** Counts the rows the backup screens show, in any database file: the live one, a snapshot or a restored copy. */
class BackupCounter
    @Inject
    constructor() {
        fun count(file: File): BackupCounts =
            BundledSQLiteDriver().open(file.absolutePath).use { connection ->
                BackupCounts(
                    assets = connection.count("asset"),
                    platforms = connection.count("platform"),
                    valuations = connection.count("valuation"),
                    transactions = connection.count("asset_transaction"),
                    goals = connection.count("goal"),
                )
            }

        private fun SQLiteConnection.count(table: String): Int =
            prepare("SELECT COUNT(*) FROM $table").use {
                it.step()
                it.getLong(0).toInt()
            }
    }
