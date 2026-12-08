package com.aha.wealth.domain.lock

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertThrows
import org.junit.Test

/** L3 (salted hash, never the PIN) and L11 (`lock_setup_at` only the first time). */
class SetPinUseCaseTest {
    private val settings = InMemoryDeviceSettings()
    private val clock = MutableClock(now = 5_000L)
    private val hasher = fastHasher()
    private val setPin = SetPinUseCase(settings, hasher, clock, Dispatchers.Unconfined)

    @Test
    fun storesAHashOfThePinWithItsSaltAndIterations() =
        runTest {
            setPin("123456")

            val record = assertNotNull(settings.pin).let { settings.pin!! }
            assertEquals(hasher.iterations, record.iterations)
            assertEquals(16, record.salt.size)
            assertArrayEquals(hasher.hash("123456", record.salt, record.iterations), record.hash)
        }

    @Test
    fun neverStoresThePinItself() =
        runTest {
            setPin("123456")

            val record = settings.pin!!
            assertFalse(record.hash.contentEquals("123456".toByteArray()))
            assertFalse(record.salt.contentEquals("123456".toByteArray()))
        }

    @Test
    fun everySetUsesANewSalt() =
        runTest {
            setPin("123456")
            val first = settings.pin!!.salt

            setPin("123456")

            assertFalse(first.contentEquals(settings.pin!!.salt))
        }

    @Test
    fun recordsTheFirstSetupTimeOnly() =
        runTest {
            setPin("123456")
            assertEquals(5_000L, settings.lockSetupAt)

            clock.now = 9_000L
            setPin("654321")

            assertEquals(5_000L, settings.lockSetupAt)
        }

    @Test
    fun clearsFailedAttemptsAndLockout() =
        runTest {
            settings.failedAttempts = 7
            settings.lockoutUntil = 99_999L

            setPin("123456")

            assertEquals(0, settings.failedAttempts)
            assertEquals(0L, settings.lockoutUntil)
        }

    @Test
    fun rejectsAPinThatIsNotSixDigitsAndStoresNothing() =
        runTest {
            assertThrows(IllegalArgumentException::class.java) { kotlinx.coroutines.runBlocking { setPin("12345") } }

            assertEquals(null, settings.pin)
            assertEquals(0L, settings.lockSetupAt)
        }
}
