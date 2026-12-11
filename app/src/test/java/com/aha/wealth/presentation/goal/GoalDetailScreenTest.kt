package com.aha.wealth.presentation.goal

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.aha.wealth.core.designsystem.AhaTheme
import com.aha.wealth.domain.asset.AssetStatus
import com.aha.wealth.domain.goal.GoalDetail
import com.aha.wealth.domain.goal.GoalStatus
import com.aha.wealth.domain.goal.storedGoal
import com.aha.wealth.domain.history.MonthlyPoint
import com.aha.wealth.presentation.goal.GoalsScreenSample.deposit
import com.aha.wealth.presentation.goal.GoalsScreenSample.firstOfDecember
import com.aha.wealth.presentation.goal.GoalsScreenSample.fund
import com.aha.wealth.presentation.goal.GoalsScreenSample.summary
import com.aha.wealth.testing.AmountsVisible
import com.aha.wealth.testing.assertNoAmountShown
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
class GoalDetailScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val calls = mutableListOf<String>()
    private val actions =
        GoalDetailActions(
            onBack = { calls += "back" },
            onEdit = { calls += "edit" },
            onPause = { calls += "pause" },
            onComplete = { calls += "complete" },
            onResume = { calls += "resume" },
            onDelete = { calls += "delete" },
            onConfirmDelete = { calls += "confirmDelete" },
            onDismissDelete = { calls += "dismissDelete" },
            onAllocate = { calls += "allocate" },
            onOpenAllocation = { calls += "open:$it" },
            onMessageShown = { calls += "shown" },
        )

    private val history =
        listOf(
            MonthlyPoint(YearMonth.of(2026, 11), BigDecimal("160000000")),
            MonthlyPoint(YearMonth.of(2026, 12), BigDecimal("170000000")),
        )

    private fun detail(
        status: GoalStatus = GoalStatus.ACTIVE,
        month: YearMonth? = YearMonth.of(2027, 6),
        vararg assets: com.aha.wealth.domain.goal.allocation.AllocatedAsset = arrayOf(deposit, fund),
    ): GoalDetail {
        val goal =
            storedGoal(
                month = month,
                status = status,
                statusChangedAt = firstOfDecember.takeIf { status != GoalStatus.ACTIVE },
                description = "Sáu tháng chi tiêu",
            )
        return GoalDetail(summary(goal, *assets), if (assets.isEmpty()) emptyList() else history, assets.toList())
    }

    private fun show(
        detail: GoalDetail,
        confirmingDelete: Boolean = false,
        message: GoalDetailMessage? = null,
    ) = composeRule.setContent {
        AmountsVisible { GoalDetailScreen(GoalDetailUiState.Loaded(detail), actions, confirmingDelete, message) }
    }

    @Test
    fun theSampleShowsItsProgressHistoryAndAssets() {
        show(detail())

        composeRule.onNodeWithText("Quỹ khẩn cấp").assertIsDisplayed()
        composeRule.onNodeWithText("Sáu tháng chi tiêu").assertIsDisplayed()
        composeRule.onNodeWithText("Hạn 06/2027 · còn 6 tháng").assertIsDisplayed()
        composeRule.onNodeWithText("170.000.000 ₫").assertIsDisplayed()
        composeRule.onNodeWithText("trên mục tiêu 200.000.000 ₫ · 85%").assertIsDisplayed()
        composeRule.onNodeWithText("Còn thiếu 30.000.000 ₫").assertIsDisplayed()
        composeRule.onNodeWithText("Cần thêm khoảng 4.286.000 ₫ mỗi tháng để kịp hạn.").assertIsDisplayed()
        composeRule.onNodeWithText("Lịch sử tiến độ").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("6 tháng gần nhất").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Lịch sử tiến độ 2 tháng, từ 80% đến 85%").assertIsDisplayed()
        composeRule.onNodeWithText("Tính theo phân bổ hiện tại.").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Tài sản đã phân bổ").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("2 tài sản").assertIsDisplayed()
        composeRule.onNodeWithText("60% giá trị tài sản").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("120.000.000 ₫").assertIsDisplayed()
        composeRule
            .onNodeWithText(
                "Mỗi phần giá trị của một tài sản chỉ được tính cho một mục tiêu, nên tổng các mục tiêu không bao giờ vượt tổng tài sản.",
            ).performScrollTo()
            .assertIsDisplayed()

        composeRule.onNodeWithText("Sổ tiết kiệm A").performScrollTo().performClick()
        composeRule.onNodeWithText("Phân bổ thêm tài sản").performScrollTo().performClick()
        composeRule.onNodeWithContentDescription("Quay lại danh sách mục tiêu").performClick()
        assertEquals(listOf("open:deposit", "allocate", "back"), calls)
    }

    @Test
    fun theHistoryAndTheAssetsEachSitInTheirOwnCard() {
        show(detail())

        composeRule
            .onNode(hasText("Lịch sử tiến độ") and hasAnyAncestor(hasTestTag(GOAL_HISTORY_CARD_TAG)))
            .assertExists()
        composeRule
            .onNode(hasText("Tính theo phân bổ hiện tại.") and hasAnyAncestor(hasTestTag(GOAL_HISTORY_CARD_TAG)))
            .assertExists()
        composeRule
            .onNode(hasText("Tài sản đã phân bổ") and hasAnyAncestor(hasTestTag(GOAL_ASSETS_CARD_TAG)))
            .assertExists()
        composeRule
            .onNode(hasText("Phân bổ thêm tài sản") and hasAnyAncestor(hasTestTag(GOAL_ASSETS_CARD_TAG)))
            .assertExists()
    }

    @Test
    fun noHistoryCardWhenThereIsNoHistory() {
        show(detail(assets = emptyArray()))

        composeRule.onNodeWithTag(GOAL_HISTORY_CARD_TAG).assertDoesNotExist()
        composeRule.onNodeWithTag(GOAL_ASSETS_CARD_TAG).assertExists()
    }

    @Test
    fun aStoppedAssetHoldsNothing() {
        show(detail(assets = arrayOf(fund.copy(status = AssetStatus.STOPPED))))

        composeRule.onNodeWithText("100% · Đã ngừng theo dõi").performScrollTo().assertIsDisplayed()
        // What the goal holds and the stopped asset's row are both 0 ₫.
        composeRule.onAllNodesWithText("0\u00A0₫").assertCountEquals(2)
    }

    @Test
    fun anActiveGoalsMenuPausesCompletesEditsOrDeletes() {
        show(detail())

        composeRule.onNodeWithContentDescription("Thêm thao tác").performClick()
        composeRule.onNodeWithText("Sửa mục tiêu").assertIsDisplayed()
        composeRule.onNodeWithText("Đánh dấu hoàn thành").assertIsDisplayed()
        composeRule.onNodeWithText("Xoá mục tiêu").assertIsDisplayed()
        composeRule.onNodeWithText("Tiếp tục theo đuổi").assertDoesNotExist()
        composeRule.onNodeWithText("Tạm dừng").performClick()
        assertEquals(listOf("pause"), calls)
    }

    @Test
    fun aPausedGoalShowsTheBannerWithoutPaceOrAllocating() {
        show(detail(status = GoalStatus.PAUSED))

        composeRule.onNodeWithText("Đang tạm dừng.", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Không hiện gợi ý tiến độ cho mục tiêu này.", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Cần thêm khoảng", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("Phân bổ thêm tài sản").assertDoesNotExist()
        composeRule.onNodeWithText("Tiếp tục").performClick()

        composeRule.onNodeWithContentDescription("Thêm thao tác").performClick()
        composeRule.onNodeWithText("Đánh dấu hoàn thành").assertDoesNotExist()
        composeRule.onNodeWithText("Tiếp tục theo đuổi").performClick()
        assertEquals(listOf("resume", "resume"), calls)
    }

    @Test
    fun aCompletedGoalKeepsItsAllocations() {
        show(detail(status = GoalStatus.COMPLETED))

        composeRule.onNodeWithText("Đã hoàn thành.", substring = true).assertIsDisplayed()
        composeRule
            .onNodeWithText("Phần phân bổ vẫn giữ. Gỡ phân bổ nếu muốn dùng cho mục tiêu khác.", substring = true)
            .assertIsDisplayed()
    }

    @Test
    fun aGoalWithoutAssetsSaysSoAndHasNoHistory() {
        show(detail(month = YearMonth.of(2026, 10), assets = emptyArray()))

        composeRule
            .onNodeWithText(
                "Chưa có tài sản nào được phân bổ cho mục tiêu này.",
            ).performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText("Lịch sử tiến độ").assertDoesNotExist()
        composeRule.onNodeWithText("Đã quá hạn. Cân nhắc dời hạn hoặc giảm số tiền mục tiêu.").assertIsDisplayed()
    }

    @Test
    fun deletingAsksFirst() {
        show(detail(), confirmingDelete = true)

        composeRule.onNodeWithText("Xoá mục tiêu Quỹ khẩn cấp?").assertIsDisplayed()
        composeRule
            .onNodeWithText(
                "Các phân bổ của mục tiêu này cũng bị xoá. Tài sản và tổng tài sản không đổi.",
            ).assertIsDisplayed()
        composeRule.onNodeWithText("Huỷ").performClick()
        composeRule.onNodeWithText("Xoá").performClick()
        assertEquals(listOf("dismissDelete", "confirmDelete"), calls)
    }

    @Test
    fun aStatusChangeIsConfirmedInASnackbar() {
        show(detail(status = GoalStatus.COMPLETED), message = GoalDetailMessage.Completed("Quỹ khẩn cấp"))

        composeRule.onNodeWithText("Chúc mừng! Đã hoàn thành Quỹ khẩn cấp").assertIsDisplayed()
        composeRule.mainClock.advanceTimeBy(10_000)
        composeRule.waitForIdle()
        assertEquals(listOf("shown"), calls)
    }

    @Test
    fun whatTheSheetsDidIsConfirmedInASnackbar() {
        var message by mutableStateOf<GoalDetailMessage?>(GoalDetailMessage.Created("Quỹ khẩn cấp"))
        composeRule.setContent {
            AmountsVisible { GoalDetailScreen(GoalDetailUiState.Loaded(detail()), actions, message = message) }
        }

        composeRule.onNodeWithText("Đã tạo mục tiêu Quỹ khẩn cấp").assertIsDisplayed()
        message = GoalDetailMessage.Saved
        composeRule.onNodeWithText("Đã lưu mục tiêu").assertIsDisplayed()
        message = GoalDetailMessage.Allocated(36, "FPT", "Quỹ khẩn cấp")
        composeRule.onNodeWithText("Đã phân bổ 36% FPT vào Quỹ khẩn cấp").assertIsDisplayed()
        message = GoalDetailMessage.Unallocated
        composeRule.onNodeWithText("Đã gỡ phân bổ").assertIsDisplayed()
    }

    @Test
    fun editingStartsFromTheMenu() {
        show(detail())

        composeRule.onNodeWithContentDescription("Thêm thao tác").performClick()
        composeRule.onNodeWithText("Sửa mục tiêu").performClick()
        assertEquals(listOf("edit"), calls)
    }

    @Test
    fun hiddenAmountsLeaveThePercents() {
        composeRule.setContent { AhaTheme { GoalDetailScreen(GoalDetailUiState.Loaded(detail()), actions) } }

        composeRule.onNodeWithText("trên mục tiêu", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("60% giá trị tài sản").performScrollTo().assertIsDisplayed()
        composeRule.assertNoAmountShown()
    }
}
