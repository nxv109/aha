package com.aha.wealth.data.backup

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BackupCipherTest {
    private val cipher = BackupCipher()
    private val salt = ByteArray(16) { it.toByte() }
    private val nonce = ByteArray(12) { (it + 40).toByte() }

    @Test
    fun theDefaultNumberOfPbkdf2RoundsIs600000() {
        assertEquals(600_000, BackupCipher.DEFAULT_ITERATIONS)
    }

    @Test
    fun theKeyIs256BitsAndFollowsTheSaltAndPassword() {
        val key = cipher.deriveKey("mật khẩu dài", salt, 1_000)

        assertEquals(32, key.size)
        assertArrayEquals(key, cipher.deriveKey("mật khẩu dài", salt, 1_000))
        assertFalse(key.contentEquals(cipher.deriveKey("mật khẩu khác", salt, 1_000)))
        assertFalse(key.contentEquals(cipher.deriveKey("mật khẩu dài", ByteArray(16), 1_000)))
        assertFalse(key.contentEquals(cipher.deriveKey("mật khẩu dài", salt, 1_001)))
    }

    @Test
    fun theKeyMatchesAKnownPbkdf2HmacSha256Vector() {
        // RFC 7914 §11 test vector: P = "passwd", S = "salt", c = 1, dkLen = 64 (first 32 bytes used here).
        val key = cipher.deriveKey("passwd", "salt".toByteArray(), 1)

        assertEquals("55ac046e56e3089fec1691c22544b605f94185216dde0465e68b9d57c20dacbc", key.toHex())
    }

    @Test
    fun aPasswordTypedComposedOrDecomposedOpensTheSameKey() {
        val composed = "mật khẩu" // ậ and ẩ as single code points
        val decomposed = java.text.Normalizer.normalize(composed, java.text.Normalizer.Form.NFD)

        assertNotEquals(composed, decomposed)
        assertArrayEquals(cipher.deriveKey(composed, salt, 1_000), cipher.deriveKey(decomposed, salt, 1_000))
    }

    @Test
    fun sealedBytesOpenWithTheSameKeyNonceAndAad() {
        val key = cipher.deriveKey("abcdefgh", salt, 1_000)
        val sealed = cipher.seal(key, nonce, "xin chào".toByteArray(), byteArrayOf(1, 2))

        assertEquals("xin chào".toByteArray().size + 16, sealed.size)
        assertEquals("xin chào", String(cipher.open(key, nonce, sealed, byteArrayOf(1, 2))!!))
    }

    @Test
    fun anAlteredByteOrAadOrKeyFailsToOpen() {
        val key = cipher.deriveKey("abcdefgh", salt, 1_000)
        val sealed = cipher.seal(key, nonce, "data".toByteArray(), byteArrayOf(9))

        assertNull(cipher.open(key, nonce, sealed.copyOf().also { it[0] = (it[0] + 1).toByte() }, byteArrayOf(9)))
        assertNull(cipher.open(key, nonce, sealed, byteArrayOf(8)))
        assertNull(cipher.open(cipher.deriveKey("abcdefgx", salt, 1_000), nonce, sealed, byteArrayOf(9)))
        assertNull(cipher.open(key, nonce, sealed.copyOf(5), byteArrayOf(9)))
    }

    @Test
    fun saltsAndNoncesAreRandomAndTheRightLength() {
        assertEquals(16, cipher.newSalt().size)
        assertEquals(12, cipher.newNonce().size)
        assertFalse(cipher.newSalt().contentEquals(cipher.newSalt()))
        assertFalse(cipher.newNonce().contentEquals(cipher.newNonce()))
    }

    private fun ByteArray.toHex() = joinToString("") { "%02x".format(it) }
}
