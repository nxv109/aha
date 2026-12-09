package com.aha.wealth.domain.csvimport

import java.math.BigDecimal

/** C3: Vietnamese numbers only; anything ambiguous is an error, never a guess. */
object CsvNumber {
    private val grouped = Regex("""\d{1,3}(\.\d{3})+(,\d+)?""")
    private val plain = Regex("""\d+(,\d+)?""")

    fun parse(cell: String): BigDecimal? {
        val text =
            cell
                .trim()
                .removePrefix("₫")
                .removeSuffix("₫")
                .trim()
        if (!grouped.matches(text) && !plain.matches(text)) return null
        return BigDecimal(text.replace(".", "").replace(',', '.'))
    }
}
