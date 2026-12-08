package com.aha.wealth.data.reminder

import com.aha.wealth.domain.reminder.NotificationAccess
import com.aha.wealth.domain.reminder.ReminderNotifier
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class ReminderDataModule {
    @Binds
    abstract fun bindReminderNotifier(notifier: AndroidReminderNotifier): ReminderNotifier

    @Binds
    abstract fun bindNotificationAccess(access: AndroidNotificationAccess): NotificationAccess
}
