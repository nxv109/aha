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

/** F-011: version 7 adds the empty `goal` and `goal_allocation` tables; existing rows stay as they were. */
@RunWith(RobolectricTestRunner::class)
class Migration6To7Test {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @get:Rule
    val helper =
        MigrationTestHelper(
            instrumentation = InstrumentationRegistry.getInstrumentation(),
            file = context.getDatabasePath("migration-6-7.db"),
            driver = BundledSQLiteDriver(),
            databaseClass = AhaDatabase::class,
        )

    @Test
    fun migratingFromVersion6AddsEmptyGoalTablesAndKeepsTheAssets() =
        runTest {
            helper.createDatabase(6).use { connection ->
                connection.execSQL(
                    "INSERT INTO platform VALUES ('vcb', 'VCB', 'vcb', 'BANK', NULL, 'ACTIVE', NULL, 1, 2)",
                )
                connection.execSQL(
                    "INSERT INTO asset_category (id, is_default, name, default_method, sort_order, name_key, status, " +
                        "created_at, updated_at, stale_after_days) VALUES ('deposit', 1, NULL, 'TOTAL_VALUE', 1, " +
                        "'deposit', 'ACTIVE', 1, 1, 30)",
                )
                connection.execSQL(
                    "INSERT INTO asset (id, name, name_key, category_id, platform_id, valuation_method, currency, " +
                        "status, created_at, updated_at) VALUES ('a', 'Sổ A', 'sổ a', 'deposit', 'vcb', " +
                        "'TOTAL_VALUE', 'VND', 'TRACKED', 1, 2)",
                )
                connection.execSQL(
                    "INSERT INTO valuation (id, asset_id, valuation_date, value, currency, source, created_at) " +
                        "VALUES ('v', 'a', 20000, '200000000', 'VND', 'MANUAL', 1)",
                )
            }

            helper.runMigrationsAndValidate(7, listOf(Migration6To7)).use { connection ->
                assertEquals(emptyList<String>(), connection.rows("SELECT * FROM goal"))
                assertEquals(emptyList<String>(), connection.rows("SELECT * FROM goal_allocation"))
                assertEquals(listOf("a|Sổ A"), connection.rows("SELECT id, name FROM asset"))
                assertEquals(listOf("v|200000000"), connection.rows("SELECT id, value FROM valuation"))
                connection.execSQL(
                    "INSERT INTO goal VALUES ('g', 'Quỹ', 'quỹ', '200000000', 'VND', '2027-06', NULL, 'ACTIVE', " +
                        "NULL, 1, 1)",
                )
                connection.execSQL("INSERT INTO goal_allocation VALUES ('g', 'a', 60, 1, 1)")
                assertEquals(
                    listOf("g|a|60"),
                    connection.rows("SELECT goal_id, asset_id, percent FROM goal_allocation"),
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
