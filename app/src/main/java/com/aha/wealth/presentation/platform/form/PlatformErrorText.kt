package com.aha.wealth.presentation.platform.form

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.aha.wealth.R
import com.aha.wealth.domain.platform.PlatformError
import com.aha.wealth.domain.platform.PlatformValidation

@Composable
fun PlatformError.message(): String =
    when (this) {
        PlatformError.NameEmpty -> {
            stringResource(R.string.platform_error_name_empty)
        }

        PlatformError.NameTooLong -> {
            stringResource(R.string.platform_error_name_too_long, PlatformValidation.NAME_MAX_LENGTH)
        }

        PlatformError.NameTaken -> {
            stringResource(R.string.platform_error_name_taken)
        }

        PlatformError.NotFound -> {
            stringResource(R.string.platform_error_not_found)
        }

        is PlatformError.NameTakenByArchived -> {
            stringResource(R.string.platform_error_name_archived, name)
        }

        PlatformError.NoteTooLong -> {
            stringResource(R.string.platform_error_note_too_long, PlatformValidation.NOTE_MAX_LENGTH)
        }
    }
