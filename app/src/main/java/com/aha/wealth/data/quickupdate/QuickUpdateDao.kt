package com.aha.wealth.data.quickupdate

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Transaction
import com.aha.wealth.data.asset.ValuationEntity

@Dao
interface QuickUpdateDao {
    @Insert
    suspend fun insert(entity: QuickUpdateEntity)

    @Insert
    suspend fun insertValuations(entities: List<ValuationEntity>)

    @Query("DELETE FROM valuation WHERE id IN (:ids)")
    suspend fun deleteValuations(ids: List<String>)

    @Query("SELECT * FROM quick_update WHERE id = :id")
    suspend fun get(id: String): QuickUpdateEntity?

    /** U10 and V2: the quick update, the removal of the replaced valuations and the new ones, all or nothing. */
    @Transaction
    suspend fun save(
        quickUpdate: QuickUpdateEntity,
        valuations: List<ValuationEntity>,
        replacedIds: List<String>,
    ) {
        insert(quickUpdate)
        if (replacedIds.isNotEmpty()) deleteValuations(replacedIds)
        insertValuations(valuations)
    }
}
