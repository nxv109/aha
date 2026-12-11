package com.aha.wealth.domain.transaction

import com.aha.wealth.domain.asset.InMemoryAssetRepository
import com.aha.wealth.domain.asset.Valuation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import java.math.BigDecimal
import java.time.LocalDate

/** Transactions in memory for domain and ViewModel tests; a write sets the cost basis on [assets] like Room does. */
class InMemoryTransactionRepository(
    private val assets: InMemoryAssetRepository,
    initial: List<AssetTransaction> = emptyList(),
) : TransactionRepository {
    private val flow = MutableStateFlow(initial)

    val transactions: List<AssetTransaction> get() = flow.value

    private val newestFirst = compareByDescending<AssetTransaction> { it.date }.thenByDescending { it.createdAt }

    override fun observeAll(): Flow<List<AssetTransaction>> = flow.map { it.sortedWith(newestFirst) }

    override fun observeSince(from: LocalDate): Flow<List<AssetTransaction>> =
        observeAll().map { list -> list.filter { !it.date.isBefore(from) } }

    override fun observeForAsset(assetId: String): Flow<List<AssetTransaction>> =
        observeAll().map { list -> list.filter { it.assetId == assetId || it.counterAssetId == assetId } }

    override suspend fun get(id: String): AssetTransaction? = flow.value.firstOrNull { it.id == id }

    override suspend fun hasAny(assetId: String): Boolean =
        flow.value.any { it.assetId == assetId || it.counterAssetId == assetId }

    override suspend fun record(
        transaction: AssetTransaction,
        assetCostBasis: BigDecimal?,
        valuation: Valuation?,
        replacingValuationId: String?,
    ) {
        setCostBasis(transaction.assetId, assetCostBasis)
        flow.update { it + transaction }
        valuation?.let { assets.addValuation(it, replacingValuationId) }
    }

    override suspend fun update(
        transaction: AssetTransaction,
        assetCostBasis: BigDecimal?,
    ) {
        setCostBasis(transaction.assetId, assetCostBasis)
        flow.update { list -> list.map { if (it.id == transaction.id) transaction else it } }
    }

    private suspend fun setCostBasis(
        assetId: String,
        costBasis: BigDecimal?,
    ) {
        val asset = assets.get(assetId) ?: return
        assets.update(asset.copy(costBasis = costBasis))
    }
}
