package com.aha.wealth.core.security

import com.aha.wealth.domain.lock.PinHasher
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import javax.inject.Inject

class Pbkdf2PinHasher(
    override val iterations: Int,
) : PinHasher {
    @Inject
    constructor() : this(DEFAULT_ITERATIONS)

    private val random = SecureRandom()

    override fun newSalt(): ByteArray = ByteArray(SALT_BYTES).also(random::nextBytes)

    override fun hash(
        pin: String,
        salt: ByteArray,
        iterations: Int,
    ): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, iterations, KEY_BITS)
        try {
            return SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    companion object {
        /** Spec F-018 A4: 100,000 rounds; measured on a mid-range device in T13. */
        const val DEFAULT_ITERATIONS = 100_000
        private const val ALGORITHM = "PBKDF2WithHmacSHA256"
        private const val SALT_BYTES = 16
        private const val KEY_BITS = 256
    }
}
