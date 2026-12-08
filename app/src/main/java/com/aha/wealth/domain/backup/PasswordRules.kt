package com.aha.wealth.domain.backup

enum class PasswordProblem { TooShort, Mismatch }

/** B2: at least 8 characters, typed twice, no upper limit, no character classes. */
object PasswordRules {
    const val MIN_LENGTH = 8

    /** The first problem with [password] typed as [confirmation], or null when both are fine. */
    fun check(
        password: String,
        confirmation: String,
    ): PasswordProblem? =
        when {
            !isValid(password) -> PasswordProblem.TooShort
            password != confirmation -> PasswordProblem.Mismatch
            else -> null
        }

    /** Length is counted in characters (code points, diacritics composed), not in UTF-16 units. */
    fun isValid(password: String): Boolean = length(password) >= MIN_LENGTH

    private fun length(password: String): Int {
        val composed = java.text.Normalizer.normalize(password, java.text.Normalizer.Form.NFC)
        return composed.codePointCount(0, composed.length)
    }
}
