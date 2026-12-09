package com.aha.wealth.domain.csvimport

import com.aha.wealth.domain.asset.Asset
import com.aha.wealth.domain.asset.Valuation
import com.aha.wealth.domain.platform.Platform

/** C7: writes a whole import at once; if any write fails, none of it is kept. */
interface ImportRepository {
    suspend fun saveAll(
        platforms: List<Platform>,
        assets: List<Asset>,
        valuations: List<Valuation>,
    )
}
