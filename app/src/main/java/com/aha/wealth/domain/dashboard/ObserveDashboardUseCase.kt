package com.aha.wealth.domain.dashboard

import com.aha.wealth.core.common.DefaultDispatcher
import com.aha.wealth.domain.asset.AssetOverview
import com.aha.wealth.domain.asset.AssetWithValue
import com.aha.wealth.domain.asset.ObserveAssetsUseCase
import com.aha.wealth.domain.asset.SharePercent
import com.aha.wealth.domain.platform.Platform
import com.aha.wealth.domain.platform.PlatformHoldings
import com.aha.wealth.domain.platform.PlatformListItem
import com.aha.wealth.domain.platform.PlatformRepository
import com.aha.wealth.domain.stale.StaleSummary
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import java.text.Collator
import java.util.Locale
import javax.inject.Inject

/** D4: largest value first; equal values by Vietnamese name order. */
private val largestFirstThenName: Comparator<PlatformListItem> =
    compareByDescending<PlatformListItem> { it.holdings.totalValue }
        .thenBy(Collator.getInstance(Locale.forLanguageTag("vi-VN"))) { it.platform.name }

/** D1–D7 of F-007, from the same overview the asset list shows, so S0 and S4 never disagree. */
class ObserveDashboardUseCase @Inject constructor(
    private val observeAssets: ObserveAssetsUseCase,
    private val platforms: PlatformRepository,
    private val observeBaseline: ObserveChangeBaselineUseCase,
    @param:DefaultDispatcher private val dispatcher: CoroutineDispatcher,
) {
    operator fun invoke(): Flow<Dashboard> =
        combine(observeAssets(), platforms.observeAll(), observeBaseline()) { overview, platformList, baseline ->
            Dashboard(
                total = overview.total,
                lastValuationDate = overview.tracked.maxOfOrNull { it.current.valuationDate },
                byCategory = overview.groups,
                byPlatform = platformSharesOf(overview, platformList),
                hasStoppedOnly = overview.trackedCount == 0 && overview.stopped.isNotEmpty(),
                change = baseline?.let { TotalChange.between(overview.total, it) },
                stale =
                    StaleSummary.of(
                        overview.tracked.filter { it.staleDays != null }.map { it.current.value },
                        overview.total,
                    ),
            )
        }.flowOn(dispatcher)

    private fun platformSharesOf(
        overview: AssetOverview,
        platformList: List<Platform>,
    ): List<PlatformListItem> {
        val categories = overview.groups.associate { it.categoryId to it.category }
        val byId = platformList.associateBy { it.id }
        return overview.tracked
            .map { AssetWithValue(it.asset, it.current) }
            .groupBy { it.asset.platformId }
            .mapNotNull { (platformId, assets) ->
                byId[platformId]?.let { platform ->
                    val holdings = PlatformHoldings.of(assets, categories)
                    PlatformListItem(platform, holdings, SharePercent.of(holdings.totalValue, overview.total))
                }
            }.sortedWith(largestFirstThenName)
    }
}
