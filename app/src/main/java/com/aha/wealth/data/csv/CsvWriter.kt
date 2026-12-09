package com.aha.wealth.data.csv

import java.io.OutputStream

/** Writes CSV the way Excel in Vietnamese opens it: UTF-8 with a BOM, `;` between cells, CRLF after each row. */
object CsvWriter {
    private val BOM = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte())

    fun write(
        output: OutputStream,
        rows: List<List<String>>,
    ) {
        output.write(BOM)
        val text =
            rows.joinToString(
                separator = "",
            ) { row -> row.joinToString(";", postfix = "\r\n", transform = ::quote) }
        output.write(text.toByteArray(Charsets.UTF_8))
        output.flush()
    }

    private fun quote(cell: String): String =
        if (cell.any { it == ';' || it == '"' || it == '\n' || it == '\r' }) {
            "\"" + cell.replace("\"", "\"\"") + "\""
        } else {
            cell
        }
}
