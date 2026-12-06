package com.aha.wealth.core.database

import android.content.Context
import androidx.room3.testing.MigrationTestHelper
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** F-005: version 3 adds the quick-update table and links valuations to it; existing rows stay as they were. */
@RunWith(RobolectricTestRunner::class)
class Migration2To3Test {
    @get:Rule
    val helper =
        MigrationTestHelper(
            instrumentation = InstrumentationRegistry.getInstrumentation(),
            file = ApplicationProvider.getApplicationContext<Context>().getDatabasePath("migration-2-3.db"),
            driver = BundledSQLiteDriver(),
            databaseClass = AhaDatabase::class,
        )

    @Test
    fun migratingFromVersion2KeepsPlatformsAssetsAndValuationsWithNoQuickUpdate() =
        runTest {
            helper.createDatabase(2).use { connection ->
                connection.execSQL(
                    "INSERT INTO platform VALUES ('tcbs', 'TCBS', 'tcbs', 'SECURITIES', NULL, 'ACTIVE', NULL, 1, 2)",
                )
                connection.execSQL(
                    "INSERT INTO asset VALUES ('fpt', 'FPT', 'fpt', 'stock', 'tcbs', 'QUANTITY_PRICE', 'SHARE', " +
                        "'VND', '80000000', NULL, 'TRACKED', NULL, 3, 4)",
                )
                connection.execSQL(
                    "INSERT INTO valuation VALUES " +
                        "('v1', 'fpt', 20000, '1000', '85000', '85000000', 'VND', 'MANUAL', 5)," +
                        "('v2', 'fpt', 20005, '1000', '90000', '90000000', 'VND', 'MANUAL', 6)",
                )
            }

            helper.runMigrationsAndValidate(3, listOf(Migration2To3)).use { connection ->
                assertEquals(
                    listOf("tcbs|TCBS|tcbs|SECURITIES|null|ACTIVE|null|1|2"),
                    connection.rows("SELECT * FROM platform"),
                )
                assertEquals(
                    listOf("fpt|FPT|fpt|stock|tcbs|QUANTITY_PRICE|SHARE|VND|80000000|null|TRACKED|null|3|4"),
                    connection.rows("SELECT * FROM asset"),
                )
                assertEquals(
                    listOf(
                        "v1|fpt|20000|1000|85000|85000000|VND|MANUAL|5|null",
                        "v2|fpt|20005|1000|90000|90000000|VND|MANUAL|6|null",
                    ),
                    connection.rows(
                        "SELECT id, asset_id, valuation_date, quantity, unit_price, value, currency, source, " +
                            "created_at, quick_update_id FROM valuation ORDER BY id",
                    ),
                )
                assertEquals(listOf("0"), connection.rows("SELECT COUNT(*) FROM quick_update"))
            }
        }

    private fun SQLiteConnection.rows(sql: String): List<String> =
        prepare(sql).use { statement ->
            buildList {
                while (statement.step()) {
                    add(
                        (0 until statement.getColumnCount()).joinToString("|") {
                            if (statement.isNull(it)) "null" else statement.getText(it)
                        },
                    )
                }
            }
        }
}
