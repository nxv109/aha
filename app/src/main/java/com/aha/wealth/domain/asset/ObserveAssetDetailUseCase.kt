package com.aha.wealth.domain.asset

import com.aha.wealth.domain.platform.PlatformRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.math.BigDecimal
import java.math.RoundingMode
import javax.inject.Inject

data class AssetDetail(
    val asset: Asset,
    val current: Valuation,
    val platformName: String,
    val valuations: List<Valuation>,
    val averageCost: BigDecimal?,
    val category: AssetCategory,
) {
    /** A7: only an asset that still has its first valuation alone may be deleted. */
    val canDelete: Boolean get() = valuations.size == 1
}

class ObserveAssetDetailUseCase @Inject constructor(
    private val assets: AssetRepository,
    private val platforms: PlatformRepository,
    private val categories: AssetCategoryRepository,
) {
    operator fun invoke(assetId: String): Flow<AssetDetail?> =
        combine(
            assets.observeById(assetId),
            assets.observeValuations(assetId),
            platforms.observeAll(),
            categories.observeAll(),
        ) { row, valuations, platformList, groups ->
            row?.let {
                AssetDetail(
                    asset = it.asset,
                    current = it.current,
                    platformName = platformList.firstOrNull { p -> p.id == it.asset.platformId }?.name.orEmpty(),
                    valuations = valuations,
                    averageCost = averageCost(it.asset.costBasis, it.current.quantity),
                    category =
                        groups.firstOrNull { g -> g.id == it.asset.categoryId }
                            ?: AssetCategory.unknown(it.asset.categoryId),
                )
            }
        }

    private fun averageCost(
        costBasis: BigDecimal?,
        quantity: BigDecimal?,
    ): BigDecimal? =
        if (costBasis == null || quantity == null || quantity.signum() == 0) {
            null
        } else {
            costBasis.divide(quantity, 0, RoundingMode.HALF_UP)
        }
}
