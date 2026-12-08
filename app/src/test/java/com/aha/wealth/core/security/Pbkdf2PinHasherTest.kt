package com.aha.wealth.core.security

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class Pbkdf2PinHasherTest {
    private val hasher = Pbkdf2PinHasher(iterations = 10)
    private val salt = ByteArray(16) { it.toByte() }

    private fun hex(bytes: ByteArray) = bytes.joinToString("") { "%02x".format(it) }

    @Test
    fun matchesTheKnownPbkdf2HmacSha256Vectors() {
        // RFC 7914 §11 / widely published PBKDF2-HMAC-SHA256 vectors: P = "password", S = "salt", dkLen = 32.
        assertEquals(
            "120fb6cffcf8b32c43e7225256c4f837a86548c92ccc35480805987cb70be17b",
            hex(hasher.hash("password", "salt".toByteArray(), 1)),
        )
        assertEquals(
            "ae4d0c95af6b46d32d0adff928f06dd02a303f8ef3c251dfd6e2d85a95474c43",
            hex(hasher.hash("password", "salt".toByteArray(), 2)),
        )
    }

    @Test
    fun samePinAndSaltGiveTheSameHash() {
        assertArrayEquals(hasher.hash("123456", salt, 10), hasher.hash("123456", salt, 10))
    }

    @Test
    fun aDifferentSaltGivesADifferentHash() {
        val other = ByteArray(16) { (it + 1).toByte() }
        assertFalse(hasher.hash("123456", salt, 10).contentEquals(hasher.hash("123456", other, 10)))
    }

    @Test
    fun aDifferentPinGivesADifferentHash() {
        assertFalse(hasher.hash("123456", salt, 10).contentEquals(hasher.hash("123457", salt, 10)))
    }

    @Test
    fun aDifferentIterationCountGivesADifferentHash() {
        assertFalse(hasher.hash("123456", salt, 10).contentEquals(hasher.hash("123456", salt, 11)))
    }

    @Test
    fun hashIs256BitsAndSaltIs16RandomBytes() {
        assertEquals(32, hasher.hash("123456", salt, 10).size)
        assertEquals(16, hasher.newSalt().size)
        assertFalse(hasher.newSalt().contentEquals(hasher.newSalt()))
    }

    @Test
    fun theDefaultIsOneHundredThousandRounds() {
        assertEquals(100_000, Pbkdf2PinHasher().iterations)
    }
}
