package com.aha.wealth.presentation.lock

import com.aha.wealth.core.common.Clock
import com.aha.wealth.domain.lock.ExternalFlowGuard
import com.aha.wealth.domain.lock.InMemoryDeviceSettings
import com.aha.wealth.domain.lock.SetPinUseCase
import com.aha.wealth.domain.lock.VerifyPinUseCase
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

/** L2 and L4 on the lock screen. The clock follows the test's virtual time, so a countdown can be advanced. */
@OptIn(ExperimentalCoroutinesApi::class)
class UnlockViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val settings = InMemoryDeviceSettings()
    private val hasher = fastHasher()
    private val clock =
        object : Clock {
            override fun nowMillis() = START + mainDispatcherRule.dispatcher.scheduler.currentTime
        }

    private fun newViewModel() =
        UnlockViewModel(
            VerifyPinUseCase(settings, hasher, clock, Dispatchers.Unconfined),
            settings,
            clock,
            FakeBiometricAvailability(),
            BiometricPromptLauncher(FakeSystemBiometricPrompt(), ExternalFlowGuard()),
        )

    private fun givenPin(pin: String = "123456") =
        runBlocking {
            SetPinUseCase(settings, hasher, clock, Dispatchers.Unconfined)(pin)
        }

    private fun TestScope.advance(millis: Long) {
        advanceTimeBy(millis)
        runCurrent()
    }

    private fun UnlockViewModel.type(pin: String) = pin.forEach { onDigit(it.digitToInt()) }

    private val UnlockViewModel.state get() = uiState.value

    @Test
    fun startsWithNothingTypedAndNoError() {
        givenPin()

        assertEquals(UnlockUiState(), newViewModel().state)
    }

    @Test
    fun theRightPinUnlocks() {
        givenPin()
        val viewModel = newViewModel()

        viewModel.type("123456")

        assertTrue(viewModel.state.isUnlocked)
        assertEquals(0, settings.failedAttempts)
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
    fun aWrongPinClearsTheDotsAndCountsDownTheTries() {
        givenPin()
        val viewModel = newViewModel()

        viewModel.type("000000")

        assertEquals(0, viewModel.state.entered)
        assertEquals(UnlockMessage.AttemptsLeft(4), viewModel.state.message)
        assertEquals(1, viewModel.state.errorCount)
        assertFalse(viewModel.state.isUnlocked)
    }

    @Test
    fun theFourthWrongPinLeavesOneTry() {
        givenPin()
        val viewModel = newViewModel()

        repeat(4) { viewModel.type("000000") }

        assertEquals(UnlockMessage.AttemptsLeft(1), viewModel.state.message)
        assertEquals(0, viewModel.state.lockedSeconds)
    }

    @Test
    fun theFifthWrongPinLocksThePadForThirtySecondsWithNoMessage() {
        givenPin()
        val viewModel = newViewModel()

        repeat(5) { viewModel.type("000000") }

        assertEquals(30, viewModel.state.lockedSeconds)
        assertNull(viewModel.state.message)
    }

    @Test
    fun digitsAreIgnoredWhileLockedEvenTheRightPin() {
        givenPin()
        val viewModel = newViewModel()
        repeat(5) { viewModel.type("000000") }

        viewModel.type("123456")

        assertFalse(viewModel.state.isUnlocked)
        assertEquals(0, viewModel.state.entered)
    }

    @Test
    fun theCountdownTicksEverySecondThenFreesThePadWithAPlainWrongMessage() =
        runTest {
            givenPin()
            val viewModel = newViewModel()
            repeat(5) { viewModel.type("000000") }

            advance(10_000)
            assertEquals(20, viewModel.state.lockedSeconds)

            advance(20_000)
            assertEquals(0, viewModel.state.lockedSeconds)
            assertEquals(UnlockMessage.Wrong, viewModel.state.message)
        }

    @Test
    fun theRightPinUnlocksAfterTheLockEnds() =
        runTest {
            givenPin()
            val viewModel = newViewModel()
            repeat(5) { viewModel.type("000000") }
            advance(30_000)

            viewModel.type("123456")

            assertTrue(viewModel.state.isUnlocked)
        }

    @Test
    fun theSixthWrongPinAfterTheLockLocksForAMinute() =
        runTest {
            givenPin()
            val viewModel = newViewModel()
            repeat(5) { viewModel.type("000000") }
            advance(30_000)

            viewModel.type("000000")

            assertEquals(60, viewModel.state.lockedSeconds)
        }

    @Test
    fun aLockoutStillRunningWhenTheScreenIsRebuiltKeepsCountingDown() =
        runTest {
            givenPin()
            repeat(5) { newViewModel().type("000000") }
            advance(10_000)

            val afterRestart = newViewModel()
            assertEquals(20, afterRestart.state.lockedSeconds)

            advance(5_000)
            assertEquals(15, afterRestart.state.lockedSeconds)
        }

    @Test
    fun aPartOfASecondLeftShowsAsAWholeSecond() =
        runTest {
            givenPin()
            repeat(5) { newViewModel().type("000000") }
            advance(29_500)

            assertEquals(1, newViewModel().state.lockedSeconds)
        }

    private companion object {
        const val START = 1_000_000L
    }
}
