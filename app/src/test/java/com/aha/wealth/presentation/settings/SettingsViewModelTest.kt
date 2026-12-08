package com.aha.wealth.presentation.settings

import com.aha.wealth.domain.backup.AutoBackupPeriod
import com.aha.wealth.domain.backup.InMemoryAutoBackupSettings
import com.aha.wealth.domain.backup.InMemoryBackupSettings
import com.aha.wealth.domain.lock.ExternalFlowGuard
import com.aha.wealth.domain.lock.InMemoryDeviceSettings
import com.aha.wealth.domain.settings.InMemoryAppSettingsRepository
import com.aha.wealth.presentation.lock.BiometricPromptLauncher
import com.aha.wealth.presentation.lock.FakeBiometricAvailability
import com.aha.wealth.presentation.lock.FakeSystemBiometricPrompt
import com.aha.wealth.testing.MainDispatcherRule
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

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
                    InMemoryBackupSettings(),
                    InMemoryAutoBackupSettings(),
                    ZoneOffset.UTC,
                )

            viewModel.setHideAmounts(true)
            assertTrue(settings.hideAmounts.value)

            viewModel.setHideAmounts(false)
            assertFalse(settings.hideAmounts.value)
        }

    @Test
    fun theLastBackupDateIsTheLocalDayOfTheLastExportAndFollowsRefresh() {
        val backup = InMemoryBackupSettings()
        val viewModel =
            SettingsViewModel(
                InMemoryAppSettingsRepository(),
                InMemoryDeviceSettings(),
                FakeBiometricAvailability(),
                BiometricPromptLauncher(FakeSystemBiometricPrompt(), ExternalFlowGuard()),
                backup,
                InMemoryAutoBackupSettings(),
                ZoneOffset.UTC,
            )
        assertNull(viewModel.lastBackupDate.value)

        backup.lastBackupAt =
            LocalDate
                .of(2026, 12, 8)
                .atTime(23, 59)
                .toInstant(ZoneOffset.UTC)
                .toEpochMilli()
        viewModel.refresh()

        assertEquals(LocalDate.of(2026, 12, 8), viewModel.lastBackupDate.value)
    }

    @Test
    fun theAutomaticBackupPeriodFollowsRefresh() {
        val auto = InMemoryAutoBackupSettings()
        val viewModel =
            SettingsViewModel(
                InMemoryAppSettingsRepository(),
                InMemoryDeviceSettings(),
                FakeBiometricAvailability(),
                BiometricPromptLauncher(FakeSystemBiometricPrompt(), ExternalFlowGuard()),
                InMemoryBackupSettings(),
                auto,
                ZoneOffset.UTC,
            )
        assertEquals(AutoBackupPeriod.OFF, viewModel.autoBackupPeriod.value)

        // Turned on in S-B4, then back to Settings.
        auto.period = AutoBackupPeriod.MONTHLY
        viewModel.refresh()

        assertEquals(AutoBackupPeriod.MONTHLY, viewModel.autoBackupPeriod.value)
    }
}
