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

@RunWith(RobolectricTestRunner::class)
class Migration1To2Test {
    @get:Rule
    val helper =
        MigrationTestHelper(
            instrumentation = InstrumentationRegistry.getInstrumentation(),
            file = ApplicationProvider.getApplicationContext<Context>().getDatabasePath("migration-test.db"),
            driver = BundledSQLiteDriver(),
            databaseClass = AhaDatabase::class,
        )

    @Test
    fun migratingFromVersion1KeepsEveryPlatformAndAddsTheNineDefaultGroups() =
        runTest {
            helper.createDatabase(1).use { connection ->
                connection.execSQL(
                    "INSERT INTO platform VALUES " +
                        "('vcb', 'Vietcombank', 'vietcombank', 'BANK', 'Lương', 'ACTIVE', NULL, 1, 2)," +
                        "('momo', 'Ví MoMo', 'ví momo', 'E_WALLET', NULL, 'ARCHIVED', 5, 3, 5)",
                )
            }

            helper.runMigrationsAndValidate(2, listOf(Migration1To2)).use { connection ->
                assertEquals(
                    listOf(
                        "momo|Ví MoMo|ví momo|E_WALLET|null|ARCHIVED|5|3|5",
                        "vcb|Vietcombank|vietcombank|BANK|Lương|ACTIVE|null|1|2",
                    ),
                    connection.rows("SELECT * FROM platform ORDER BY id"),
                )
                assertEquals(
                    listOf(
                        "cash|TOTAL_VALUE|1",
                        "deposit|TOTAL_VALUE|2",
                        "gold|QUANTITY_PRICE|3",
                        "stock|QUANTITY_PRICE|4",
                        "etf|QUANTITY_PRICE|5",
                        "fund|TOTAL_VALUE|6",
                        "bond|QUANTITY_PRICE|7",
                        "real_estate|TOTAL_VALUE|8",
                        "other|TOTAL_VALUE|9",
                    ),
                    connection.rows("SELECT id, default_method, sort_order FROM asset_category ORDER BY sort_order"),
                )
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
