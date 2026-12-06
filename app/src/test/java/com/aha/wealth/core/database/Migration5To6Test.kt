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

/** F-009: version 6 adds the empty `app_setting` table of F-019; existing rows stay as they were. */
@RunWith(RobolectricTestRunner::class)
class Migration5To6Test {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @get:Rule
    val helper =
        MigrationTestHelper(
            instrumentation = InstrumentationRegistry.getInstrumentation(),
            file = context.getDatabasePath("migration-5-6.db"),
            driver = BundledSQLiteDriver(),
            databaseClass = AhaDatabase::class,
        )

    @Test
    fun migratingFromVersion5AddsAnEmptySettingsTableAndKeepsTheData() =
        runTest {
            helper.createDatabase(5).use { connection ->
                connection.execSQL(
                    "INSERT INTO platform VALUES ('home', 'Nhà', 'nhà', 'OTHER', NULL, 'ACTIVE', NULL, 1, 2)",
                )
            }

            helper.runMigrationsAndValidate(6, listOf(Migration5To6)).use { connection ->
                assertEquals(emptyList<String>(), connection.rows("SELECT * FROM app_setting"))
                assertEquals(
                    listOf("home|Nhà|nhà|OTHER|null|ACTIVE|null|1|2"),
                    connection.rows("SELECT * FROM platform"),
                )
                connection.execSQL("INSERT INTO app_setting VALUES ('hide_amounts', 'true')")
                assertEquals(listOf("hide_amounts|true"), connection.rows("SELECT * FROM app_setting"))
            }
        }

    @Test
    fun aVersion4DatabaseOpensAfterBothMigrations() =
        runTest {
            helper.createDatabase(4).use { connection -> DefaultCategorySeed.insertVersion2(connection) }

            helper.runMigrationsAndValidate(6, listOf(Migration4To5, Migration5To6)).use { connection ->
                assertEquals(9, connection.rows("SELECT id FROM asset_category").size)
                assertEquals(emptyList<String>(), connection.rows("SELECT * FROM app_setting"))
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
