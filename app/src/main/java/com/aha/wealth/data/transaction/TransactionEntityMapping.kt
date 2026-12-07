package com.aha.wealth.data.transaction

import com.aha.wealth.domain.transaction.AssetTransaction
import com.aha.wealth.domain.transaction.TransactionStatus
import com.aha.wealth.domain.transaction.TransactionType
import java.math.BigDecimal
import java.time.LocalDate

internal fun TransactionEntity.toDomain() =
    AssetTransaction(
        id = id,
        assetId = assetId,
        counterAssetId = counterAssetId,
        type = TransactionType.valueOf(type),
        date = LocalDate.ofEpochDay(transactionDate),
        quantity = quantity?.let(::BigDecimal),
        unitPrice = unitPrice?.let(::BigDecimal),
        fee = fee?.let(::BigDecimal),
        amount = BigDecimal(amount),
        externalMoney = externalMoney,
        costDelta = costDelta?.let(::BigDecimal),
        currency = currency,
        note = note,
        status = TransactionStatus.valueOf(status),
        canceledAt = canceledAt,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )

internal fun AssetTransaction.toEntity() =
    TransactionEntity(
        id = id,
        assetId = assetId,
        counterAssetId = counterAssetId,
        type = type.name,
        transactionDate = date.toEpochDay(),
        quantity = quantity?.toPlainString(),
        unitPrice = unitPrice?.toPlainString(),
        fee = fee?.toPlainString(),
        amount = amount.toPlainString(),
        externalMoney = externalMoney,
        costDelta = costDelta?.toPlainString(),
        currency = currency,
        note = note,
        status = status.name,
        canceledAt = canceledAt,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )
