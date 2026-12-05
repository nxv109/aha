package com.aha.wealth.data.asset

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey
import com.aha.wealth.data.platform.PlatformEntity

@Entity(
    tableName = "asset",
    foreignKeys = [
        ForeignKey(
            entity = AssetCategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["category_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
        ForeignKey(
            entity = PlatformEntity::class,
            parentColumns = ["id"],
            childColumns = ["platform_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [
        Index(value = ["platform_id", "name_key"]),
        Index(value = ["category_id"]),
    ],
)
data class AssetEntity(
    @PrimaryKey val id: String,
    val name: String,
    @ColumnInfo(name = "name_key") val nameKey: String,
    @ColumnInfo(name = "category_id") val categoryId: String,
    @ColumnInfo(name = "platform_id") val platformId: String,
    @ColumnInfo(name = "valuation_method") val valuationMethod: String,
    val unit: String?,
    val currency: String,
    @ColumnInfo(name = "cost_basis") val costBasis: String?,
    val note: String?,
    val status: String,
    @ColumnInfo(name = "stopped_at") val stoppedAt: Long?,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
)
