package com.aha.wealth.data.asset

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey

@Entity(tableName = "asset_category", indices = [Index(value = ["name_key"])])
data class AssetCategoryEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "is_default") val isDefault: Boolean,
    val name: String?,
    @ColumnInfo(name = "default_method") val defaultMethod: String,
    @ColumnInfo(name = "sort_order") val sortOrder: Int,
    // The defaults let migration 3 → 4 add the columns to existing rows; Room checks they match the SQL.
    @ColumnInfo(name = "name_key", defaultValue = "") val nameKey: String,
    @ColumnInfo(defaultValue = "ACTIVE") val status: String,
    @ColumnInfo(name = "archived_at") val archivedAt: Long?,
    @ColumnInfo(name = "created_at", defaultValue = "0") val createdAt: Long,
    @ColumnInfo(name = "updated_at", defaultValue = "0") val updatedAt: Long,
    // Migration 4 → 5 adds the column with 35, then sets the yearly groups (F-008).
    @ColumnInfo(name = "stale_after_days", defaultValue = "35") val staleAfterDays: Int,
    // Migration 7 → 8 adds the column with 1, then sets "cash" to 0 (F-013).
    @ColumnInfo(name = "counts_as_investment", defaultValue = "1") val countsAsInvestment: Boolean,
)
