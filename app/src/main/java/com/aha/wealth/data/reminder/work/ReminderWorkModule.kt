package com.aha.wealth.data.reminder.work

import com.aha.wealth.domain.reminder.ReminderScheduler
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** Its own module so Hilt tests, which run without WorkManager, can replace it. */
@Module
@InstallIn(SingletonComponent::class)
abstract class ReminderWorkModule {
    @Binds
    abstract fun bindReminderScheduler(scheduler: WorkManagerReminderScheduler): ReminderScheduler
}
