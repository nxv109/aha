package com.aha.wealth.presentation.history.report

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.aha.wealth.core.designsystem.AhaTheme
import com.aha.wealth.domain.asset.DefaultAssetCategories
import com.aha.wealth.domain.report.CostValueAsset
import com.aha.wealth.domain.report.CostValueGroup
import com.aha.wealth.domain.report.CostValueLine
import com.aha.wealth.domain.report.CostValueReport
import com.aha.wealth.testing.AmountsVisible
import com.aha.wealth.testing.assertNoAmountShown
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.math.BigDecimal

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class CostValueCardTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun line(
        cost: String,
        value: String,
    ) = CostValueLine(BigDecimal(cost), BigDecimal(value))

    private fun group(
        category: String,
        vararg assets: CostValueAsset,
    ) = CostValueGroup(
        DefaultAssetCategories.byId(category)!!,
        CostValueLine(assets.sumOf { it.line.cost }, assets.sumOf { it.line.value }),
        assets.toList(),
    )

    /** The spec's sample: FPT 80 → 85 million, Quỹ mở B 45 → 50 million, the cash account without a cost basis. */
    private val sample =
        CostValueReport(
            groups =
                listOf(
                    group("stock", CostValueAsset("fpt", "FPT", line("80000000", "85000000"))),
                    group("fund", CostValueAsset("fund-b", "Quỹ mở B", line("45000000", "50000000"))),
                ),
            total = line("125000000", "135000000"),
            withCost = 2,
            tracked = 3,
        )

    private val opened = mutableListOf<String>()

    private fun show(
        report: CostValueReport,
        visible: Boolean = true,
    ) = composeRule.setContent {
        if (visible) {
            AmountsVisible { CostValueCard(report) { opened += it } }
        } else {
            AhaTheme { CostValueCard(report) { opened += it } }
        }
    }

    @Test
    fun theSampleShowsEachGroupAndTheTotal() {
        show(sample)

        composeRule.onNodeWithText("Giá vốn và giá trị hiện tại").assertIsDisplayed()
        composeRule
            .onNodeWithText("Chỉ gồm tài sản đang theo dõi có giá vốn. Lãi/lỗ là ước tính, theo mốc định giá gần nhất.")
            .assertIsDisplayed()
        composeRule.onNodeWithText("2 / 3 tài sản đang theo dõi có giá vốn").assertIsDisplayed()
        composeRule.onNodeWithText("Cổ phiếu").assertIsDisplayed()
        composeRule.onNodeWithText("Vốn 80.000.000\u00A0₫ · Giá trị 85.000.000\u00A0₫").assertIsDisplayed()
        composeRule.onAllNodesWithText("+5.000.000\u00A0₫").assertCountEquals(2)
        composeRule.onNodeWithText("+6,3%").assertIsDisplayed()
        composeRule.onNodeWithText("Quỹ mở").assertIsDisplayed()
        composeRule.onNodeWithText("+11,1%").assertIsDisplayed()
        composeRule.onNodeWithText("Tổng").assertIsDisplayed()
        composeRule.onNodeWithText("Vốn 125.000.000\u00A0₫ · Giá trị 135.000.000\u00A0₫").assertIsDisplayed()
        composeRule.onNodeWithText("+10.000.000\u00A0₫").assertIsDisplayed()
        composeRule.onNodeWithText("+8,0%").assertIsDisplayed()
        composeRule.onNodeWithText("FPT").assertDoesNotExist()
    }

    @Test
    fun tappingAGroupOpensAndClosesItsAssets() {
        show(sample)

        composeRule.onNodeWithText("Cổ phiếu").performClick()

        composeRule.onNodeWithText("FPT").assertIsDisplayed()
        composeRule.onAllNodesWithText("Vốn 80.000.000\u00A0₫ · Giá trị 85.000.000\u00A0₫").assertCountEquals(2)
        composeRule.onNodeWithText("Quỹ mở B").assertDoesNotExist()

        composeRule.onNodeWithText("Cổ phiếu").performClick()

        composeRule.onNodeWithText("FPT").assertDoesNotExist()
    }

    @Test
    fun tappingAnAssetOpensIt() {
        show(sample)
        composeRule.onNodeWithText("Quỹ mở").performClick()

        composeRule.onNodeWithText("Quỹ mở B").performClick()

        assertEquals(listOf("fund-b"), opened)
    }

    @Test
    fun aLossHasAMinusAndAnEvenLineNoSign() {
        show(
            CostValueReport(
                groups =
                    listOf(
                        group("stock", CostValueAsset("a", "A", line("8000000", "7950000"))),
                        group("gold", CostValueAsset("b", "B", line("1000000", "1000000"))),
                    ),
                total = line("9000000", "8950000"),
                withCost = 2,
                tracked = 2,
            ),
        )

        // The stock group and the total both lose 50.000 ₫, both about 0,6%.
        composeRule.onAllNodesWithText("−50.000\u00A0₫").assertCountEquals(2)
        composeRule.onAllNodesWithText("−0,6%").assertCountEquals(2)
        composeRule.onNodeWithText("0\u00A0₫").assertIsDisplayed()
        composeRule.onNodeWithText("0,0%").assertIsDisplayed()
    }

    @Test
    fun aZeroCostShowsNoPercent() {
        show(
            CostValueReport(
                groups = listOf(group("other", CostValueAsset("gift", "Quà", line("0", "2000000")))),
                total = line("0", "2000000"),
                withCost = 1,
                tracked = 1,
            ),
        )

        composeRule.onAllNodesWithText("+2.000.000\u00A0₫").assertCountEquals(2)
        composeRule.onNodeWithText("%", substring = true).assertDoesNotExist()
    }

    @Test
    fun withoutAnyCostBasisTheCardSaysHowToAddOne() {
        show(CostValueReport(emptyList(), total = null, withCost = 0, tracked = 3))

        composeRule
            .onNodeWithText("Chưa có tài sản nào có giá vốn. Thêm giá vốn khi sửa tài sản để thấy lãi/lỗ ước tính.")
            .assertIsDisplayed()
        composeRule.onNodeWithText("Tổng").assertDoesNotExist()
    }

    @Test
    fun hiddenAmountsKeepThePercents() {
        show(sample, visible = false)

        composeRule.onNodeWithText("+6,3%").assertIsDisplayed()
        composeRule.onNodeWithText("+8,0%").assertIsDisplayed()
        composeRule.assertNoAmountShown()
    }

    @Test
    fun theToneFollowsTheSignOfTheGain() {
        assertEquals(GainTone.GAIN, GainTone.of(BigDecimal("1")))
        assertEquals(GainTone.LOSS, GainTone.of(BigDecimal("-1")))
        assertEquals(GainTone.EVEN, GainTone.of(BigDecimal.ZERO))
    }
}
