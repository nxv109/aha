package com.aha.wealth.domain.report

import com.aha.wealth.domain.asset.AssetGroup
import com.aha.wealth.domain.asset.AssetListItem
import com.aha.wealth.domain.asset.AssetOverview
import com.aha.wealth.domain.asset.DefaultAssetCategories
import com.aha.wealth.domain.asset.storedAsset
import com.aha.wealth.domain.transaction.sampleValuation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class CostValueReportTest {
    private fun item(
        id: String,
        category: String,
        value: String,
        cost: String?,
        name: String = id,
    ) = AssetListItem(
        storedAsset(id, name).copy(categoryId = category, costBasis = cost?.let(::BigDecimal)),
        sampleValuation(id, value),
        "Vietcombank",
    )

    /** Groups [items] the way S4 does: given order inside a group, groups by their whole total. */
    private fun overview(vararg items: AssetListItem) =
        AssetOverview(
            trackedCount = items.size,
            total = items.sumOf { it.current.value },
            groups =
                items.groupBy { it.asset.categoryId }.map { (id, list) ->
                    AssetGroup(DefaultAssetCategories.byId(id)!!, list, list.sumOf { it.current.value }, null)
                },
            stopped = emptyList(),
        )

    @Test
    fun theSampleGivesAGainPerGroupAndInTotal() {
        val report =
            CostValueReport.of(
                overview(
                    item("fpt", "stock", "85000000", "80000000"),
                    item("fund-b", "fund", "50000000", "45000000"),
                    item("vcb-cash", "cash", "30000000", null),
                ),
            )

        assertEquals(listOf("stock", "fund"), report.groups.map { it.category.id })
        val stock = report.groups[0].line
        assertEquals(BigDecimal("5000000"), stock.gain)
        assertEquals(BigDecimal("6.3"), stock.percent)
        assertEquals(BigDecimal("11.1"), report.groups[1].line.percent)
        assertEquals(BigDecimal("125000000"), report.total!!.cost)
        assertEquals(BigDecimal("135000000"), report.total!!.value)
        assertEquals(BigDecimal("10000000"), report.total!!.gain)
        assertEquals(BigDecimal("8.0"), report.total!!.percent)
        assertEquals(2, report.withCost)
        assertEquals(3, report.tracked)
    }

    @Test
    fun aLossIsNegativeAndRoundsHalfUp() {
        // 8.000.000 → 7.950.000: −0,625% → −0,6%; 1.000.000 → 998.500: −0,15% → −0,2%
        val report =
            CostValueReport.of(
                overview(item("a", "stock", "7950000", "8000000"), item("b", "gold", "998500", "1000000")),
            )

        assertEquals(BigDecimal("-50000"), report.groups[0].line.gain)
        assertEquals(BigDecimal("-0.6"), report.groups[0].line.percent)
        assertEquals(BigDecimal("-0.2"), report.groups[1].line.percent)
    }

    @Test
    fun aZeroCostHasNoPercent() {
        val report = CostValueReport.of(overview(item("gift", "other", "2000000", "0")))

        assertEquals(
            BigDecimal("2000000"),
            report.groups
                .single()
                .line.gain,
        )
        assertNull(
            report.groups
                .single()
                .line.percent,
        )
        assertNull(report.total!!.percent)
    }

    @Test
    fun groupsFollowTheValueInTheTableAndAssetsKeepTheirOrder() {
        // The stock group is larger overall, but only 10.000.000 of it has a cost basis.
        val report =
            CostValueReport.of(
                overview(
                    item("big", "stock", "90000000", null),
                    item("vnm", "stock", "10000000", "9000000"),
                    item("fund-a", "fund", "20000000", "18000000", name = "Quỹ A"),
                    item("fund-c", "fund", "20000000", "19000000", name = "Quỹ C"),
                ),
            )

        assertEquals(listOf("fund", "stock"), report.groups.map { it.category.id })
        assertEquals(listOf("Quỹ A", "Quỹ C"), report.groups[0].assets.map { it.name })
        assertEquals(listOf("vnm"), report.groups[1].assets.map { it.assetId })
        assertEquals(BigDecimal("37000000"), report.groups[0].line.cost)
    }

    @Test
    fun equalGroupValuesFollowTheGroupOrder() {
        val report =
            CostValueReport.of(
                overview(item("f", "fund", "1000000", "1"), item("s", "stock", "1000000", "1")),
            )

        assertEquals(listOf("stock", "fund"), report.groups.map { it.category.id })
    }

    @Test
    fun withoutAnyCostBasisTheTableIsEmpty() {
        val report = CostValueReport.of(overview(item("vcb-cash", "cash", "30000000", null)))

        assertTrue(report.groups.isEmpty())
        assertNull(report.total)
        assertEquals(0, report.withCost)
        assertEquals(1, report.tracked)
    }
}
