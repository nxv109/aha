package com.aha.wealth.core.security

import com.aha.wealth.domain.backup.AutoBackupSettings
import com.aha.wealth.domain.backup.BackupSettings
import com.aha.wealth.domain.lock.DeviceSettings
import com.aha.wealth.domain.lock.PinHasher
import com.aha.wealth.domain.reminder.ReminderSettings
import com.aha.wealth.domain.settings.ThemeSettings
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class SecurityModule {
    @Binds
    abstract fun bindDeviceSettings(store: DeviceSettingsStore): DeviceSettings

    @Binds
    abstract fun bindBackupSettings(store: DeviceSettingsStore): BackupSettings

    @Binds
    abstract fun bindAutoBackupSettings(store: DeviceSettingsStore): AutoBackupSettings

    @Binds
    abstract fun bindReminderSettings(store: DeviceSettingsStore): ReminderSettings

    @Binds
    abstract fun bindThemeSettings(store: DeviceSettingsStore): ThemeSettings

    @Binds
    abstract fun bindPinHasher(hasher: Pbkdf2PinHasher): PinHasher
}
