package com.aha.wealth.domain.asset

import com.aha.wealth.core.common.Clock
import com.aha.wealth.core.common.IdGenerator
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject

sealed interface ValuationResult {
    data class Saved(
        val valuation: Valuation,
    ) : ValuationResult

    data class Invalid(
        val errors: Set<AssetError>,
    ) : ValuationResult

    data class Deleted(
        val valuation: Valuation,
    ) : ValuationResult

    /** The asset or the valuation no longer exists (V7). */
    data object NotFound : ValuationResult

    /** V1: a stopped asset gets no new valuation. */
    data object AssetStopped : ValuationResult

    /** V4: an asset keeps at least one valuation. */
    data object LastValuation : ValuationResult
}

class AddValuationUseCase @Inject constructor(
    private val assets: AssetRepository,
    private val idGenerator: IdGenerator,
    private val clock: Clock,
    private val zoneId: ZoneId,
) {
    suspend operator fun invoke(
        assetId: String,
        input: ValuationInput,
    ): ValuationResult {
        val asset = assets.get(assetId) ?: return ValuationResult.NotFound
        if (asset.status == AssetStatus.STOPPED) return ValuationResult.AssetStopped
        val now = clock.nowMillis()
        val errors =
            ValuationRules.validate(
                asset.valuationMethod,
                input,
                Instant.ofEpochMilli(now).atZone(zoneId).toLocalDate(),
            )
        if (errors.isNotEmpty()) return ValuationResult.Invalid(errors)

        val valuation = input.toValuation(asset, idGenerator.newId(), now)
        assets.addValuation(valuation, replacingId = assets.findValuationOn(assetId, input.date)?.id)
        return ValuationResult.Saved(valuation)
    }
}

/** Builds the valuation [input] describes; call only once [ValuationRules.validate] found no error. */
internal fun ValuationInput.toValuation(
    asset: Asset,
    id: String,
    createdAt: Long,
): Valuation {
    val byQuantity = asset.valuationMethod == ValuationMethod.QUANTITY_PRICE
    return Valuation(
        id = id,
        assetId = asset.id,
        valuationDate = date,
        quantity = if (byQuantity) ValuationRules.quantity(this) else null,
        unitPrice = if (byQuantity) ValuationRules.unitPrice(this) else null,
        value = checkNotNull(ValuationRules.value(asset.valuationMethod, this)),
        currency = Currencies.VND,
        source = ValuationSource.MANUAL,
        createdAt = createdAt,
    )
}
