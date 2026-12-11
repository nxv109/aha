package com.aha.wealth.presentation.transaction

import com.aha.wealth.domain.asset.Asset
import com.aha.wealth.domain.asset.AssetCategoryRepository
import com.aha.wealth.domain.asset.AssetRepository
import com.aha.wealth.domain.transaction.TransactionRepository
import com.aha.wealth.domain.transaction.TransactionStatus
import com.aha.wealth.domain.transaction.costBasisWithout
import kotlinx.coroutines.flow.first

/** What the record flow reads: an asset with its current valuation, a transfer's target, an edit's start. */
internal class TransactionAssets(
    private val assets: AssetRepository,
    private val categories: AssetCategoryRepository,
    private val transactions: TransactionRepository,
) {
    suspend fun chosen(assetId: String): TransactionAsset? {
        val row = assets.observeById(assetId).first() ?: return null
        return TransactionAsset(row.asset, row.current, investing(row.asset))
    }

    suspend fun target(assetId: String): TransactionTarget? {
        val target = assets.get(assetId) ?: return null
        return TransactionTarget(target.id, target.name, investing(target))
    }

    /** T8: [state] holding every field of the stored transaction; null when it is gone or canceled. */
    suspend fun edit(
        id: String,
        state: RecordTransactionState,
    ): RecordTransactionState? {
        val tx = transactions.get(id)?.takeIf { it.status == TransactionStatus.ACTIVE } ?: return null
        val chosen = chosen(tx.assetId) ?: return null
        val draft = tx.toDraft()
        return state.copy(
            draft = draft,
            initial = draft,
            asset = chosen,
            initialAssetId = chosen.asset.id,
            target = tx.counterAssetId?.let { target(it) },
            costBase = tx.costBasisWithout(chosen.asset.costBasis),
            attempted = true,
            loading = false,
        )
    }

    private suspend fun investing(asset: Asset): Boolean = categories.get(asset.categoryId)?.countsAsInvestment ?: true
}
