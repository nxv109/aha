package com.aha.wealth.presentation.lock

import com.aha.wealth.core.common.Clock
import com.aha.wealth.domain.lock.InMemoryDeviceSettings
import com.aha.wealth.domain.lock.SetPinUseCase
import com.aha.wealth.domain.lock.VerifyPinUseCase
import com.aha.wealth.domain.lock.VerifyResult
import com.aha.wealth.domain.lock.fastHasher
import com.aha.wealth.testing.MainDispatcherRule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** L3: the current PIN, then the new one twice. A wrong current PIN counts toward L4 like on the lock screen. */
@OptIn(ExperimentalCoroutinesApi::class)
class ChangePinViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val settings = InMemoryDeviceSettings()
    private val hasher = fastHasher()
    private val clock =
        object : Clock {
            override fun nowMillis() = START + mainDispatcherRule.dispatcher.scheduler.currentTime
        }
    private val verify = VerifyPinUseCase(settings, hasher, clock, Dispatchers.Unconfined)
    private val setPin = SetPinUseCase(settings, hasher, clock, Dispatchers.Unconfined)

    private fun newViewModel() = ChangePinViewModel(verify, setPin, settings, clock)

    private fun givenPin(pin: String = "123456") = runBlocking { setPin(pin) }

    private fun TestScope.advance(millis: Long) {
        advanceTimeBy(millis)
        runCurrent()
    }

    private fun ChangePinViewModel.type(pin: String) = pin.forEach { onDigit(it.digitToInt()) }

    private val ChangePinViewModel.state get() = uiState.value

    @Test
    fun startsOnTheCurrentPinStepWithNothingTyped() {
        givenPin()

        assertEquals(ChangePinUiState(), newViewModel().state)
    }

    @Test
    fun digitsAreCountedAndDeleteTakesOneBack() {
        givenPin()
        val viewModel = newViewModel()

        viewModel.type("123")
        assertEquals(3, viewModel.state.entered)

        viewModel.onDelete()
        assertEquals(2, viewModel.state.entered)
    }

    @Test
    fun theRightCurrentPinMovesToTheNewPinStepWithAnEmptyPad() {
        givenPin()
        val viewModel = newViewModel()

        viewModel.type("123456")

        assertEquals(ChangePinStep.NEW, viewModel.state.step)
        assertEquals(0, viewModel.state.entered)
        assertNull(viewModel.state.message)
    }

    @Test
    fun aWrongCurrentPinStaysOnTheStepAndUsesOneTryOfTheSameCounterAsTheLockScreen() {
        givenPin()
        val viewModel = newViewModel()

        viewModel.type("000000")

        assertEquals(ChangePinStep.CURRENT, viewModel.state.step)
        assertEquals(0, viewModel.state.entered)
        assertEquals(UnlockMessage.AttemptsLeft(4), viewModel.state.message)
        assertEquals(1, viewModel.state.errorCount)
        assertEquals(1, settings.failedAttempts)
    }

    @Test
    fun triesAlreadyUsedOnTheLockScreenCountHere() =
        runTest {
            givenPin()
            repeat(3) { verify("000000") }
            val viewModel = newViewModel()

            viewModel.type("000000")

            assertEquals(UnlockMessage.AttemptsLeft(1), viewModel.state.message)
        }

    @Test
    fun theFifthWrongCurrentPinLocksThePadWithACountdownInPlace() {
        givenPin()
        val viewModel = newViewModel()

        repeat(5) { viewModel.type("000000") }

        assertEquals(30, viewModel.state.lockedSeconds)
        assertNull(viewModel.state.message)
        assertEquals(ChangePinStep.CURRENT, viewModel.state.step)
    }

    @Test
    fun whileLockedDigitsAreIgnoredEvenTheRightPin() {
        givenPin()
        val viewModel = newViewModel()
        repeat(5) { viewModel.type("000000") }

        viewModel.type("123456")

        assertEquals(0, viewModel.state.entered)
        assertEquals(ChangePinStep.CURRENT, viewModel.state.step)
    }

    @Test
    fun theCountdownTicksDownAndThePadComesBackWithAWrongPinLine() =
        runTest(mainDispatcherRule.dispatcher) {
            givenPin()
            val viewModel = newViewModel()
            repeat(5) { viewModel.type("000000") }

            advance(10_000)
            assertEquals(20, viewModel.state.lockedSeconds)

            advance(20_000)
            assertEquals(0, viewModel.state.lockedSeconds)
            assertEquals(UnlockMessage.Wrong, viewModel.state.message)

            viewModel.type("123456")
            assertEquals(ChangePinStep.NEW, viewModel.state.step)
        }

    @Test
    fun aLockoutFromTheLockScreenIsPickedUpWhenTheScreenOpens() {
        givenPin()
        repeat(5) { runBlocking { verify("000000") } }

        assertEquals(30, newViewModel().state.lockedSeconds)
    }

    @Test
    fun theNewPinIsTypedTwiceAndThenStoredWithAFreshSalt() {
        givenPin("123456")
        val oldRecord = settings.pin!!
        settings.lockSetupAt = 42L
        val viewModel = newViewModel()

        viewModel.type("123456")
        viewModel.type("654321")
        assertEquals(ChangePinStep.CONFIRM, viewModel.state.step)
        assertEquals(0, viewModel.state.entered)
        viewModel.type("654321")

        assertTrue(viewModel.state.isDone)
        val record = settings.pin!!
        assertArrayEquals(hasher.hash("654321", record.salt, record.iterations), record.hash)
        assertFalse(oldRecord.salt.contentEquals(record.salt))
        assertEquals(42L, settings.lockSetupAt)
    }

    @Test
    fun afterTheChangeTheOldPinNoLongerOpensAndTheNewOneDoes() =
        runTest {
            givenPin("123456")
            val viewModel = newViewModel()
            viewModel.type("123456")
            viewModel.type("654321")
            viewModel.type("654321")

            assertTrue(verify("123456") is VerifyResult.Wrong)
            assertEquals(VerifyResult.Success, verify("654321"))
        }

    @Test
    fun theNewPinMayEqualTheOldOne() {
        givenPin("123456")
        val viewModel = newViewModel()

        viewModel.type("123456")
        viewModel.type("123456")
        viewModel.type("123456")

        assertTrue(viewModel.state.isDone)
    }

    @Test
    fun aMismatchGoesBackToTheNewPinStepWithTheMismatchErrorAndKeepsTheOldPin() =
        runTest {
            givenPin("123456")
            val viewModel = newViewModel()
            viewModel.type("123456")
            viewModel.type("654321")

            viewModel.type("654322")

            assertEquals(ChangePinStep.NEW, viewModel.state.step)
            assertEquals(0, viewModel.state.entered)
            assertTrue(viewModel.state.mismatch)
            assertEquals(1, viewModel.state.errorCount)
            assertFalse(viewModel.state.isDone)
            assertEquals(VerifyResult.Success, verify("123456"))
        }

    @Test
    fun theMismatchErrorClearsOnceTheNewPinIsTypedAgain() {
        givenPin("123456")
        val viewModel = newViewModel()
        viewModel.type("123456")
        viewModel.type("654321")
        viewModel.type("000000")

        viewModel.type("111111")

        assertEquals(ChangePinStep.CONFIRM, viewModel.state.step)
        assertFalse(viewModel.state.mismatch)
    }

    @Test
    fun theRightCurrentPinClearsTheCountOfWrongTries() {
        givenPin()
        val viewModel = newViewModel()
        viewModel.type("000000")
        viewModel.type("000000")

        viewModel.type("123456")

        assertEquals(0, settings.failedAttempts)
        assertNotEquals(ChangePinStep.CURRENT, viewModel.state.step)
    }

    @Test
    fun nothingIsTypedAfterTheChangeIsDone() {
        givenPin()
        val viewModel = newViewModel()
        viewModel.type("123456")
        viewModel.type("654321")
        viewModel.type("654321")

        viewModel.type("999999")

        assertEquals(0, viewModel.state.entered)
        assertTrue(viewModel.state.isDone)
    }

    private companion object {
        const val START = 1_000_000L
    }
}
