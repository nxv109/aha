package com.aha.wealth.presentation.settings.backup

import android.content.Context
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import com.aha.wealth.data.backup.BackupCounter
import com.aha.wealth.data.backup.BackupHarness
import com.aha.wealth.domain.backup.AutoBackupError
import com.aha.wealth.domain.backup.AutoBackupPeriod
import com.aha.wealth.domain.backup.GetBackupOverviewUseCase
import com.aha.wealth.domain.backup.InMemoryAutoBackupSettings
import com.aha.wealth.domain.backup.RestoreNotice
import com.aha.wealth.testing.MainDispatcherRule
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.time.ZoneOffset

/** S-B1 of F-017: the overview, and going back to the data from before a restore (B8). */
@RunWith(RobolectricTestRunner::class)
class BackupViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val harness = BackupHarness(context, "backup-vm")

    /** The live database with the five tables the overview counts, all empty. */
    private fun createLiveDatabase() {
        BundledSQLiteDriver().open(harness.liveDb.absolutePath).use { connection ->
            listOf("platform", "asset", "valuation", "asset_transaction", "goal").forEach {
                connection.prepare("CREATE TABLE IF NOT EXISTS $it (id TEXT)").use { statement -> statement.step() }
            }
        }
    }

    private val autoSettings = InMemoryAutoBackupSettings()

    private fun newViewModel(): BackupViewModel {
        createLiveDatabase()
        return BackupViewModel(
            GetBackupOverviewUseCase(
                BackupCounter(),
                harness.paths,
                harness.settings,
                autoSettings,
                harness.clock,
                ZoneOffset.UTC,
                Dispatchers.Unconfined,
            ),
            harness.undo(),
            autoSettings,
        )
    }

    private fun selfBackup(): File =
        harness.paths.preRestoreFile.also {
            it.parentFile!!.mkdirs()
            it.writeText("self backup")
            harness.settings.preRestoreSnapshotAt = harness.clock.now
        }

    @Test
    fun undoGoesBackAndTheAppRestarts() {
        selfBackup()
        val viewModel = newViewModel()

        viewModel.undo()

        assertEquals(1, harness.restart.restarts)
        assertEquals(RestoreNotice.Undone, harness.settings.restoreNotice)
        assertFalse(viewModel.undoFailed.value)
    }

    @Test
    fun undoWithoutASelfBackupRestartsNothingAndSaysNothingFailed() {
        val viewModel = newViewModel()

        viewModel.undo()

        assertEquals(0, harness.restart.restarts)
        assertFalse(viewModel.undoFailed.value)
        assertNull(viewModel.overview.value?.preRestoreSavedAt)
    }

    @Test
    fun undoThatCannotBeStagedReportsTheFailureOnceAndLeavesTheSelfBackup() {
        val unreadable = harness.paths.preRestoreFile.also { it.mkdirs() }
        harness.settings.preRestoreSnapshotAt = harness.clock.now
        val viewModel = newViewModel()

        viewModel.undo()

        assertTrue(viewModel.undoFailed.value)
        assertEquals(0, harness.restart.restarts)
        assertNull(harness.settings.restoreNotice)
        assertTrue(unreadable.exists())

        viewModel.onUndoFailedShown()

        assertFalse(viewModel.undoFailed.value)
    }

    @Test
    fun theOverviewOffersTheWayBackWhileASelfBackupExists() {
        selfBackup()

        val viewModel = newViewModel()

        assertNotNull(viewModel.overview.value?.preRestoreSavedAt)
    }

    @Test
    fun anAutomaticRunThatEndsWhileTheScreenIsOpenShowsWithoutLeavingIt() {
        autoSettings.period = AutoBackupPeriod.WEEKLY
        val viewModel = newViewModel()
        assertFalse(viewModel.overview.value!!.autoFailed)

        // What the job writes when it ends in the background, the screen still open.
        autoSettings.lastError = AutoBackupError.WRITE_FAILED

        assertTrue(viewModel.overview.value!!.autoFailed)

        autoSettings.lastError = null

        assertFalse(viewModel.overview.value!!.autoFailed)
    }
}
