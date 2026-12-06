package com.aha.wealth.domain.asset

import com.aha.wealth.core.common.Clock
import com.aha.wealth.domain.platform.PlatformRepository
import com.aha.wealth.domain.stale.StaleRule
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.Collator
import java.time.Instant
import java.time.ZoneId
import java.util.Locale
import javax.inject.Inject

/** Largest value first; equal values by Vietnamese name order. */
private val byValueThenName =
    compareByDescending<AssetListItem> { it.current.value }
        .thenBy(Collator.getInstance(Locale.forLanguageTag("vi-VN"))) { it.asset.name }

data class AssetListItem(
    val asset: Asset,
    val current: Valuation,
    val platformName: String,
    /** F-008: days since the current valuation when the asset is stale, otherwise null. */
    val staleDays: Int? = null,
)

data class AssetGroup(
    val category: AssetCategory,
    val items: List<AssetListItem>,
    val total: BigDecimal,
    val sharePercent: BigDecimal?,
) {
    val categoryId: String get() = category.id
}

data class AssetOverview(
    val trackedCount: Int,
    val total: BigDecimal,
    val groups: List<AssetGroup>,
    val stopped: List<AssetListItem>,
) {
    val isEmpty: Boolean get() = trackedCount == 0 && stopped.isEmpty()

    /** Every tracked asset in one list, largest value first. */
    val tracked: List<AssetListItem> get() = groups.flatMap { it.items }.sortedWith(byValueThenName)
}

class ObserveAssetsUseCase @Inject constructor(
    private val assets: AssetRepository,
    private val platforms: PlatformRepository,
    private val categories: AssetCategoryRepository,
    private val clock: Clock,
    private val zoneId: ZoneId,
) {
    /** Every asset, or only those on [platformId]. */
    operator fun invoke(platformId: String? = null): Flow<AssetOverview> =
        combine(assets.observeAll(), platforms.observeAll(), categories.observeAll()) { all, platformList, groups ->
            val names = platformList.associate { it.id to it.name }
            val byId = groups.associateBy { it.id }
            // Read at each emission, so a new day shows on the next one (S7 of F-008).
            val today = Instant.ofEpochMilli(clock.nowMillis()).atZone(zoneId).toLocalDate()
            val rows = if (platformId == null) all else all.filter { it.asset.platformId == platformId }
            val items =
                rows.map {
                    val threshold =
                        (
                            byId[it.asset.categoryId] ?: AssetCategory.unknown(
                                it.asset.categoryId,
                            )
                        ).staleAfterDays
                    AssetListItem(
                        it.asset,
                        it.current,
                        names[it.asset.platformId].orEmpty(),
                        StaleRule.staleDays(it.asset.status, it.current.valuationDate, threshold, today),
                    )
                }
            val (tracked, stopped) = items.partition { it.asset.status == AssetStatus.TRACKED }
            val total = tracked.sumOf { it.current.value }
            AssetOverview(
                trackedCount = tracked.size,
                total = total,
                groups = groupsOf(tracked, total, byId),
                stopped = stopped.sortedWith(byValueThenName),
            )
        }

    private fun groupsOf(
        tracked: List<AssetListItem>,
        total: BigDecimal,
        categories: Map<String, AssetCategory>,
    ): List<AssetGroup> =
        tracked
            .groupBy { it.asset.categoryId }
            .map { (categoryId, items) ->
                val groupTotal = items.sumOf { it.current.value }
                AssetGroup(
                    categories[categoryId] ?: AssetCategory.unknown(categoryId),
                    items.sortedWith(byValueThenName),
                    groupTotal,
                    SharePercent.of(groupTotal, total),
                )
            }.sortedWith(compareByDescending<AssetGroup> { it.total }.thenBy { it.category.sortOrder })
}

object SharePercent {
    private val hundred = BigDecimal(100)

    fun of(
        part: BigDecimal,
        whole: BigDecimal,
    ): BigDecimal? = if (whole.signum() == 0) null else part.multiply(hundred).divide(whole, 1, RoundingMode.HALF_UP)
}
