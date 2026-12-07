package com.aha.wealth.domain.quickupdate

import com.aha.wealth.core.common.Clock
import com.aha.wealth.core.common.IdGenerator
import com.aha.wealth.domain.asset.AssetRepository
import com.aha.wealth.domain.transaction.TransactionInput
import com.aha.wealth.domain.transaction.TransactionRepository
import com.aha.wealth.domain.transaction.TransactionResult
import com.aha.wealth.domain.transaction.TransactionType
import com.aha.wealth.domain.transaction.costBasisAfter
import com.aha.wealth.domain.transaction.toTransaction
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import javax.inject.Inject

/**
 * F-022 "Ghi nạp" / "Ghi rút": a deposit or withdrawal of the swing's size on the quick update's day, its cost by T6
 * against the value before the update (plan OQ2), with no T7 suggestion since the valuation is already there.
 */
class RecordSwingAsCashFlowUseCase @Inject constructor(
    private val assets: AssetRepository,
    private val transactions: TransactionRepository,
    private val idGenerator: IdGenerator,
    private val clock: Clock,
) {
    suspend operator fun invoke(
        quickUpdateDate: LocalDate,
        swing: BigSwing,
    ): TransactionResult {
        val (asset, current) = assets.observeById(swing.assetId).first() ?: return TransactionResult.NotFound
        val input =
            TransactionInput(
                type = if (swing.change.signum() > 0) TransactionType.DEPOSIT else TransactionType.WITHDRAW,
                date = quickUpdateDate,
                amount = swing.change.abs().toPlainString(),
                note = NOTE,
            )
        val now = clock.nowMillis()
        val before = current.copy(value = swing.before)
        val transaction = input.toTransaction(idGenerator.newId(), asset.id, asset.costBasis, before, now, now)
        transactions.record(transaction, transaction.costBasisAfter(asset.costBasis))
        return TransactionResult.Saved(transaction)
    }

    private companion object {
        const val NOTE = "Từ cập nhật nhanh"
    }
}
