package com.aha.wealth.domain.transaction

import com.aha.wealth.core.common.Clock
import com.aha.wealth.domain.asset.AssetCategoryRepository
import com.aha.wealth.domain.asset.AssetRepository
import kotlinx.coroutines.flow.first
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject

/** T8: edits every field but the source asset, giving the old cost delta back before T6 runs again. Suggests nothing. */
class UpdateTransactionUseCase @Inject constructor(
    private val assets: AssetRepository,
    private val categories: AssetCategoryRepository,
    private val transactions: TransactionRepository,
    private val clock: Clock,
    private val zoneId: ZoneId,
) {
    suspend operator fun invoke(
        id: String,
        input: TransactionInput,
    ): TransactionResult {
        val old = transactions.get(id) ?: return TransactionResult.NotFound
        if (old.status == TransactionStatus.CANCELED) return TransactionResult.AlreadyCanceled
        val (asset, current) = assets.observeById(old.assetId).first() ?: return TransactionResult.NotFound
        val now = clock.nowMillis()
        val errors = TransactionRules.validate(input, Instant.ofEpochMilli(now).atZone(zoneId).toLocalDate())
        if (input.type != null && !input.suits(asset, assets, categories, keptTargetId = old.counterAssetId)) {
            return TransactionResult.Invalid(errors + TransactionError.TypeNotAllowed)
        }
        if (errors.isNotEmpty()) return TransactionResult.Invalid(errors)

        val givenBack = old.costBasisWithout(asset.costBasis)
        val edited = input.toTransaction(old.id, asset.id, givenBack, current, old.createdAt, now)
        transactions.update(edited, edited.costBasisAfter(givenBack))
        return TransactionResult.Saved(edited)
    }
}
