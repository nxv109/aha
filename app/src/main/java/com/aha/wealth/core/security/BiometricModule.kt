package com.aha.wealth.core.security

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** Kept apart from [SecurityModule] so a test can stand in for the sensor without touching the PIN store. */
@Module
@InstallIn(SingletonComponent::class)
abstract class BiometricModule {
    @Binds
    abstract fun bindAvailability(availability: AndroidBiometricAvailability): BiometricAvailability

    @Binds
    abstract fun bindPrompt(prompt: AndroidSystemBiometricPrompt): SystemBiometricPrompt
}
