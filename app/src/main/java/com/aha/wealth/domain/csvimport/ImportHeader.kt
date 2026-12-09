package com.aha.wealth.domain.csvimport

import com.aha.wealth.core.common.TextSearch

enum class ImportColumn(
    val title: String,
    val required: Boolean,
) {
    NAME("Tên", true),
    CATEGORY("Nhóm", true),
    PLATFORM("Nền tảng", true),
    PLATFORM_TYPE("Loại nền tảng", false),
    METHOD("Cách định giá", false),
    UNIT("Đơn vị", false),
    QUANTITY("Số lượng", false),
    PRICE("Giá", false),
    VALUE("Giá trị", false),
    COST_BASIS("Giá vốn", false),
    NOTE("Ghi chú", false),
    DATE("Ngày định giá", false),
}

sealed interface FileError {
    data object NotUtf8 : FileError

    data object Unreadable : FileError

    data object Empty : FileError

    data object TooManyRows : FileError

    data object TooLarge : FileError

    data class MissingColumns(
        val columns: List<ImportColumn>,
    ) : FileError
}

sealed interface HeaderResult {
    data class Ready(
        val header: ImportHeader,
        val rows: List<CsvRow>,
    ) : HeaderResult

    data class Failed(
        val error: FileError,
    ) : HeaderResult
}

/** C1: where each known column sits; titles compare by [TextSearch.fold], other columns are left out. */
class ImportHeader(
    private val positions: Map<ImportColumn, Int>,
) {
    /** The trimmed cell of [column] in [row], empty when the file has no such column or the row is short. */
    fun cell(
        row: CsvRow,
        column: ImportColumn,
    ): String = positions[column]?.let { row.cells.getOrNull(it) }?.trim().orEmpty()

    companion object {
        const val MAX_ROWS = 500

        fun read(rows: List<CsvRow>): HeaderResult {
            val titles = rows.firstOrNull()?.cells?.map(TextSearch::fold) ?: return HeaderResult.Failed(FileError.Empty)
            val positions =
                ImportColumn.entries
                    .mapNotNull { column ->
                        titles.indexOf(TextSearch.fold(column.title)).takeIf { it >= 0 }?.let {
                            column to
                                it
                        }
                    }.toMap()
            val missing = ImportColumn.entries.filter { it.required && it !in positions }
            val data = rows.drop(1)
            return when {
                missing.isNotEmpty() -> HeaderResult.Failed(FileError.MissingColumns(missing))
                data.isEmpty() -> HeaderResult.Failed(FileError.Empty)
                data.size > MAX_ROWS -> HeaderResult.Failed(FileError.TooManyRows)
                else -> HeaderResult.Ready(ImportHeader(positions), data)
            }
        }
    }
}
