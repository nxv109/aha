package com.aha.wealth.domain.transaction

import com.aha.wealth.domain.asset.Currencies
import com.aha.wealth.domain.asset.Valuation
import com.aha.wealth.domain.asset.ValuationMethod
import com.aha.wealth.domain.asset.ValuationSource
import com.aha.wealth.domain.asset.storedAsset
import com.aha.wealth.domain.asset.testToday
import java.math.BigDecimal
import java.time.LocalDate

fun testTransaction(
    type: TransactionType,
    amount: String,
    id: String = "tx-1",
    assetId: String = "fpt",
    date: LocalDate = testToday,
    quantity: String? = null,
    unitPrice: String? = null,
    fee: String? = null,
    counterAssetId: String? = null,
    externalMoney: Boolean = false,
    costDelta: String? = null,
    note: String? = null,
    status: TransactionStatus = TransactionStatus.ACTIVE,
    createdAt: Long = 1L,
) = AssetTransaction(
    id = id,
    assetId = assetId,
    counterAssetId = counterAssetId,
    type = type,
    date = date,
    quantity = quantity?.let(::BigDecimal),
    unitPrice = unitPrice?.let(::BigDecimal),
    fee = fee?.let(::BigDecimal),
    amount = BigDecimal(amount),
    externalMoney = externalMoney,
    costDelta = costDelta?.let(::BigDecimal),
    currency = Currencies.VND,
    note = note,
    status = status,
    canceledAt = if (status == TransactionStatus.CANCELED) 2L else null,
    createdAt = createdAt,
    updatedAt = createdAt,
)

/** The spec's sample: FPT 1.000 × 85.000 on 01/12 (cost 80.000.000), Quỹ mở B 50.000.000 (cost 45.000.000), Vietcombank cash 30.000.000. */
val sampleFpt = storedAsset("fpt", "FPT", platformId = "tcbs").copy(costBasis = BigDecimal("80000000"))

val sampleFund =
    storedAsset("fund-b", "Quỹ mở B").copy(
        categoryId = "fund",
        valuationMethod = ValuationMethod.TOTAL_VALUE,
        unit = null,
        costBasis = BigDecimal("45000000"),
    )

val sampleCash =
    storedAsset("vcb-cash", "Tài khoản Vietcombank").copy(
        categoryId = "cash",
        valuationMethod = ValuationMethod.TOTAL_VALUE,
        unit = null,
    )

val sampleAssets = listOf(sampleFpt, sampleFund, sampleCash)

val sampleValuationDate: LocalDate = LocalDate.of(2026, 12, 1)

val sampleValuations =
    listOf(
        sampleValuation("fpt", "85000000", quantity = "1000", unitPrice = "85000"),
        sampleValuation("fund-b", "50000000"),
        sampleValuation("vcb-cash", "30000000"),
    )

fun sampleValuation(
    assetId: String,
    value: String,
    quantity: String? = null,
    unitPrice: String? = null,
    date: LocalDate = sampleValuationDate,
) = Valuation(
    id = "v-$assetId",
    assetId = assetId,
    valuationDate = date,
    quantity = quantity?.let(::BigDecimal),
    unitPrice = unitPrice?.let(::BigDecimal),
    value = BigDecimal(value),
    currency = Currencies.VND,
    source = ValuationSource.MANUAL,
    createdAt = 1L,
)
