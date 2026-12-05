package com.aha.wealth.data.platform

import com.aha.wealth.domain.platform.Platform
import com.aha.wealth.domain.platform.PlatformRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class RoomPlatformRepository @Inject constructor(
    private val dao: PlatformDao,
) : PlatformRepository {
    override fun observeAll(): Flow<List<Platform>> = dao.observeAll().map { rows -> rows.map { it.toDomain() } }

    override fun observeById(id: String): Flow<Platform?> = dao.observeById(id).map { it?.toDomain() }

    override suspend fun getById(id: String): Platform? = dao.getById(id)?.toDomain()

    override suspend fun findByNameKey(nameKey: String): Platform? = dao.findByNameKey(nameKey)?.toDomain()

    override suspend fun insert(platform: Platform) = dao.insert(platform.toEntity())

    override suspend fun update(platform: Platform) = dao.update(platform.toEntity())

    override suspend fun delete(id: String) = dao.deleteById(id)
}
