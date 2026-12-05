package com.aha.wealth.core.common

import java.text.Normalizer
import java.util.Locale

object NameNormalizer {
    fun displayName(input: String): String =
        buildString {
            var pendingSpace = false
            for (char in input.trim()) {
                if (char.isWhitespace()) {
                    pendingSpace = true
                } else {
                    if (pendingSpace) append(' ')
                    pendingSpace = false
                    append(char)
                }
            }
        }

    fun key(input: String): String =
        Normalizer.normalize(displayName(input), Normalizer.Form.NFC).lowercase(Locale.ROOT)
}
