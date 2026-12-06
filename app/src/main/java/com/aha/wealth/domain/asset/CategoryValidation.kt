package com.aha.wealth.domain.asset

import com.aha.wealth.core.common.NameNormalizer
import com.aha.wealth.domain.platform.PlatformValidation

/** G1: a group name has 1 to 30 characters once normalized. */
object CategoryValidation {
    const val NAME_MAX_LENGTH = 30

    fun nameError(name: String): CategoryError? {
        val length = PlatformValidation.charCount(NameNormalizer.displayName(name))
        return when {
            length == 0 -> CategoryError.NameEmpty
            length > NAME_MAX_LENGTH -> CategoryError.NameTooLong
            else -> null
        }
    }
}
