package com.aha.wealth.core.database

import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

/** F-011: the empty `goal` and `goal_allocation` tables. */
object Migration6To7 : Migration(6, 7) {
    override suspend fun migrate(connection: SQLiteConnection) {
        // Copied from 7.json so Room's schema check passes.
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `goal` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `name_key` TEXT NOT NULL, " +
                "`target_amount` TEXT NOT NULL, `currency` TEXT NOT NULL, `target_month` TEXT, `description` TEXT, " +
                "`status` TEXT NOT NULL, `status_changed_at` INTEGER, `created_at` INTEGER NOT NULL, " +
                "`updated_at` INTEGER NOT NULL, PRIMARY KEY(`id`))",
        )
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_goal_name_key` ON `goal` (`name_key`)")
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `goal_allocation` (`goal_id` TEXT NOT NULL, `asset_id` TEXT NOT NULL, " +
                "`percent` INTEGER NOT NULL, `created_at` INTEGER NOT NULL, `updated_at` INTEGER NOT NULL, " +
                "PRIMARY KEY(`goal_id`, `asset_id`), " +
                "FOREIGN KEY(`goal_id`) REFERENCES `goal`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , " +
                "FOREIGN KEY(`asset_id`) REFERENCES `asset`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
        )
        connection.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_goal_allocation_asset_id` ON `goal_allocation` (`asset_id`)",
        )
    }
}
