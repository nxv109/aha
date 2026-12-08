package com.aha.wealth.domain.lock

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class PinEntryTest {
    private fun type(vararg digits: Int) = digits.fold(PinEntry()) { entry, digit -> entry.add(digit) }

    @Test
    fun startsEmpty() {
        assertEquals(0, PinEntry().length)
        assertFalse(PinEntry().isComplete)
    }

    @Test
    fun addingDigitsBuildsTheEntryInOrder() {
        val entry = type(1, 2, 3)

        assertEquals("123", entry.digits)
        assertEquals(3, entry.length)
        assertFalse(entry.isComplete)
    }

    @Test
    fun sixDigitsCompleteTheEntry() {
        assertTrue(type(1, 2, 3, 4, 5, 6).isComplete)
        assertFalse(type(1, 2, 3, 4, 5).isComplete)
    }

    @Test
    fun aSeventhDigitIsIgnored() {
        val entry = type(1, 2, 3, 4, 5, 6, 7)

        assertEquals("123456", entry.digits)
    }

    @Test
    fun deleteRemovesTheLastDigitAndDoesNothingWhenEmpty() {
        assertEquals("12", type(1, 2, 3).delete().digits)
        assertEquals("", PinEntry().delete().digits)
    }

    @Test
    fun aDigitOutsideZeroToNineIsRejected() {
        assertThrows(IllegalArgumentException::class.java) { PinEntry().add(10) }
        assertThrows(IllegalArgumentException::class.java) { PinEntry().add(-1) }
    }
}
