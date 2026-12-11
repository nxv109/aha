package com.aha.wealth.data.transaction

import com.aha.wealth.data.asset.toEntity
import com.aha.wealth.domain.asset.Valuation
import com.aha.wealth.domain.transaction.AssetTransaction
import com.aha.wealth.domain.transaction.TransactionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.math.BigDecimal
import java.time.LocalDate
import javax.inject.Inject

class RoomTransactionRepository @Inject constructor(
    private val dao: TransactionDao,
) : TransactionRepository {
    override fun observeAll(): Flow<List<AssetTransaction>> =
        dao.observeAll().map { rows ->
            rows.map { it.toDomain() }
        }

    override fun observeSince(from: LocalDate): Flow<List<AssetTransaction>> =
        dao.observeSince(from.toEpochDay()).map { rows -> rows.map { it.toDomain() } }

    override fun observeForAsset(assetId: String): Flow<List<AssetTransaction>> =
        dao.observeForAsset(assetId).map { rows -> rows.map { it.toDomain() } }

    override suspend fun get(id: String): AssetTransaction? = dao.get(id)?.toDomain()

    override suspend fun hasAny(assetId: String): Boolean = dao.hasAny(assetId)

    override suspend fun record(
        transaction: AssetTransaction,
        assetCostBasis: BigDecimal?,
        valuation: Valuation?,
        replacingValuationId: String?,
    ) = dao.insertWithCostBasis(
        transaction.toEntity(),
        assetCostBasis?.toPlainString(),
        valuation?.toEntity(),
        replacingValuationId,
    )

    override suspend fun update(
        transaction: AssetTransaction,
        assetCostBasis: BigDecimal?,
    ) = dao.updateWithCostBasis(transaction.toEntity(), assetCostBasis?.toPlainString())
}
