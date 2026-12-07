package com.aha.wealth.data.transaction

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey
import com.aha.wealth.data.asset.AssetEntity

/** F-013: one transaction; an asset with any (as source or target) cannot be deleted (A7). */
@Entity(
    tableName = "asset_transaction",
    foreignKeys = [
        ForeignKey(
            entity = AssetEntity::class,
            parentColumns = ["id"],
            childColumns = ["asset_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
        ForeignKey(
            entity = AssetEntity::class,
            parentColumns = ["id"],
            childColumns = ["counter_asset_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [
        Index(value = ["asset_id", "transaction_date"]),
        Index(value = ["counter_asset_id"]),
        Index(value = ["transaction_date"]),
    ],
)
data class TransactionEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "asset_id") val assetId: String,
    @ColumnInfo(name = "counter_asset_id") val counterAssetId: String?,
    val type: String,
    /** Epoch day, like `valuation.valuation_date`. */
    @ColumnInfo(name = "transaction_date") val transactionDate: Long,
    val quantity: String?,
    @ColumnInfo(name = "unit_price") val unitPrice: String?,
    val fee: String?,
    val amount: String,
    @ColumnInfo(name = "external_money") val externalMoney: Boolean,
    @ColumnInfo(name = "cost_delta") val costDelta: String?,
    val currency: String,
    val note: String?,
    val status: String,
    @ColumnInfo(name = "canceled_at") val canceledAt: Long?,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
)
