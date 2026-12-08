package com.aha.wealth.domain.reminder

import com.aha.wealth.domain.settings.InMemoryAppSettingsRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

/** R4 of F-019: the schedule follows `update_reminder_days`, whatever put it there (Settings or a restore). */
class SyncReminderScheduleUseCaseTest {
    private val scheduler = RecordingReminderScheduler()

    private suspend fun syncWith(settings: InMemoryAppSettingsRepository): List<Boolean> {
        SyncReminderScheduleUseCase(settings, scheduler)()
        return scheduler.syncs
    }

    @Test
    fun aChosenNumberOfDaysTurnsTheCheckOn() =
        runTest {
            assertEquals(listOf(true), syncWith(InMemoryAppSettingsRepository(reminderDays = 60)))
        }

    @Test
    fun offTurnsTheCheckOff() =
        runTest {
            assertEquals(listOf(false), syncWith(InMemoryAppSettingsRepository(reminderDays = 0)))
        }

    @Test
    fun theDefaultIsOn() =
        runTest {
            assertEquals(listOf(true), syncWith(InMemoryAppSettingsRepository()))
        }
}
