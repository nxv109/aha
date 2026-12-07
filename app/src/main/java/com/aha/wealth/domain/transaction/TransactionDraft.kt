package com.aha.wealth.domain.transaction

import com.aha.wealth.domain.asset.Asset
import com.aha.wealth.domain.asset.AssetCategoryRepository
import com.aha.wealth.domain.asset.AssetRepository
import com.aha.wealth.domain.asset.AssetStatus
import com.aha.wealth.domain.asset.Currencies
import com.aha.wealth.domain.asset.DecimalInput
import com.aha.wealth.domain.asset.Valuation
import com.aha.wealth.domain.asset.ValuationMethod
import java.math.BigDecimal

/**
 * T2 for [asset], and a transfer target that is another total-value asset. The target must be tracked (T3),
 * unless it is [keptTargetId], the one an edited transfer already had.
 */
internal suspend fun TransactionInput.suits(
    asset: Asset,
    assets: AssetRepository,
    categories: AssetCategoryRepository,
    keptTargetId: String? = null,
): Boolean {
    val investing = categories.get(asset.categoryId)?.countsAsInvestment ?: true
    if (type !in TransactionRules.allowedTypes(asset, investing)) return false
    val targetId = counterAssetId
    if (type != TransactionType.TRANSFER || targetId == null) return true
    val target = assets.get(targetId) ?: return false
    return target.id != asset.id &&
        target.valuationMethod == ValuationMethod.TOTAL_VALUE &&
        (target.status == AssetStatus.TRACKED || target.id == keptTargetId)
}

/**
 * The active transaction this input describes, its cost delta taken by T6 from [costBasis] and the [current]
 * valuation. Call only once T2–T4 found no error.
 */
internal fun TransactionInput.toTransaction(
    id: String,
    assetId: String,
    costBasis: BigDecimal?,
    current: Valuation,
    createdAt: Long,
    updatedAt: Long,
): AssetTransaction {
    val type = checkNotNull(type)
    val trade = type == TransactionType.BUY || type == TransactionType.SELL
    val amount = checkNotNull(TransactionRules.amount(this))
    val quantity = if (trade) DecimalInput.parse(this.quantity) else null
    return AssetTransaction(
        id = id,
        assetId = assetId,
        counterAssetId = if (type == TransactionType.TRANSFER) counterAssetId else null,
        type = type,
        date = date,
        quantity = quantity,
        unitPrice = if (trade) DecimalInput.parse(unitPrice) else null,
        fee = if (trade) TransactionRules.fee(this) else null,
        amount = amount,
        externalMoney = trade && externalMoney,
        costDelta =
            CostBasisEffect.delta(type, amount, quantity, CostSnapshot(costBasis, current.quantity, current.value)),
        currency = Currencies.VND,
        note = note.trim().ifEmpty { null },
        status = TransactionStatus.ACTIVE,
        canceledAt = null,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )
}

/** The cost basis once [AssetTransaction.costDelta] is applied to [costBasis]. */
internal fun AssetTransaction.costBasisAfter(costBasis: BigDecimal?): BigDecimal? =
    costBasis?.let { base -> costDelta?.let { base + it } ?: base }

/** The cost basis once [AssetTransaction.costDelta] is given back from [costBasis] (T8, T9), never below zero. */
internal fun AssetTransaction.costBasisWithout(costBasis: BigDecimal?): BigDecimal? =
    costBasis?.let { base -> costDelta?.let { CostBasisEffect.revert(base, it) } ?: base }
