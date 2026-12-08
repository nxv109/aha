package com.aha.wealth.domain.report

import com.aha.wealth.domain.asset.AssetCategory
import com.aha.wealth.domain.asset.AssetListItem
import com.aha.wealth.domain.asset.AssetOverview
import com.aha.wealth.domain.asset.SharePercent
import java.math.BigDecimal

/** P4: what went in against what it is worth now; the percent is null when the cost is 0. */
data class CostValueLine(
    val cost: BigDecimal,
    val value: BigDecimal,
) {
    val gain: BigDecimal get() = value - cost
    val percent: BigDecimal? get() = SharePercent.of(gain, cost)
}

data class CostValueAsset(
    val assetId: String,
    val name: String,
    val line: CostValueLine,
)

data class CostValueGroup(
    val category: AssetCategory,
    val line: CostValueLine,
    val assets: List<CostValueAsset>,
)

/** H-S2's cost and value card: tracked assets with a cost basis, by group; [total] is null without any. */
data class CostValueReport(
    val groups: List<CostValueGroup>,
    val total: CostValueLine?,
    /** "{n} / {m} tài sản đang theo dõi có giá vốn". */
    val withCost: Int,
    val tracked: Int,
) {
    companion object {
        /** [overview] holds only tracked assets in its groups, each already by value then name. */
        fun of(overview: AssetOverview): CostValueReport {
            val groups =
                overview.groups
                    .mapNotNull { group ->
                        val assets = group.items.mapNotNull(::assetLine)
                        if (assets.isEmpty()) {
                            null
                        } else {
                            CostValueGroup(
                                group.category,
                                sum(assets.map { it.line }),
                                assets,
                            )
                        }
                    }.sortedWith(
                        compareByDescending<CostValueGroup> { it.line.value }.thenBy { it.category.sortOrder },
                    )
            val lines = groups.map { it.line }
            return CostValueReport(
                groups = groups,
                total = if (lines.isEmpty()) null else sum(lines),
                withCost = groups.sumOf { it.assets.size },
                tracked = overview.trackedCount,
            )
        }

        private fun assetLine(item: AssetListItem): CostValueAsset? =
            item.asset.costBasis?.let { cost ->
                CostValueAsset(item.asset.id, item.asset.name, CostValueLine(cost, item.current.value))
            }

        private fun sum(lines: List<CostValueLine>) =
            CostValueLine(
                lines.fold(BigDecimal.ZERO) { total, it -> total + it.cost },
                lines.fold(BigDecimal.ZERO) { total, it -> total + it.value },
            )
    }
}
