package com.aha.wealth.presentation.history.report

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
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
class CashFlowChartTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val report =
        CashFlowReport(
            ReportPeriod.SIX_MONTHS,
            (7..12).map { m ->
                val (deposits, withdrawals) =
                    when (m) {
                        10 -> "30000000" to "0"
                        11 -> "29013500" to "5000000"
                        else -> "0" to "0"
                    }
                MonthlyCashFlow(YearMonth.of(2026, m), BigDecimal(deposits), BigDecimal(withdrawals))
            },
            dataSince = YearMonth.of(2026, 10),
        )

    @Test
    fun aScreenReaderHearsThePeriodTotals() {
        composeRule.setContent { AmountsVisible { CashFlowChart(report) } }

        composeRule
            .onNodeWithContentDescription(
                "Dòng tiền 6 tháng: nạp 59.013.500\u00A0₫, rút 5.000.000\u00A0₫, ròng +54.013.500\u00A0₫",
            ).assertIsDisplayed()
        composeRule.onNodeWithText("Nạp vào (trên trục)").assertIsDisplayed()
        composeRule.onNodeWithText("Rút ra (dưới trục)").assertIsDisplayed()
        // The month labels are hidden from screen readers, as the description already says it all.
        composeRule.onNodeWithText("07").assertDoesNotExist()
    }

    @Test
    fun hiddenAmountsLeaveOnlyThePeriodInTheDescription() {
        composeRule.setContent { AhaTheme { CashFlowChart(report.copy(period = ReportPeriod.TWELVE_MONTHS)) } }

        composeRule.onNodeWithContentDescription("Dòng tiền 12 tháng").assertIsDisplayed()
        composeRule.assertNoAmountShown()
    }
}
