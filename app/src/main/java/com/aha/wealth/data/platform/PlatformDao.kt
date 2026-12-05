package com.aha.wealth.data.platform

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PlatformDao {
    @Query("SELECT * FROM platform")
    fun observeAll(): Flow<List<PlatformEntity>>

    @Query("SELECT * FROM platform WHERE id = :id")
    fun observeById(id: String): Flow<PlatformEntity?>

    @Query("SELECT * FROM platform WHERE id = :id")
    suspend fun getById(id: String): PlatformEntity?

    @Query("SELECT * FROM platform WHERE name_key = :nameKey")
    suspend fun findByNameKey(nameKey: String): PlatformEntity?

    @Insert
    suspend fun insert(entity: PlatformEntity)

    @Update
    suspend fun update(entity: PlatformEntity)

    @Query("DELETE FROM platform WHERE id = :id")
    suspend fun deleteById(id: String)
}
