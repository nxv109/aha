package com.aha.wealth.domain.asset

import com.aha.wealth.core.common.Clock
import com.aha.wealth.core.common.NameNormalizer
import com.aha.wealth.domain.platform.PlatformRepository
import com.aha.wealth.domain.platform.PlatformStatus
import com.aha.wealth.domain.transaction.TransactionRepository
import javax.inject.Inject

sealed interface AssetActionResult {
    data object Done : AssetActionResult

    data object NotFound : AssetActionResult

    data class PlatformArchived(
        val platformName: String,
    ) : AssetActionResult

    /** G9: reopening waits until the asset's group is restored. */
    data class CategoryArchived(
        val categoryName: String,
    ) : AssetActionResult

    data object NameTaken : AssetActionResult

    data object HasHistory : AssetActionResult
}

/** A5: the asset leaves every total from today; its valuations stay. */
class StopTrackingAssetUseCase @Inject constructor(
    private val assets: AssetRepository,
    private val clock: Clock,
) {
    suspend operator fun invoke(assetId: String): AssetActionResult {
        val asset = assets.get(assetId) ?: return AssetActionResult.NotFound
        if (asset.status == AssetStatus.TRACKED) {
            val now = clock.nowMillis()
            assets.update(asset.copy(status = AssetStatus.STOPPED, stoppedAt = now, updatedAt = now))
        }
        return AssetActionResult.Done
    }
}

/** A6: tracks a stopped asset again, unless its platform or its group (G9) is archived or the name is taken (A2). */
class ReopenAssetUseCase @Inject constructor(
    private val assets: AssetRepository,
    private val platforms: PlatformRepository,
    private val categories: AssetCategoryRepository,
    private val clock: Clock,
) {
    suspend operator fun invoke(assetId: String): AssetActionResult {
        val asset = assets.get(assetId) ?: return AssetActionResult.NotFound
        if (asset.status == AssetStatus.TRACKED) return AssetActionResult.Done
        val platform = platforms.getById(asset.platformId)
        val archivedGroup = categories.get(asset.categoryId)?.takeIf { it.status == AssetCategoryStatus.ARCHIVED }
        return when {
            platform?.status != PlatformStatus.ACTIVE -> {
                AssetActionResult.PlatformArchived(platform?.name.orEmpty())
            }

            archivedGroup != null -> {
                AssetActionResult.CategoryArchived(archivedGroup.name.orEmpty())
            }

            assets.findTrackedByName(asset.platformId, NameNormalizer.key(asset.name)) != null -> {
                AssetActionResult.NameTaken
            }

            else -> {
                assets.update(asset.copy(status = AssetStatus.TRACKED, stoppedAt = null, updatedAt = clock.nowMillis()))
                AssetActionResult.Done
            }
        }
    }
}

/** A7: an asset entered by mistake goes for good, but only while it has its first valuation alone. */
class DeleteAssetUseCase @Inject constructor(
    private val assets: AssetRepository,
    private val transactions: TransactionRepository,
) {
    suspend operator fun invoke(assetId: String): AssetActionResult {
        if (assets.get(assetId) == null) return AssetActionResult.NotFound
        if (assets.valuationCount(assetId) != 1 || transactions.hasAny(assetId)) return AssetActionResult.HasHistory
        assets.delete(assetId)
        return AssetActionResult.Done
    }
}
