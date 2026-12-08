package com.aha.wealth.domain.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** R1 of F-019: which `update_reminder_days` values turn the reminder on, and what a missing one means. */
class UpdateReminderDaysTest {
    @Test
    fun aMissingValueIsThirtyDays() {
        assertEquals(30, UpdateReminderDays.parse(null))
    }

    @Test
    fun zeroTurnsTheReminderOff() {
        assertEquals(0, UpdateReminderDays.parse("0"))
    }

    @Test
    fun eachOfferedChoiceIsKept() {
        assertEquals(listOf(14, 30, 45, 60), listOf("14", "30", "45", "60").map(UpdateReminderDays::parse))
    }

    @Test
    fun aValueThatIsNotOfferedFallsBackToThirtyDays() {
        assertEquals(30, UpdateReminderDays.parse("7"))
        assertEquals(30, UpdateReminderDays.parse("abc"))
        assertEquals(30, UpdateReminderDays.parse("-14"))
    }

    @Test
    fun onlyZeroAndTheChoicesAreValid() {
        assertTrue(UpdateReminderDays.isValid(0))
        assertTrue(UpdateReminderDays.isValid(45))
        assertFalse(UpdateReminderDays.isValid(7))
    }
}
