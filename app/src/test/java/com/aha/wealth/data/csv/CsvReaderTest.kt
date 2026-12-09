package com.aha.wealth.data.csv

import com.aha.wealth.domain.csvimport.CsvReadResult
import com.aha.wealth.domain.csvimport.CsvRow
import org.junit.Assert.assertEquals
import org.junit.Test

class CsvReaderTest {
    private fun read(text: String) = CsvReader.read(text.toByteArray(Charsets.UTF_8).inputStream())

    private fun rows(text: String) = (read(text) as CsvReadResult.Table).rows

    @Test
    fun aSemicolonFileGivesItsCellsWithTheirLineNumbers() {
        assertEquals(
            listOf(CsvRow(1, listOf("Tên", "Nhóm")), CsvRow(2, listOf("FPT", "Cổ phiếu"))),
            rows("Tên;Nhóm\nFPT;Cổ phiếu\n"),
        )
    }

    @Test
    fun aByteOrderMarkIsDropped() {
        val bytes = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) + "Tên;Nhóm".toByteArray()

        val table = CsvReader.read(bytes.inputStream()) as CsvReadResult.Table

        assertEquals(listOf("Tên", "Nhóm"), table.rows.single().cells)
    }

    @Test
    fun theSeparatorIsTheOneTheHeaderUsesMost() {
        assertEquals(listOf("Tên", "Nhóm", "Giá trị"), rows("Tên,Nhóm,Giá trị\n").single().cells)
        assertEquals(listOf("Tên", "Ghi chú, có phẩy"), rows("Tên;Ghi chú, có phẩy\n").single().cells)
    }

    @Test
    fun aHeaderWithASingleColumnIsReadWithSemicolons() {
        assertEquals(listOf(listOf("Tên"), listOf("a,b")), rows("Tên\na,b").map { it.cells })
    }

    @Test
    fun quotedCellsKeepSeparatorsQuotesAndLineBreaks() {
        val table = rows("Tên;Ghi chú\n\"Sổ; 12 tháng\";\"Ghi \"\"chú\"\"\nhai dòng\"\nFPT;x\n")

        assertEquals(listOf("Sổ; 12 tháng", "Ghi \"chú\"\nhai dòng"), table[1].cells)
        assertEquals(2, table[1].line)
        assertEquals(CsvRow(4, listOf("FPT", "x")), table[2])
    }

    @Test
    fun crlfLineEndsAndEmptyRowsAreHandled() {
        val table = rows("Tên;Nhóm\r\n\r\nFPT;Cổ phiếu\r\n;\r\n  ; \r\nVàng;Vàng")

        assertEquals(listOf(1, 3, 6), table.map { it.line })
        assertEquals(listOf("Vàng", "Vàng"), table.last().cells)
    }

    @Test
    fun anEmptyFileHasNoRows() {
        assertEquals(CsvReadResult.Table(emptyList()), read(""))
    }

    @Test
    fun bytesThatAreNotUtf8AreRejected() {
        val latin1 = "Tên;Nhóm".toByteArray(Charsets.ISO_8859_1)

        assertEquals(CsvReadResult.NotUtf8, CsvReader.read(latin1.inputStream()))
    }

    @Test
    fun aFileOverTwoMegabytesIsNotReadIntoMemory() {
        val twoMegabytes = 2 * 1024 * 1024
        val bigger = ByteArray(twoMegabytes + 1) { 'a'.code.toByte() }

        assertEquals(CsvReadResult.TooLarge, CsvReader.read(bigger.inputStream()))
    }

    @Test
    fun aFileOfExactlyTwoMegabytesIsRead() {
        val twoMegabytes = 2 * 1024 * 1024
        val exact = ByteArray(twoMegabytes) { 'a'.code.toByte() }

        assertEquals(1, (CsvReader.read(exact.inputStream()) as CsvReadResult.Table).rows.size)
    }
}
