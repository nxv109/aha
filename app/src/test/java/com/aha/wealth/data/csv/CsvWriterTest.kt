package com.aha.wealth.data.csv

import com.aha.wealth.domain.csvimport.CsvReadResult
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.ByteArrayOutputStream

class CsvWriterTest {
    private fun write(rows: List<List<String>>): ByteArray =
        ByteArrayOutputStream().also { CsvWriter.write(it, rows) }.toByteArray()

    @Test
    fun aFileStartsWithTheByteOrderMarkAndEndsEachRowWithCrlf() {
        val bytes = write(listOf(listOf("Tên", "Nhóm"), listOf("FPT", "Cổ phiếu")))

        assertEquals(listOf(0xEF, 0xBB, 0xBF), bytes.take(3).map { it.toInt() and 0xFF })
        assertEquals("Tên;Nhóm\r\nFPT;Cổ phiếu\r\n", bytes.drop(3).toByteArray().toString(Charsets.UTF_8))
    }

    @Test
    fun cellsWithSeparatorsQuotesOrLineBreaksAreQuoted() {
        val text =
            write(
                listOf(listOf("a;b", "say \"hi\"", "one\ntwo", "plain")),
            ).drop(3).toByteArray().toString(Charsets.UTF_8)

        assertEquals("\"a;b\";\"say \"\"hi\"\"\";\"one\ntwo\";plain\r\n", text)
    }

    @Test
    fun whatIsWrittenReadsBackTheSame() {
        val rows = listOf(listOf("Tên", "Ghi chú"), listOf("Sổ; 12 tháng", "Ghi \"chú\"\r\nhai dòng"), listOf("", "x"))

        val table = CsvReader.read(write(rows).inputStream()) as CsvReadResult.Table

        assertEquals(rows, table.rows.map { it.cells })
    }
}
