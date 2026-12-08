package com.aha.wealth.presentation.lock

import com.aha.wealth.core.security.BiometricStatus
import com.aha.wealth.domain.lock.ExternalFlowGuard
import com.aha.wealth.domain.lock.InMemoryDeviceSettings
import com.aha.wealth.domain.lock.MutableClock
import com.aha.wealth.domain.lock.SetPinUseCase
import com.aha.wealth.domain.lock.fastHasher
import com.aha.wealth.domain.reminder.FakeNotificationAccess
import com.aha.wealth.domain.reminder.InMemoryReminderSettings
import com.aha.wealth.domain.reminder.NotificationPrompt
import com.aha.wealth.domain.settings.InMemoryAppSettingsRepository
import com.aha.wealth.domain.settings.UpdateReminderDays
import com.aha.wealth.testing.MainDispatcherRule
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** R7 of F-019: after the first PIN (and the fingerprint question), Android 13+ is asked about notifications. */
class SetPinNotificationPromptTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val settings = InMemoryDeviceSettings()
    private val sensor = FakeBiometricAvailability().apply { status = BiometricStatus.NoHardware }
    private val appSettings = InMemoryAppSettingsRepository()
    private val access = FakeNotificationAccess(enabled = false, canAsk = true)
    private val reminder = InMemoryReminderSettings()
    private val guard = ExternalFlowGuard()
    private val viewModel =
        SetPinViewModel(
            SetPinUseCase(settings, fastHasher(), MutableClock(), Dispatchers.Unconfined),
            settings,
            sensor,
            BiometricPromptLauncher(FakeSystemBiometricPrompt(), guard),
            NotificationPrompt(appSettings, access, reminder, guard),
        )

    private val state get() = viewModel.uiState.value

    private fun setPinTwice() {
        repeat(2) { "123456".forEach { viewModel.onDigit(it.digitToInt()) } }
    }

    @Test
    fun theExplanationComesAfterThePinWithTheReminderDaysAndTheAppWaits() {
        setPinTwice()

        assertEquals(UpdateReminderDays.DEFAULT, state.notificationPromptDays)
        assertFalse(state.isDone)
    }

    @Test
    fun itComesAfterTheFingerprintQuestionNotBefore() {
        sensor.status = BiometricStatus.Available

        setPinTwice()
        assertTrue(state.offerFingerprint)
        assertNull(state.notificationPromptDays)

        viewModel.onFingerprintLater()

        assertFalse(state.offerFingerprint)
        assertEquals(UpdateReminderDays.DEFAULT, state.notificationPromptDays)
        assertFalse(state.isDone)
    }

    @Test
    fun laterOpensTheAppAndIsNotAskedAgain() {
        setPinTwice()

        viewModel.onNotificationsLater()

        assertTrue(state.isDone)
        assertNull(state.notificationPromptDays)
        assertTrue(reminder.notificationPromptShown)
        assertFalse(guard.inProgress)
    }

    @Test
    fun allowHoldsTheLockGuardAndAnyAnswerOpensTheApp() {
        setPinTwice()

        viewModel.onNotificationsAsk()
        assertTrue(guard.inProgress)
        assertFalse(state.isDone)

        viewModel.onNotificationsAnswered()

        assertTrue(state.isDone)
        assertNull(state.notificationPromptDays)
        assertFalse(guard.inProgress)
    }

    @Test
    fun noExplanationWhenThereIsNothingToAsk() {
        access.canAsk = false

        setPinTwice()

        assertTrue(state.isDone)
        assertNull(state.notificationPromptDays)
    }
}
