package com.aha.wealth.data.csvimport

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Transaction
import com.aha.wealth.data.asset.AssetEntity
import com.aha.wealth.data.asset.ValuationEntity
import com.aha.wealth.data.platform.PlatformEntity

/** C7 of F-016: one import is one transaction; a failed insert rolls back the whole file. */
@Dao
interface ImportDao {
    @Insert
    suspend fun insertPlatforms(entities: List<PlatformEntity>)

    @Insert
    suspend fun insertAssets(entities: List<AssetEntity>)

    @Insert
    suspend fun insertValuations(entities: List<ValuationEntity>)

    @Transaction
    suspend fun insertAll(
        platforms: List<PlatformEntity>,
        assets: List<AssetEntity>,
        valuations: List<ValuationEntity>,
    ) {
        insertPlatforms(platforms)
        insertAssets(assets)
        insertValuations(valuations)
    }
}
