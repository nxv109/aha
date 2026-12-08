package com.aha.wealth.domain.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** B12 of F-017: off means the password, the key and the folder permission are gone and the job is cancelled. */
class DisableAutoBackupUseCaseTest {
    private val settings =
        InMemoryAutoBackupSettings().apply {
            treeUri = "content://tree/backups"
            period = AutoBackupPeriod.WEEKLY
            sealedPassword = "sealed:matkhau123"
            lastAt = 1_765_000_000_000L
            lastError = AutoBackupError.WRITE_FAILED
        }
    private val scheduler = FakeAutoBackupScheduler()
    private val vault = FakePasswordVault()
    private val folder = FakeBackupFolder()
    private val disable = DisableAutoBackupUseCase(settings, scheduler, vault, folder)

    @Test
    fun theJobIsCancelledAndThePeriodIsOff() {
        disable()

        assertEquals(listOf("cancel"), scheduler.calls)
        assertEquals(AutoBackupPeriod.OFF, settings.period)
    }

    @Test
    fun thePasswordAndItsKeyAreForgotten() {
        val sealed = settings.sealedPassword!!

        disable()

        assertNull(settings.sealedPassword)
        assertEquals(1, vault.clears)
        assertNull(vault.open(sealed))
    }

    @Test
    fun theFolderPermissionIsReleasedAndTheFolderForgotten() {
        disable()

        assertEquals(listOf("content://tree/backups"), folder.released)
        assertNull(settings.treeUri)
    }

    @Test
    fun theLastErrorGoesAwayAndTheLastRunTimeStays() {
        disable()

        assertNull(settings.lastError)
        assertEquals(1_765_000_000_000L, settings.lastAt)
    }

    @Test
    fun withoutAFolderThereIsNothingToRelease() {
        settings.treeUri = null

        disable()

        assertEquals(emptyList<String>(), folder.released)
        assertEquals(AutoBackupPeriod.OFF, settings.period)
    }
}
