package com.aha.wealth.data.reminder.work

import com.aha.wealth.domain.reminder.RecordingReminderScheduler
import com.aha.wealth.domain.reminder.ReminderScheduler
import dagger.Binds
import dagger.Module
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn

/** Hilt tests run without WorkManager: the reminder schedule is recorded instead. */
@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [ReminderWorkModule::class])
abstract class TestReminderWorkModule {
    @Binds
    abstract fun bindReminderScheduler(scheduler: RecordingReminderScheduler): ReminderScheduler
}
