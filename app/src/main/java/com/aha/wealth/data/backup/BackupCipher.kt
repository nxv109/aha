package com.aha.wealth.data.backup

import java.security.GeneralSecurityException
import java.security.SecureRandom
import java.text.Normalizer
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * PBKDF2WithHmacSHA256 key derivation and AES-256-GCM. Nothing here logs or keeps a password, salt or key (B13).
 * [iterations] is injectable so tests do not pay for 600,000 rounds.
 */
class BackupCipher(
    val iterations: Int = DEFAULT_ITERATIONS,
    private val random: SecureRandom = SecureRandom(),
) {
    fun newSalt(): ByteArray = random.randomBytes(SALT_SIZE)

    fun newNonce(): ByteArray = random.randomBytes(NONCE_SIZE)

    /**
     * 256-bit key from the UTF-8 bytes of [password]. The password is put in NFC first, so a Vietnamese password
     * typed with composed or decomposed diacritics opens the same file.
     */
    fun deriveKey(
        password: String,
        salt: ByteArray,
        iterations: Int,
    ): ByteArray {
        val spec =
            PBEKeySpec(Normalizer.normalize(password, Normalizer.Form.NFC).toCharArray(), salt, iterations, KEY_BITS)
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    fun seal(
        key: ByteArray,
        nonce: ByteArray,
        plaintext: ByteArray,
        aad: ByteArray,
    ): ByteArray = gcm(Cipher.ENCRYPT_MODE, key, nonce, aad).doFinal(plaintext)

    /** The plaintext, or null when the tag does not match (wrong key, altered bytes or altered [aad]). */
    fun open(
        key: ByteArray,
        nonce: ByteArray,
        sealed: ByteArray,
        aad: ByteArray,
    ): ByteArray? =
        try {
            gcm(Cipher.DECRYPT_MODE, key, nonce, aad).doFinal(sealed)
        } catch (_: GeneralSecurityException) {
            null
        }

    private fun gcm(
        mode: Int,
        key: ByteArray,
        nonce: ByteArray,
        aad: ByteArray,
    ): Cipher =
        Cipher.getInstance("AES/GCM/NoPadding").apply {
            init(mode, SecretKeySpec(key, "AES"), GCMParameterSpec(TAG_BITS, nonce))
            updateAAD(aad)
        }

    private fun SecureRandom.randomBytes(size: Int) = ByteArray(size).also { nextBytes(it) }

    companion object {
        const val DEFAULT_ITERATIONS = 600_000
        const val SALT_SIZE = 16
        const val NONCE_SIZE = 12
        const val TAG_SIZE = 16
        private const val KEY_BITS = 256
        private const val TAG_BITS = TAG_SIZE * 8
    }
}
