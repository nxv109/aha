package com.aha.wealth.domain.csvimport

/** One record of a CSV file; [line] is the file line it starts on, so errors can point to it. */
data class CsvRow(
    val line: Int,
    val cells: List<String>,
)

/** What reading a CSV file gives: its non-empty rows, header first, or why it could not be read (C1). */
sealed interface CsvReadResult {
    data class Table(
        val rows: List<CsvRow>,
    ) : CsvReadResult

    data object NotUtf8 : CsvReadResult

    data object Unreadable : CsvReadResult
}
