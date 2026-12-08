package com.aha.wealth.domain.asset.filter

import com.aha.wealth.domain.asset.filter.FilterSampleData.allocations
import com.aha.wealth.domain.asset.filter.FilterSampleData.categories
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

/** F2, F4, F6, F7, F8 of F-015 on the spec's sample data. */
class AssetFilterTest {
    private fun filter(query: AssetQuery = AssetQuery()) =
        AssetFilter.apply(FilterSampleData.all, categories, allocations, query)

    private fun FilteredAssets.names() = groups.flatMap { group -> group.items.map { it.asset.name } }

    @Test
    fun theDefaultShowsTrackedAssetsInGroupsByTotal() {
        val result = filter()

        assertEquals(listOf("deposit", "stock", "etf"), result.groups.map { it.categoryId })
        assertEquals(listOf("Sổ tiết kiệm 12 tháng", "Sổ tiết kiệm online", "FPT", "E1VFVN30"), result.names())
        assertTrue(result.stopped.isEmpty())
        assertEquals(4, result.count)
        assertEquals(BigDecimal(490_000_000), result.total)
        assertEquals(BigDecimal("81.6"), result.groups.first().sharePercent)
    }

    @Test
    fun aSearchWithoutMarksMatchesNamePlatformOrNote() {
        assertEquals(listOf("Sổ tiết kiệm 12 tháng", "Sổ tiết kiệm online"), filter(AssetQuery("tiet kiem")).names())
        assertEquals(2, filter(AssetQuery("tiet kiem")).count)
        assertEquals(listOf("FPT", "E1VFVN30"), filter(AssetQuery("tcbs")).names())
        assertEquals(listOf("FPT"), filter(AssetQuery("fpt tcbs")).names())
        assertEquals(listOf("Sổ tiết kiệm 12 tháng"), filter(AssetQuery("dao han")).names())
    }

    @Test
    fun aSearchWithNoMatchLeavesNothing() {
        val result = filter(AssetQuery("xyz"))

        assertTrue(result.groups.isEmpty())
        assertEquals(0, result.count)
        assertEquals(BigDecimal.ZERO, result.total)
    }

    @Test
    fun theGroupThePlatformAndTheGoalNarrowTheList() {
        assertEquals(listOf("FPT"), filter(AssetQuery(categoryId = "stock")).names())
        assertEquals(listOf("FPT", "E1VFVN30"), filter(AssetQuery(platformId = "tcbs")).names())
        assertEquals(listOf("FPT"), filter(AssetQuery(goal = GoalFilter.Goal("house"))).names())
        assertEquals(
            listOf("Sổ tiết kiệm online", "E1VFVN30"),
            filter(AssetQuery(goal = GoalFilter.Unallocated)).names(),
        )
    }

    @Test
    fun filtersCombineWithTheSearch() {
        assertEquals(listOf("E1VFVN30"), filter(AssetQuery("tcbs", platformId = "tcbs", categoryId = "etf")).names())
        assertTrue(filter(AssetQuery("tiet kiem", platformId = "tcbs")).names().isEmpty())
    }

    @Test
    fun theStoppedStatusShowsOnlyStoppedAssetsGroupedWithNoTotal() {
        val result = filter(AssetQuery(status = StatusFilter.STOPPED))

        assertEquals(listOf("Vàng nhẫn"), result.names())
        assertEquals(listOf("gold"), result.groups.map { it.categoryId })
        assertNull(result.groups.single().sharePercent)
        assertEquals(1, result.count)
        assertNull(result.total)
        assertEquals(listOf("gold"), result.categoryChips.map { it.id })
    }

    @Test
    fun allShowsTrackedGroupsThenTheStoppedOnesAndCountsOnlyTrackedInTheTotal() {
        val result = filter(AssetQuery(status = StatusFilter.ALL))

        assertEquals(listOf("deposit", "stock", "etf"), result.groups.map { it.categoryId })
        assertEquals(listOf("Vàng nhẫn"), result.stopped.map { it.asset.name })
        assertEquals(5, result.count)
        assertEquals(BigDecimal(490_000_000), result.total)
    }

    @Test
    fun theUnallocatedFilterTakesStoppedAssetsTooWhenTheyAreShown() {
        val result = filter(AssetQuery(goal = GoalFilter.Unallocated, status = StatusFilter.ALL))

        assertEquals(listOf("Sổ tiết kiệm online", "E1VFVN30"), result.names())
        assertEquals(listOf("Vàng nhẫn"), result.stopped.map { it.asset.name })
    }

    @Test
    fun groupChipsAreTheGroupsWithAssetsInTheChosenStatusInTheirOwnOrder() {
        assertEquals(listOf("deposit", "stock", "etf"), filter().categoryChips.map { it.id })
        assertEquals(
            listOf("deposit", "gold", "stock", "etf"),
            filter(AssetQuery(status = StatusFilter.ALL)).categoryChips.map { it.id },
        )
        // The search does not take chips away.
        assertEquals(listOf("deposit", "stock", "etf"), filter(AssetQuery("fpt")).categoryChips.map { it.id })
    }

    @Test
    fun aChosenGroupThatHasNoAssetInTheStatusFallsBackToAll() {
        val result = filter(AssetQuery(categoryId = "deposit", status = StatusFilter.STOPPED))

        assertNull(result.categoryId)
        assertEquals(listOf("Vàng nhẫn"), result.names())
        assertEquals("stock", filter(AssetQuery(categoryId = "stock")).categoryId)
    }

    @Test
    fun theGroupsAreOrderedByWhatIsLeftAfterTheFilter() {
        val result = filter(AssetQuery("tcbs"))

        assertEquals(listOf("stock", "etf"), result.groups.map { it.categoryId })
        assertEquals(BigDecimal(90_000_000), result.total)
        assertEquals(BigDecimal("55.6"), result.groups.first().sharePercent)
    }
}
