package com.aha.wealth.data.backup

import android.content.Context
import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import com.aha.wealth.core.database.AhaDatabase
import com.aha.wealth.core.database.withAhaSetup
import com.aha.wealth.data.platform.PlatformEntity
import com.aha.wealth.domain.platform.PlatformStatus
import com.aha.wealth.domain.platform.PlatformType
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@RunWith(RobolectricTestRunner::class)
class DatabaseSnapshotterTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val dbFile = context.getDatabasePath("snapshot-source.db")
    private val target = File(context.cacheDir, "snapshot-target.db")
    private val snapshotter = DatabaseSnapshotter()
    private lateinit var database: AhaDatabase

    @Before
    fun openDatabase() {
        database =
            Room
                .databaseBuilder<AhaDatabase>(context, dbFile.absolutePath)
                .setDriver(BundledSQLiteDriver())
                .withAhaSetup()
                .build()
    }

    @After
    fun cleanUp() {
        database.close()
        target.delete()
    }

    private suspend fun insertPlatforms(count: Int) {
        repeat(count) {
            database.platformDao().insert(
                PlatformEntity(
                    "p$it",
                    "Sàn $it",
                    "san $it",
                    PlatformType.BANK,
                    null,
                    PlatformStatus.ACTIVE,
                    null,
                    1,
                    1,
                ),
            )
        }
    }

    private fun count(
        file: File,
        table: String,
    ): Long =
        BundledSQLiteDriver().open(file.absolutePath).use { connection ->
            connection.prepare("SELECT COUNT(*) FROM $table").use { statement ->
                statement.step()
                statement.getLong(0)
            }
        }

    @Test
    fun snapshotOfAnOpenDatabaseKeepsEveryRowThatIsStillInTheWal() =
        runTest {
            insertPlatforms(25)
            val wal = File(dbFile.path + "-wal")
            assertTrue("rows must still sit in the WAL for this test to mean anything", wal.length() > 0)

            snapshotter.snapshot(dbFile, target)

            assertEquals(25L, count(target, "platform"))
            assertEquals(9L, count(target, "asset_category"))
            assertTrue(snapshotter.isIntact(target))
        }

    @Test
    fun snapshotIsASingleFileWithoutWalOrShmNextToIt() =
        runTest {
            insertPlatforms(3)

            snapshotter.snapshot(dbFile, target)

            assertFalse(File(target.path + "-wal").exists())
            assertFalse(File(target.path + "-shm").exists())
        }

    @Test
    fun snapshotReplacesAnExistingTargetFile() =
        runTest {
            insertPlatforms(2)
            target.writeText("old content")

            snapshotter.snapshot(dbFile, target)

            assertEquals(2L, count(target, "platform"))
        }

    @Test
    fun failingSnapshotThrowsATypedErrorAndLeavesNoTargetFile() =
        runTest {
            insertPlatforms(1)
            val unwritable = File(context.cacheDir, "missing-dir/snapshot.db")

            try {
                snapshotter.snapshot(dbFile, unwritable)
                fail("expected SnapshotFailedException")
            } catch (expected: SnapshotFailedException) {
                assertFalse(unwritable.exists())
            }
        }

    @Test
    fun snapshotOfAFileThatIsNotADatabaseThrowsATypedError() {
        val notDatabase = File(context.cacheDir, "not-a-db.db").apply { writeText("this is not sqlite at all, no") }

        try {
            snapshotter.snapshot(notDatabase, target)
            fail("expected SnapshotFailedException")
        } catch (expected: SnapshotFailedException) {
            assertFalse(target.exists())
        } finally {
            notDatabase.delete()
        }
    }

    @Test
    fun isIntactIsFalseForAFileThatIsNotADatabase() {
        val garbage = File(context.cacheDir, "garbage.db").apply { writeBytes(ByteArray(4096) { 7 }) }

        assertFalse(snapshotter.isIntact(garbage))

        garbage.delete()
    }

    @Test
    fun isIntactIsFalseWhenAForeignKeyPointsAtNothing() {
        val broken = File(context.cacheDir, "broken-fk.db")
        BundledSQLiteDriver().open(broken.absolutePath).use { connection ->
            connection.prepare("CREATE TABLE parent (id TEXT PRIMARY KEY)").use { it.step() }
            connection.prepare("CREATE TABLE child (p TEXT REFERENCES parent(id))").use { it.step() }
            connection.prepare("INSERT INTO child VALUES ('missing')").use { it.step() }
        }

        assertFalse(snapshotter.isIntact(broken))

        broken.delete()
    }
}
