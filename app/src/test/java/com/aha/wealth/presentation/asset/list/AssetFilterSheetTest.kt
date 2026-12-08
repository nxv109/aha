package com.aha.wealth.presentation.asset.list

import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.aha.wealth.core.designsystem.AhaTheme
import com.aha.wealth.domain.asset.filter.AssetQuery
import com.aha.wealth.domain.asset.filter.AssetSort
import com.aha.wealth.domain.asset.filter.FilterOptions
import com.aha.wealth.domain.asset.filter.FilterSampleData
import com.aha.wealth.domain.asset.filter.GoalFilter
import com.aha.wealth.domain.asset.filter.StatusFilter
import com.aha.wealth.domain.goal.Goal
import com.aha.wealth.domain.goal.GoalStatus
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.math.BigDecimal

/** The "Lọc và sắp xếp" sheet of F-015: four chip groups that apply at once, "Đặt lại" and "Xem N tài sản". */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class AssetFilterSheetTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val calls = mutableListOf<String>()

    private fun goal(
        id: String,
        name: String,
        status: GoalStatus = GoalStatus.ACTIVE,
    ) = Goal(id, name, BigDecimal("1000"), null, null, status, 1L, 0, 0)

    private val goals = listOf(goal("emergency", "Quỹ khẩn cấp"), goal("house", "Mua nhà", GoalStatus.PAUSED))

    private fun show(
        query: AssetQuery = AssetQuery(),
        withGoals: Boolean = true,
        count: Int = 4,
    ) {
        composeRule.setContent {
            AhaTheme {
                AssetFilterContent(
                    query = query,
                    options = FilterOptions.of(FilterSampleData.all, if (withGoals) goals else emptyList()),
                    matchCount = count,
                    onPlatform = { calls += "platform:$it" },
                    onGoal = { calls += "goal:$it" },
                    onStatus = { calls += "status:$it" },
                    onSort = { calls += "sort:$it" },
                    onReset = { calls += "reset" },
                    onShow = { calls += "show" },
                    onClose = { calls += "close" },
                )
            }
        }
    }

    private fun top(text: String) =
        composeRule
            .onNodeWithText(text)
            .getUnclippedBoundsInRoot()
            .top

    private fun chip(text: String) = composeRule.onNode(hasClickAction() and hasText(text))

    @Test
    fun theFourGroupsComeInTheSpecOrder() {
        show()

        composeRule.onNodeWithText("Lọc và sắp xếp").assertExists()
        val tops = listOf("Nền tảng", "Mục tiêu", "Trạng thái", "Sắp xếp trong nhóm").map(::top)
        assertEquals(tops.sorted(), tops)
    }

    @Test
    fun withoutGoalsThereIsNoGoalGroup() {
        show(withGoals = false)

        composeRule.onNodeWithText("Mục tiêu").assertDoesNotExist()
        composeRule.onNodeWithText("Chưa phân bổ").assertDoesNotExist()
    }

    @Test
    fun eachChipSendsItsChoice() {
        show()

        chip("TCBS").performScrollTo().performClick()
        chip("Quỹ khẩn cấp").performScrollTo().performClick()
        chip("Chưa phân bổ").performScrollTo().performClick()
        chip("Đã ngừng theo dõi").performScrollTo().performClick()
        chip("Cập nhật lâu nhất").performScrollTo().performClick()

        assertEquals(
            listOf(
                "platform:tcbs",
                "goal:${GoalFilter.Goal("emergency")}",
                "goal:${GoalFilter.Unallocated}",
                "status:${StatusFilter.STOPPED}",
                "sort:${AssetSort.OLDEST_UPDATE}",
            ),
            calls,
        )
    }

    @Test
    fun aGoalThatIsNotActiveSaysSo() {
        show()

        chip("Mua nhà · Tạm dừng").performScrollTo().assertExists()
    }

    @Test
    fun theCurrentChoicesAreSelected() {
        show(AssetQuery(platformId = "tcbs", status = StatusFilter.ALL, sort = AssetSort.NAME))

        chip("TCBS").performScrollTo().assertIsSelected()
        chip("Tên A–Z").performScrollTo().assertIsSelected()
        chip("Đang theo dõi").performScrollTo().assertIsNotSelected()
        chip("Giá trị cao nhất").performScrollTo().assertIsNotSelected()
    }

    @Test
    fun resetShowAndCloseDoWhatTheySay() {
        show(AssetQuery(platformId = "tcbs"), count = 2)

        composeRule.onNodeWithText("Đặt lại").performScrollTo().performClick()
        composeRule.onNodeWithText("Xem 2 tài sản").performScrollTo().performClick()
        composeRule.onNodeWithContentDescription("Đóng bộ lọc").performClick()

        assertEquals(listOf("reset", "show", "close"), calls)
    }
}
