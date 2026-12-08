package com.aha.wealth.presentation.quickupdate

import com.aha.wealth.domain.backup.InMemoryBackupSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/** B10 of F-017: the day of the last backup, read again when the export sheet closes. */
class BackupReminderViewModelTest {
    private val settings = InMemoryBackupSettings()

    private fun at(
        date: LocalDate,
        hour: Int,
    ) = date.atTime(hour, 0).toInstant(ZoneOffset.UTC).toEpochMilli()

    @Test
    fun neverBackedUpHasNoDate() {
        assertNull(BackupReminderViewModel(settings, ZoneOffset.UTC).lastBackupDate.value)
    }

    @Test
    fun theDateIsTheDayOfTheLastBackupInTheUsersZone() {
        settings.lastBackupAt = at(LocalDate.of(2026, 12, 8), 23)

        val utc = BackupReminderViewModel(settings, ZoneOffset.UTC)
        val vietnam = BackupReminderViewModel(settings, ZoneOffset.ofHours(7))

        assertEquals(LocalDate.of(2026, 12, 8), utc.lastBackupDate.value)
        assertEquals(LocalDate.of(2026, 12, 9), vietnam.lastBackupDate.value)
    }

    @Test
    fun refreshPicksUpABackupMadeWhileTheResultWasOpen() {
        val viewModel = BackupReminderViewModel(settings, ZoneOffset.UTC)

        settings.lastBackupAt = Instant.parse("2026-12-08T09:00:00Z").toEpochMilli()
        viewModel.refresh()

        assertEquals(LocalDate.of(2026, 12, 8), viewModel.lastBackupDate.value)
    }
}
