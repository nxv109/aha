package com.aha.wealth.data.transaction

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Update
import kotlinx.coroutines.flow.Flow

/** Writes keep a transaction and its asset's cost basis together (T6, T8, T9). */
@Dao
interface TransactionDao {
    @Query("SELECT * FROM asset_transaction ORDER BY transaction_date DESC, created_at DESC")
    fun observeAll(): Flow<List<TransactionEntity>>

    /** H-S1 by period: from [fromEpochDay] on, through the `transaction_date` index. */
    @Query(
        "SELECT * FROM asset_transaction WHERE transaction_date >= :fromEpochDay " +
            "ORDER BY transaction_date DESC, created_at DESC",
    )
    fun observeSince(fromEpochDay: Long): Flow<List<TransactionEntity>>

    /** The asset's transactions, as source or as target of a transfer. */
    @Query(
        "SELECT * FROM asset_transaction WHERE asset_id = :assetId OR counter_asset_id = :assetId " +
            "ORDER BY transaction_date DESC, created_at DESC",
    )
    fun observeForAsset(assetId: String): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM asset_transaction WHERE id = :id")
    suspend fun get(id: String): TransactionEntity?

    @Query("SELECT EXISTS(SELECT 1 FROM asset_transaction WHERE asset_id = :assetId OR counter_asset_id = :assetId)")
    suspend fun hasAny(assetId: String): Boolean

    @Insert
    suspend fun insert(transaction: TransactionEntity)

    @Update
    suspend fun update(transaction: TransactionEntity)

    @Query("UPDATE asset SET cost_basis = :costBasis WHERE id = :assetId")
    suspend fun setCostBasis(
        assetId: String,
        costBasis: String?,
    )

    /** The cost basis is written first, so a transaction that cannot be stored leaves it as it was. */
    @Transaction
    suspend fun insertWithCostBasis(
        transaction: TransactionEntity,
        costBasis: String?,
    ) {
        setCostBasis(transaction.assetId, costBasis)
        insert(transaction)
    }

    @Transaction
    suspend fun updateWithCostBasis(
        transaction: TransactionEntity,
        costBasis: String?,
    ) {
        setCostBasis(transaction.assetId, costBasis)
        update(transaction)
    }
}
