package com.aha.wealth.domain.lock

import com.aha.wealth.core.security.Pbkdf2PinHasher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

/** L4: wrong-PIN counting, lockout and its persistence. */
class VerifyPinUseCaseTest {
    private val settings = InMemoryDeviceSettings()
    private val clock = MutableClock(now = 1_000_000L)
    private val hasher = fastHasher()

    private fun verifyPin(h: Pbkdf2PinHasher = hasher) = VerifyPinUseCase(settings, h, clock, Dispatchers.Unconfined)

    private suspend fun givenPin(pin: String) = SetPinUseCase(settings, hasher, clock, Dispatchers.Unconfined)(pin)

    private suspend fun wrong(times: Int): VerifyResult {
        var result: VerifyResult = VerifyResult.Success
        repeat(times) { result = verifyPin()("000000") }
        return result
    }

    @Test
    fun correctPinSucceedsAndClearsTheCounters() =
        runTest {
            givenPin("123456")
            settings.failedAttempts = 3

            assertEquals(VerifyResult.Success, verifyPin()("123456"))
            assertEquals(0, settings.failedAttempts)
            assertEquals(0L, settings.lockoutUntil)
        }

    @Test
    fun wrongPinCountsDownTheFreeAttempts() =
        runTest {
            givenPin("123456")

            val first = verifyPin()("000000") as VerifyResult.Wrong
            assertEquals(1, first.failedAttempts)
            assertEquals(4, first.attemptsLeft)
            assertEquals(0L, first.lockedForMillis)

            val fourth = wrong(3) as VerifyResult.Wrong
            assertEquals(4, fourth.failedAttempts)
            assertEquals(1, fourth.attemptsLeft)
            assertEquals(0L, fourth.lockedForMillis)
            assertEquals(0L, settings.lockoutUntil)
        }

    @Test
    fun fifthWrongPinLocksForThirtySeconds() =
        runTest {
            givenPin("123456")

            val fifth = wrong(5) as VerifyResult.Wrong

            assertEquals(30_000L, fifth.lockedForMillis)
            assertEquals(0, fifth.attemptsLeft)
            assertEquals(1_030_000L, settings.lockoutUntil)
        }

    @Test
    fun duringTheLockNothingIsCheckedNotEvenTheRightPin() =
        runTest {
            givenPin("123456")
            wrong(5)
            clock.now += 10_000L

            assertEquals(VerifyResult.LockedOut(remainingMillis = 20_000L), verifyPin()("123456"))
            assertEquals(5, settings.failedAttempts)
        }

    @Test
    fun theLockSurvivesRecreatingTheUseCase() =
        runTest {
            givenPin("123456")
            wrong(5)

            val afterRestart = VerifyPinUseCase(settings, hasher, clock, Dispatchers.Unconfined)

            assertEquals(VerifyResult.LockedOut(remainingMillis = 30_000L), afterRestart("123456"))
        }

    @Test
    fun sixthWrongPinAfterTheLockExpiresLocksForOneMinute() =
        runTest {
            givenPin("123456")
            wrong(5)
            clock.now += 30_000L

            val sixth = verifyPin()("000000") as VerifyResult.Wrong

            assertEquals(6, sixth.failedAttempts)
            assertEquals(60_000L, sixth.lockedForMillis)
        }

    @Test
    fun rightPinAfterTheLockExpiresUnlocksAndResets() =
        runTest {
            givenPin("123456")
            wrong(5)
            clock.now += 30_000L

            assertEquals(VerifyResult.Success, verifyPin()("123456"))
            assertEquals(0, settings.failedAttempts)
            assertEquals(0L, settings.lockoutUntil)
        }

    @Test
    fun aPinHashedWithAnOlderIterationCountStillVerifies() =
        runTest {
            givenPin("123456")
            val moreRounds = Pbkdf2PinHasher(iterations = 25)

            assertEquals(VerifyResult.Success, verifyPin(moreRounds)("123456"))
        }
}
