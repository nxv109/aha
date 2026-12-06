package com.aha.wealth.core.database

import androidx.room3.RoomDatabase
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

object DefaultCategorySeed : RoomDatabase.Callback() {
    private val categories =
        listOf(
            "cash" to "TOTAL_VALUE",
            "deposit" to "TOTAL_VALUE",
            "gold" to "QUANTITY_PRICE",
            "stock" to "QUANTITY_PRICE",
            "etf" to "QUANTITY_PRICE",
            "fund" to "TOTAL_VALUE",
            "bond" to "QUANTITY_PRICE",
            "real_estate" to "TOTAL_VALUE",
            "other" to "TOTAL_VALUE",
        )

    fun insert(connection: SQLiteConnection) {
        val values =
            categories
                .mapIndexed { index, (id, method) -> "('$id', 1, NULL, '$method', ${index + 1})" }
                .joinToString(", ")
        connection.execSQL(
            "INSERT OR IGNORE INTO asset_category (id, is_default, name, default_method, sort_order) VALUES $values",
        )
    }

    override suspend fun onCreate(connection: SQLiteConnection) = insert(connection)
}
