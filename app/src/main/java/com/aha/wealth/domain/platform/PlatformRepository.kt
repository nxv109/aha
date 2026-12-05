package com.aha.wealth.domain.platform

import kotlinx.coroutines.flow.Flow

interface PlatformRepository {
    fun observeAll(): Flow<List<Platform>>

    fun observeById(id: String): Flow<Platform?>

    suspend fun getById(id: String): Platform?

    suspend fun findByNameKey(nameKey: String): Platform?

    suspend fun insert(platform: Platform)

    suspend fun update(platform: Platform)

    suspend fun delete(id: String)
}
