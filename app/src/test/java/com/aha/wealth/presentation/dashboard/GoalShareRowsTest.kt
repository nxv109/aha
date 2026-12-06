package com.aha.wealth.presentation.dashboard

import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.aha.wealth.core.designsystem.AhaTheme
import com.aha.wealth.domain.goal.GoalShare
import com.aha.wealth.domain.goal.GoalShares
import com.aha.wealth.domain.goal.allocation.Progress
import com.aha.wealth.domain.goal.storedGoal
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
class GoalShareRowsTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val opened = mutableListOf<String>()

    /** The F-011 sample: "Quỹ khẩn cấp" holds 170.000.000 ₫ of 335.000.000 ₫. */
    private val sample =
        GoalShares(
            goals =
                listOf(
                    GoalShare(
                        storedGoal(),
                        Progress(BigDecimal("170000000"), 85, BigDecimal("30000000")),
                        BigDecimal("50.7"),
                    ),
                ),
            unallocated = BigDecimal("165000000"),
            unallocatedShare = BigDecimal("49.3"),
        )

    @Test
    fun eachGoalHoldingSomethingThenTheUnallocatedRest() {
        composeRule.setContent { AmountsVisible { GoalShareRows(sample) { opened += it } } }

        composeRule.onNodeWithText("Đạt 85% · mục tiêu 200.000.000 ₫").assertIsDisplayed()
        composeRule.onNodeWithText("170.000.000 ₫").assertIsDisplayed()
        composeRule.onNodeWithText("50,7%").assertIsDisplayed()
        composeRule.onNodeWithText("Chưa gắn với mục tiêu nào").assertIsDisplayed()
        composeRule.onNodeWithText("165.000.000 ₫").assertIsDisplayed()
        composeRule.onNodeWithText("49,3%").assertIsDisplayed()
        composeRule.onNodeWithText("Chưa phân bổ").assertHasNoClickAction()
        composeRule.onNodeWithText("Gán tài sản vào mục tiêu ở tab Mục tiêu.").assertDoesNotExist()

        composeRule.onNodeWithText("Quỹ khẩn cấp").performClick()
        assertEquals(listOf("emergency"), opened)
    }

    @Test
    fun withoutAllocationsOnlyTheRestAndAHint() {
        composeRule.setContent {
            AmountsVisible { GoalShareRows(GoalShares(emptyList(), BigDecimal("335000000"), BigDecimal("100.0"))) {} }
        }

        composeRule.onNodeWithText("Chưa phân bổ").assertIsDisplayed()
        composeRule.onNodeWithText("100,0%").assertIsDisplayed()
        composeRule.onNodeWithText("Gán tài sản vào mục tiêu ở tab Mục tiêu.").assertIsDisplayed()
    }

    @Test
    fun hiddenAmountsAreMaskedAndSpokenAsHidden() {
        composeRule.setContent { AhaTheme { GoalShareRows(sample) {} } }

        composeRule.assertNoAmountShown()
        composeRule.onNodeWithText("50,7%").assertIsDisplayed()
        composeRule
            .onNode(hasContentDescription("Đạt 85% · mục tiêu Số tiền đã ẩn"), useUnmergedTree = true)
            .assertExists()
    }
}
