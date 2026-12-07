package com.aha.wealth.domain.transaction

import com.aha.wealth.domain.asset.Currencies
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
