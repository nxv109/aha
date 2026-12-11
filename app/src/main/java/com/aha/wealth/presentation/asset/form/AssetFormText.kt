package com.aha.wealth.presentation.asset.form

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.aha.wealth.R
import com.aha.wealth.domain.asset.AssetCategory
import com.aha.wealth.domain.asset.AssetError
import com.aha.wealth.domain.asset.AssetValidation

@StringRes
internal fun namePlaceholderRes(category: AssetCategory?): Int =
    when (category?.takeIf { it.isDefault }?.id) {
        null -> R.string.asset_name_hint_custom
        "cash" -> R.string.asset_name_hint_cash
        "deposit" -> R.string.asset_name_hint_deposit
        "gold" -> R.string.asset_name_hint_gold
        "stock" -> R.string.asset_name_hint_stock
        "etf" -> R.string.asset_name_hint_etf
        "fund" -> R.string.asset_name_hint_fund
        "bond" -> R.string.asset_name_hint_bond
        "real_estate" -> R.string.asset_name_hint_real_estate
        else -> R.string.asset_name_hint_other
    }

@StringRes
internal fun amountLabelRes(categoryId: String): Int =
    when (categoryId) {
        "cash" -> R.string.asset_form_amount_cash
        "deposit" -> R.string.asset_form_amount_deposit
        "real_estate" -> R.string.asset_form_amount_real_estate
        else -> R.string.asset_form_amount_default
    }

internal enum class AssetField { CATEGORY, NAME, PLATFORM, QUANTITY, PRICE, AMOUNT, COST_BASIS, DATE, NOTE }

internal val AssetError.field: AssetField?
    get() =
        when (this) {
            AssetError.CategoryUnavailable -> AssetField.CATEGORY

            AssetError.NameEmpty, AssetError.NameTooLong, AssetError.NameTaken -> AssetField.NAME

            AssetError.PlatformMissing, AssetError.PlatformUnavailable -> AssetField.PLATFORM

            AssetError.QuantityInvalid, AssetError.QuantityTooPrecise -> AssetField.QUANTITY

            AssetError.PriceInvalid -> AssetField.PRICE

            AssetError.AmountInvalid, AssetError.ValuationAmountInvalid -> AssetField.AMOUNT

            AssetError.CostBasisInvalid -> AssetField.COST_BASIS

            AssetError.DateInFuture, AssetError.DateTaken -> AssetField.DATE

            AssetError.NoteTooLong -> AssetField.NOTE

            AssetError.CategoryUnknown,
            AssetError.MethodNotAllowed,
            AssetError.UnitInvalid,
            AssetError.UnitLocked,
            AssetError.AllocationRejected,
            -> null
        }

@Composable
internal fun Set<AssetError>.messageFor(field: AssetField): String? = firstOrNull { it.field == field }?.message()

@Composable
private fun AssetError.message(): String =
    when (this) {
        AssetError.NameEmpty -> {
            stringResource(R.string.asset_error_name_empty)
        }

        AssetError.NameTooLong -> {
            stringResource(R.string.asset_error_name_too_long, AssetValidation.NAME_MAX_LENGTH)
        }

        AssetError.NameTaken -> {
            stringResource(R.string.asset_error_name_taken)
        }

        AssetError.PlatformMissing, AssetError.PlatformUnavailable -> {
            stringResource(R.string.asset_error_platform_missing)
        }

        AssetError.QuantityInvalid -> {
            stringResource(R.string.asset_error_quantity_invalid)
        }

        AssetError.QuantityTooPrecise -> {
            stringResource(R.string.asset_error_quantity_too_precise, AssetValidation.QUANTITY_MAX_DECIMALS)
        }

        AssetError.PriceInvalid -> {
            stringResource(R.string.asset_error_price_invalid)
        }

        AssetError.AmountInvalid, AssetError.CostBasisInvalid -> {
            stringResource(R.string.asset_error_amount_invalid)
        }

        AssetError.ValuationAmountInvalid -> {
            stringResource(R.string.asset_error_valuation_amount_invalid)
        }

        AssetError.DateInFuture -> {
            stringResource(R.string.asset_error_date_in_future)
        }

        AssetError.DateTaken -> {
            stringResource(R.string.asset_error_date_taken)
        }

        AssetError.NoteTooLong -> {
            stringResource(R.string.asset_error_note_too_long, AssetValidation.NOTE_MAX_LENGTH)
        }

        AssetError.CategoryUnavailable -> {
            stringResource(R.string.asset_error_category_unavailable)
        }

        AssetError.CategoryUnknown,
        AssetError.MethodNotAllowed,
        AssetError.UnitInvalid,
        AssetError.UnitLocked,
        AssetError.AllocationRejected,
        -> {
            ""
        }
    }
