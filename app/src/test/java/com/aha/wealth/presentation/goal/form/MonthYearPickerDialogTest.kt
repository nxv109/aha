package com.aha.wealth.presentation.goal.form

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.aha.wealth.core.designsystem.AhaTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.YearMonth

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class MonthYearPickerDialogTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val calls = mutableListOf<String>()
    private val current = YearMonth.of(2026, 12)

    private fun show(month: YearMonth?) =
        composeRule.setContent {
            AhaTheme {
                MonthYearPickerDialog(
                    month = month,
                    current = current,
                    onPick = { calls += "pick:$it" },
                    onClear = { calls += "clear" },
                    onDismiss = { calls += "dismiss" },
                )
            }
        }

    @Test
    fun thePassedMonthsOfThisYearCannotBePicked() {
        show(null)

        composeRule.onNodeWithText("Chọn hạn").assertIsDisplayed()
        composeRule.onNodeWithText("2026").assertIsSelected()
        composeRule.onNodeWithText("Tháng 12").assertIsSelected()
        composeRule.onNodeWithText("Tháng 11").assertDoesNotExist()

        // Another year offers every month; the chosen one stays in view.
        composeRule.onNodeWithText("2027").performClick()
        composeRule.onNodeWithText("Tháng 12").assertIsSelected()
        composeRule.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText("Tháng 1"))
        composeRule.onNodeWithText("Tháng 1").assertIsDisplayed()
        composeRule.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText("Tháng 6"))
        composeRule.onNodeWithText("Tháng 6").performClick()
        composeRule.onNodeWithText("Chọn").performClick()

        assertEquals(listOf("pick:2027-06"), calls)
    }

    @Test
    fun yearsRunFiftyYearsAhead() {
        show(null)

        composeRule.onAllNodes(hasScrollAction()).onLast().performScrollToNode(hasText("2076"))
        composeRule.onNodeWithText("2076").assertIsDisplayed()
        composeRule.onAllNodesWithText("2077").assertCountEquals(0)
    }

    @Test
    fun aStoredDeadlineStartsSelected() {
        show(YearMonth.of(2028, 3))

        composeRule.onNodeWithText("2028").assertIsSelected()
        composeRule.onNodeWithText("Tháng 3").assertIsSelected()
    }

    @Test
    fun aPassedDeadlineStartsFromThisMonth() {
        show(YearMonth.of(2026, 10))

        composeRule.onNodeWithText("2026").assertIsSelected()
        composeRule.onNodeWithText("Tháng 12").assertIsSelected()
    }

    @Test
    fun theDeadlineCanBeClearedOrTheDialogDismissed() {
        show(YearMonth.of(2027, 6))

        composeRule.onNodeWithText("Bỏ hạn").performClick()
        composeRule.onNodeWithText("Huỷ").performClick()

        assertEquals(listOf("clear", "dismiss"), calls)
    }
}
