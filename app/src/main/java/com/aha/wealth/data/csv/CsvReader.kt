package com.aha.wealth.data.csv

import com.aha.wealth.domain.csvimport.CsvReadResult
import com.aha.wealth.domain.csvimport.CsvRow
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.CodingErrorAction

/**
 * Reads a CSV file as RFC 4180 (C1): strict UTF-8 with or without a BOM, `;` or `,` (whichever the header uses
 * more, `;` on a tie), quoted cells with `""` and line breaks inside. Rows whose cells are all blank are dropped.
 */
object CsvReader {
    private val BOM = Char(0xFEFF)
    private const val BUFFER_SIZE = 8 * 1024

    fun read(input: InputStream): CsvReadResult {
        val bytes = readAtMost(input, CsvReadResult.MAX_BYTES) ?: return CsvReadResult.TooLarge
        val text =
            try {
                Charsets.UTF_8
                    .newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes))
                    .toString()
                    .removePrefix(BOM.toString())
            } catch (_: CharacterCodingException) {
                return CsvReadResult.NotUtf8
            }
        return CsvReadResult.Table(parse(text, separatorOf(text)).filter { row -> row.cells.any { it.isNotBlank() } })
    }

    /** The whole stream, or null as soon as it passes [limit] bytes: a wrongly picked video must not fill memory. */
    private fun readAtMost(
        input: InputStream,
        limit: Int,
    ): ByteArray? {
        val bytes = ByteArrayOutputStream()
        val buffer = ByteArray(BUFFER_SIZE)
        while (true) {
            val count = input.read(buffer)
            if (count < 0) return bytes.toByteArray()
            bytes.write(buffer, 0, count)
            if (bytes.size() > limit) return null
        }
    }

    /** Counts `;` and `,` outside quotes in the first record. */
    private fun separatorOf(text: String): Char {
        var quoted = false
        var semicolons = 0
        var commas = 0
        for (c in text) {
            when {
                c == '"' -> quoted = !quoted
                quoted -> Unit
                c == '\n' || c == '\r' -> break
                c == ';' -> semicolons++
                c == ',' -> commas++
            }
        }
        return if (commas > semicolons) ',' else ';'
    }

    private fun parse(
        text: String,
        separator: Char,
    ): List<CsvRow> {
        val rows = mutableListOf<CsvRow>()
        val cells = mutableListOf<String>()
        val cell = StringBuilder()
        var line = 1
        var rowStart = 1
        var quoted = false
        var i = 0

        fun endRow() {
            cells += cell.toString()
            cell.clear()
            rows += CsvRow(rowStart, cells.toList())
            cells.clear()
        }
        while (i < text.length) {
            val c = text[i]
            if (quoted) {
                when {
                    c == '"' && text.getOrNull(i + 1) == '"' -> {
                        cell.append('"')
                        i++
                    }

                    c == '"' -> {
                        quoted = false
                    }

                    else -> {
                        if (c == '\n' || (c == '\r' && text.getOrNull(i + 1) != '\n')) line++
                        cell.append(c)
                    }
                }
            } else {
                when (c) {
                    '"' -> {
                        quoted = true
                    }

                    separator -> {
                        cells += cell.toString()
                        cell.clear()
                    }

                    '\r', '\n' -> {
                        if (c == '\r' && text.getOrNull(i + 1) == '\n') i++
                        endRow()
                        line++
                        rowStart = line
                    }

                    else -> {
                        cell.append(c)
                    }
                }
            }
            i++
        }
        if (cell.isNotEmpty() || cells.isNotEmpty()) endRow()
        return rows
    }
}
