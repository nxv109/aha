package com.aha.wealth.domain.platform

import java.text.Normalizer

object PlatformValidation {
    const val NAME_MAX_LENGTH = 50
    const val NOTE_MAX_LENGTH = 500

    fun charCount(text: String): Int {
        val composed = Normalizer.normalize(text, Normalizer.Form.NFC)
        return composed.codePointCount(0, composed.length)
    }

    fun validate(
        name: String,
        note: String?,
    ): PlatformError? {
        val nameLength = charCount(name)
        return when {
            nameLength == 0 -> PlatformError.NameEmpty
            nameLength > NAME_MAX_LENGTH -> PlatformError.NameTooLong
            charCount(note?.trim().orEmpty()) > NOTE_MAX_LENGTH -> PlatformError.NoteTooLong
            else -> null
        }
    }
}
