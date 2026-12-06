package com.aha.wealth.core.database

import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

object Migration1To2 : Migration(1, 2) {
    override suspend fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `asset_category` (`id` TEXT NOT NULL, `is_default` INTEGER NOT NULL, " +
                "`name` TEXT, `default_method` TEXT NOT NULL, `sort_order` INTEGER NOT NULL, PRIMARY KEY(`id`))",
        )
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `asset` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `name_key` TEXT NOT NULL, " +
                "`category_id` TEXT NOT NULL, `platform_id` TEXT NOT NULL, `valuation_method` TEXT NOT NULL, " +
                "`unit` TEXT, `currency` TEXT NOT NULL, `cost_basis` TEXT, `note` TEXT, `status` TEXT NOT NULL, " +
                "`stopped_at` INTEGER, `created_at` INTEGER NOT NULL, `updated_at` INTEGER NOT NULL, " +
                "PRIMARY KEY(`id`), FOREIGN KEY(`category_id`) REFERENCES `asset_category`(`id`) " +
                "ON UPDATE NO ACTION ON DELETE RESTRICT , " +
                "FOREIGN KEY(`platform_id`) REFERENCES `platform`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT )",
        )
        connection.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_asset_platform_id_name_key` ON `asset` (`platform_id`, `name_key`)",
        )
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_asset_category_id` ON `asset` (`category_id`)")
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `valuation` (`id` TEXT NOT NULL, `asset_id` TEXT NOT NULL, " +
                "`valuation_date` INTEGER NOT NULL, `quantity` TEXT, `unit_price` TEXT, `value` TEXT NOT NULL, " +
                "`currency` TEXT NOT NULL, `source` TEXT NOT NULL, `created_at` INTEGER NOT NULL, PRIMARY KEY(`id`), " +
                "FOREIGN KEY(`asset_id`) REFERENCES `asset`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
        )
        connection.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_valuation_asset_id_valuation_date` " +
                "ON `valuation` (`asset_id`, `valuation_date`)",
        )
        DefaultCategorySeed.insertVersion2(connection)
    }
}
