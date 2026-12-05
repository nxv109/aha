package com.aha.wealth.domain.platform

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlatformValidationTest {
    @Test
    fun emptyName_isNameEmpty() {
        assertEquals(PlatformError.NameEmpty, PlatformValidation.validate(name = "", note = null))
    }

    @Test
    fun oneCharacterName_isValid() {
        assertNull(PlatformValidation.validate(name = "A", note = null))
    }

    @Test
    fun fiftyCharacterName_isValid() {
        assertNull(PlatformValidation.validate(name = "a".repeat(50), note = null))
    }

    @Test
    fun fiftyOneCharacterName_isNameTooLong() {
        assertEquals(PlatformError.NameTooLong, PlatformValidation.validate(name = "a".repeat(51), note = null))
    }

    @Test
    fun fiftyVietnameseCharactersTypedDecomposed_isValid() {
        val decomposed = "ế".repeat(50)

        assertNull(PlatformValidation.validate(name = decomposed, note = null))
    }

    @Test
    fun fiveHundredCharacterNote_isValid() {
        assertNull(PlatformValidation.validate(name = "Vietcombank", note = "n".repeat(500)))
    }

    @Test
    fun fiveHundredOneCharacterNote_isNoteTooLong() {
        assertEquals(
            PlatformError.NoteTooLong,
            PlatformValidation.validate(name = "Vietcombank", note = "n".repeat(501)),
        )
    }

    @Test
    fun noteLengthIgnoresSurroundingWhitespace() {
        assertNull(PlatformValidation.validate(name = "Vietcombank", note = "  " + "n".repeat(500) + "\n"))
    }

    @Test
    fun charCount_countsUserVisibleCharactersNotUtf16Units() {
        assertEquals(1, PlatformValidation.charCount("ế"))
        assertEquals(1, PlatformValidation.charCount("💰"))
    }
}
