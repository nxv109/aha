package com.aha.wealth.domain.quickupdate

import com.aha.wealth.core.common.Clock
import com.aha.wealth.domain.asset.AssetCategory
import com.aha.wealth.domain.asset.AssetCategoryRepository
import com.aha.wealth.domain.asset.AssetRepository
import com.aha.wealth.domain.asset.AssetStatus
import com.aha.wealth.domain.platform.PlatformRepository
import com.aha.wealth.domain.stale.StaleRule
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.text.Collator
import java.time.Instant
import java.time.ZoneId
import java.util.Locale
import javax.inject.Inject

/** One platform card of S8 with its tracked assets. */
data class QuickUpdatePlatform(
    val platformId: String,
    val name: String,
    val rows: List<QuickUpdateRow>,
)

/**
 * S8: every tracked asset by platform, cards ordered as on S1 and rows largest value first. A row older than its
 * group's threshold carries its age in days (F-008).
 */
class ObserveQuickUpdateRowsUseCase @Inject constructor(
    private val assets: AssetRepository,
    private val platforms: PlatformRepository,
    private val categories: AssetCategoryRepository,
    private val clock: Clock,
    private val zoneId: ZoneId,
) {
    private val collator = Collator.getInstance(Locale.forLanguageTag("vi-VN"))
    private val rowOrder =
        compareByDescending<QuickUpdateRow> { it.current.value }.thenBy(collator) { it.asset.name }
    private val cardOrder =
        compareByDescending<QuickUpdatePlatform> { card -> card.rows.sumOf { it.current.value } }
            .thenBy(collator) { it.name }

    operator fun invoke(): Flow<List<QuickUpdatePlatform>> =
        combine(assets.observeAll(), platforms.observeAll(), categories.observeAll()) { all, platformList, groups ->
            val names = platformList.associate { it.id to it.name }
            val thresholds = groups.associate { it.id to it.staleAfterDays }
            val today = Instant.ofEpochMilli(clock.nowMillis()).atZone(zoneId).toLocalDate()
            all
                .filter { it.asset.status == AssetStatus.TRACKED }
                .map {
                    val threshold =
                        thresholds[it.asset.categoryId] ?: AssetCategory.unknown(it.asset.categoryId).staleAfterDays
                    QuickUpdateRow(
                        it.asset,
                        it.current,
                        StaleRule.staleDays(it.asset.status, it.current.valuationDate, threshold, today),
                    )
                }.groupBy { it.asset.platformId }
                .map { (platformId, rows) ->
                    QuickUpdatePlatform(platformId, names[platformId].orEmpty(), rows.sortedWith(rowOrder))
                }.sortedWith(cardOrder)
        }
}
