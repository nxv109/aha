package com.aha.wealth.presentation.lock

import androidx.fragment.app.FragmentActivity
import com.aha.wealth.core.common.Clock
import com.aha.wealth.core.security.BiometricResult
import com.aha.wealth.core.security.BiometricStatus
import com.aha.wealth.domain.lock.ExternalFlowGuard
import com.aha.wealth.domain.lock.InMemoryDeviceSettings
import com.aha.wealth.domain.lock.SetPinUseCase
import com.aha.wealth.domain.lock.VerifyPinUseCase
import com.aha.wealth.domain.lock.fastHasher
import com.aha.wealth.testing.MainDispatcherRule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner

/** L9 on the lock screen: when the fingerprint is offered, what a result does, and what never counts as a wrong try. */
@RunWith(RobolectricTestRunner::class)
class UnlockBiometricTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val settings = InMemoryDeviceSettings()
    private val hasher = fastHasher()
    private val clock =
        object : Clock {
            override fun nowMillis() = 1_000_000L + mainDispatcherRule.dispatcher.scheduler.currentTime
        }
    private val availability = FakeBiometricAvailability()
    private val prompt = FakeSystemBiometricPrompt()
    private val guard = ExternalFlowGuard()
    private val activity = Robolectric.buildActivity(FragmentActivity::class.java).create().get()

    init {
        runBlocking { SetPinUseCase(settings, hasher, clock, Dispatchers.Unconfined)("123456") }
    }

    private fun newViewModel() =
        UnlockViewModel(
            VerifyPinUseCase(settings, hasher, clock, Dispatchers.Unconfined),
            settings,
            clock,
            availability,
            BiometricPromptLauncher(prompt, guard),
        )

    private fun givenFingerprint(
        enabled: Boolean = true,
        status: BiometricStatus = BiometricStatus.Available,
    ) {
        settings.biometricEnabled = enabled
        availability.status = status
    }

    private val UnlockViewModel.state get() = uiState.value

    @Test
    fun noSensorMeansNoFingerprintAndNoPrompt() {
        givenFingerprint(status = BiometricStatus.NoHardware)
        val viewModel = newViewModel()

        viewModel.onBiometric(activity)

        assertFalse(viewModel.state.biometricAvailable)
        assertEquals(0, prompt.shown)
    }

    @Test
    fun aSensorWithNothingEnrolledMeansPinOnlyAndTheSettingStaysOn() {
        givenFingerprint(status = BiometricStatus.NotEnrolled)
        val viewModel = newViewModel()

        viewModel.onBiometric(activity)

        assertFalse(viewModel.state.biometricAvailable)
        assertEquals(0, prompt.shown)
        assertTrue(settings.biometricEnabled)
    }

    @Test
    fun theFingerprintIsOfferedOnlyWhenTheOwnerTurnedItOn() {
        givenFingerprint(enabled = false)
        val viewModel = newViewModel()

        viewModel.onBiometric(activity)

        assertFalse(viewModel.state.biometricAvailable)
        assertEquals(0, prompt.shown)
    }

    @Test
    fun whenEnabledAndAvailableThePromptOpensAndASuccessUnlocks() {
        givenFingerprint()
        val viewModel = newViewModel()

        viewModel.onBiometric(activity)
        assertTrue(viewModel.state.biometricAvailable)
        assertEquals(1, prompt.shown)
        assertFalse(viewModel.state.isUnlocked)

        prompt.complete(BiometricResult.Success)

        assertTrue(viewModel.state.isUnlocked)
    }

    @Test
    fun aSuccessClearsTheCountOfWrongPins() {
        givenFingerprint()
        val viewModel = newViewModel()
        settings.failedAttempts = 3

        viewModel.onBiometric(activity)
        prompt.complete(BiometricResult.Success)

        assertEquals(0, settings.failedAttempts)
    }

    @Test
    fun dismissingThePromptLeavesThePadAndTheKeyAndNoWrongTry() {
        givenFingerprint()
        val viewModel = newViewModel()
        viewModel.onBiometric(activity)

        prompt.complete(BiometricResult.Dismissed)

        assertFalse(viewModel.state.isUnlocked)
        assertTrue(viewModel.state.biometricAvailable)
        assertEquals(0, settings.failedAttempts)
        assertEquals(0, viewModel.state.errorCount)
    }

    @Test
    fun theKeyOpensThePromptAgainAfterItWasDismissed() {
        givenFingerprint()
        val viewModel = newViewModel()
        viewModel.onBiometric(activity)
        prompt.complete(BiometricResult.Dismissed)

        viewModel.onBiometric(activity)

        assertEquals(2, prompt.shown)
    }

    @Test
    fun askingTwiceWhileThePromptIsOpenShowsOnePrompt() {
        givenFingerprint()
        val viewModel = newViewModel()

        viewModel.onBiometric(activity)
        viewModel.onBiometric(activity)

        assertEquals(1, prompt.shown)
    }

    @Test
    fun duringALockoutThePromptNeverOpensAndTheKeyIsNotOffered() {
        givenFingerprint()
        settings.lockoutUntil = 1_000_000L + 30_000
        val viewModel = newViewModel()

        viewModel.onBiometric(activity)

        assertEquals(30, viewModel.state.lockedSeconds)
        assertEquals(0, prompt.shown)
    }

    @Test
    fun leavingTheScreenClosesTheOpenPromptAndClearsTheFlag() {
        givenFingerprint()
        val viewModel = newViewModel()
        viewModel.onBiometric(activity)
        assertTrue(guard.inProgress)

        viewModel.cancelBiometric()

        assertFalse(guard.inProgress)
        assertFalse(prompt.isShowing)
        assertFalse(viewModel.state.isUnlocked)
    }
}
