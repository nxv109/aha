package com.aha.wealth.presentation.goal

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import com.aha.wealth.MainActivity
import com.aha.wealth.domain.goal.GoalRepository
import com.aha.wealth.domain.goal.storedGoal
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import javax.inject.Inject

/** F-011 end to end on the real database and clock: the deadline is always six months from now. */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(application = HiltTestApplication::class, qualifiers = "w411dp-h891dp-xxhdpi")
class GoalFlowTest {
    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Inject lateinit var goals: GoalRepository

    private val deadline = YearMonth.now().plusMonths(6)

    private fun waitFor(text: String) =
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty()
        }

    private fun openGoalsTab() {
        val isTab = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)
        composeRule.onNode(hasText("Mục tiêu") and isSelectable() and isTab).performClick()
    }

    private fun fillAmount(amount: String) = composeRule.onNodeWithText("Số tiền mục tiêu").performTextInput(amount)

    private fun pickDeadline() {
        composeRule.onNodeWithText("Hạn (tuỳ chọn)").performClick()
        composeRule.onNodeWithText(deadline.year.toString()).performClick()
        val month = "Tháng ${deadline.monthValue}"
        composeRule
            .onAllNodes(hasScrollToIndexAction() and hasAnyDescendant(hasText("Tháng", substring = true)))
            .onFirst()
            .performScrollToNode(hasText(month))
        composeRule.onNodeWithText(month).performClick()
        composeRule.onNodeWithText("Chọn").performClick()
    }

    private fun create() = composeRule.onNode(hasText("Tạo mục tiêu") and hasClickAction()).performClick()

    @Test
    fun aNewGoalOpensOnItsDetailWithItsDeadline() {
        openGoalsTab()
        waitFor("Chưa có mục tiêu nào")
        composeRule.onNodeWithText("Tạo mục tiêu đầu tiên").performClick()

        composeRule.onNodeWithText("Quỹ khẩn cấp").performClick()
        fillAmount("200000000")
        composeRule.onNodeWithText("200.000.000").assertExists()
        pickDeadline()
        create()

        waitFor("Đã tạo mục tiêu Quỹ khẩn cấp")
        composeRule
            .onNodeWithText("Hạn ${deadline.format(DateTimeFormatter.ofPattern("MM/yyyy"))} · còn 6 tháng")
            .assertExists()
        composeRule.onNodeWithContentDescription("Quay lại danh sách mục tiêu").assertExists()
    }

    @Test
    fun aTakenNameIsRefused() {
        hiltRule.inject()
        runBlocking { goals.create(storedGoal()) }
        openGoalsTab()
        waitFor("Quỹ khẩn cấp")
        composeRule.onNodeWithContentDescription("Tạo mục tiêu").performClick()

        composeRule.onNodeWithText("Tên mục tiêu").performTextInput("quỹ khẩn cấp")
        fillAmount("1000000")
        create()

        waitFor("Đã có mục tiêu tên này.")
    }
}
