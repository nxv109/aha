package com.aha.wealth.data.asset

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey

@Entity(
    tableName = "valuation",
    foreignKeys = [
        ForeignKey(
            entity = AssetEntity::class,
            parentColumns = ["id"],
            childColumns = ["asset_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["asset_id", "valuation_date"])],
)
data class ValuationEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "asset_id") val assetId: String,
    @ColumnInfo(name = "valuation_date") val valuationDate: Long,
    val quantity: String?,
    @ColumnInfo(name = "unit_price") val unitPrice: String?,
    val value: String,
    val currency: String,
    val source: String,
    @ColumnInfo(name = "created_at") val createdAt: Long,
)
