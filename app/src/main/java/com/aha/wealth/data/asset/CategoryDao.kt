package com.aha.wealth.data.asset

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDao {
    @Query("SELECT * FROM asset_category ORDER BY sort_order")
    fun observeAll(): Flow<List<AssetCategoryEntity>>

    @Query("SELECT * FROM asset_category WHERE id = :id")
    suspend fun getById(id: String): AssetCategoryEntity?

    @Query("SELECT * FROM asset_category WHERE name_key = :nameKey LIMIT 1")
    suspend fun findByNameKey(nameKey: String): AssetCategoryEntity?

    @Query("SELECT MAX(sort_order) FROM asset_category")
    suspend fun maxSortOrder(): Int?

    @Query("SELECT COUNT(*) FROM asset WHERE category_id = :id AND status = 'TRACKED'")
    suspend fun countTrackedAssets(id: String): Int

    @Query("SELECT COUNT(*) FROM asset WHERE category_id = :id")
    suspend fun countAssets(id: String): Int

    @Insert
    suspend fun insert(entity: AssetCategoryEntity)

    @Update
    suspend fun update(entity: AssetCategoryEntity)

    /** Room runs one call in one transaction. */
    @Update
    suspend fun updateAll(entities: List<AssetCategoryEntity>)

    @Query("DELETE FROM asset_category WHERE id = :id")
    suspend fun deleteById(id: String)
}
