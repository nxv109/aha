package com.aha.wealth.domain.platform

import com.aha.wealth.domain.asset.AssetCategory
import com.aha.wealth.domain.asset.AssetWithValue
import com.aha.wealth.domain.asset.DefaultAssetCategories
import com.aha.wealth.domain.asset.Valuation
import com.aha.wealth.domain.asset.ValuationSource
import com.aha.wealth.domain.asset.storedAsset
import com.aha.wealth.domain.asset.testToday
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal

class PlatformHoldingsTest {
    private val categories = DefaultAssetCategories.all.associateBy { it.id }

    private fun held(
        id: String,
        categoryId: String,
        value: String,
    ) = AssetWithValue(
        storedAsset(id, id, platformId = "tcbs").copy(categoryId = categoryId),
        Valuation("$id-v", id, testToday, null, null, BigDecimal(value), "VND", ValuationSource.MANUAL, 1L),
    )

    @Test
    fun aPlatformsGroupsComeLargestValueFirstWithItsTotalAndAssetCount() {
        val holdings =
            PlatformHoldings.of(
                listOf(held("e1", "etf", "15"), held("fpt", "stock", "85"), held("vnm", "stock", "10")),
                categories,
            )

        assertEquals(BigDecimal("110"), holdings.totalValue)
        assertEquals(3, holdings.assetCount)
        assertEquals(listOf("stock", "etf"), holdings.categories.map { it.id })
    }

    @Test
    fun groupsOfEqualValueFollowTheGroupOrder() {
        val holdings = PlatformHoldings.of(listOf(held("e1", "etf", "15"), held("fpt", "stock", "15")), categories)

        assertEquals(listOf("stock", "etf"), holdings.categories.map { it.id })
    }

    @Test
    fun aGroupWithNoRowReadsAsUnknownAndNoAssetsHoldNothing() {
        val holdings = PlatformHoldings.of(listOf(held("x", "gone", "5")), categories)

        assertEquals(listOf(AssetCategory.unknown("gone")), holdings.categories)
        assertEquals(PlatformHoldings(BigDecimal.ZERO, 0), PlatformHoldings.of(emptyList(), categories))
    }
}
