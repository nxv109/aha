package com.aha.wealth.domain.backup

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.aha.wealth.data.backup.BackupHarness
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

/** B8 of F-017: go back to the data from just before a restore. */
@RunWith(RobolectricTestRunner::class)
class UndoRestoreUseCaseTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val harness = BackupHarness(context, "undo-case")
    private val preRestore = File(harness.filesDir, "pre-restore.db")

    private fun databaseWith(
        file: File,
        value: String,
    ) {
        androidx.sqlite.driver.bundled
            .BundledSQLiteDriver()
            .open(file.absolutePath)
            .use { connection ->
                connection.prepare("CREATE TABLE IF NOT EXISTS t (v TEXT)").use { it.step() }
                connection.prepare("DELETE FROM t").use { it.step() }
                connection.prepare("INSERT INTO t VALUES ('$value')").use { it.step() }
            }
    }

    @Test
    fun withoutASelfBackupThereIsNothingToUndoAndNothingHappens() =
        runTest {
            databaseWith(harness.liveDb, "now")

            val result = harness.undo()()

            assertEquals(UndoResult.NothingToUndo, result)
            assertFalse(harness.swapper.isPending)
            assertEquals(0, harness.restart.restarts)
            assertEquals(null, harness.settings.restoreNotice)
        }

    @Test
    fun undoingPutsTheSelfBackupBackAndForgetsIt() =
        runTest {
            databaseWith(harness.liveDb, "restored")
            databaseWith(preRestore, "before")
            harness.settings.preRestoreSnapshotAt = 77L

            val result = harness.undo()()

            assertEquals(UndoResult.Undone, result)
            assertEquals(mapOf("t" to listOf("before")), harness.dump())
            assertFalse(preRestore.exists())
            assertEquals(0L, harness.settings.preRestoreSnapshotAt)
            assertEquals(RestoreNotice.Undone, harness.settings.restoreNotice)
            assertEquals(1, harness.restart.restarts)
        }

    @Test
    fun undoingDoesNotMakeAnotherSelfBackup() =
        runTest {
            databaseWith(harness.liveDb, "restored")
            databaseWith(preRestore, "before")

            harness.undo()()

            assertFalse(preRestore.exists())
            assertEquals(0L, harness.settings.preRestoreSnapshotAt)
        }

    @Test
    fun theSwapIsStagedBeforeTheSelfBackupIsRemoved() =
        runTest {
            databaseWith(harness.liveDb, "restored")
            databaseWith(preRestore, "before")
            harness.restart.finishSwap = false

            harness.undo()()

            assertTrue(harness.swapper.isPending)
            assertEquals(mapOf("t" to listOf("restored")), harness.dump())
            harness.swapper.completePending()
            assertEquals(mapOf("t" to listOf("before")), harness.dump())
        }
}
