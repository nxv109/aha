package com.aha.wealth.core.database

import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

/** F-013: `asset_category.counts_as_investment` (cash is not invested) and the empty `asset_transaction` table. */
object Migration7To8 : Migration(7, 8) {
    override suspend fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "ALTER TABLE `asset_category` ADD COLUMN `counts_as_investment` INTEGER NOT NULL DEFAULT 1",
        )
        connection.execSQL("UPDATE `asset_category` SET `counts_as_investment` = 0 WHERE `id` = 'cash'")
        // Copied from 8.json so Room's schema check passes.
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `asset_transaction` (`id` TEXT NOT NULL, `asset_id` TEXT NOT NULL, " +
                "`counter_asset_id` TEXT, `type` TEXT NOT NULL, `transaction_date` INTEGER NOT NULL, " +
                "`quantity` TEXT, `unit_price` TEXT, `fee` TEXT, `amount` TEXT NOT NULL, " +
                "`external_money` INTEGER NOT NULL, `cost_delta` TEXT, `currency` TEXT NOT NULL, `note` TEXT, " +
                "`status` TEXT NOT NULL, `canceled_at` INTEGER, `created_at` INTEGER NOT NULL, " +
                "`updated_at` INTEGER NOT NULL, PRIMARY KEY(`id`), " +
                "FOREIGN KEY(`asset_id`) REFERENCES `asset`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT , " +
                "FOREIGN KEY(`counter_asset_id`) REFERENCES `asset`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT )",
        )
        connection.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_asset_transaction_asset_id_transaction_date` " +
                "ON `asset_transaction` (`asset_id`, `transaction_date`)",
        )
        connection.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_asset_transaction_counter_asset_id` " +
                "ON `asset_transaction` (`counter_asset_id`)",
        )
        connection.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_asset_transaction_transaction_date` " +
                "ON `asset_transaction` (`transaction_date`)",
        )
    }
}
