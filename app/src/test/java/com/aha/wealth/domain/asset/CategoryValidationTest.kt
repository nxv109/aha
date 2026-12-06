package com.aha.wealth.domain.asset

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CategoryValidationTest {
    @Test
    fun aNameHasOneToThirtyCharactersAfterNormalizing() {
        assertNull(CategoryValidation.nameError("ạ".repeat(30)))
        assertEquals(CategoryError.NameTooLong, CategoryValidation.nameError("ạ".repeat(31)))
        assertEquals(CategoryError.NameEmpty, CategoryValidation.nameError(""))
        assertEquals(CategoryError.NameEmpty, CategoryValidation.nameError("   "))
        assertNull(CategoryValidation.nameError("  Tiền   điện tử  "))
    }
}
