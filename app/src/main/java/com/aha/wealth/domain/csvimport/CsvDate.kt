package com.aha.wealth.domain.csvimport

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.ResolverStyle

/** "Ngày định giá": `dd/MM/yyyy` or `yyyy-MM-dd`, and only a day that exists. */
object CsvDate {
    private val formats =
        listOf(
            DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT),
            DateTimeFormatter.ofPattern("uuuu-MM-dd").withResolverStyle(ResolverStyle.STRICT),
        )

    fun parse(cell: String): LocalDate? =
        formats.firstNotNullOfOrNull { format ->
            try {
                LocalDate.parse(cell.trim(), format)
            } catch (_: DateTimeParseException) {
                null
            }
        }
}
