package com.aha.wealth.presentation.history.report

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.aha.wealth.core.designsystem.AhaTheme
import com.aha.wealth.domain.report.CashFlowReport
import com.aha.wealth.domain.report.MonthlyCashFlow
import com.aha.wealth.domain.report.ReportPeriod
import com.aha.wealth.testing.AmountsVisible
import com.aha.wealth.testing.assertNoAmountShown
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.math.BigDecimal
import java.time.YearMonth

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class CashFlowMonthListTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun month(
        month: Int,
        deposits: String = "0",
        withdrawals: String = "0",
    ) = MonthlyCashFlow(YearMonth.of(2026, month), BigDecimal(deposits), BigDecimal(withdrawals))

    private val sample =
        CashFlowReport(
            ReportPeriod.SIX_MONTHS,
            listOf(
                month(7),
                month(8),
                month(9),
                month(10, deposits = "30000000"),
                month(11, deposits = "29013500", withdrawals = "5000000"),
                month(12),
            ),
            dataSince = YearMonth.of(2026, 10),
        )

    @Test
    fun theListOpensUnderTheChartNewestFirstAndCloses() {
        composeRule.setContent { AmountsVisible { CashFlowCard(sample) {} } }
        composeRule.onNodeWithText("12/2026 · Không có nạp / rút").assertDoesNotExist()

        composeRule.onNodeWithText("Xem từng tháng").performClick()

        composeRule.onNodeWithText("12/2026 · Không có nạp / rút").assertIsDisplayed()
        composeRule
            .onNodeWithText("11/2026 · Nạp +29.013.500\u00A0₫ · Rút −5.000.000\u00A0₫ · Ròng +24.013.500\u00A0₫")
            .assertIsDisplayed()
        composeRule
            .onNodeWithText("10/2026 · Nạp +30.000.000\u00A0₫ · Rút 0\u00A0₫ · Ròng +30.000.000\u00A0₫")
            .assertIsDisplayed()
        composeRule.onNodeWithText("07/2026 · Không có nạp / rút").assertIsDisplayed()

        composeRule.onNodeWithText("Ẩn từng tháng").performClick()

        composeRule.onNodeWithText("12/2026 · Không có nạp / rút").assertDoesNotExist()
        composeRule.onNodeWithText("Xem từng tháng").assertIsDisplayed()
    }

    @Test
    fun hiddenAmountsAreMaskedInTheList() {
        composeRule.setContent { AhaTheme { CashFlowCard(sample) {} } }

        composeRule.onNodeWithText("Xem từng tháng").performClick()

        composeRule
            .onNodeWithText("11/2026 · Nạp ••••••\u00A0₫ · Rút ••••••\u00A0₫ · Ròng ••••••\u00A0₫")
            .assertIsDisplayed()
        composeRule.assertNoAmountShown()
    }
}
