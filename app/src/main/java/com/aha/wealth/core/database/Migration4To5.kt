package com.aha.wealth.core.database

import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import com.aha.wealth.domain.stale.DefaultStaleThresholds

/** F-008: a stale threshold on each asset group, from the defaults; custom groups get 35 days like the rest. */
object Migration4To5 : Migration(4, 5) {
    override suspend fun migrate(connection: SQLiteConnection) {
        // Column copied from 5.json, default included, so Room's schema check passes.
        connection.execSQL(
            "ALTER TABLE `asset_category` ADD COLUMN `stale_after_days` INTEGER NOT NULL DEFAULT 35",
        )
        DefaultCategorySeed.rows.forEach { row ->
            connection.execSQL(
                "UPDATE `asset_category` SET `stale_after_days` = ${DefaultStaleThresholds.of(row.id)} " +
                    "WHERE `id` = '${row.id}'",
            )
        }
    }
}
