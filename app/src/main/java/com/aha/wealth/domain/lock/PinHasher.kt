package com.aha.wealth.domain.lock

interface PinHasher {
    /** The iteration count used for a PIN hashed today. Stored with the PIN so older hashes still verify (L3). */
    val iterations: Int

    fun newSalt(): ByteArray

    fun hash(
        pin: String,
        salt: ByteArray,
        iterations: Int,
    ): ByteArray
}
