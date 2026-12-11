package com.aha.wealth.presentation.settings

import androidx.fragment.app.FragmentActivity
import com.aha.wealth.core.security.BiometricResult
import com.aha.wealth.core.security.BiometricStatus
import com.aha.wealth.domain.backup.InMemoryAutoBackupSettings
import com.aha.wealth.domain.backup.InMemoryBackupSettings
import com.aha.wealth.domain.lock.AutoLock
import com.aha.wealth.domain.lock.ExternalFlowGuard
import com.aha.wealth.domain.lock.InMemoryDeviceSettings
import com.aha.wealth.domain.reminder.FakeNotificationAccess
import com.aha.wealth.domain.reminder.InMemoryReminderSettings
import com.aha.wealth.domain.reminder.NotificationPrompt
import com.aha.wealth.domain.reminder.RecordingReminderScheduler
import com.aha.wealth.domain.settings.InMemoryAppSettingsRepository
import com.aha.wealth.domain.settings.InMemoryThemeSettings
import com.aha.wealth.presentation.lock.BiometricPromptLauncher
import com.aha.wealth.presentation.lock.FakeBiometricAvailability
import com.aha.wealth.presentation.lock.FakeSystemBiometricPrompt
import com.aha.wealth.testing.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import java.time.ZoneOffset

/** F-018 L5 and L9 as Settings rows: "Mở bằng vân tay" in its three states, and "Tự khoá sau". */
@RunWith(RobolectricTestRunner::class)
class SecuritySettingsViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val device = InMemoryDeviceSettings()
    private val sensor = FakeBiometricAvailability()
    private val prompt = FakeSystemBiometricPrompt()
    private val guard = ExternalFlowGuard()
    private val backup = InMemoryBackupSettings()
    private val activity = Robolectric.buildActivity(FragmentActivity::class.java).create().get()

    private fun newViewModel() =
        SettingsViewModel(
            InMemoryAppSettingsRepository(),
            device,
            sensor,
            BiometricPromptLauncher(prompt, guard),
            backup,
            InMemoryAutoBackupSettings(),
            FakeNotificationAccess(),
            RecordingReminderScheduler(),
            guard,
            NotificationPrompt(
                InMemoryAppSettingsRepository(),
                FakeNotificationAccess(),
                InMemoryReminderSettings(),
                guard,
            ),
            InMemoryThemeSettings(),
            ZoneOffset.UTC,
        )

    private val SettingsViewModel.state get() = security.value

    @Test
    fun theLockIsOnByDefaultAndTheStateFollowsTheDeviceSetting() {
        assertTrue(newViewModel().state.lockEnabled)

        device.lockEnabled = false

        assertFalse(newViewModel().state.lockEnabled)
    }

    @Test
    fun turningTheLockOnSavesAtOnceAndKeepsTheStoredPin() {
        device.lockEnabled = false
        val viewModel = newViewModel()

        viewModel.turnLockOn()

        assertTrue(device.lockEnabled)
        assertTrue(viewModel.state.lockEnabled)
    }

    @Test
    fun noStrongSensorHidesTheFingerprintRow() {
        sensor.status = BiometricStatus.NoHardware

        assertEquals(FingerprintRow.Hidden, newViewModel().state.fingerprint)
    }

    @Test
    fun aSensorWithNothingEnrolledShowsTheRowDimmedAndTurnsNothingOn() {
        sensor.status = BiometricStatus.NotEnrolled
        val viewModel = newViewModel()

        viewModel.turnFingerprintOn(activity)

        assertEquals(FingerprintRow.NotEnrolled, viewModel.state.fingerprint)
        assertEquals(0, prompt.shown)
        assertFalse(device.biometricEnabled)
    }

    @Test
    fun aUsableSensorShowsTheRowWithTheCurrentSetting() {
        sensor.status = BiometricStatus.Available

        assertEquals(FingerprintRow.Usable, newViewModel().state.fingerprint)
        assertFalse(newViewModel().state.fingerprintOn)

        device.biometricEnabled = true
        assertTrue(newViewModel().state.fingerprintOn)
    }

    @Test
    fun turningOnShowsThePromptAndOnlyARecognisedFingerprintSwitchesItOn() {
        sensor.status = BiometricStatus.Available
        val viewModel = newViewModel()

        viewModel.turnFingerprintOn(activity)
        assertEquals(1, prompt.shown)
        assertFalse(viewModel.state.fingerprintOn)
        assertFalse(device.biometricEnabled)

        prompt.complete(BiometricResult.Success)

        assertTrue(viewModel.state.fingerprintOn)
        assertTrue(device.biometricEnabled)
    }

    @Test
    fun aCancelledPromptLeavesTheSwitchOff() {
        sensor.status = BiometricStatus.Available
        val viewModel = newViewModel()
        viewModel.turnFingerprintOn(activity)

        prompt.complete(BiometricResult.Dismissed)

        assertFalse(viewModel.state.fingerprintOn)
        assertFalse(device.biometricEnabled)
        assertFalse(guard.inProgress)
    }

    @Test
    fun turningOffNeedsNoPromptAndTakesEffectAtOnce() {
        sensor.status = BiometricStatus.Available
        device.biometricEnabled = true
        val viewModel = newViewModel()

        viewModel.turnFingerprintOff()

        assertFalse(viewModel.state.fingerprintOn)
        assertFalse(device.biometricEnabled)
        assertEquals(0, prompt.shown)
    }

    @Test
    fun turningOnTwiceWhileThePromptIsOpenShowsItOnce() {
        sensor.status = BiometricStatus.Available
        val viewModel = newViewModel()

        viewModel.turnFingerprintOn(activity)
        viewModel.turnFingerprintOn(activity)

        assertEquals(1, prompt.shown)
    }

    @Test
    fun refreshingPicksUpAFingerprintEnrolledInTheMeantime() {
        sensor.status = BiometricStatus.NotEnrolled
        val viewModel = newViewModel()

        sensor.status = BiometricStatus.Available
        viewModel.refresh()

        assertEquals(FingerprintRow.Usable, viewModel.state.fingerprint)
    }

    @Test
    fun leavingTheScreenClosesAnOpenPrompt() {
        sensor.status = BiometricStatus.Available
        val viewModel = newViewModel()
        viewModel.turnFingerprintOn(activity)

        viewModel.cancelBiometric()

        assertFalse(prompt.isShowing)
        assertFalse(guard.inProgress)
    }

    @Test
    fun theAutoLockRowShowsTheSavedChoiceAndChangingItSavesIt() {
        device.autoLock = AutoLock.FIVE_MINUTES
        val viewModel = newViewModel()
        assertEquals(AutoLock.FIVE_MINUTES, viewModel.state.autoLock)

        viewModel.setAutoLock(AutoLock.IMMEDIATE)

        assertEquals(AutoLock.IMMEDIATE, viewModel.state.autoLock)
        assertEquals(AutoLock.IMMEDIATE, device.autoLock)
    }
}
