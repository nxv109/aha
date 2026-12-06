package com.aha.wealth.core.database

import android.content.Context
import androidx.room3.testing.MigrationTestHelper
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.aha.wealth.core.common.NameNormalizer
import com.aha.wealth.presentation.asset.categoryLabelRes
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** F-004: version 4 gives each group a name key, a status and timestamps; existing rows stay as they were. */
@RunWith(RobolectricTestRunner::class)
class Migration3To4Test {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @get:Rule
    val helper =
        MigrationTestHelper(
            instrumentation = InstrumentationRegistry.getInstrumentation(),
            file = context.getDatabasePath("migration-3-4.db"),
            driver = BundledSQLiteDriver(),
            databaseClass = AhaDatabase::class,
        )

    @Test
    fun migratingFromVersion3KeepsEveryRowAndMarksTheNineDefaultGroupsActive() =
        runTest {
            helper.createDatabase(3).use { connection ->
                // The helper builds the tables without the seed; a real version 3 database has the nine groups.
                DefaultCategorySeed.insertVersion2(connection)
                connection.execSQL(
                    "INSERT INTO platform VALUES ('tcbs', 'TCBS', 'tcbs', 'SECURITIES', NULL, 'ACTIVE', NULL, 1, 2)",
                )
                connection.execSQL(
                    "INSERT INTO asset VALUES ('fpt', 'FPT', 'fpt', 'stock', 'tcbs', 'QUANTITY_PRICE', 'SHARE', " +
                        "'VND', '80000000', NULL, 'TRACKED', NULL, 3, 4)",
                )
                connection.execSQL("INSERT INTO quick_update VALUES ('q1', 20005, 7, 1, 0)")
                connection.execSQL(
                    "INSERT INTO valuation VALUES " +
                        "('v1', 'fpt', 20000, '1000', '85000', '85000000', 'VND', 'MANUAL', 5, NULL)," +
                        "('v2', 'fpt', 20005, '1000', '90000', '90000000', 'VND', 'MANUAL', 6, 'q1')",
                )
            }
            val before = System.currentTimeMillis()

            helper.runMigrationsAndValidate(4, listOf(Migration3To4)).use { connection ->
                val after = System.currentTimeMillis()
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
                        "v2|fpt|20005|1000|90000|90000000|VND|MANUAL|6|q1",
                    ),
                    connection.rows("SELECT * FROM valuation ORDER BY id"),
                )
                assertEquals(listOf("q1|20005|7|1|0"), connection.rows("SELECT * FROM quick_update"))
                assertEquals(
                    listOf(
                        "cash|1|null|TOTAL_VALUE|1|ACTIVE|null",
                        "deposit|1|null|TOTAL_VALUE|2|ACTIVE|null",
                        "gold|1|null|QUANTITY_PRICE|3|ACTIVE|null",
                        "stock|1|null|QUANTITY_PRICE|4|ACTIVE|null",
                        "etf|1|null|QUANTITY_PRICE|5|ACTIVE|null",
                        "fund|1|null|TOTAL_VALUE|6|ACTIVE|null",
                        "bond|1|null|QUANTITY_PRICE|7|ACTIVE|null",
                        "real_estate|1|null|TOTAL_VALUE|8|ACTIVE|null",
                        "other|1|null|TOTAL_VALUE|9|ACTIVE|null",
                    ),
                    connection.rows(
                        "SELECT id, is_default, name, default_method, sort_order, status, archived_at " +
                            "FROM asset_category ORDER BY sort_order",
                    ),
                )
                assertKeysMatchTheVietnameseNames(connection)
                val stamps = connection.rows("SELECT created_at, updated_at FROM asset_category")
                stamps.forEach { row ->
                    val (created, updated) = row.split("|").map(String::toLong)
                    assertEquals(created, updated)
                    assertTrue(row, created in before..after)
                }
            }
        }

    @Test
    fun aVersion2DatabaseOpensAfterBothMigrations() =
        runTest {
            helper.createDatabase(2).use { connection ->
                DefaultCategorySeed.insertVersion2(connection)
                connection.execSQL(
                    "INSERT INTO platform VALUES ('vcb', 'VCB', 'vcb', 'BANK', NULL, 'ACTIVE', NULL, 1, 2)",
                )
                connection.execSQL(
                    "INSERT INTO asset VALUES ('a1', 'Sổ', 'sổ', 'deposit', 'vcb', 'TOTAL_VALUE', NULL, " +
                        "'VND', NULL, NULL, 'TRACKED', NULL, 3, 4)",
                )
            }

            helper.runMigrationsAndValidate(4, listOf(Migration2To3, Migration3To4)).use { connection ->
                assertEquals(listOf("a1|deposit"), connection.rows("SELECT id, category_id FROM asset"))
                assertKeysMatchTheVietnameseNames(connection)
            }
        }

    /** The keys are written in SQL, so a changed label in strings.xml must turn this red. */
    private fun assertKeysMatchTheVietnameseNames(connection: SQLiteConnection) {
        val rows = connection.rows("SELECT id, name_key FROM asset_category ORDER BY sort_order")
        assertEquals(9, rows.size)
        rows.forEach { row ->
            val (id, key) = row.split("|")
            assertEquals(id, NameNormalizer.key(context.getString(categoryLabelRes(id))), key)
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
