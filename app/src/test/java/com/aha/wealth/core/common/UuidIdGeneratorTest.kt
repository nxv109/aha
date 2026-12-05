package com.aha.wealth.core.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import java.util.UUID

class UuidIdGeneratorTest {
    @Test
    fun newId_isAValidUuidString() {
        val id = UuidIdGenerator().newId()

        assertEquals(id, UUID.fromString(id).toString())
    }

    @Test
    fun newId_differsBetweenCalls() {
        val generator = UuidIdGenerator()

        assertNotEquals(generator.newId(), generator.newId())
    }
}
