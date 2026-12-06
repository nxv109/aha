package com.aha.wealth.presentation.asset

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.aha.wealth.R
import com.aha.wealth.domain.asset.AssetCategory

/** The one way a group's name reaches the screen: a default group by its id, a custom group by its name (F-004). */
@Composable
fun AssetCategory.label(): String = if (isDefault) stringResource(categoryLabelRes(id)) else name.orEmpty()

/** Internal so tests can check the keys migration 3 → 4 writes; screens call [label]. */
@StringRes
internal fun categoryLabelRes(categoryId: String): Int =
    when (categoryId) {
        "cash" -> R.string.asset_category_cash
        "deposit" -> R.string.asset_category_deposit
        "gold" -> R.string.asset_category_gold
        "stock" -> R.string.asset_category_stock
        "etf" -> R.string.asset_category_etf
        "fund" -> R.string.asset_category_fund
        "bond" -> R.string.asset_category_bond
        "real_estate" -> R.string.asset_category_real_estate
        else -> R.string.asset_category_other
    }
