package com.aha.wealth.domain.lock

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** L12: the lock goes off only for the right current PIN, and a wrong one counts toward L4. */
class TurnOffLockUseCaseTest {
    private val settings = InMemoryDeviceSettings()
    private val clock = MutableClock(now = 1_000_000L)
    private val hasher = fastHasher()
    private val verify = VerifyPinUseCase(settings, hasher, clock, Dispatchers.Unconfined)
    private val turnOff = TurnOffLockUseCase(settings, verify)

    private suspend fun givenPin(pin: String = "123456") =
        SetPinUseCase(settings, hasher, clock, Dispatchers.Unconfined)(pin)

    @Test
    fun theRightPinTurnsTheLockAndTheFingerprintOff() =
        runTest {
            givenPin()
            settings.biometricEnabled = true

            assertEquals(VerifyResult.Success, turnOff("123456"))

            assertFalse(settings.lockEnabled)
            assertFalse(settings.biometricEnabled)
        }

    @Test
    fun thePinIsKeptSoTheLockCanComeBackWithoutANewOne() =
        runTest {
            givenPin()
            val before = settings.pin

            turnOff("123456")

            assertEquals(before, settings.pin)
        }

    @Test
    fun aWrongPinLeavesTheLockOnAndCountsAnAttempt() =
        runTest {
            givenPin()
            settings.biometricEnabled = true

            val result = turnOff("000000")

            assertTrue(result is VerifyResult.Wrong)
            assertTrue(settings.lockEnabled)
            assertTrue(settings.biometricEnabled)
            assertEquals(1, settings.failedAttempts)
        }

    @Test
    fun duringALockoutEvenTheRightPinDoesNotTurnItOff() =
        runTest {
            givenPin()
            repeat(5) { turnOff("000000") }

            val result = turnOff("123456")

            assertTrue(result is VerifyResult.LockedOut)
            assertTrue(settings.lockEnabled)
        }
}
