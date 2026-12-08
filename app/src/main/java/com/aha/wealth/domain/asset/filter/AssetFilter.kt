package com.aha.wealth.domain.asset.filter

import com.aha.wealth.core.common.TextSearch
import com.aha.wealth.domain.asset.AssetCategory
import com.aha.wealth.domain.asset.AssetGroup
import com.aha.wealth.domain.asset.AssetListItem
import com.aha.wealth.domain.asset.AssetStatus
import com.aha.wealth.domain.asset.SharePercent
import com.aha.wealth.domain.goal.GoalAllocation
import java.math.BigDecimal
import java.text.Collator
import java.util.Locale

/** What S4 shows for one [AssetQuery]. */
data class FilteredAssets(
    /** Tracked groups; with [StatusFilter.STOPPED] the stopped assets, grouped the same way. */
    val groups: List<AssetGroup>,
    /** The stopped assets shown after the groups, only with [StatusFilter.ALL]. */
    val stopped: List<AssetListItem>,
    val count: Int,
    /** F7: the tracked assets that match; null when only stopped assets are shown. */
    val total: BigDecimal?,
    /** F8: the groups with at least one asset in the chosen status, in the groups' own order. */
    val categoryChips: List<AssetCategory>,
    /** The chosen group, or null ("Tất cả") when it has no asset in the chosen status. */
    val categoryId: String?,
)

/** F2, F4, F6, F7, F8 of F-015. Pure, so it runs off the main thread wherever its caller runs it. */
object AssetFilter {
    private val collator = Collator.getInstance(Locale.forLanguageTag("vi-VN"))
    private val byName = compareBy<AssetListItem, String>(collator) { it.asset.name }

    /** F5: the order inside each group; equal values or days fall back to the name. */
    private fun orderOf(sort: AssetSort): Comparator<AssetListItem> =
        when (sort) {
            AssetSort.VALUE -> compareByDescending<AssetListItem> { it.current.value }.then(byName)
            AssetSort.NAME -> byName
            AssetSort.OLDEST_UPDATE -> compareBy<AssetListItem> { it.current.valuationDate }.then(byName)
        }

    fun apply(
        items: List<AssetListItem>,
        categories: Map<String, AssetCategory>,
        allocations: List<GoalAllocation>,
        query: AssetQuery,
    ): FilteredAssets {
        val inStatus =
            when (query.status) {
                StatusFilter.TRACKED -> items.filter { it.asset.status == AssetStatus.TRACKED }
                StatusFilter.STOPPED -> items.filter { it.asset.status == AssetStatus.STOPPED }
                StatusFilter.ALL -> items
            }
        val chips =
            inStatus
                .map { it.asset.categoryId }
                .distinct()
                .map { categoryOf(it, categories) }
                .sortedBy { it.sortOrder }
        val categoryId = query.categoryId?.takeIf { id -> chips.any { it.id == id } }
        val allocated = allocations.groupBy({ it.assetId }, { it.goalId })
        val matched =
            inStatus.filter { item ->
                (categoryId == null || item.asset.categoryId == categoryId) &&
                    (query.platformId == null || item.asset.platformId == query.platformId) &&
                    goalMatches(query.goal, allocated[item.asset.id].orEmpty()) &&
                    TextSearch.matchesEveryWord(query.text, listOf(item.asset.name, item.platformName, item.asset.note))
            }
        val (tracked, stopped) =
            matched.sortedWith(orderOf(query.sort)).partition {
                it.asset.status ==
                    AssetStatus.TRACKED
            }
        val total = tracked.sumOf { it.current.value }
        val onlyStopped = query.status == StatusFilter.STOPPED
        return FilteredAssets(
            groups = if (onlyStopped) groupsOf(stopped, null, categories) else groupsOf(tracked, total, categories),
            stopped = if (query.status == StatusFilter.ALL) stopped else emptyList(),
            count = matched.size,
            total = if (onlyStopped) null else total,
            categoryChips = chips,
            categoryId = categoryId,
        )
    }

    private fun goalMatches(
        goal: GoalFilter,
        goalIds: List<String>,
    ): Boolean =
        when (goal) {
            GoalFilter.All -> true
            GoalFilter.Unallocated -> goalIds.isEmpty()
            is GoalFilter.Goal -> goal.id in goalIds
        }

    /** Groups by their total, largest first; [total] null gives no share (stopped assets are not wealth). */
    private fun groupsOf(
        items: List<AssetListItem>,
        total: BigDecimal?,
        categories: Map<String, AssetCategory>,
    ): List<AssetGroup> =
        items
            .groupBy { it.asset.categoryId }
            .map { (categoryId, groupItems) ->
                val groupTotal = groupItems.sumOf { it.current.value }
                AssetGroup(
                    categoryOf(categoryId, categories),
                    groupItems,
                    groupTotal,
                    total?.let { SharePercent.of(groupTotal, it) },
                )
            }.sortedWith(compareByDescending<AssetGroup> { it.total }.thenBy { it.category.sortOrder })

    private fun categoryOf(
        id: String,
        categories: Map<String, AssetCategory>,
    ) = categories[id] ?: AssetCategory.unknown(id)
}
