package com.aha.wealth.domain.lock

/** A stored PIN: the PBKDF2 hash, its salt and the iteration count it was made with (L3). Never the PIN itself. */
class PinRecord(
    val hash: ByteArray,
    val salt: ByteArray,
    val iterations: Int,
)
