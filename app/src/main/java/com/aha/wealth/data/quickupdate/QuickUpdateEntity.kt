package com.aha.wealth.data.quickupdate

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.PrimaryKey

/** One saved quick update (F-005): its update day and how many assets were edited or confirmed unchanged. */
@Entity(tableName = "quick_update")
data class QuickUpdateEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "valuation_date") val valuationDate: Long,
    @ColumnInfo(name = "saved_at") val savedAt: Long,
    @ColumnInfo(name = "edited_count") val editedCount: Int,
    @ColumnInfo(name = "unchanged_count") val unchangedCount: Int,
)
