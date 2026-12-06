package com.aha.wealth.domain.quickupdate

import com.aha.wealth.domain.asset.Valuation

interface QuickUpdateRepository {
    /**
     * U10: stores [quickUpdate] and [valuations] in one transaction. The valuations [replacedIds] names, one per asset
     * that already had a valuation on the update day, are removed in the same transaction (V2 of F-006).
     */
    suspend fun save(
        quickUpdate: QuickUpdate,
        valuations: List<Valuation>,
        replacedIds: List<String>,
    )

    suspend fun get(id: String): QuickUpdate?
}
