package com.aha.wealth.domain.lock

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExternalFlowGuardTest {
    private val guard = ExternalFlowGuard()

    @Test
    fun isNotInProgressUntilItBegins() {
        assertFalse(guard.inProgress)
    }

    @Test
    fun isInProgressBetweenBeginAndEnd() {
        guard.begin()
        assertTrue(guard.inProgress)

        guard.end()
        assertFalse(guard.inProgress)
    }

    @Test
    fun endingWithoutBeginningDoesNothing() {
        guard.end()

        assertFalse(guard.inProgress)
    }
}
