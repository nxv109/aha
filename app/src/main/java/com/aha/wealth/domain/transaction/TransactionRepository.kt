package com.aha.wealth.domain.transaction

import com.aha.wealth.domain.asset.Valuation
import kotlinx.coroutines.flow.Flow
import java.math.BigDecimal
import java.time.LocalDate

/** Newest first: by date, then by creation time. Every write sets the asset's cost basis in the same transaction (T6). */
interface TransactionRepository {
    fun observeAll(): Flow<List<AssetTransaction>>

    /** From [from] on, for H-S1's periods. */
    fun observeSince(from: LocalDate): Flow<List<AssetTransaction>>

    /** The asset's transactions as source or as receiving end of a transfer. */
    fun observeForAsset(assetId: String): Flow<List<AssetTransaction>>

    suspend fun get(id: String): AssetTransaction?

    /** A7: whether the asset has any transaction, as source or as target. */
    suspend fun hasAny(assetId: String): Boolean

    /**
     * Stores [transaction], sets its asset's cost basis to [assetCostBasis] and, when given, adds [valuation] in
     * place of [replacingValuationId] (T7), all together.
     */
    suspend fun record(
        transaction: AssetTransaction,
        assetCostBasis: BigDecimal?,
        valuation: Valuation? = null,
        replacingValuationId: String? = null,
    )

    /** Replaces [transaction] (an edit or a cancel) and sets its asset's cost basis to [assetCostBasis], together. */
    suspend fun update(
        transaction: AssetTransaction,
        assetCostBasis: BigDecimal?,
    )
}
