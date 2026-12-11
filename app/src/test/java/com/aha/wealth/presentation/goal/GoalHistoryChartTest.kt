package com.aha.wealth.presentation.goal

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import com.aha.wealth.core.designsystem.AhaTheme
import com.aha.wealth.domain.history.MonthlyPoint
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.math.BigDecimal
import java.time.YearMonth

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class GoalHistoryChartTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val points =
        listOf(
            MonthlyPoint(YearMonth.of(2026, 10), BigDecimal("60000000")),
            MonthlyPoint(YearMonth.of(2026, 11), BigDecimal("259999999")),
            MonthlyPoint(YearMonth.of(2026, 12), BigDecimal("170000000")),
        )

    @Test
    fun eachMonthIsABarLabelledMonthAndYearAndTheChartReadsFirstAndLastPercent() {
        composeRule.setContent { AhaTheme { GoalHistoryChart(points, BigDecimal("200000000")) } }

        composeRule.onNodeWithContentDescription("Lịch sử tiến độ 3 tháng, từ 30% đến 85%").assertIsDisplayed()
        listOf("10/26", "11/26", "12/26").forEach { composeRule.onNodeWithText(it).assertIsDisplayed() }
    }

    @Test
    fun eachBarSaysItsShareOfTheTargetEvenPastIt() {
        composeRule.setContent { AhaTheme { GoalHistoryChart(points, BigDecimal("200000000")) } }

        // 60M, 259.999.999 and 170M of a 200M target; the second bar is capped but its label is not.
        listOf("30%", "129%", "85%").forEach { composeRule.onNodeWithText(it).assertIsDisplayed() }
    }

    @Test
    fun aBarIsAsHighAsTheShareOfTheTargetCappedAtOne() {
        assertEquals(listOf(0.3f, 1f, 0.85f), GoalHistoryBars.heights(points, BigDecimal("200000000")))
    }
}
