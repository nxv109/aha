package com.aha.wealth.presentation.settings.backup

import app.cash.turbine.test
import com.aha.wealth.domain.backup.AutoBackupError
import com.aha.wealth.domain.backup.AutoBackupPeriod
import com.aha.wealth.domain.backup.ConfigureAutoBackupUseCase
import com.aha.wealth.domain.backup.DisableAutoBackupUseCase
import com.aha.wealth.domain.backup.FakeAutoBackupScheduler
import com.aha.wealth.domain.backup.FakeBackupFolder
import com.aha.wealth.domain.backup.FakePasswordVault
import com.aha.wealth.domain.backup.InMemoryAutoBackupSettings
import com.aha.wealth.domain.backup.PasswordProblem
import com.aha.wealth.domain.lock.ExternalFlowGuard
import com.aha.wealth.testing.MainDispatcherRule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneOffset

/** S-B4 of F-017 (F-023): turning on step by step, the changes afterwards, and turning off. */
class AutoBackupViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val settings = InMemoryAutoBackupSettings()
    private val vault = FakePasswordVault()
    private val scheduler = FakeAutoBackupScheduler()
    private val folder = FakeBackupFolder()
    private val guard = ExternalFlowGuard()
    private val tree = "content://tree/backups"

    private fun newViewModel() =
        AutoBackupViewModel(
            settings,
            ConfigureAutoBackupUseCase(settings, vault, scheduler, folder),
            DisableAutoBackupUseCase(settings, scheduler, vault, folder),
            folder,
            guard,
            ZoneOffset.UTC,
            Dispatchers.Unconfined,
        )

    private fun AutoBackupViewModel.turnOn(password: String = "matkhau123") {
        onToggle(true)
        onFolderPicked(tree)
        onPasswordChange(password)
        onConfirmationChange(password)
        onSavePassword()
    }

    @Test
    fun startsOffWithNothingAsked() {
        val state = newViewModel().uiState.value

        assertFalse(state.enabled)
        assertNull(state.folderName)
        assertNull(state.lastRun)
        assertNull(state.error)
        assertNull(state.password)
    }

    @Test
    fun turningOnOpensTheFolderPickerAndHoldsTheLockGuardUntilItsResult() =
        runTest {
            val viewModel = newViewModel()

            viewModel.events.test {
                viewModel.onToggle(true)
                assertEquals(AutoBackupEvent.OpenFolderPicker, awaitItem())
            }
            assertTrue(guard.inProgress)

            viewModel.onFolderPicked(null)

            assertFalse(guard.inProgress)
        }

    @Test
    fun backingOutOfTheFolderPickerLeavesItOff() {
        val viewModel = newViewModel()
        viewModel.onToggle(true)

        viewModel.onFolderPicked(null)

        assertFalse(viewModel.uiState.value.enabled)
        assertNull(viewModel.uiState.value.password)
        assertEquals(emptyList<String>(), scheduler.calls)
    }

    @Test
    fun aFolderTheSystemWillNotKeepIsRefusedAndNothingIsSaved() {
        folder.keepRefused = true
        val viewModel = newViewModel()
        viewModel.onToggle(true)

        viewModel.onFolderPicked(tree)

        assertTrue(viewModel.uiState.value.folderRefused)
        assertNull(viewModel.uiState.value.password)
        assertNull(settings.treeUri)
    }

    @Test
    fun afterTheFolderTheSheetAsksForAPasswordAndNothingIsSavedYet() {
        val viewModel = newViewModel()
        viewModel.onToggle(true)

        viewModel.onFolderPicked(tree)

        assertEquals(
            false,
            viewModel.uiState.value.password
                ?.forChange,
        )
        assertNull(settings.treeUri)
        assertFalse(viewModel.uiState.value.enabled)
    }

    @Test
    fun aShortPasswordOrAMismatchIsReportedOnTheFirstTapAndSavesNothing() {
        val viewModel = newViewModel()
        viewModel.onToggle(true)
        viewModel.onFolderPicked(tree)

        viewModel.onPasswordChange("short")
        assertNull(
            viewModel.uiState.value.password
                ?.problem,
        )
        viewModel.onSavePassword()
        assertEquals(
            PasswordProblem.TooShort,
            viewModel.uiState.value.password
                ?.problem,
        )

        viewModel.onPasswordChange("matkhau123")
        viewModel.onConfirmationChange("khac")
        assertEquals(
            PasswordProblem.Mismatch,
            viewModel.uiState.value.password
                ?.problem,
        )
        viewModel.onSavePassword()

        assertNull(settings.sealedPassword)
        assertFalse(viewModel.uiState.value.enabled)
    }

    @Test
    fun savingTheFirstPasswordTurnsItOnWeeklyAndRunsOnce() {
        val viewModel = newViewModel()

        viewModel.turnOn()

        val state = viewModel.uiState.value
        assertTrue(state.enabled)
        assertEquals(AutoBackupPeriod.WEEKLY, state.period)
        assertEquals("Backups", state.folderName)
        assertNull(state.password)
        assertEquals("matkhau123", vault.open(settings.sealedPassword!!))
        assertEquals(listOf("schedule:WEEKLY", "runNow"), scheduler.calls)
    }

    @Test
    fun cancellingTheSheetForgetsThePasswordAndReleasesTheFolderPickedForNothing() {
        val viewModel = newViewModel()
        viewModel.onToggle(true)
        viewModel.onFolderPicked(tree)
        viewModel.onPasswordChange("matkhau123")

        viewModel.onDismissPassword()

        assertNull(viewModel.uiState.value.password)
        assertEquals(listOf(tree), folder.released)
        assertFalse(viewModel.uiState.value.enabled)
        assertNull(settings.treeUri)
        assertNull(settings.sealedPassword)
    }

    @Test
    fun theLastRunAndItsErrorAreShownAfterARefresh() {
        val viewModel = newViewModel()
        viewModel.turnOn()
        settings.lastAt = LocalDateTime.of(2026, 12, 8, 3, 7).toInstant(ZoneOffset.UTC).toEpochMilli()
        settings.lastError = AutoBackupError.WRITE_FAILED

        viewModel.refresh()

        assertEquals(LocalDateTime.of(2026, 12, 8, 3, 7), viewModel.uiState.value.lastRun)
        assertEquals(AutoBackupError.WRITE_FAILED, viewModel.uiState.value.error)
    }

    @Test
    fun changingThePasswordClearsTheErrorAndRunsOnce() {
        val viewModel = newViewModel()
        viewModel.turnOn()
        settings.lastError = AutoBackupError.KEY_INVALID
        scheduler.calls.clear()

        viewModel.onChangePassword()
        assertEquals(
            true,
            viewModel.uiState.value.password
                ?.forChange,
        )
        viewModel.onPasswordChange("matkhau456")
        viewModel.onConfirmationChange("matkhau456")
        viewModel.onSavePassword()

        assertEquals("matkhau456", vault.open(settings.sealedPassword!!))
        assertNull(viewModel.uiState.value.error)
        assertEquals(listOf("runNow"), scheduler.calls)
    }

    @Test
    fun theFolderRowPicksAgainAndSwitchesToTheNewFolder() =
        runTest {
            val viewModel = newViewModel()
            viewModel.turnOn()
            settings.lastError = AutoBackupError.NO_FOLDER_ACCESS

            viewModel.events.test {
                assertEquals(AutoBackupEvent.OpenFolderPicker, awaitItem()) // the one that turning on asked for
                viewModel.onChooseFolder()
                assertEquals(AutoBackupEvent.OpenFolderPicker, awaitItem())
            }
            viewModel.onFolderPicked("content://tree/new")

            assertEquals("content://tree/new", settings.treeUri)
            assertEquals(listOf(tree), folder.released)
            assertNull(viewModel.uiState.value.error)
            assertNull(viewModel.uiState.value.password)
        }

    @Test
    fun theChosenPeriodIsSavedAndRescheduled() {
        val viewModel = newViewModel()
        viewModel.turnOn()
        scheduler.calls.clear()

        viewModel.onChoosePeriod()
        assertTrue(viewModel.uiState.value.askPeriod)
        viewModel.onPeriod(AutoBackupPeriod.MONTHLY)

        assertFalse(viewModel.uiState.value.askPeriod)
        assertEquals(AutoBackupPeriod.MONTHLY, viewModel.uiState.value.period)
        assertEquals(listOf("schedule:MONTHLY"), scheduler.calls)
    }

    @Test
    fun choosingTheSamePeriodChangesNothing() {
        val viewModel = newViewModel()
        viewModel.turnOn()
        scheduler.calls.clear()

        viewModel.onChoosePeriod()
        viewModel.onPeriod(AutoBackupPeriod.WEEKLY)

        assertEquals(emptyList<String>(), scheduler.calls)
    }

    @Test
    fun closingThePeriodDialogChangesNothing() {
        val viewModel = newViewModel()
        viewModel.onChoosePeriod()

        viewModel.onDismissPeriod()

        assertFalse(viewModel.uiState.value.askPeriod)
    }

    @Test
    fun turningOffAsksFirstAndKeepsEverythingWhenDeclined() {
        val viewModel = newViewModel()
        viewModel.turnOn()

        viewModel.onToggle(false)
        assertTrue(viewModel.uiState.value.askDisable)
        viewModel.onDismissDisable()

        assertFalse(viewModel.uiState.value.askDisable)
        assertTrue(viewModel.uiState.value.enabled)
    }

    @Test
    fun confirmingOffForgetsThePasswordTheKeyAndTheFolder() {
        val viewModel = newViewModel()
        viewModel.turnOn()

        viewModel.onToggle(false)
        viewModel.onConfirmDisable()

        val state = viewModel.uiState.value
        assertFalse(state.enabled)
        assertFalse(state.askDisable)
        assertNull(state.folderName)
        assertNull(settings.sealedPassword)
        assertEquals(AutoBackupPeriod.OFF, settings.period)
        assertEquals(listOf(tree), folder.released)
        assertTrue(scheduler.calls.contains("cancel"))
    }

    @Test
    fun backUpNowAsksForARunAndTellsTheScreen() =
        runTest {
            val viewModel = newViewModel()
            viewModel.turnOn()
            scheduler.calls.clear()

            viewModel.events.test {
                assertEquals(AutoBackupEvent.OpenFolderPicker, awaitItem()) // the one that turning on asked for
                viewModel.onBackUpNow()
                assertEquals(AutoBackupEvent.BackupStarted, awaitItem())
            }
            assertEquals(listOf("runNow"), scheduler.calls)
        }

    @Test
    fun aRunThatEndsWhileTheScreenIsOpenShowsWithoutLeavingIt() {
        val viewModel = newViewModel()
        viewModel.turnOn()

        // What the job writes when it ends in the background, the screen still open.
        settings.lastAt = 1_765_000_000_000L
        settings.lastError = AutoBackupError.WRITE_FAILED

        val state = viewModel.uiState.value
        assertEquals(LocalDateTime.of(2025, 12, 6, 5, 46, 40), state.lastRun)
        assertEquals(AutoBackupError.WRITE_FAILED, state.error)
    }

    @Test
    fun togglingToTheStateItIsAlreadyInDoesNothing() {
        val viewModel = newViewModel()

        viewModel.onToggle(false)

        assertFalse(viewModel.uiState.value.askDisable)
        assertFalse(guard.inProgress)
    }
}
