package com.aha.wealth.domain.lock

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** L2: a PIN is exactly six digits 0–9. */
class PinRulesTest {
    @Test
    fun sixDigitsAreValid() {
        assertTrue(PinRules.isValid("123456"))
        assertTrue(PinRules.isValid("000000"))
    }

    @Test
    fun fiveOrSevenDigitsAreNotValid() {
        assertFalse(PinRules.isValid("12345"))
        assertFalse(PinRules.isValid("1234567"))
        assertFalse(PinRules.isValid(""))
    }

    @Test
    fun lettersAndSpacesAreNotValid() {
        assertFalse(PinRules.isValid("12345a"))
        assertFalse(PinRules.isValid("12 456"))
    }

    @Test
    fun digitsFromOtherScriptsAreNotValid() {
        assertFalse(PinRules.isValid("١٢٣٤٥٦"))
    }
}
