package com.aha.wealth.domain.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** B2: at least 8 characters, typed twice, no upper limit, no character classes. */
class PasswordRulesTest {
    @Test
    fun sevenCharactersIsTooShort() {
        assertEquals(PasswordProblem.TooShort, PasswordRules.check("1234567", "1234567"))
        assertFalse(PasswordRules.isValid("1234567"))
    }

    @Test
    fun eightCharactersIsEnough() {
        assertNull(PasswordRules.check("12345678", "12345678"))
        assertTrue(PasswordRules.isValid("12345678"))
    }

    @Test
    fun twoDifferentEntriesAreAMismatch() {
        assertEquals(PasswordProblem.Mismatch, PasswordRules.check("12345678", "12345679"))
    }

    @Test
    fun aShortPasswordIsReportedBeforeAMismatch() {
        assertEquals(PasswordProblem.TooShort, PasswordRules.check("short", "other"))
    }

    @Test
    fun noUpperLimitAndNoCharacterClassesAreRequired() {
        val long = "a".repeat(10_000)

        assertNull(PasswordRules.check(long, long))
        assertNull(PasswordRules.check("        ", "        "))
    }

    @Test
    fun lengthCountsCharactersNotUtf16Units() {
        // Seven emoji are 14 UTF-16 units but still seven characters.
        val emoji = "😀".repeat(7)

        assertEquals(PasswordProblem.TooShort, PasswordRules.check(emoji, emoji))
        assertNull(PasswordRules.check("$emoji😀", "$emoji😀"))
    }

    @Test
    fun vietnameseDiacriticsCountAsOneCharacterEachWhicheverWayTheyAreTyped() {
        val decomposed = java.text.Normalizer.normalize("ậnậnậnận", java.text.Normalizer.Form.NFD)

        assertNull(PasswordRules.check(decomposed, decomposed))
    }

    @Test
    fun anEmptyPasswordIsTooShort() {
        assertEquals(PasswordProblem.TooShort, PasswordRules.check("", ""))
    }
}
