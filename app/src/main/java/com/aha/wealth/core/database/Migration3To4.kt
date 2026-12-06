package com.aha.wealth.core.database

import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

/** F-004: a name key, a status and timestamps on each asset group; the nine default groups get their keys. */
object Migration3To4 : Migration(3, 4) {
    override suspend fun migrate(connection: SQLiteConnection) {
        // Columns copied from 4.json, defaults included, so Room's schema check passes.
        listOf(
            "`name_key` TEXT NOT NULL DEFAULT ''",
            "`status` TEXT NOT NULL DEFAULT 'ACTIVE'",
            "`archived_at` INTEGER",
            "`created_at` INTEGER NOT NULL DEFAULT 0",
            "`updated_at` INTEGER NOT NULL DEFAULT 0",
        ).forEach { connection.execSQL("ALTER TABLE `asset_category` ADD COLUMN $it") }
        val now = System.currentTimeMillis()
        DefaultCategorySeed.rows.forEach { row ->
            connection.execSQL(
                "UPDATE `asset_category` SET `name_key` = '${row.nameKey}', `created_at` = $now, " +
                    "`updated_at` = $now WHERE `id` = '${row.id}'",
            )
        }
        connection.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_asset_category_name_key` ON `asset_category` (`name_key`)",
        )
    }
}
