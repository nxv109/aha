package com.aha.wealth.presentation.asset

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.AhaTheme
import com.aha.wealth.domain.asset.AssetUnit

@StringRes
fun categoryLabelRes(categoryId: String): Int =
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

@Composable
fun categoryColor(categoryId: String): Color {
    val chart = AhaTheme.extendedColors.chart
    return when (categoryId) {
        "cash" -> chart.cash
        "deposit" -> chart.deposit
        "gold" -> chart.gold
        "stock" -> chart.stock
        "etf" -> chart.etf
        "fund" -> chart.fund
        "bond" -> chart.bond
        "real_estate" -> chart.realEstate
        else -> chart.other
    }
}

@get:StringRes
val AssetUnit.labelRes: Int
    get() =
        when (this) {
            AssetUnit.CHI -> R.string.asset_unit_chi
            AssetUnit.LUONG -> R.string.asset_unit_luong
            AssetUnit.GRAM -> R.string.asset_unit_gram
            AssetUnit.SHARE -> R.string.asset_unit_share
            AssetUnit.FUND_CERT -> R.string.asset_unit_fund_cert
            AssetUnit.BOND -> R.string.asset_unit_bond
            AssetUnit.UNIT -> R.string.asset_unit_unit
        }
