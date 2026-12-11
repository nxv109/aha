package com.aha.wealth.domain.asset

import com.aha.wealth.core.common.Clock
import com.aha.wealth.core.common.IdGenerator
import com.aha.wealth.core.common.NameNormalizer
import com.aha.wealth.domain.goal.GoalRepository
import com.aha.wealth.domain.goal.GoalStatus
import com.aha.wealth.domain.goal.allocation.AllocationRules
import com.aha.wealth.domain.platform.PlatformRepository
import com.aha.wealth.domain.platform.PlatformStatus
import java.math.BigDecimal
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject

class CreateAssetUseCase @Inject constructor(
    private val assets: AssetRepository,
    private val categories: AssetCategoryRepository,
    private val platforms: PlatformRepository,
    private val goals: GoalRepository,
    private val idGenerator: IdGenerator,
    private val clock: Clock,
    private val zoneId: ZoneId,
) {
    /** [allocations] maps a goal id to the whole percent of the new asset it takes (G-S7 of F-011). */
    suspend operator fun invoke(
        input: NewAssetInput,
        allocations: Map<String, Int> = emptyMap(),
    ): AssetResult {
        val now = clock.nowMillis()
        val name = NameNormalizer.displayName(input.name)
        val errors =
            AssetValidation
                .validate(
                    input,
                    categories.get(input.categoryId),
                    Instant.ofEpochMilli(now).atZone(zoneId).toLocalDate(),
                ).toMutableSet()
        input.platformId?.let { platformId ->
            val platform = platforms.getById(platformId)
            when {
                platform == null || platform.status != PlatformStatus.ACTIVE -> {
                    errors += AssetError.PlatformUnavailable
                }

                AssetValidation.nameError(name) == null &&
                    assets.findTrackedByName(platformId, NameNormalizer.key(name)) != null -> {
                    errors +=
                        AssetError.NameTaken
                }
            }
        }
        if (!sharesAllowed(allocations)) errors += AssetError.AllocationRejected
        if (errors.isNotEmpty()) return AssetResult.Invalid(errors)

        val asset = newAsset(input, name, now)
        assets.create(asset, firstValuation(input, asset.id, now), allocations)
        return AssetResult.Saved(asset.id)
    }

    /** M5 and M6 for an asset that has no share yet: whole 1–100 each, 100 at most in all, active goals only. */
    private suspend fun sharesAllowed(allocations: Map<String, Int>): Boolean =
        allocations.values.all { it in 1..AllocationRules.MAX_PERCENT } &&
            allocations.values.sum() <= AllocationRules.MAX_PERCENT &&
            allocations.keys.all { goals.get(it)?.status == GoalStatus.ACTIVE }

    private fun newAsset(
        input: NewAssetInput,
        name: String,
        now: Long,
    ) = Asset(
        id = idGenerator.newId(),
        name = name,
        categoryId = input.categoryId,
        platformId = checkNotNull(input.platformId),
        valuationMethod = input.valuationMethod,
        unit = input.unit.takeIf { input.valuationMethod == ValuationMethod.QUANTITY_PRICE },
        currency = Currencies.VND,
        costBasis = input.costBasis.takeIf { it.isNotBlank() }?.let(::amount),
        note = input.note.trim().ifEmpty { null },
        status = AssetStatus.TRACKED,
        stoppedAt = null,
        createdAt = now,
        updatedAt = now,
    )

    private fun firstValuation(
        input: NewAssetInput,
        assetId: String,
        now: Long,
    ): Valuation {
        val template =
            Valuation(
                id = idGenerator.newId(),
                assetId = assetId,
                valuationDate = input.valuationDate,
                quantity = null,
                unitPrice = null,
                value = BigDecimal.ZERO,
                currency = Currencies.VND,
                source = ValuationSource.MANUAL,
                createdAt = now,
            )
        return when (input.valuationMethod) {
            ValuationMethod.TOTAL_VALUE -> {
                template.copy(value = amount(input.totalValue))
            }

            ValuationMethod.QUANTITY_PRICE -> {
                val quantity = amount(input.quantity)
                val unitPrice = amount(input.unitPrice)
                template.copy(
                    quantity = quantity,
                    unitPrice = unitPrice,
                    value = ValuationMath.value(quantity, unitPrice),
                )
            }
        }
    }

    private fun amount(text: String): BigDecimal = checkNotNull(DecimalInput.parse(text)).normalized()
}
