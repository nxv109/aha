package com.aha.wealth.domain.quickupdate

import com.aha.wealth.domain.asset.AssetUnit
import com.aha.wealth.domain.asset.Valuation
import com.aha.wealth.domain.asset.ValuationMethod
import com.aha.wealth.domain.asset.ValuationSource
import com.aha.wealth.domain.asset.storedAsset
import com.aha.wealth.domain.asset.testToday
import java.math.BigDecimal
import java.time.LocalDate

fun stockRow(
    id: String,
    platformId: String = "tcbs",
    date: LocalDate = testToday.minusDays(30),
    quantity: String = "1000",
    price: String = "85000",
) = QuickUpdateRow(
    storedAsset(id, id.uppercase(), platformId = platformId),
    Valuation(
        "$id-v",
        id,
        date,
        BigDecimal(quantity),
        BigDecimal(price),
        BigDecimal(quantity) * BigDecimal(price),
        "VND",
        ValuationSource.MANUAL,
        1L,
    ),
)

fun depositRow(
    id: String,
    platformId: String = "vcb",
    date: LocalDate = testToday.minusDays(30),
    value: String = "200000000",
) = QuickUpdateRow(
    storedAsset(id, id.uppercase(), platformId = platformId)
        .copy(categoryId = "deposit", valuationMethod = ValuationMethod.TOTAL_VALUE, unit = null),
    Valuation("$id-v", id, date, null, null, BigDecimal(value), "VND", ValuationSource.MANUAL, 1L),
)

fun goldRow(id: String) =
    stockRow(id, quantity = "2.5", price = "8500000").let {
        it.copy(asset = it.asset.copy(categoryId = "gold", unit = AssetUnit.CHI))
    }
