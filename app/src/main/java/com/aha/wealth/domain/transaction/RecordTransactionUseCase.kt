package com.aha.wealth.domain.transaction

import com.aha.wealth.core.common.Clock
import com.aha.wealth.core.common.IdGenerator
import com.aha.wealth.domain.asset.Asset
import com.aha.wealth.domain.asset.AssetCategoryRepository
import com.aha.wealth.domain.asset.AssetRepository
import com.aha.wealth.domain.asset.AssetStatus
import com.aha.wealth.domain.asset.Currencies
import com.aha.wealth.domain.asset.DecimalInput
import com.aha.wealth.domain.asset.ValuationMethod
import kotlinx.coroutines.flow.first
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject

/** Records a new transaction (T2–T4, T6) and returns the valuation T7 suggests; it never adds one itself (D-1). */
class RecordTransactionUseCase @Inject constructor(
    private val assets: AssetRepository,
    private val categories: AssetCategoryRepository,
    private val transactions: TransactionRepository,
    private val idGenerator: IdGenerator,
    private val clock: Clock,
    private val zoneId: ZoneId,
) {
    suspend operator fun invoke(
        assetId: String,
        input: TransactionInput,
    ): TransactionResult {
        val (asset, current) = assets.observeById(assetId).first() ?: return TransactionResult.NotFound
        val now = clock.nowMillis()
        val errors = TransactionRules.validate(input, Instant.ofEpochMilli(now).atZone(zoneId).toLocalDate())
        if (input.type != null && !accepts(asset, input)) {
            return TransactionResult.Invalid(errors + TransactionError.TypeNotAllowed)
        }
        if (errors.isNotEmpty()) return TransactionResult.Invalid(errors)

        val type = checkNotNull(input.type)
        val trade = type == TransactionType.BUY || type == TransactionType.SELL
        val amount = checkNotNull(TransactionRules.amount(input))
        val quantity = if (trade) DecimalInput.parse(input.quantity) else null
        val delta =
            CostBasisEffect.delta(
                type,
                amount,
                quantity,
                CostSnapshot(asset.costBasis, current.quantity, current.value),
            )
        val transaction =
            AssetTransaction(
                id = idGenerator.newId(),
                assetId = asset.id,
                counterAssetId = if (type == TransactionType.TRANSFER) input.counterAssetId else null,
                type = type,
                date = input.date,
                quantity = quantity,
                unitPrice = if (trade) DecimalInput.parse(input.unitPrice) else null,
                fee = if (trade) TransactionRules.fee(input) else null,
                amount = amount,
                externalMoney = trade && input.externalMoney,
                costDelta = delta,
                currency = Currencies.VND,
                note = input.note.trim().ifEmpty { null },
                status = TransactionStatus.ACTIVE,
                canceledAt = null,
                createdAt = now,
                updatedAt = now,
            )
        transactions.record(transaction, delta?.let { asset.costBasis!! + it })
        return TransactionResult.Saved(transaction, FollowUpValuation.of(transaction, current))
    }

    /** T2 and T3: the asset is tracked, takes the type, and a transfer goes to another tracked total-value asset. */
    private suspend fun accepts(
        asset: Asset,
        input: TransactionInput,
    ): Boolean {
        if (asset.status != AssetStatus.TRACKED) return false
        val investing = categories.get(asset.categoryId)?.countsAsInvestment ?: true
        if (input.type !in TransactionRules.allowedTypes(asset, investing)) return false
        val targetId = input.counterAssetId
        if (input.type != TransactionType.TRANSFER || targetId == null) return true
        val target = assets.get(targetId) ?: return false
        return target.id != asset.id &&
            target.status == AssetStatus.TRACKED &&
            target.valuationMethod == ValuationMethod.TOTAL_VALUE
    }
}
