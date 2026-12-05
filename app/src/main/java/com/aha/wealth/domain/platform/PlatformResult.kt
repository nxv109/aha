package com.aha.wealth.domain.platform

sealed interface PlatformResult {
    data class Saved(
        val id: String,
    ) : PlatformResult

    data class Invalid(
        val error: PlatformError,
    ) : PlatformResult
}

sealed interface PlatformError {
    data object NameEmpty : PlatformError

    data object NameTooLong : PlatformError

    data object NoteTooLong : PlatformError

    data object NameTaken : PlatformError

    data object NotFound : PlatformError

    data class NameTakenByArchived(
        val id: String,
        val name: String,
    ) : PlatformError
}

internal fun Platform.asNameConflict(): PlatformError =
    if (status == PlatformStatus.ARCHIVED) PlatformError.NameTakenByArchived(id, name) else PlatformError.NameTaken
