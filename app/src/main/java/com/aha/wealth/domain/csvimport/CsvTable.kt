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

    /** Over [MAX_BYTES]: far more than 500 rows, most likely not the CSV meant; never read into memory. */
    data object TooLarge : CsvReadResult

    companion object {
        const val MAX_BYTES = 2 * 1024 * 1024
    }
}
