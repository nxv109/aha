package com.aha.wealth.domain.asset

import com.aha.wealth.core.common.Clock
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject

class UpdateValuationUseCase @Inject constructor(
    private val assets: AssetRepository,
    private val clock: Clock,
    private val zoneId: ZoneId,
) {
    suspend operator fun invoke(
        valuationId: String,
        input: ValuationInput,
    ): ValuationResult {
        val valuation = assets.getValuation(valuationId) ?: return ValuationResult.NotFound
        val asset = assets.get(valuation.assetId) ?: return ValuationResult.NotFound
        val today = Instant.ofEpochMilli(clock.nowMillis()).atZone(zoneId).toLocalDate()
        val errors = ValuationRules.validate(asset.valuationMethod, input, today).toMutableSet()
        val sameDay = assets.findValuationOn(asset.id, input.date)
        if (sameDay != null && sameDay.id != valuation.id) errors += AssetError.DateTaken
        if (errors.isNotEmpty()) return ValuationResult.Invalid(errors)

        val edited = input.toValuation(asset, valuation.id, valuation.createdAt)
        assets.updateValuation(edited)
        return ValuationResult.Saved(edited)
    }
}

class DeleteValuationUseCase @Inject constructor(
    private val assets: AssetRepository,
) {
    suspend operator fun invoke(valuationId: String): ValuationResult {
        val valuation = assets.getValuation(valuationId) ?: return ValuationResult.NotFound
        if (assets.valuationCount(valuation.assetId) < 2) return ValuationResult.LastValuation
        assets.deleteValuation(valuationId)
        return ValuationResult.Deleted(valuation)
    }
}
