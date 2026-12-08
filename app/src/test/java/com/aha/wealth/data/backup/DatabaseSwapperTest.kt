package com.aha.wealth.data.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException

class DatabaseSwapperTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val dir by lazy { folder.newFolder("databases") }
    private val db by lazy { File(dir, "aha.db").apply { writeText("old") } }
    private val swapper by lazy { DatabaseSwapper(db) }
    private val restoreFile get() = File(dir, "aha.db.restore")
    private val flag get() = File(dir, "aha.db.restore_pending")
    private val wal get() = File(dir, "aha.db-wal")
    private val shm get() = File(dir, "aha.db-shm")

    private fun source(content: String = "new") = folder.newFile().apply { writeText(content) }

    @Test
    fun stagingWritesTheRestoreFileAndRaisesTheFlagWithoutTouchingTheDatabase() {
        swapper.stage(source())

        assertEquals("new", restoreFile.readText())
        assertTrue(flag.exists())
        assertTrue(swapper.isPending)
        assertEquals("old", db.readText())
    }

    @Test
    fun stagingKeepsTheSourceFile() {
        val source = source()

        swapper.stage(source)

        assertTrue(source.exists())
    }

    @Test
    fun completingSwapsInTheNewDatabaseAndDropsWalShmRestoreAndFlag() {
        wal.writeText("stale wal")
        shm.writeText("stale shm")
        swapper.stage(source())

        swapper.completePending()

        assertEquals("new", db.readText())
        assertFalse(wal.exists())
        assertFalse(shm.exists())
        assertFalse(restoreFile.exists())
        assertFalse(flag.exists())
        assertFalse(swapper.isPending)
    }

    @Test
    fun completingWithoutAFlagChangesNothing() {
        wal.writeText("live wal")

        swapper.completePending()

        assertEquals("old", db.readText())
        assertEquals("live wal", wal.readText())
    }

    @Test
    fun completingTwiceIsHarmless() {
        swapper.stage(source())

        swapper.completePending()
        swapper.completePending()

        assertEquals("new", db.readText())
    }

    @Test
    fun stoppedBeforeTheFlagTheOldDatabaseStaysAndTheLeftoverFileIsHarmless() {
        restoreFile.writeText("half-staged")
        wal.writeText("live wal")

        swapper.completePending()

        assertEquals("old", db.readText())
        assertEquals("live wal", wal.readText())
    }

    @Test
    fun stoppedAfterTheFlagTheNextStartFinishesTheSwap() {
        restoreFile.writeText("new")
        flag.writeText("")
        wal.writeText("stale wal")

        swapper.completePending()

        assertEquals("new", db.readText())
        assertFalse(wal.exists())
    }

    @Test
    fun stoppedAfterTheWalWasRemovedTheNextStartStillFinishesTheSwap() {
        restoreFile.writeText("new")
        flag.writeText("")
        shm.writeText("stale shm")

        swapper.completePending()

        assertEquals("new", db.readText())
        assertFalse(shm.exists())
    }

    @Test
    fun stoppedAfterTheRenameTheNextStartOnlyClearsTheFlag() {
        db.writeText("new")
        flag.writeText("")

        swapper.completePending()

        assertEquals("new", db.readText())
        assertFalse(flag.exists())
    }

    @Test
    fun aFlagWithoutARestoreFileIsClearedAndTheDatabaseIsLeftAlone() {
        flag.writeText("")
        wal.writeText("live wal")

        swapper.completePending()

        assertEquals("old", db.readText())
        assertEquals("live wal", wal.readText())
        assertFalse(flag.exists())
    }

    @Test
    fun stagingFromAMissingSourceFailsWithoutRestoreFileOrFlag() {
        try {
            swapper.stage(File(folder.root, "missing"))
            fail("expected IOException")
        } catch (expected: IOException) {
            assertFalse(restoreFile.exists())
            assertFalse(flag.exists())
        }
    }

    @Test
    fun stagingAgainReplacesAnEarlierStagedFile() {
        swapper.stage(source("first"))
        swapper.stage(source("second"))

        swapper.completePending()

        assertEquals("second", db.readText())
    }

    @Test
    fun aFirstRestoreOnAMachineWithoutADatabaseFileStillWorks() {
        val fresh = File(folder.newFolder("fresh"), "aha.db")
        val freshSwapper = DatabaseSwapper(fresh)

        freshSwapper.stage(source())
        freshSwapper.completePending()

        assertEquals("new", fresh.readText())
    }
}
