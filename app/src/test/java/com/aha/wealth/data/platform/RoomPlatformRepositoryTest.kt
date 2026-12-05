package com.aha.wealth.data.platform

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import app.cash.turbine.test
import com.aha.wealth.core.common.NameNormalizer
import com.aha.wealth.core.database.AhaDatabase
import com.aha.wealth.domain.platform.Platform
import com.aha.wealth.domain.platform.PlatformStatus
import com.aha.wealth.domain.platform.PlatformType
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RoomPlatformRepositoryTest {
    private val database =
        Room.inMemoryDatabaseBuilder<AhaDatabase>().setDriver(BundledSQLiteDriver()).build()
    private val repository = RoomPlatformRepository(database.platformDao())

    @After
    fun closeDatabase() = database.close()

    private val archivedWithNote =
        Platform(
            id = "id-1",
            name = "Ví MoMo",
            type = PlatformType.E_WALLET,
            note = "Ví phụ",
            status = PlatformStatus.ARCHIVED,
            archivedAt = 1_764_900_000_500L,
            createdAt = 1_764_900_000_000L,
            updatedAt = 1_764_900_000_500L,
        )
    private val activeWithoutNote =
        Platform(
            id = "id-2",
            name = "Vietcombank",
            type = PlatformType.BANK,
            note = null,
            status = PlatformStatus.ACTIVE,
            archivedAt = null,
            createdAt = 1_764_900_001_000L,
            updatedAt = 1_764_900_001_000L,
        )

    @Test
    fun insertedPlatformsReadBackWithEveryField() =
        runTest {
            repository.insert(archivedWithNote)
            repository.insert(activeWithoutNote)

            assertEquals(archivedWithNote, repository.getById("id-1"))
            assertEquals(activeWithoutNote, repository.getById("id-2"))
            assertNull(repository.getById("missing"))
        }

    @Test
    fun findByNameKey_findsTheRowWhateverTheCaseOfTheName() =
        runTest {
            repository.insert(archivedWithNote)

            assertEquals(archivedWithNote, repository.findByNameKey(NameNormalizer.key("VÍ MOMO")))
        }

    @Test
    fun update_changesTheStoredRowAndItsNameKey() =
        runTest {
            repository.insert(activeWithoutNote)
            val renamed = activeWithoutNote.copy(name = "VCB", note = "Lương", updatedAt = 1_764_900_002_000L)

            repository.update(renamed)

            assertEquals(renamed, repository.getById("id-2"))
            assertEquals(renamed, repository.findByNameKey(NameNormalizer.key("vcb")))
            assertNull(repository.findByNameKey(NameNormalizer.key("Vietcombank")))
        }

    @Test
    fun observeById_followsOnePlatformThroughUpdateAndDelete() =
        runTest {
            repository.insert(activeWithoutNote)
            repository.insert(archivedWithNote)

            repository.observeById("id-2").test {
                assertEquals(activeWithoutNote, awaitItem())

                val renamed = activeWithoutNote.copy(name = "VCB")
                repository.update(renamed)
                assertEquals(renamed, awaitItem())

                repository.delete("id-2")
                assertNull(awaitItem())
            }
        }

    @Test
    fun observeAll_emitsAgainOnInsertUpdateAndDelete() =
        runTest {
            repository.observeAll().test {
                assertEquals(emptyList<Platform>(), awaitItem())

                repository.insert(activeWithoutNote)
                assertEquals(listOf(activeWithoutNote), awaitItem())

                val renamed = activeWithoutNote.copy(name = "VCB")
                repository.update(renamed)
                assertEquals(listOf(renamed), awaitItem())

                repository.delete("id-2")
                assertEquals(emptyList<Platform>(), awaitItem())
            }
        }
}
