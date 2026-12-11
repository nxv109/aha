package com.aha.wealth.domain.transaction

import com.aha.wealth.core.common.Clock
import com.aha.wealth.core.common.IdGenerator
import com.aha.wealth.domain.asset.AssetCategoryRepository
import com.aha.wealth.domain.asset.AssetRepository
import com.aha.wealth.domain.asset.AssetStatus
import kotlinx.coroutines.flow.first
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject

/**
 * Records a new transaction (T2–T4, T6). The valuation T7 suggests is added only when the user turned its switch
 * on ([applyFollowUp]), in the same database transaction; a transaction alone never changes a value (D-1).
 */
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
        applyFollowUp: Boolean = false,
    ): TransactionResult {
        val (asset, current) = assets.observeById(assetId).first() ?: return TransactionResult.NotFound
        val now = clock.nowMillis()
        val errors = TransactionRules.validate(input, Instant.ofEpochMilli(now).atZone(zoneId).toLocalDate())
        val tracked = asset.status == AssetStatus.TRACKED
        if (input.type != null && !(tracked && input.suits(asset, assets, categories))) {
            return TransactionResult.Invalid(errors + TransactionError.TypeNotAllowed)
        }
        if (errors.isNotEmpty()) return TransactionResult.Invalid(errors)

        val transaction = input.toTransaction(idGenerator.newId(), asset.id, asset.costBasis, current, now, now)
        val followUp = FollowUpValuation.of(transaction, current)
        val valuation = followUp?.takeIf { applyFollowUp }?.toValuation(asset.id, idGenerator.newId(), now)
        val replacing = valuation?.let { assets.findValuationOn(asset.id, it.valuationDate)?.id }
        transactions.record(transaction, transaction.costBasisAfter(asset.costBasis), valuation, replacing)
        return TransactionResult.Saved(transaction, followUp, valuation)
    }

    /** TX-S2: the valuation T7 would suggest for [input], already checked on TX-S1; nothing is stored. */
    suspend fun followUpFor(
        assetId: String,
        input: TransactionInput,
    ): FollowUpValuation? {
        val (asset, current) = assets.observeById(assetId).first() ?: return null
        val now = clock.nowMillis()
        return FollowUpValuation.of(input.toTransaction("", asset.id, asset.costBasis, current, now, now), current)
    }
}
