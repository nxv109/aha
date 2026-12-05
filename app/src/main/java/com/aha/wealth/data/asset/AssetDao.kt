package com.aha.wealth.data.asset

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query

@Dao
interface AssetDao {
    @Query("SELECT * FROM asset_category ORDER BY sort_order")
    suspend fun categories(): List<AssetCategoryEntity>

    @Insert
    suspend fun insertAsset(entity: AssetEntity)

    @Insert
    suspend fun insertValuation(entity: ValuationEntity)

    @Query("SELECT * FROM asset WHERE id = :id")
    suspend fun getAsset(id: String): AssetEntity?

    @Query("SELECT * FROM valuation WHERE asset_id = :assetId ORDER BY valuation_date DESC, created_at DESC")
    suspend fun valuations(assetId: String): List<ValuationEntity>

    @Query("DELETE FROM asset WHERE id = :id")
    suspend fun deleteAsset(id: String)
}
