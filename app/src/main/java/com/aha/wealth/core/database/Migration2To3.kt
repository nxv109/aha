package com.aha.wealth.core.database

import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

/** F-005: the quick-update table, and a nullable link from each valuation to the quick update that wrote it. */
object Migration2To3 : Migration(2, 3) {
    override suspend fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `quick_update` (`id` TEXT NOT NULL, `valuation_date` INTEGER NOT NULL, " +
                "`saved_at` INTEGER NOT NULL, `edited_count` INTEGER NOT NULL, `unchanged_count` INTEGER NOT NULL, " +
                "PRIMARY KEY(`id`))",
        )
        // A column with a NULL default may carry a foreign key, so existing valuations need no rewrite.
        connection.execSQL(
            "ALTER TABLE `valuation` ADD COLUMN `quick_update_id` TEXT " +
                "REFERENCES `quick_update`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL",
        )
        connection.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_valuation_quick_update_id` ON `valuation` (`quick_update_id`)",
        )
    }
}
