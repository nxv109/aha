package com.aha.wealth.core.designsystem

import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.unit.dp
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The line chart S7 (F-006) and S0 (F-010) share: not interactive, read as one description. */
@RunWith(RobolectricTestRunner::class)
class LineChartTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val points = listOf(ChartPoint(0f, 0f), ChartPoint(0.5f, 1f), ChartPoint(1f, 0.5f))

    @Test
    fun theChartIsReadAsItsDescriptionAndTakesTheGivenHeight() {
        composeRule.setContent {
            AhaTheme {
                LineChart(
                    points = points,
                    description = "Biểu đồ tổng tài sản 12 tháng qua",
                    markEveryPoint = false,
                    height = AhaSize.trendChartHeight,
                    modifier = Modifier.width(300.dp),
                )
            }
        }

        composeRule
            .onNodeWithContentDescription("Biểu đồ tổng tài sản 12 tháng qua")
            .assertHeightIsEqualTo(AhaSize.trendChartHeight)
    }
}
