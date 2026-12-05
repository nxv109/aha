package com.aha.wealth.core.database

import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import org.junit.Assert.assertEquals
import org.junit.Test

class SqliteDriverSmokeTest {
    @Test
    fun bundledDriver_opensInMemoryDatabaseAndRunsQuery() {
        val result =
            BundledSQLiteDriver().open(":memory:").use { connection ->
                connection.prepare("SELECT 1").use { statement ->
                    statement.step()
                    statement.getLong(0)
                }
            }

        assertEquals(1L, result)
    }
}
