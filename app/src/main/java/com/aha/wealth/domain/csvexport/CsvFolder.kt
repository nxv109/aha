package com.aha.wealth.domain.csvexport

/** One CSV file to write: its name in the folder and its rows, header first. */
data class CsvFile(
    val name: String,
    val rows: List<List<String>>,
)

/** C9: the folder the owner picked for this export, by its tree reference (a URI as text). */
interface CsvFolder {
    /** Writes every file; when one cannot be written, removes the ones already written and returns false. */
    suspend fun write(
        folderRef: String,
        files: List<CsvFile>,
    ): Boolean
}
