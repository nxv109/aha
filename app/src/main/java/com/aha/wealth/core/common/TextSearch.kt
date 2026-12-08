package com.aha.wealth.core.common

import java.text.Normalizer
import java.util.Locale

/** Search that ignores case and Vietnamese marks, so "quy mo" finds "Quỹ mở" (F-013, F-015). */
object TextSearch {
    private val marks = Regex("\\p{Mn}+")
    private val spaces = Regex("\\s+")

    /** F1 of F-015: lower case, no marks, "đ" → "d", single spaces, no spaces at either end. */
    fun fold(text: String): String =
        Normalizer
            .normalize(text, Normalizer.Form.NFD)
            .replace(marks, "")
            .replace('đ', 'd')
            .replace('Đ', 'D')
            .lowercase(Locale.ROOT)
            .trim()
            .replace(spaces, " ")

    /** Whether any of [fields] holds [query]; a blank query matches everything. */
    fun matches(
        query: String,
        vararg fields: String?,
    ): Boolean {
        val folded = fold(query.trim())
        if (folded.isEmpty()) return true
        return fields.any { it != null && fold(it).contains(folded) }
    }

    /** F2 of F-015: every word of [query] is in at least one of [fields]; a blank query matches everything. */
    fun matchesEveryWord(
        query: String,
        fields: List<String?>,
    ): Boolean {
        val words = fold(query).split(' ').filter { it.isNotEmpty() }
        if (words.isEmpty()) return true
        val folded = fields.filterNotNull().map(::fold)
        return words.all { word -> folded.any { it.contains(word) } }
    }
}
