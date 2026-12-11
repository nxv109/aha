package com.aha.wealth.presentation.lock

import com.aha.wealth.core.common.Clock
import com.aha.wealth.domain.lock.InMemoryDeviceSettings
import com.aha.wealth.domain.lock.SetPinUseCase
import com.aha.wealth.domain.lock.TurnOffLockUseCase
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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** L12 / L4: the current PIN is the only way to turn the lock off; a wrong one counts toward L4 like on the lock screen. */
@OptIn(ExperimentalCoroutinesApi::class)
class TurnOffLockViewModelTest {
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

    private fun newViewModel() = TurnOffLockViewModel(TurnOffLockUseCase(settings, verify), settings, clock)

    private fun givenPin(pin: String = "123456") = runBlocking { setPin(pin) }

    private fun TestScope.advance(millis: Long) {
        advanceTimeBy(millis)
        runCurrent()
    }

    private fun TurnOffLockViewModel.type(pin: String) = pin.forEach { onDigit(it.digitToInt()) }

    private val TurnOffLockViewModel.state get() = uiState.value

    @Test
    fun startsWithNothingTypedAndTheLockStillOn() {
        givenPin()

        assertEquals(TurnOffLockUiState(), newViewModel().state)
        assertTrue(settings.lockEnabled)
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
    fun theRightPinTurnsTheLockOffAndFinishes() {
        givenPin()
        val viewModel = newViewModel()

        viewModel.type("123456")

        assertTrue(viewModel.state.isDone)
        assertFalse(settings.lockEnabled)
        assertEquals(0, viewModel.state.entered)
    }

    @Test
    fun aWrongPinKeepsTheLockOnAndUsesOneTryOfTheSameCounterAsTheLockScreen() {
        givenPin()
        val viewModel = newViewModel()

        viewModel.type("000000")

        assertFalse(viewModel.state.isDone)
        assertTrue(settings.lockEnabled)
        assertEquals(0, viewModel.state.entered)
        assertEquals(UnlockMessage.AttemptsLeft(4), viewModel.state.message)
        assertEquals(1, viewModel.state.errorCount)
        assertEquals(1, settings.failedAttempts)
    }

    @Test
    fun theFifthWrongPinLocksThePadWithACountdownInPlace() {
        givenPin()
        val viewModel = newViewModel()

        repeat(5) { viewModel.type("000000") }

        assertEquals(30, viewModel.state.lockedSeconds)
        assertNull(viewModel.state.message)
    }

    @Test
    fun whileLockedDigitsAreIgnoredEvenTheRightPin() {
        givenPin()
        val viewModel = newViewModel()
        repeat(5) { viewModel.type("000000") }

        viewModel.type("123456")

        assertEquals(0, viewModel.state.entered)
        assertFalse(viewModel.state.isDone)
        assertTrue(settings.lockEnabled)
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
            assertTrue(viewModel.state.isDone)
        }

    @Test
    fun aLockoutFromTheLockScreenIsPickedUpWhenTheScreenOpens() {
        givenPin()
        repeat(5) { runBlocking { verify("000000") } }

        assertEquals(30, newViewModel().state.lockedSeconds)
    }

    @Test
    fun triesAlreadyUsedOnTheLockScreenCountHere() =
        runTest {
            givenPin()
            repeat(3) { assertTrue(verify("000000") is VerifyResult.Wrong) }
            val viewModel = newViewModel()

            viewModel.type("000000")

            assertEquals(UnlockMessage.AttemptsLeft(1), viewModel.state.message)
        }

    private companion object {
        const val START = 1_000_000L
    }
}
