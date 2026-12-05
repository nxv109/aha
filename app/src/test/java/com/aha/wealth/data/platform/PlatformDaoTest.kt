package com.aha.wealth.data.platform

import androidx.room3.Room
import androidx.sqlite.SQLiteException
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.aha.wealth.core.database.AhaDatabase
import com.aha.wealth.domain.platform.PlatformStatus
import com.aha.wealth.domain.platform.PlatformType
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test

class PlatformDaoTest {
    private val database =
        Room.inMemoryDatabaseBuilder<AhaDatabase>().setDriver(BundledSQLiteDriver()).build()
    private val dao = database.platformDao()

    @After
    fun closeDatabase() = database.close()

    private fun entity(
        id: String,
        name: String,
        nameKey: String,
    ) = PlatformEntity(
        id = id,
        name = name,
        nameKey = nameKey,
        type = PlatformType.BANK,
        note = null,
        status = PlatformStatus.ACTIVE,
        archivedAt = null,
        createdAt = 1L,
        updatedAt = 1L,
    )

    @Test
    fun insertingASecondRowWithTheSameNameKey_isRejectedByTheUniqueIndex() =
        runTest {
            dao.insert(entity("id-1", "Vietcombank", "vietcombank"))

            try {
                dao.insert(entity("id-2", "VIETCOMBANK", "vietcombank"))
                fail("Expected the unique index on name_key to reject the second row")
            } catch (_: SQLiteException) {
            }
            assertEquals(listOf("id-1"), listOfNotNull(dao.getById("id-1")?.id, dao.getById("id-2")?.id))
        }

    @Test
    fun findByNameKey_matchesTheStoredKeyOnly() =
        runTest {
            dao.insert(entity("id-1", "Ví MoMo", "ví momo"))

            assertEquals("id-1", dao.findByNameKey("ví momo")?.id)
            assertEquals(null, dao.findByNameKey("vi momo"))
        }
}
