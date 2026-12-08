package com.aha.wealth.domain.lock

import org.junit.Assert.assertEquals
import org.junit.Test

/** L4: 5 free tries, then 30 s, doubling each time, at most 15 minutes. */
class LockoutPolicyTest {
    @Test
    fun noLockForTheFirstFourWrongPins() {
        (0..4).forEach { assertEquals("after $it", 0L, LockoutPolicy.lockMillis(it)) }
    }

    @Test
    fun fifthWrongPinLocksForThirtySeconds() {
        assertEquals(30_000L, LockoutPolicy.lockMillis(5))
    }

    @Test
    fun everyLaterWrongPinDoublesTheLock() {
        assertEquals(60_000L, LockoutPolicy.lockMillis(6))
        assertEquals(120_000L, LockoutPolicy.lockMillis(7))
        assertEquals(240_000L, LockoutPolicy.lockMillis(8))
        assertEquals(480_000L, LockoutPolicy.lockMillis(9))
    }

    @Test
    fun lockStopsAtFifteenMinutes() {
        assertEquals(900_000L, LockoutPolicy.lockMillis(10))
        assertEquals(900_000L, LockoutPolicy.lockMillis(50))
        assertEquals(900_000L, LockoutPolicy.lockMillis(Int.MAX_VALUE))
    }
}
