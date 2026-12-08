package com.aha.wealth.data.backup

import com.aha.wealth.domain.backup.BackupError
import com.aha.wealth.domain.backup.BackupHeader
import java.io.InputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import javax.inject.Inject

sealed interface BackupReadResult {
    class Opened(
        val header: BackupHeader,
        val body: ByteArray,
    ) : BackupReadResult

    data class Failed(
        val error: BackupError,
    ) : BackupReadResult
}

/**
 * Reads and writes format 1 of a `.aha` file: a clear header (88 bytes, the AAD of the body) then the AES-256-GCM
 * sealed SQLite snapshot. Layout: `AHAB` | format 1 | schema 2 | created 8 | rounds 4 | salt 16 |
 * key-check nonce 12 | key-check block 29 | body nonce 12 | body.
 */
class BackupFileFormat
    @Inject
    constructor(
        private val cipher: BackupCipher,
    ) {
        fun write(
            output: OutputStream,
            body: ByteArray,
            password: String,
            schemaVersion: Int,
            createdAt: Long,
        ) {
            val salt = cipher.newSalt()
            val key = cipher.deriveKey(password, salt, cipher.iterations)
            val keyCheckNonce = cipher.newNonce()
            val header =
                ByteBuffer
                    .allocate(HEADER_SIZE)
                    .put(MAGIC)
                    .put(FORMAT_VERSION)
                    .putShort(schemaVersion.toShort())
                    .putLong(createdAt)
                    .putInt(cipher.iterations)
                    .put(salt)
                    .put(keyCheckNonce)
                    .put(cipher.seal(key, keyCheckNonce, KEY_CHECK, NO_AAD))
                    .put(cipher.newNonce())
                    .array()
            output.write(header)
            output.write(cipher.seal(key, header.copyOfRange(BODY_NONCE_AT, HEADER_SIZE), body, header))
        }

        /** The clear header, or null when [input] does not start like a format 1 file. Needs no password. */
        fun readHeader(input: InputStream): BackupHeader? = parse(readUpTo(input, HEADER_SIZE))?.header

        fun read(
            input: InputStream,
            password: String,
        ): BackupReadResult {
            val bytes = input.readBytes()
            val parsed =
                parse(bytes.copyOf(minOf(bytes.size, HEADER_SIZE)))
                    ?: return BackupReadResult.Failed(BackupError.NotAhaFile)
            if (parsed.iterations !in 1..MAX_ITERATIONS) return BackupReadResult.Failed(BackupError.Corrupt)
            val key = cipher.deriveKey(password, parsed.salt, parsed.iterations)
            if (cipher.open(key, parsed.keyCheckNonce, parsed.keyCheck, NO_AAD)?.contentEquals(KEY_CHECK) != true) {
                return BackupReadResult.Failed(BackupError.WrongPassword)
            }
            val sealed = bytes.copyOfRange(HEADER_SIZE, bytes.size)
            val body =
                cipher.open(key, parsed.bodyNonce, sealed, parsed.raw)
                    ?: return BackupReadResult.Failed(BackupError.Corrupt)
            return BackupReadResult.Opened(parsed.header, body)
        }

        private class Parsed(
            val raw: ByteArray,
            val header: BackupHeader,
            val iterations: Int,
            val salt: ByteArray,
            val keyCheckNonce: ByteArray,
            val keyCheck: ByteArray,
            val bodyNonce: ByteArray,
        )

        private fun parse(raw: ByteArray): Parsed? {
            if (raw.size < HEADER_SIZE || !raw.copyOf(MAGIC.size).contentEquals(MAGIC) ||
                raw[FORMAT_AT] != FORMAT_VERSION
            ) {
                return null
            }
            val buffer = ByteBuffer.wrap(raw)
            val schemaVersion = buffer.getShort(SCHEMA_AT).toInt() and 0xFFFF
            return Parsed(
                raw = raw,
                header = BackupHeader(schemaVersion, buffer.getLong(CREATED_AT)),
                iterations = buffer.getInt(ITERATIONS_AT),
                salt = raw.copyOfRange(SALT_AT, KEY_CHECK_NONCE_AT),
                keyCheckNonce = raw.copyOfRange(KEY_CHECK_NONCE_AT, KEY_CHECK_AT),
                keyCheck = raw.copyOfRange(KEY_CHECK_AT, BODY_NONCE_AT),
                bodyNonce = raw.copyOfRange(BODY_NONCE_AT, HEADER_SIZE),
            )
        }

        private fun readUpTo(
            input: InputStream,
            size: Int,
        ): ByteArray {
            val buffer = ByteArray(size)
            var filled = 0
            while (filled < size) {
                val count = input.read(buffer, filled, size - filled)
                if (count < 0) break
                filled += count
            }
            return buffer.copyOf(filled)
        }

        companion object {
            private val MAGIC = "AHAB".toByteArray(Charsets.US_ASCII)
            private val KEY_CHECK = "aha-key-check".toByteArray(Charsets.US_ASCII)
            private val NO_AAD = ByteArray(0)
            private const val FORMAT_VERSION: Byte = 1
            private const val FORMAT_AT = 4
            private const val SCHEMA_AT = 5
            private const val CREATED_AT = 7
            private const val ITERATIONS_AT = 15
            private const val SALT_AT = 19
            private const val KEY_CHECK_NONCE_AT = SALT_AT + BackupCipher.SALT_SIZE
            private const val KEY_CHECK_AT = KEY_CHECK_NONCE_AT + BackupCipher.NONCE_SIZE
            private const val BODY_NONCE_AT = KEY_CHECK_AT + 13 + BackupCipher.TAG_SIZE
            const val HEADER_SIZE = BODY_NONCE_AT + BackupCipher.NONCE_SIZE
            private const val MAX_ITERATIONS = 10_000_000
        }
    }
