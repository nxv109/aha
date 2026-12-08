package com.aha.wealth.presentation.settings

import com.aha.wealth.domain.lock.ExternalFlowGuard
import com.aha.wealth.domain.lock.InMemoryDeviceSettings
import com.aha.wealth.domain.settings.InMemoryAppSettingsRepository
import com.aha.wealth.presentation.lock.BiometricPromptLauncher
import com.aha.wealth.presentation.lock.FakeBiometricAvailability
import com.aha.wealth.presentation.lock.FakeSystemBiometricPrompt
import com.aha.wealth.testing.MainDispatcherRule
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** F-009: the "Ẩn số tiền" switch saves the same setting as the eye on S0 (H1). */
class SettingsViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun theSwitchSavesTheHideSetting() =
        runTest {
            val settings = InMemoryAppSettingsRepository()
            val viewModel =
                SettingsViewModel(
                    settings,
                    InMemoryDeviceSettings(),
                    FakeBiometricAvailability(),
                    BiometricPromptLauncher(FakeSystemBiometricPrompt(), ExternalFlowGuard()),
                )

            viewModel.setHideAmounts(true)
            assertTrue(settings.hideAmounts.value)

            viewModel.setHideAmounts(false)
            assertFalse(settings.hideAmounts.value)
        }
}
