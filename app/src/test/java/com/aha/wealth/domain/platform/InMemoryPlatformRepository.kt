package com.aha.wealth.domain.platform

import com.aha.wealth.core.common.NameNormalizer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

class InMemoryPlatformRepository(
    initial: List<Platform> = emptyList(),
) : PlatformRepository {
    private val platforms = MutableStateFlow(initial)

    val all: List<Platform> get() = platforms.value

    override fun observeAll(): Flow<List<Platform>> = platforms

    override fun observeById(id: String): Flow<Platform?> =
        platforms.map { list -> list.firstOrNull { it.id == id } }.distinctUntilChanged()

    override suspend fun getById(id: String): Platform? = platforms.value.firstOrNull { it.id == id }

    override suspend fun findByNameKey(nameKey: String): Platform? =
        platforms.value.firstOrNull { NameNormalizer.key(it.name) == nameKey }

    override suspend fun insert(platform: Platform) {
        check(findByNameKey(NameNormalizer.key(platform.name)) == null) { "nameKey must be unique" }
        platforms.update { it + platform }
    }

    override suspend fun update(platform: Platform) {
        platforms.update { list -> list.map { if (it.id == platform.id) platform else it } }
    }

    override suspend fun delete(id: String) {
        platforms.update { list -> list.filterNot { it.id == id } }
    }
}
