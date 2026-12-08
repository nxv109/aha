package com.aha.wealth.core.security

import com.aha.wealth.domain.lock.DeviceSettings
import com.aha.wealth.domain.lock.PinHasher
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
    abstract fun bindPinHasher(hasher: Pbkdf2PinHasher): PinHasher
}
