package com.aha.wealth.domain.csvimport

import org.junit.Assert.assertEquals
import org.junit.Test

class ImportHeaderTest {
    private fun row(
        line: Int,
        vararg cells: String,
    ) = CsvRow(line, cells.toList())

    private val template = row(1, "Tên", "Nhóm", "Nền tảng", "Giá trị")

    @Test
    fun columnsAreFoundWhateverTheirCaseMarksAndOrderAndOddColumnsAreLeftOut() {
        val header = row(1, "Cột lạ", "NEN TANG", "ten", "nhóm", " Giá trị ")
        val result = ImportHeader.read(listOf(header, row(2, "x", "VCB", "Sổ", "Tiền gửi", "1")))

        val ok = result as HeaderResult.Ready
        val data = ok.rows.single()
        assertEquals("Sổ", ok.header.cell(data, ImportColumn.NAME))
        assertEquals("VCB", ok.header.cell(data, ImportColumn.PLATFORM))
        assertEquals("Tiền gửi", ok.header.cell(data, ImportColumn.CATEGORY))
        assertEquals("1", ok.header.cell(data, ImportColumn.VALUE))
        assertEquals("", ok.header.cell(data, ImportColumn.NOTE))
    }

    @Test
    fun aMissingRequiredColumnStopsTheWholeFile() {
        assertEquals(
            HeaderResult.Failed(FileError.MissingColumns(listOf(ImportColumn.PLATFORM))),
            ImportHeader.read(listOf(row(1, "Tên", "Nhóm", "Giá trị"), row(2, "a", "b", "1"))),
        )
        assertEquals(
            HeaderResult.Failed(
                FileError.MissingColumns(listOf(ImportColumn.NAME, ImportColumn.CATEGORY, ImportColumn.PLATFORM)),
            ),
            ImportHeader.read(listOf(row(1, "Sổ tiết kiệm", "200.000.000"))),
        )
    }

    @Test
    fun aFileWithoutDataRowsIsEmpty() {
        assertEquals(HeaderResult.Failed(FileError.Empty), ImportHeader.read(emptyList()))
        assertEquals(HeaderResult.Failed(FileError.Empty), ImportHeader.read(listOf(template)))
    }

    @Test
    fun fiveHundredRowsAreAllowedAndOneMoreIsNot() {
        val rows = (2..501).map { row(it, "Sổ $it", "Tiền gửi", "VCB", "1") }

        assertEquals(500, (ImportHeader.read(listOf(template) + rows) as HeaderResult.Ready).rows.size)
        assertEquals(
            HeaderResult.Failed(FileError.TooManyRows),
            ImportHeader.read(listOf(template) + rows + row(502, "Sổ 502", "Tiền gửi", "VCB", "1")),
        )
    }
}
