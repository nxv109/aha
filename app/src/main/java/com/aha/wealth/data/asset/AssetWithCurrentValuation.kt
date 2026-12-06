package com.aha.wealth.data.asset

import androidx.room3.Embedded

data class AssetWithCurrentValuation(
    @Embedded val asset: AssetEntity,
    @Embedded(prefix = "current_") val current: ValuationEntity,
)
