package com.aha.wealth.presentation.dashboard

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.aha.wealth.core.designsystem.AhaTheme
import com.aha.wealth.domain.history.HistoryPeriod
import com.aha.wealth.domain.history.MonthlyPoint
import com.aha.wealth.domain.history.WealthHistorySample
import com.aha.wealth.domain.history.WealthHistorySample.point
import com.aha.wealth.testing.AmountsVisible
import com.aha.wealth.testing.assertNoAmountShown
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** F-010, "Biến động tổng tài sản" on S0, with the sample of the spec's Success Criteria. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class WealthHistoryCardTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var gain = Color.Unspecified
    private var loss = Color.Unspecified
    private var muted = Color.Unspecified
    private val picked = mutableListOf<HistoryPeriod>()

    private fun show(
        points: List<MonthlyPoint> = WealthHistorySample.expected,
        period: HistoryPeriod = HistoryPeriod.ONE_YEAR,
        visible: Boolean = true,
    ) = composeRule.setContent {
        if (visible) AmountsVisible { Card(points, period) } else AhaTheme { Card(points, period) }
    }

    @Composable
    private fun Card(
        points: List<MonthlyPoint>,
        period: HistoryPeriod,
    ) {
        gain = AhaTheme.extendedColors.gain
        loss = AhaTheme.extendedColors.loss
        muted = MaterialTheme.colorScheme.onSurfaceVariant
        WealthHistoryCard(points, period, onSelectPeriod = { picked += it })
    }

    /** The colour of the part of the subtitle after "{period} · ". */
    private fun changeColor(subtitle: String): Color? {
        val text =
            composeRule
                .onNodeWithText(subtitle)
                .fetchSemanticsNode()
                .config
                .getOrNull(SemanticsProperties.Text)!!
                .single()
        val start = text.text.indexOf(" · ") + 3
        return text.spanStyles
            .firstOrNull { it.start <= start && start < it.end }
            ?.item
            ?.color
    }

    @Test
    fun theSampleShowsItsRiseOverTheYearInTheGainColour() {
        show()

        composeRule.onNodeWithText("Biến động tổng tài sản").assertExists()
        val subtitle = "12 tháng qua · ▲ +79.000.000 ₫ (+36,7%)"
        composeRule.onNodeWithText(subtitle).assertExists()
        assertEquals(gain, changeColor(subtitle))
        composeRule.onNodeWithText("09/2026").assertExists()
        composeRule.onNodeWithText("12/2026").assertExists()
        composeRule.onNodeWithText("Thấp nhất 215.000.000 ₫ · Cao nhất 295.000.000 ₫").assertExists()
        composeRule
            .onNodeWithContentDescription("Biểu đồ tổng tài sản 12 tháng qua, từ 215.000.000 ₫ đến 294.000.000 ₫")
            .assertExists()
    }

    @Test
    fun thePeriodButtonsSitUnderTheChartAndPickAPeriod() {
        show()

        composeRule.onNodeWithText("1 năm").assertIsSelected()
        composeRule.onNodeWithText("6 tháng").assertIsNotSelected()
        composeRule.onNodeWithText("Tất cả").assertIsNotSelected().performClick()
        assertEquals(listOf(HistoryPeriod.ALL), picked)
        composeRule.onNodeWithContentDescription("Chọn kỳ").assertExists()
        // OQ2 of the plan: chart, months, lowest and highest, then the period buttons.
        val range = composeRule.onNodeWithText("Thấp nhất", substring = true).getUnclippedBoundsInRoot()
        val buttons = composeRule.onNodeWithText("1 năm").getUnclippedBoundsInRoot()
        val months = composeRule.onNodeWithText("09/2026").getUnclippedBoundsInRoot()
        assertTrue(months.bottom <= range.top && range.bottom <= buttons.top)
    }

    @Test
    fun allSaysSinceTheFirstMonth() {
        show(period = HistoryPeriod.ALL)

        composeRule.onNodeWithText("Từ 09/2026 · ▲ +79.000.000 ₫ (+36,7%)").assertExists()
        composeRule.onNodeWithText("Tất cả").assertIsSelected()
    }

    @Test
    fun aFallUsesTheLossColour() {
        show(listOf(point(2026, 11, "380000000"), point(2026, 12, "372000000")), HistoryPeriod.SIX_MONTHS)

        val fall = "6 tháng qua · ▼ −8.000.000 ₫ (−2,1%)"
        composeRule.onNodeWithText(fall).assertExists()
        assertEquals(loss, changeColor(fall))
    }

    @Test
    fun noChangeIsMuted() {
        show(listOf(point(2026, 11, "100"), point(2026, 12, "100")))

        val same = "12 tháng qua · Không đổi"
        composeRule.onNodeWithText(same).assertExists()
        assertEquals(muted, changeColor(same))
    }

    @Test
    fun whileAmountsAreHiddenOnlyThePercentAndTheShapeStay() {
        show(visible = false)

        composeRule.onNodeWithText("12 tháng qua · ▲ +36,7%").assertExists()
        composeRule.onNodeWithText("Thấp nhất •••••• ₫ · Cao nhất •••••• ₫").assertExists()
        // F-009 H3: a screen reader says "Số tiền đã ẩn", not the dots.
        composeRule
            .onNodeWithContentDescription("Thấp nhất Số tiền đã ẩn · Cao nhất Số tiền đã ẩn")
            .assertExists()
        composeRule.onNodeWithContentDescription("Biểu đồ tổng tài sản 12 tháng qua").assertExists()
        composeRule.assertNoAmountShown()
    }

    @Test
    fun withFewerThanTwoMonthsTheCardAsksForMoreData() {
        show(listOf(point(2026, 12, "100")))

        composeRule.onNodeWithText("Biến động tổng tài sản").assertExists()
        composeRule.onNodeWithText("Cần ít nhất 2 tháng dữ liệu để vẽ biểu đồ.").assertExists()
        composeRule.onNodeWithText("1 năm").assertDoesNotExist()
        composeRule.onNodeWithText("Thấp nhất", substring = true).assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Biểu đồ tổng tài sản", substring = true).assertDoesNotExist()
    }
}
