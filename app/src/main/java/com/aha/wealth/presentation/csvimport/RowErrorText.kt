package com.aha.wealth.presentation.csvimport

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.aha.wealth.R
import com.aha.wealth.domain.csvimport.FileError
import com.aha.wealth.domain.csvimport.RowError

/** I-S2: the sentence the spec gives for each [RowError]. */
@Composable
fun rowErrorText(error: RowError): String =
    when (error) {
        RowError.NameEmpty -> stringResource(R.string.import_error_name_empty)
        RowError.NameTooLong -> stringResource(R.string.import_error_name_long)
        RowError.CategoryMissing -> stringResource(R.string.import_error_category_missing)
        is RowError.UnknownCategory -> stringResource(R.string.import_error_category_unknown, error.name)
        is RowError.ArchivedCategory -> stringResource(R.string.import_error_category_archived, error.name)
        RowError.PlatformMissing -> stringResource(R.string.import_error_platform_missing)
        RowError.PlatformNameTooLong -> stringResource(R.string.import_error_platform_long)
        is RowError.ArchivedPlatform -> stringResource(R.string.import_error_platform_archived, error.name)
        is RowError.BadPlatformType -> stringResource(R.string.import_error_platform_type, error.text)
        is RowError.BadMethod -> stringResource(R.string.import_error_method, error.text)
        is RowError.MethodNotAllowed -> stringResource(R.string.import_error_method_not_allowed, error.category)
        RowError.UnitMissing -> stringResource(R.string.import_error_unit_missing)
        is RowError.BadUnit -> stringResource(R.string.import_error_unit, error.text)
        RowError.QuantityMissing -> stringResource(R.string.import_error_quantity_missing)
        RowError.QuantityInvalid -> stringResource(R.string.import_error_quantity_invalid)
        RowError.QuantityTooPrecise -> stringResource(R.string.import_error_quantity_precise)
        RowError.PriceMissing -> stringResource(R.string.import_error_price_missing)
        RowError.PriceInvalid -> stringResource(R.string.import_error_price_invalid)
        RowError.ValueMissing -> stringResource(R.string.import_error_value_missing)
        RowError.ValueInvalid -> stringResource(R.string.import_error_value_invalid)
        RowError.CostBasisInvalid -> stringResource(R.string.import_error_cost_basis)
        RowError.NoteTooLong -> stringResource(R.string.import_error_note_long)
        is RowError.BadDate -> stringResource(R.string.import_error_date, error.text)
        RowError.DateInFuture -> stringResource(R.string.import_error_date_future)
        is RowError.BadNumber -> stringResource(R.string.import_error_number, error.text)
        RowError.NameTaken -> stringResource(R.string.import_error_name_taken)
        is RowError.DuplicateOf -> stringResource(R.string.import_error_duplicate, error.line)
    }

/** C1: the sentence of the "Không đọc được file" dialog. */
@Composable
fun fileErrorText(error: FileError): String =
    when (error) {
        FileError.NotUtf8 -> {
            stringResource(R.string.import_file_error_not_utf8)
        }

        FileError.Unreadable -> {
            stringResource(R.string.import_file_error_unreadable)
        }

        FileError.Empty -> {
            stringResource(R.string.import_file_error_empty)
        }

        FileError.TooManyRows -> {
            stringResource(R.string.import_file_error_too_many)
        }

        FileError.TooLarge -> {
            stringResource(R.string.import_file_error_too_large)
        }

        is FileError.MissingColumns -> {
            stringResource(R.string.import_file_error_missing, error.columns.joinToString(", ") { it.title })
        }
    }
