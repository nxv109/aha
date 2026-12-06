package com.aha.wealth.presentation.asset.detail

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import com.aha.wealth.domain.asset.Asset
import com.aha.wealth.domain.asset.AssetDetail
import com.aha.wealth.domain.asset.Valuation
import com.aha.wealth.domain.asset.ValuationMethod
import com.aha.wealth.domain.asset.ValuationSource
import com.aha.wealth.domain.asset.defaultCategory
import com.aha.wealth.domain.asset.storedAsset
import com.aha.wealth.domain.asset.testToday
import com.aha.wealth.testing.AmountsVisible
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.math.BigDecimal

/** S7: the chart at the top of "Lịch sử định giá". */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class AssetDetailChartTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val actions =
        AssetDetailActions(
            onBack = {},
            onOpenPlatform = {},
            onEdit = {},
            onStop = {},
            onConfirmStop = {},
            onReopen = {},
            onDelete = {},
            onConfirmDelete = {},
            onDismissDialog = {},
        )

    private val fpt = storedAsset("fpt", "FPT")
    private val deposit =
        storedAsset(
            "sav",
            "Sổ",
        ).copy(categoryId = "deposit", valuationMethod = ValuationMethod.TOTAL_VALUE, unit = null)

    private fun stock(
        daysAgo: Long,
        price: String,
    ) = Valuation(
        "s$daysAgo",
        "fpt",
        testToday.minusDays(daysAgo),
        BigDecimal("1000"),
        BigDecimal(price),
        BigDecimal(price).multiply(BigDecimal("1000")),
        "VND",
        ValuationSource.MANUAL,
        1L,
    )

    private fun amount(
        daysAgo: Long,
        value: String,
    ) = Valuation(
        "d$daysAgo",
        "sav",
        testToday.minusDays(daysAgo),
        null,
        null,
        BigDecimal(value),
        "VND",
        ValuationSource.MANUAL,
        1L,
    )

    /** [valuations] newest first, as the use case gives them. */
    private fun show(
        asset: Asset,
        vararg valuations: Valuation,
    ) = composeRule.setContent {
        AmountsVisible {
            AssetDetailScreen(
                AssetDetailUiState.Loaded(
                    AssetDetail(
                        asset,
                        valuations.first(),
                        "TCBS",
                        valuations.toList(),
                        null,
                        defaultCategory(asset.categoryId),
                    ),
                ),
                actions,
            )
        }
    }

    @Test
    fun aQuantityAssetWithTwoValuationsChartsItsPrice() {
        show(fpt, stock(0, "90000"), stock(5, "85000"))

        composeRule.onNodeWithText("Giá 1 cổ phiếu").assertExists()
        composeRule
            .onNodeWithContentDescription(
                "Biểu đồ giá 1 cổ phiếu từ 01/12/2026 đến 06/12/2026, từ 85.000\u00A0₫ đến 90.000\u00A0₫",
            ).assertExists()
        // Each end date shows under the chart and in its history row.
        assertEquals(2, composeRule.onAllNodesWithText("01/12/2026", useUnmergedTree = true).fetchSemanticsNodes().size)
        assertEquals(2, composeRule.onAllNodesWithText("06/12/2026", useUnmergedTree = true).fetchSemanticsNodes().size)
    }

    @Test
    fun aTotalValueAssetChartsItsValue() {
        show(deposit, amount(0, "206000000"), amount(5, "200000000"))

        composeRule.onNodeWithText("Giá trị").assertExists()
        composeRule
            .onNodeWithContentDescription(
                "Biểu đồ giá trị từ 01/12/2026 đến 06/12/2026, từ 200.000.000\u00A0₫ đến 206.000.000\u00A0₫",
            ).assertExists()
    }

    @Test
    fun oneValuationHasNoChart() {
        show(fpt, stock(0, "90000"))

        composeRule.onNodeWithContentDescription("Biểu đồ", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("Giá 1 cổ phiếu").assertDoesNotExist()
        assertEquals(1, composeRule.onAllNodesWithText("06/12/2026", useUnmergedTree = true).fetchSemanticsNodes().size)
    }
}
