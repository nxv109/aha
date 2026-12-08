package com.aha.wealth.presentation.settings.backup

import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import app.cash.turbine.test
import com.aha.wealth.data.backup.BackupCipher
import com.aha.wealth.data.backup.BackupFileFormat
import com.aha.wealth.data.backup.BackupPaths
import com.aha.wealth.data.backup.DatabaseSnapshotter
import com.aha.wealth.domain.backup.BackupDestination
import com.aha.wealth.domain.backup.ExportBackupUseCase
import com.aha.wealth.domain.backup.FakeBackupStorage
import com.aha.wealth.domain.backup.InMemoryBackupSettings
import com.aha.wealth.domain.backup.PasswordProblem
import com.aha.wealth.domain.lock.ExternalFlowGuard
import com.aha.wealth.domain.lock.MutableClock
import com.aha.wealth.testing.MainDispatcherRule
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException
import java.time.LocalDate
import java.time.ZoneOffset

/** S-B2 of F-017: B2 checks, the picker handshake with L6, B14 progress and the password's short life. */
class ExportBackupViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @get:Rule
    val folder = TemporaryFolder()

    private val workDispatcher = StandardTestDispatcher()
    private val storage = FakeBackupStorage().apply { displayName = "aha-backup-2026-12-08 (1).aha" }
    private val settings = InMemoryBackupSettings()
    private val guard = ExternalFlowGuard()
    private val clock =
        MutableClock(
            now =
                LocalDate
                    .of(2026, 12, 8)
                    .atTime(9, 0)
                    .toInstant(ZoneOffset.UTC)
                    .toEpochMilli(),
        )
    private val database by lazy {
        File(folder.newFolder("databases"), "aha.db").also { file ->
            BundledSQLiteDriver().open(file.absolutePath).use { connection ->
                connection.prepare("CREATE TABLE t (v TEXT)").use { it.step() }
            }
        }
    }

    private fun newViewModel() =
        ExportBackupViewModel(
            ExportBackupUseCase(
                DatabaseSnapshotter(),
                BackupFileFormat(BackupCipher(iterations = 1_000)),
                storage,
                BackupPaths(database, folder.newFolder("work"), folder.newFolder("files")),
                settings,
                clock,
                workDispatcher,
            ),
            storage,
            guard,
            clock,
            ZoneOffset.UTC,
        )

    private fun ExportBackupViewModel.type(
        password: String,
        confirmation: String = password,
    ) {
        onPasswordChange(password)
        onConfirmationChange(confirmation)
    }

    @Test
    fun theSuggestedFileNameIsTodayWithTheAhaExtension() {
        assertEquals("aha-backup-2026-12-08.aha", newViewModel().uiState.value.fileName)
    }

    @Test
    fun sevenCharactersAreRefusedOnTheTapAndNoPickerOpens() =
        runTest {
            val viewModel = newViewModel()
            viewModel.events.test {
                viewModel.type("1234567")

                viewModel.onChooseLocation()

                assertEquals(PasswordProblem.TooShort, viewModel.uiState.value.problem)
                assertFalse(guard.inProgress)
                expectNoEvents()
            }
        }

    @Test
    fun twoDifferentEntriesAreAMismatch() =
        runTest {
            val viewModel = newViewModel()
            viewModel.type("12345678", "12345679")

            viewModel.onChooseLocation()

            assertEquals(PasswordProblem.Mismatch, viewModel.uiState.value.problem)
        }

    @Test
    fun noErrorShowsBeforeTheFirstTapEvenForAShortPassword() {
        val viewModel = newViewModel()

        viewModel.type("123")

        assertNull(viewModel.uiState.value.problem)
    }

    @Test
    fun afterTheFirstTapTheErrorFollowsEveryEdit() {
        val viewModel = newViewModel()
        viewModel.type("123")
        viewModel.onChooseLocation()
        assertEquals(PasswordProblem.TooShort, viewModel.uiState.value.problem)

        viewModel.onPasswordChange("12345678")
        assertEquals(PasswordProblem.Mismatch, viewModel.uiState.value.problem)

        viewModel.onConfirmationChange("12345678")
        assertNull(viewModel.uiState.value.problem)
    }

    @Test
    fun aValidPasswordOpensThePickerWithTodaysNameAndHoldsTheFlowGuard() =
        runTest {
            val viewModel = newViewModel()
            viewModel.events.test {
                viewModel.type("12345678")

                viewModel.onChooseLocation()

                assertEquals(ExportBackupEvent.OpenPicker("aha-backup-2026-12-08.aha"), awaitItem())
                assertTrue(guard.inProgress)
            }
        }

    @Test
    fun cancellingThePickerKeepsThePasswordAndReleasesTheGuard() =
        runTest {
            val viewModel = newViewModel()
            viewModel.type("12345678")
            viewModel.onChooseLocation()

            viewModel.onPicked(null)

            assertFalse(guard.inProgress)
            assertEquals("12345678", viewModel.uiState.value.password)
            assertEquals("12345678", viewModel.uiState.value.confirmation)
            assertFalse(viewModel.uiState.value.isWorking)
            assertEquals(0, storage.writes)
        }

    @Test
    fun pickingShowsProgressThenSavesAndClearsThePassword() =
        runTest {
            val viewModel = newViewModel()
            viewModel.events.test {
                viewModel.type("12345678")
                viewModel.onChooseLocation()
                awaitItem()

                viewModel.onPicked(BackupDestination("content://drive/1"))
                assertTrue(viewModel.uiState.value.isWorking)
                assertFalse(guard.inProgress)

                workDispatcher.scheduler.advanceUntilIdle()

                assertEquals(ExportBackupEvent.Saved("aha-backup-2026-12-08 (1).aha"), awaitItem())
                assertEquals(ExportBackupUiState(fileName = "aha-backup-2026-12-08.aha"), viewModel.uiState.value)
                assertEquals(clock.now, settings.lastBackupAt)
            }
        }

    @Test
    fun theSavedNameFallsBackToTheSuggestedOneWhenTheStorageHasNone() =
        runTest {
            storage.displayName = null
            val viewModel = newViewModel()
            viewModel.events.test {
                viewModel.type("12345678")
                viewModel.onChooseLocation()
                awaitItem()
                viewModel.onPicked(BackupDestination("content://drive/1"))
                workDispatcher.scheduler.advanceUntilIdle()

                assertEquals(ExportBackupEvent.Saved("aha-backup-2026-12-08.aha"), awaitItem())
            }
        }

    @Test
    fun aWriteFailureKeepsTheSheetTheErrorAndThePassword() =
        runTest {
            storage.failure = IOException("full")
            val viewModel = newViewModel()
            viewModel.type("12345678")
            viewModel.onChooseLocation()

            viewModel.onPicked(BackupDestination("content://drive/1"))
            workDispatcher.scheduler.advanceUntilIdle()

            val state = viewModel.uiState.value
            assertFalse(state.isWorking)
            assertTrue(state.writeFailed)
            assertEquals("12345678", state.password)
            assertEquals(0L, settings.lastBackupAt)
        }

    @Test
    fun theWriteErrorGoesAwayWhenThePasswordIsEditedOrAnotherPlaceIsChosen() =
        runTest {
            storage.failure = IOException("full")
            val viewModel = newViewModel()
            viewModel.type("12345678")
            viewModel.onChooseLocation()
            viewModel.onPicked(BackupDestination("content://drive/1"))
            workDispatcher.scheduler.advanceUntilIdle()

            viewModel.onChooseLocation()

            assertFalse(viewModel.uiState.value.writeFailed)
        }

    @Test
    fun whileWorkingEveryActionIsIgnored() =
        runTest {
            val viewModel = newViewModel()
            viewModel.events.test {
                viewModel.type("12345678")
                viewModel.onChooseLocation()
                awaitItem()
                viewModel.onPicked(BackupDestination("content://drive/1"))

                viewModel.onChooseLocation()
                viewModel.onPasswordChange("changed!!")
                viewModel.onPicked(BackupDestination("content://drive/2"))
                workDispatcher.scheduler.advanceUntilIdle()

                assertEquals(1, storage.writes)
                assertEquals(ExportBackupEvent.Saved("aha-backup-2026-12-08 (1).aha"), awaitItem())
                expectNoEvents()
            }
        }

    @Test
    fun closingTheSheetForgetsThePasswordsAndTheErrorState() {
        val viewModel = newViewModel()
        viewModel.type("12345678")
        viewModel.onChooseLocation()
        viewModel.onToggleShowPasswords()

        viewModel.onDismiss()

        assertEquals(ExportBackupUiState(fileName = "aha-backup-2026-12-08.aha"), viewModel.uiState.value)
        assertFalse(guard.inProgress)
    }

    @Test
    fun theShowToggleFlipsAndFlipsBack() {
        val viewModel = newViewModel()

        viewModel.onToggleShowPasswords()
        assertTrue(viewModel.uiState.value.showPasswords)

        viewModel.onToggleShowPasswords()
        assertFalse(viewModel.uiState.value.showPasswords)
    }
}
