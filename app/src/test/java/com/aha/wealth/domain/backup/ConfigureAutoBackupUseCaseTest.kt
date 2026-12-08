package com.aha.wealth.domain.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.fail
import org.junit.Test

/** B12 of F-017: turning automatic backup on, and changing the folder, password or period afterwards. */
class ConfigureAutoBackupUseCaseTest {
    private val settings = InMemoryAutoBackupSettings()
    private val vault = FakePasswordVault()
    private val scheduler = FakeAutoBackupScheduler()
    private val folder = FakeBackupFolder()
    private val configure = ConfigureAutoBackupUseCase(settings, vault, scheduler, folder)

    @Test
    fun enablingKeepsTheFolderSealsThePasswordAndSchedulesWeeklyThenRunsOnce() {
        settings.lastError = AutoBackupError.WRITE_FAILED

        configure.enable("content://tree/backups", "matkhau123")

        assertEquals("content://tree/backups", settings.treeUri)
        assertEquals(AutoBackupPeriod.WEEKLY, settings.period)
        assertEquals("matkhau123", vault.open(settings.sealedPassword!!))
        assertNull(settings.lastError)
        assertEquals(listOf("schedule:WEEKLY", "runNow"), scheduler.calls)
    }

    @Test
    fun theStoredPasswordIsTheSealedOneNeverThePlainText() {
        configure.enable("content://tree/backups", "matkhau123")

        assertEquals(
            false,
            settings.sealedPassword!!.contains("matkhau123").and(settings.sealedPassword == "matkhau123"),
        )
        assertEquals("sealed:matkhau123", settings.sealedPassword)
    }

    @Test
    fun aPasswordUnderEightCharactersIsRefusedAndNothingChanges() {
        try {
            configure.enable("content://tree/backups", "short")
            fail("expected IllegalArgumentException")
        } catch (expected: IllegalArgumentException) {
            assertNull(settings.treeUri)
            assertNull(settings.sealedPassword)
            assertEquals(AutoBackupPeriod.OFF, settings.period)
            assertEquals(emptyList<String>(), scheduler.calls)
        }
    }

    @Test
    fun changingThePasswordSealsTheNewOneClearsTheErrorAndRunsOnce() {
        configure.enable("content://tree/backups", "matkhau123")
        scheduler.calls.clear()
        settings.lastError = AutoBackupError.KEY_INVALID

        configure.changePassword("matkhau456")

        assertEquals("matkhau456", vault.open(settings.sealedPassword!!))
        assertNull(settings.lastError)
        assertEquals(listOf("runNow"), scheduler.calls)
    }

    @Test
    fun aNewPasswordUnderEightCharactersIsRefusedToo() {
        configure.enable("content://tree/backups", "matkhau123")
        val before = settings.sealedPassword

        try {
            configure.changePassword("ngan")
            fail("expected IllegalArgumentException")
        } catch (expected: IllegalArgumentException) {
            assertEquals(before, settings.sealedPassword)
        }
    }

    @Test
    fun changingThePeriodReschedulesWithoutRunningNow() {
        configure.enable("content://tree/backups", "matkhau123")
        scheduler.calls.clear()

        configure.changePeriod(AutoBackupPeriod.MONTHLY)

        assertEquals(AutoBackupPeriod.MONTHLY, settings.period)
        assertEquals(listOf("schedule:MONTHLY"), scheduler.calls)
    }

    @Test
    fun theOffPeriodBelongsToDisableAndIsRefused() {
        try {
            configure.changePeriod(AutoBackupPeriod.OFF)
            fail("expected IllegalArgumentException")
        } catch (expected: IllegalArgumentException) {
            assertEquals(emptyList<String>(), scheduler.calls)
        }
    }

    @Test
    fun changingTheFolderReleasesTheOldOneClearsTheErrorAndRunsOnce() {
        configure.enable("content://tree/old", "matkhau123")
        scheduler.calls.clear()
        settings.lastError = AutoBackupError.NO_FOLDER_ACCESS

        configure.changeFolder("content://tree/new")

        assertEquals("content://tree/new", settings.treeUri)
        assertEquals(listOf("content://tree/old"), folder.released)
        assertNull(settings.lastError)
        assertEquals(listOf("runNow"), scheduler.calls)
    }

    @Test
    fun pickingTheSameFolderAgainDoesNotReleaseIt() {
        configure.enable("content://tree/backups", "matkhau123")

        configure.changeFolder("content://tree/backups")

        assertEquals(emptyList<String>(), folder.released)
    }

    @Test
    fun backUpNowOnlyAsksForARun() {
        configure.backUpNow()

        assertEquals(listOf("runNow"), scheduler.calls)
    }
}
