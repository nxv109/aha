package com.aha.wealth.data.backup

import com.aha.wealth.domain.backup.BackupError
import com.aha.wealth.domain.backup.BackupHeader
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

class BackupFileFormatTest {
    private val format = BackupFileFormat(BackupCipher(iterations = 1_000))
    private val body = ByteArray(5_000) { (it * 31).toByte() }
    private val password = "mật khẩu 123"

    private fun written(
        data: ByteArray = body,
        pw: String = password,
        schemaVersion: Int = 8,
        createdAt: Long = 1_765_000_000_000L,
    ): ByteArray =
        ByteArrayOutputStream()
            .also { format.write(it, data, pw, schemaVersion, createdAt) }
            .toByteArray()

    private fun read(
        bytes: ByteArray,
        pw: String = password,
    ) = format.read(ByteArrayInputStream(bytes), pw)

    @Test
    fun theFileStartsWithTheMagicAndTheFormatVersion() {
        val file = written()

        assertEquals("AHAB", String(file, 0, 4, Charsets.US_ASCII))
        assertEquals(1, file[4].toInt())
        assertEquals(BackupFileFormat.HEADER_SIZE + body.size + 16, file.size)
    }

    @Test
    fun theHeaderCarriesTheSchemaVersionAndCreationTimeInTheClear() {
        val file = written(schemaVersion = 258, createdAt = 0x0102030405060708L)

        assertEquals(1, file[5].toInt())
        assertEquals(2, file[6].toInt())
        assertArrayEquals(byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8), file.copyOfRange(7, 15))
        assertEquals(
            1_000,
            java.nio.ByteBuffer
                .wrap(file, 15, 4)
                .int,
        )
    }

    @Test
    fun readHeaderNeedsNoPassword() {
        val header = format.readHeader(ByteArrayInputStream(written(schemaVersion = 7, createdAt = 42L)))

        assertEquals(BackupHeader(schemaVersion = 7, createdAt = 42L), header)
    }

    @Test
    fun whatIsWrittenIsReadBackWithTheHeaderAndBody() {
        val result = read(written())

        assertTrue(result is BackupReadResult.Opened)
        result as BackupReadResult.Opened
        assertEquals(BackupHeader(schemaVersion = 8, createdAt = 1_765_000_000_000L), result.header)
        assertArrayEquals(body, result.body)
    }

    @Test
    fun readingUsesTheRoundsStoredInTheFileNotTheReadersDefault() {
        val file = written()

        val result = BackupFileFormat(BackupCipher()).read(ByteArrayInputStream(file), password)

        assertTrue(result is BackupReadResult.Opened)
    }

    @Test
    fun anEmptyBodyRoundTrips() {
        val result = read(written(data = ByteArray(0)))

        assertArrayEquals(ByteArray(0), (result as BackupReadResult.Opened).body)
    }

    @Test
    fun aVietnamesePasswordWorksWhicheverWayItIsTyped() {
        val composed = "mật khẩu dài"
        val decomposed = java.text.Normalizer.normalize(composed, java.text.Normalizer.Form.NFD)

        val result = read(written(pw = composed), pw = decomposed)

        assertTrue(result is BackupReadResult.Opened)
    }

    @Test
    fun aWrongPasswordIsReportedBeforeTheBodyIsLookedAt() {
        assertEquals(BackupReadResult.Failed(BackupError.WrongPassword), read(written(), pw = "sai mật khẩu"))
    }

    @Test
    fun aWrongPasswordIsStillWrongWhenTheBodyIsAlsoDamaged() {
        val file = written().also { it[it.size - 1] = (it[it.size - 1] + 1).toByte() }

        assertEquals(BackupReadResult.Failed(BackupError.WrongPassword), read(file, pw = "sai mật khẩu"))
    }

    @Test
    fun anAlteredBodyByteIsCorrupt() {
        val file =
            written().also {
                it[BackupFileFormat.HEADER_SIZE + 100] =
                    (it[BackupFileFormat.HEADER_SIZE + 100] + 1).toByte()
            }

        assertEquals(BackupReadResult.Failed(BackupError.Corrupt), read(file))
    }

    @Test
    fun aTruncatedBodyIsCorrupt() {
        val file = written()

        assertEquals(BackupReadResult.Failed(BackupError.Corrupt), read(file.copyOf(file.size - 1)))
        assertEquals(BackupReadResult.Failed(BackupError.Corrupt), read(file.copyOf(BackupFileFormat.HEADER_SIZE)))
        assertEquals(BackupReadResult.Failed(BackupError.Corrupt), read(file.copyOf(file.size / 2)))
    }

    @Test
    fun anAlteredHeaderByteOutsideTheKeyMaterialMakesTheBodyCorrupt() {
        // Bytes 5..14: schema version and creation time. The header is the AAD of the body, so any change breaks it.
        for (index in 5..14) {
            val file = written().also { it[index] = (it[index] + 1).toByte() }

            assertEquals("byte $index", BackupReadResult.Failed(BackupError.Corrupt), read(file))
        }
    }

    @Test
    fun anAlteredBodyNonceIsCorrupt() {
        val nonceStart = BackupFileFormat.HEADER_SIZE - 12
        val file = written().also { it[nonceStart] = (it[nonceStart] + 1).toByte() }

        assertEquals(BackupReadResult.Failed(BackupError.Corrupt), read(file))
    }

    @Test
    fun anAlteredSaltOrKeyCheckBlockLooksLikeAWrongPassword() {
        // The key is derived from these bytes, so a change cannot be told apart from a wrong password.
        for (index in listOf(19, 34, 35, 70)) {
            val file = written().also { it[index] = (it[index] + 1).toByte() }

            assertEquals("byte $index", BackupReadResult.Failed(BackupError.WrongPassword), read(file))
        }
    }

    @Test
    fun aFileShorterThanTheHeaderIsNotAnAhaFile() {
        assertNull(format.readHeader(ByteArrayInputStream(byteArrayOf(1, 2, 3))))
        assertEquals(BackupReadResult.Failed(BackupError.NotAhaFile), read(byteArrayOf(1, 2, 3)))
        assertEquals(BackupReadResult.Failed(BackupError.NotAhaFile), read(ByteArray(0)))
        assertEquals(
            BackupReadResult.Failed(BackupError.NotAhaFile),
            read(
                written().copyOf(BackupFileFormat.HEADER_SIZE - 1),
            ),
        )
    }

    @Test
    fun aSpreadsheetIsNotAnAhaFile() {
        val xlsx = byteArrayOf(0x50, 0x4B, 0x03, 0x04) + ByteArray(5_000) { 3 }

        assertNull(format.readHeader(ByteArrayInputStream(xlsx)))
        assertEquals(BackupReadResult.Failed(BackupError.NotAhaFile), read(xlsx))
    }

    @Test
    fun anUnknownFormatVersionIsNotAnAhaFile() {
        val file = written().also { it[4] = 2 }

        assertNull(format.readHeader(ByteArrayInputStream(file)))
        assertEquals(BackupReadResult.Failed(BackupError.NotAhaFile), read(file))
    }

    @Test
    fun aHeaderAskingForAbsurdRoundsIsRefusedWithoutRunningThem() {
        val file =
            written().also {
                java.nio.ByteBuffer
                    .wrap(it, 15, 4)
                    .putInt(Int.MAX_VALUE)
            }

        assertEquals(BackupReadResult.Failed(BackupError.Corrupt), read(file))
    }

    @Test
    fun twoFilesFromTheSameInputsDiffer() {
        assertTrue(!written().contentEquals(written()))
    }
}
