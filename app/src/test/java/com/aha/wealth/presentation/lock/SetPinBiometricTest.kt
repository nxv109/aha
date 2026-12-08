package com.aha.wealth.presentation.lock

import androidx.fragment.app.FragmentActivity
import com.aha.wealth.core.security.BiometricResult
import com.aha.wealth.core.security.BiometricStatus
import com.aha.wealth.domain.lock.ExternalFlowGuard
import com.aha.wealth.domain.lock.InMemoryDeviceSettings
import com.aha.wealth.domain.lock.MutableClock
import com.aha.wealth.domain.lock.SetPinUseCase
import com.aha.wealth.domain.lock.fastHasher
import com.aha.wealth.domain.reminder.neverAskingNotificationPrompt
import com.aha.wealth.testing.MainDispatcherRule
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner

/** L1 step 4: once the PIN is stored, a phone with a usable fingerprint is asked whether to open with it. */
@RunWith(RobolectricTestRunner::class)
class SetPinBiometricTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val settings = InMemoryDeviceSettings()
    private val sensor = FakeBiometricAvailability()
    private val prompt = FakeSystemBiometricPrompt()
    private val guard = ExternalFlowGuard()
    private val activity = Robolectric.buildActivity(FragmentActivity::class.java).create().get()
    private val viewModel =
        SetPinViewModel(
            SetPinUseCase(settings, fastHasher(), MutableClock(), Dispatchers.Unconfined),
            settings,
            sensor,
            BiometricPromptLauncher(prompt, guard),
            neverAskingNotificationPrompt(),
        )

    private val state get() = viewModel.uiState.value

    private fun setPinTwice() {
        repeat(2) { "123456".forEach { viewModel.onDigit(it.digitToInt()) } }
    }

    @Test
    fun withoutAStrongSensorThereIsNoQuestionAndTheAppOpens() {
        sensor.status = BiometricStatus.NoHardware

        setPinTwice()

        assertTrue(state.isDone)
        assertFalse(state.offerFingerprint)
        assertFalse(settings.biometricEnabled)
    }

    @Test
    fun aSensorWithNothingEnrolledCannotBeTurnedOnSoItIsNotOffered() {
        sensor.status = BiometricStatus.NotEnrolled

        setPinTwice()

        assertTrue(state.isDone)
        assertFalse(state.offerFingerprint)
    }

    @Test
    fun withAUsableFingerprintThePinIsStoredAndTheQuestionComesBeforeTheAppOpens() {
        sensor.status = BiometricStatus.Available

        setPinTwice()

        assertNotNull(settings.pin)
        assertTrue(state.offerFingerprint)
        assertFalse(state.isDone)
        assertFalse(settings.biometricEnabled)
    }

    @Test
    fun theQuestionTakesNoMoreDigits() {
        sensor.status = BiometricStatus.Available
        setPinTwice()

        "999999".forEach { viewModel.onDigit(it.digitToInt()) }

        assertEquals(0, state.entered)
        assertTrue(state.offerFingerprint)
    }

    @Test
    fun laterOpensTheAppAndKeepsTheFingerprintOff() {
        sensor.status = BiometricStatus.Available
        setPinTwice()

        viewModel.onFingerprintLater()

        assertTrue(state.isDone)
        assertFalse(state.offerFingerprint)
        assertFalse(settings.biometricEnabled)
        assertEquals(0, prompt.shown)
    }

    @Test
    fun turningOnShowsThePromptAndOnlyARecognisedFingerprintSwitchesItOn() {
        sensor.status = BiometricStatus.Available
        setPinTwice()

        viewModel.onFingerprintEnable(activity)
        assertEquals(1, prompt.shown)
        assertFalse(settings.biometricEnabled)
        assertFalse(state.isDone)

        prompt.complete(BiometricResult.Success)

        assertTrue(settings.biometricEnabled)
        assertTrue(state.isDone)
    }

    @Test
    fun cancellingThePromptKeepsTheFingerprintOffWithoutAnErrorAndOpensTheApp() {
        sensor.status = BiometricStatus.Available
        setPinTwice()
        viewModel.onFingerprintEnable(activity)

        prompt.complete(BiometricResult.Dismissed)

        assertFalse(settings.biometricEnabled)
        assertTrue(state.isDone)
        assertFalse(state.mismatch)
        assertFalse(guard.inProgress)
    }

    @Test
    fun turningOnTwiceWhileThePromptIsOpenShowsItOnce() {
        sensor.status = BiometricStatus.Available
        setPinTwice()

        viewModel.onFingerprintEnable(activity)
        viewModel.onFingerprintEnable(activity)

        assertEquals(1, prompt.shown)
    }

    @Test
    fun leavingTheScreenClosesAnOpenPrompt() {
        sensor.status = BiometricStatus.Available
        setPinTwice()
        viewModel.onFingerprintEnable(activity)

        viewModel.cancelBiometric()

        assertFalse(prompt.isShowing)
        assertFalse(guard.inProgress)
    }
}
