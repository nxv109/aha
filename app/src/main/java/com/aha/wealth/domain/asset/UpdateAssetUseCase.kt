package com.aha.wealth.domain.asset

import com.aha.wealth.core.common.Clock
import com.aha.wealth.core.common.NameNormalizer
import com.aha.wealth.domain.platform.PlatformRepository
import com.aha.wealth.domain.platform.PlatformStatus
import javax.inject.Inject

/** A4: changes an asset's details; its valuations are left as they are. */
class UpdateAssetUseCase @Inject constructor(
    private val assets: AssetRepository,
    private val categories: AssetCategoryRepository,
    private val platforms: PlatformRepository,
    private val clock: Clock,
) {
    suspend operator fun invoke(
        assetId: String,
        edit: AssetEdit,
    ): AssetResult {
        val asset = assets.get(assetId) ?: return AssetResult.Missing
        val name = NameNormalizer.displayName(edit.name)
        val category = categories.get(edit.categoryId)
        val errors = AssetEditRules.validate(edit, asset, assets.valuationCount(assetId), category).toMutableSet()
        edit.platformId?.let { platformId ->
            if (platformId != asset.platformId && platforms.getById(platformId)?.status != PlatformStatus.ACTIVE) {
                errors += AssetError.PlatformUnavailable
            } else if (AssetValidation.nameError(name) == null) {
                val match = assets.findTrackedByName(platformId, NameNormalizer.key(name))
                if (match != null && match.id != assetId) errors += AssetError.NameTaken
            }
        }
        if (errors.isNotEmpty()) return AssetResult.Invalid(errors)

        assets.update(
            asset.copy(
                name = name,
                categoryId = edit.categoryId,
                platformId = checkNotNull(edit.platformId),
                unit = edit.unit.takeIf { asset.valuationMethod == ValuationMethod.QUANTITY_PRICE },
                costBasis =
                    edit.costBasis.takeIf { it.isNotBlank() }?.let {
                        checkNotNull(
                            DecimalInput.parse(it),
                        ).normalized()
                    },
                note = edit.note.trim().ifEmpty { null },
                updatedAt = clock.nowMillis(),
            ),
        )
        return AssetResult.Saved(assetId)
    }
}
