package com.aha.wealth.domain.quickupdate

import com.aha.wealth.domain.asset.InMemoryAssetRepository
import com.aha.wealth.domain.asset.Valuation

/** Writes the valuations into [assets], so the asset fakes see what a quick update saved. */
class InMemoryQuickUpdateRepository(
    private val assets: InMemoryAssetRepository,
) : QuickUpdateRepository {
    val saved = mutableListOf<QuickUpdate>()

    override suspend fun save(
        quickUpdate: QuickUpdate,
        valuations: List<Valuation>,
        replacedIds: List<String>,
    ) {
        saved += quickUpdate
        replacedIds.forEach { assets.deleteValuation(it) }
        valuations.forEach { assets.addValuation(it) }
    }

    override suspend fun get(id: String): QuickUpdate? = saved.firstOrNull { it.id == id }
}
