package com.aha.wealth.domain.asset.filter

import com.aha.wealth.domain.asset.AssetStatus
import com.aha.wealth.domain.asset.filter.FilterSampleData.allocations
import com.aha.wealth.domain.asset.filter.FilterSampleData.categories
import org.junit.Assert.assertEquals
import org.junit.Test

/** F5 and F10 of F-015. */
class AssetSortAndCountTest {
    private fun namesIn(
        categoryId: String,
        sort: AssetSort,
    ) = AssetFilter
        .apply(FilterSampleData.all, categories, allocations, AssetQuery(sort = sort))
        .groups
        .single { it.categoryId == categoryId }
        .items
        .map { it.asset.name }

    @Test
    fun theOldestUpdateComesFirstWhenAskedFor() {
        assertEquals(
            listOf("Sổ tiết kiệm online", "Sổ tiết kiệm 12 tháng"),
            namesIn("deposit", AssetSort.OLDEST_UPDATE),
        )
    }

    @Test
    fun namesFollowTheVietnameseAlphabet() {
        assertEquals(listOf("Sổ tiết kiệm 12 tháng", "Sổ tiết kiệm online"), namesIn("deposit", AssetSort.NAME))
    }

    @Test
    fun theLargestValueComesFirstByDefault() {
        assertEquals(listOf("Sổ tiết kiệm 12 tháng", "Sổ tiết kiệm online"), namesIn("deposit", AssetSort.VALUE))
    }

    @Test
    fun theOrderInsideAGroupDoesNotMoveTheGroups() {
        val groups =
            AssetFilter
                .apply(FilterSampleData.all, categories, allocations, AssetQuery(sort = AssetSort.OLDEST_UPDATE))
                .groups

        assertEquals(listOf("deposit", "stock", "etf"), groups.map { it.categoryId })
    }

    @Test
    fun theStoppedAssetsAfterTheGroupsFollowTheChosenOrderToo() {
        val stopped =
            listOf(
                FilterSampleData.item(
                    "b",
                    "Bạc",
                    "gold",
                    "home",
                    "Két nhà",
                    5,
                    "2026-09-01",
                    status = AssetStatus.STOPPED,
                ),
                FilterSampleData.goldRing,
            )
        val result =
            AssetFilter.apply(
                stopped,
                categories,
                emptyList(),
                AssetQuery(status = StatusFilter.ALL, sort = AssetSort.NAME),
            )

        assertEquals(listOf("Bạc", "Vàng nhẫn"), result.stopped.map { it.asset.name })
    }

    @Test
    fun theFilterCountLeavesOutTheSearchAndTheGroupChip() {
        assertEquals(0, AssetQuery().activeFilterCount)
        assertEquals(0, AssetQuery(text = "fpt", categoryId = "stock").activeFilterCount)
        assertEquals(1, AssetQuery(platformId = "tcbs").activeFilterCount)
        assertEquals(2, AssetQuery(platformId = "tcbs", sort = AssetSort.NAME).activeFilterCount)
        assertEquals(
            4,
            AssetQuery(
                platformId = "tcbs",
                goal = GoalFilter.Unallocated,
                status = StatusFilter.ALL,
                sort = AssetSort.OLDEST_UPDATE,
            ).activeFilterCount,
        )
    }
}
