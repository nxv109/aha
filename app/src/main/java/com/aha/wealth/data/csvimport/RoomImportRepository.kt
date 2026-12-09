package com.aha.wealth.data.csvimport

import com.aha.wealth.data.asset.toEntity
import com.aha.wealth.data.platform.toEntity
import com.aha.wealth.domain.asset.Asset
import com.aha.wealth.domain.asset.Valuation
import com.aha.wealth.domain.csvimport.ImportRepository
import com.aha.wealth.domain.platform.Platform
import javax.inject.Inject

class RoomImportRepository @Inject constructor(
    private val dao: ImportDao,
) : ImportRepository {
    override suspend fun saveAll(
        platforms: List<Platform>,
        assets: List<Asset>,
        valuations: List<Valuation>,
    ) = dao.insertAll(platforms.map { it.toEntity() }, assets.map { it.toEntity() }, valuations.map { it.toEntity() })
}
