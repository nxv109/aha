package com.aha.wealth.core.common

import java.text.Normalizer
import java.util.Locale

/** Search that ignores case and Vietnamese marks, so "quy mo" finds "Quỹ mở" (F-013, F-015). */
object TextSearch {
    private val marks = Regex("\\p{Mn}+")

    fun fold(text: String): String =
        Normalizer
            .normalize(text, Normalizer.Form.NFD)
            .replace(marks, "")
            .replace('đ', 'd')
            .replace('Đ', 'D')
            .lowercase(Locale.ROOT)

    /** Whether any of [fields] holds [query]; a blank query matches everything. */
    fun matches(
        query: String,
        vararg fields: String?,
    ): Boolean {
        val folded = fold(query.trim())
        if (folded.isEmpty()) return true
        return fields.any { it != null && fold(it).contains(folded) }
    }
}
