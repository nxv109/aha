package com.aha.wealth.domain.transaction

import com.aha.wealth.core.common.Clock
import com.aha.wealth.domain.asset.AssetRepository
import javax.inject.Inject

/** T9: marks the transaction canceled and gives its cost delta back; valuations stay as they are. */
class CancelTransactionUseCase @Inject constructor(
    private val assets: AssetRepository,
    private val transactions: TransactionRepository,
    private val clock: Clock,
) {
    suspend operator fun invoke(id: String): TransactionResult {
        val transaction = transactions.get(id) ?: return TransactionResult.NotFound
        if (transaction.status == TransactionStatus.CANCELED) return TransactionResult.AlreadyCanceled
        val asset = assets.get(transaction.assetId) ?: return TransactionResult.NotFound
        val now = clock.nowMillis()
        val canceled = transaction.copy(status = TransactionStatus.CANCELED, canceledAt = now, updatedAt = now)
        transactions.update(canceled, transaction.costBasisWithout(asset.costBasis))
        return TransactionResult.Saved(canceled)
    }
}
