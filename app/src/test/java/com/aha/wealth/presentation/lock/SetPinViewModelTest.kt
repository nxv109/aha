package com.aha.wealth.presentation.lock

import com.aha.wealth.domain.lock.ExternalFlowGuard
import com.aha.wealth.domain.lock.InMemoryDeviceSettings
import com.aha.wealth.domain.lock.MutableClock
import com.aha.wealth.domain.lock.SetPinUseCase
import com.aha.wealth.domain.lock.fastHasher
import com.aha.wealth.domain.reminder.neverAskingNotificationPrompt
import com.aha.wealth.testing.MainDispatcherRule
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** L1: type a PIN, type it again, store it; a mismatch starts over. */
class SetPinViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val settings = InMemoryDeviceSettings()
    private val clock = MutableClock(now = 7_000L)
    private val hasher = fastHasher()
    private val viewModel =
        SetPinViewModel(
            SetPinUseCase(settings, hasher, clock, Dispatchers.Unconfined),
            settings,
            FakeBiometricAvailability(),
            BiometricPromptLauncher(FakeSystemBiometricPrompt(), ExternalFlowGuard()),
            neverAskingNotificationPrompt(),
        )

    private fun type(pin: String) = pin.forEach { viewModel.onDigit(it.digitToInt()) }

    private val state get() = viewModel.uiState.value

    @Test
    fun startsOnTheFirstStepWithNothingTyped() {
        assertEquals(SetPinUiState(), state)
    }

    @Test
    fun eachDigitIsCountedAndDeleteTakesOneBack() {
        type("123")
        assertEquals(3, state.entered)

        viewModel.onDelete()
        assertEquals(2, state.entered)
    }

    @Test
    fun sixDigitsMoveToTheConfirmStepWithAnEmptyPad() {
        type("123456")

        assertEquals(SetPinStep.CONFIRM, state.step)
        assertEquals(0, state.entered)
        assertFalse(state.mismatch)
        assertNull(settings.pin)
    }

    @Test
    fun theSameSixDigitsAgainStoreThePinAndFinish() {
        type("123456")
        type("123456")

        assertTrue(state.isDone)
        val record = settings.pin!!
        assertArrayEquals(hasher.hash("123456", record.salt, record.iterations), record.hash)
        assertEquals(7_000L, settings.lockSetupAt)
    }

    @Test
    fun aDifferentSecondEntryGoesBackToTheFirstStepWithTheMismatchError() {
        type("123456")
        type("123457")

        assertEquals(SetPinStep.ENTER, state.step)
        assertEquals(0, state.entered)
        assertTrue(state.mismatch)
        assertEquals(1, state.errorCount)
        assertFalse(state.isDone)
        assertNull(settings.pin)
    }

    @Test
    fun theMismatchErrorClearsOnceTheFirstStepIsCompletedAgain() {
        type("123456")
        type("000000")
        type("654321")

        assertEquals(SetPinStep.CONFIRM, state.step)
        assertFalse(state.mismatch)
    }

    @Test
    fun aMismatchAfterAMismatchShakesAgain() {
        type("123456")
        type("000000")
        type("123456")
        type("000000")

        assertEquals(2, state.errorCount)
    }

    @Test
    fun resetOnTheConfirmStepGoesBackToTheFirstStepWithoutAnError() {
        type("123456")
        type("12")

        viewModel.onReset()

        assertEquals(SetPinStep.ENTER, state.step)
        assertEquals(0, state.entered)
        assertFalse(state.mismatch)
        assertEquals(0, state.errorCount)
    }

    @Test
    fun afterResetTheOldFirstEntryIsForgotten() {
        type("123456")
        viewModel.onReset()

        type("654321")
        type("123456")

        assertEquals(SetPinStep.ENTER, state.step)
        assertTrue(state.mismatch)
    }

    @Test
    fun digitsAfterTheEndAreIgnored() {
        type("123456")
        type("123456")

        type("999999")

        assertTrue(state.isDone)
        assertEquals(0, state.entered)
    }
}
