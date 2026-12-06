package com.aha.wealth.domain.quickupdate

import com.aha.wealth.domain.asset.AssetRepository
import com.aha.wealth.domain.asset.AssetStatus
import com.aha.wealth.domain.platform.PlatformRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.text.Collator
import java.util.Locale
import javax.inject.Inject

/** One platform card of S8 with its tracked assets. */
data class QuickUpdatePlatform(
    val platformId: String,
    val name: String,
    val rows: List<QuickUpdateRow>,
)

/** S8: every tracked asset by platform, cards ordered as on S1 and rows largest value first. */
class ObserveQuickUpdateRowsUseCase @Inject constructor(
    private val assets: AssetRepository,
    private val platforms: PlatformRepository,
) {
    private val collator = Collator.getInstance(Locale.forLanguageTag("vi-VN"))
    private val rowOrder =
        compareByDescending<QuickUpdateRow> { it.current.value }.thenBy(collator) { it.asset.name }
    private val cardOrder =
        compareByDescending<QuickUpdatePlatform> { card -> card.rows.sumOf { it.current.value } }
            .thenBy(collator) { it.name }

    operator fun invoke(): Flow<List<QuickUpdatePlatform>> =
        combine(assets.observeAll(), platforms.observeAll()) { all, platformList ->
            val names = platformList.associate { it.id to it.name }
            all
                .filter { it.asset.status == AssetStatus.TRACKED }
                .map { QuickUpdateRow(it.asset, it.current) }
                .groupBy { it.asset.platformId }
                .map { (platformId, rows) ->
                    QuickUpdatePlatform(platformId, names[platformId].orEmpty(), rows.sortedWith(rowOrder))
                }.sortedWith(cardOrder)
        }
}
