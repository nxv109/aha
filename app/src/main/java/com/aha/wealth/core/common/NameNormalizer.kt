package com.aha.wealth.core.common

import java.text.Normalizer
import java.util.Locale

object NameNormalizer {
    private val whitespaceRun = Regex("(?U)\\s+")

    fun displayName(input: String): String = input.trim().replace(whitespaceRun, " ")

    fun key(input: String): String =
        Normalizer.normalize(displayName(input), Normalizer.Form.NFC).lowercase(Locale.ROOT)
}
