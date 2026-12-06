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

/** F-008: version 5 gives each group a stale threshold; existing rows stay as they were. */
@RunWith(RobolectricTestRunner::class)
class Migration4To5Test {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @get:Rule
    val helper =
        MigrationTestHelper(
            instrumentation = InstrumentationRegistry.getInstrumentation(),
            file = context.getDatabasePath("migration-4-5.db"),
            driver = BundledSQLiteDriver(),
            databaseClass = AhaDatabase::class,
        )

    private val groupColumns =
        "id, is_default, name, default_method, sort_order, name_key, status, archived_at, created_at, updated_at"

    /** A version 4 database as F-004 left it: the nine default groups and one archived custom group. */
    private fun SQLiteConnection.insertVersion4Groups() {
        val defaults =
            DefaultCategorySeed.rows.mapIndexed { index, row ->
                "('${row.id}', 1, NULL, '${row.method}', ${index + 1}, '${row.nameKey}', 'ACTIVE', NULL, 1, 2)"
            }
        val custom = "('c1', 0, 'Xe', 'TOTAL_VALUE', 10, 'xe', 'ARCHIVED', 9, 3, 4)"
        execSQL("INSERT INTO asset_category ($groupColumns) VALUES ${(defaults + custom).joinToString(", ")}")
    }

    @Test
    fun migratingFromVersion4GivesRealEstateAndBondsAYearAndEveryOtherGroup35Days() =
        runTest {
            helper.createDatabase(4).use { connection ->
                connection.insertVersion4Groups()
                connection.execSQL(
                    "INSERT INTO platform VALUES ('home', 'Nhà', 'nhà', 'OTHER', NULL, 'ACTIVE', NULL, 1, 2)",
                )
                connection.execSQL(
                    "INSERT INTO asset VALUES ('car', 'Xe máy', 'xe máy', 'c1', 'home', 'TOTAL_VALUE', NULL, " +
                        "'VND', NULL, NULL, 'TRACKED', NULL, 3, 4)",
                )
            }

            helper.runMigrationsAndValidate(5, listOf(Migration4To5)).use { connection ->
                assertEquals(
                    listOf(
                        "cash|35",
                        "deposit|35",
                        "gold|35",
                        "stock|35",
                        "etf|35",
                        "fund|35",
                        "bond|365",
                        "real_estate|365",
                        "other|35",
                        "c1|35",
                    ),
                    connection.rows("SELECT id, stale_after_days FROM asset_category ORDER BY sort_order"),
                )
                assertEquals(
                    "c1|0|Xe|TOTAL_VALUE|10|xe|ARCHIVED|9|3|4",
                    connection.rows("SELECT $groupColumns FROM asset_category WHERE id = 'c1'").single(),
                )
                assertEquals(
                    listOf("car|Xe máy|xe máy|c1|home|TOTAL_VALUE|null|VND|null|null|TRACKED|null|3|4"),
                    connection.rows("SELECT * FROM asset"),
                )
            }
        }

    @Test
    fun aVersion3DatabaseOpensAfterBothMigrations() =
        runTest {
            helper.createDatabase(3).use { connection -> DefaultCategorySeed.insertVersion2(connection) }

            helper.runMigrationsAndValidate(5, listOf(Migration3To4, Migration4To5)).use { connection ->
                assertEquals(
                    listOf("bond|365", "real_estate|365"),
                    connection.rows("SELECT id, stale_after_days FROM asset_category WHERE stale_after_days = 365"),
                )
                assertEquals(9, connection.rows("SELECT id FROM asset_category").size)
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
