package com.aha.wealth.data.asset

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.PrimaryKey

@Entity(tableName = "asset_category")
data class AssetCategoryEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "is_default") val isDefault: Boolean,
    val name: String?,
    @ColumnInfo(name = "default_method") val defaultMethod: String,
    @ColumnInfo(name = "sort_order") val sortOrder: Int,
)
