package com.aha.wealth.data.asset

import androidx.room3.ColumnInfo
import androidx.room3.Embedded

data class AssetWithCurrentValuation(
    @Embedded val asset: AssetEntity,
    @Embedded(prefix = "current_") val current: ValuationEntity,
)

/** One row of [VALUES_ON_DAY]. */
data class AssetValueOnRow(
    @ColumnInfo(name = "asset_id") val assetId: String,
    val status: String,
    @ColumnInfo(name = "stopped_at") val stoppedAt: Long?,
    val value: String,
)

/** One row of [VALUATION_TIMELINE]: one valuation, with its asset's status. */
data class AssetTimelineRow(
    @ColumnInfo(name = "asset_id") val assetId: String,
    val status: String,
    @ColumnInfo(name = "stopped_at") val stoppedAt: Long?,
    @ColumnInfo(name = "valuation_date") val valuationDate: Long,
    val value: String,
)
