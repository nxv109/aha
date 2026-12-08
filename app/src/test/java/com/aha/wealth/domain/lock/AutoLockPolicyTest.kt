package com.aha.wealth.domain.lock

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** L5 at the edges of all three thresholds. */
class AutoLockPolicyTest {
    @Test
    fun immediateLocksOnEveryReturn() {
        assertTrue(AutoLockPolicy.shouldLock(AutoLock.IMMEDIATE, 0))
        assertTrue(AutoLockPolicy.shouldLock(AutoLock.IMMEDIATE, 1))
    }

    @Test
    fun oneMinuteLocksFromSixtySecondsOn() {
        assertFalse(AutoLockPolicy.shouldLock(AutoLock.ONE_MINUTE, 59_999))
        assertTrue(AutoLockPolicy.shouldLock(AutoLock.ONE_MINUTE, 60_000))
    }

    @Test
    fun fiveMinutesLocksFromThreeHundredSecondsOn() {
        assertFalse(AutoLockPolicy.shouldLock(AutoLock.FIVE_MINUTES, 299_999))
        assertTrue(AutoLockPolicy.shouldLock(AutoLock.FIVE_MINUTES, 300_000))
    }
}
