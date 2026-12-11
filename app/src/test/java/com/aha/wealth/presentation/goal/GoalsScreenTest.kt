package com.aha.wealth.presentation.goal

import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertRangeInfoEquals
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.aha.wealth.core.designsystem.AhaTheme
import com.aha.wealth.domain.goal.GoalStatus
import com.aha.wealth.domain.goal.storedGoal
import com.aha.wealth.presentation.goal.GoalsScreenSample.firstOfDecember
import com.aha.wealth.presentation.goal.GoalsScreenSample.fund
import com.aha.wealth.presentation.goal.GoalsScreenSample.overview
import com.aha.wealth.presentation.goal.GoalsScreenSample.summary
import com.aha.wealth.testing.AmountsVisible
import com.aha.wealth.testing.assertNoAmountShown
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.YearMonth

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class GoalsScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var created = 0
    private val opened = mutableListOf<String>()

    private fun show(state: GoalsUiState) =
        composeRule.setContent {
            AmountsVisible {
                GoalsScreen(state, onOpenGoal = { opened += it }, onCreateGoal = { created++ })
            }
        }

    @Test
    fun withoutGoalsTheScreenInvitesToCreateTheFirstOne() {
        show(GoalsUiState.Content(overview(active = emptyList())))

        composeRule.onNodeWithText("Chưa có mục tiêu nào").assertIsDisplayed()
        composeRule
            .onNodeWithText(
                "Tạo mục tiêu như quỹ khẩn cấp hay học phí cho con, rồi gán một phần tài sản vào để theo dõi tiến độ.",
            ).assertIsDisplayed()
        composeRule.onNodeWithText("Tạo mục tiêu đầu tiên").performClick()
        assertEquals(1, created)
        composeRule.onNodeWithContentDescription("Tạo mục tiêu").assertDoesNotExist()
    }

    @Test
    fun theSampleShowsTheSummaryAndTheGoalCard() {
        show(GoalsUiState.Content(overview()))

        composeRule.onNodeWithText("Mục tiêu").assertIsDisplayed()
        composeRule.onNodeWithText("Đã phân bổ cho mục tiêu").assertIsDisplayed()
        composeRule.onNodeWithText("50,7% tổng tài sản").assertIsDisplayed()
        composeRule
            .onNodeWithText(
                "Chưa phân bổ 165.000.000\u00A0₫ trên tổng 335.000.000\u00A0₫. Phân bổ không làm tăng tổng tài sản.",
            ).assertIsDisplayed()
        composeRule.onNodeWithText("Quỹ khẩn cấp").assertIsDisplayed()
        composeRule.onNodeWithText("Hạn 06/2027 · còn 6 tháng").assertIsDisplayed()
        composeRule.onNodeWithText("85%").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("85% hoàn thành").assertIsDisplayed()
        composeRule.onNodeWithText("170.000.000\u00A0₫ / 200.000.000\u00A0₫").assertIsDisplayed()
        composeRule.onNodeWithText("Còn thiếu 30.000.000\u00A0₫").assertIsDisplayed()
        composeRule.onNodeWithText("Cần thêm khoảng 4.286.000\u00A0₫ mỗi tháng để kịp hạn.").assertIsDisplayed()

        composeRule.onNodeWithText("Quỹ khẩn cấp").performClick()
        assertEquals(listOf("emergency"), opened)
        composeRule.onNodeWithContentDescription("Tạo mục tiêu").performClick()
        assertEquals(1, created)
    }

    @Test
    fun theSummaryCardDrawsTheAllocatedShareAsABar() {
        show(GoalsUiState.Content(overview()))

        composeRule
            .onNodeWithTag(GOALS_SUMMARY_BAR_TAG)
            .assertRangeInfoEquals(ProgressBarRangeInfo(0.507f, 0f..1f))
    }

    @Test
    fun pausedAndCompletedGoalsStayFoldedUntilTheirTitleIsTapped() {
        val paused =
            summary(
                storedGoal(id = "car", name = "Mua xe", status = GoalStatus.PAUSED, statusChangedAt = firstOfDecember),
                fund,
            )
        val done =
            summary(
                storedGoal(
                    id = "edu",
                    name = "Học phí",
                    status = GoalStatus.COMPLETED,
                    statusChangedAt = firstOfDecember,
                ),
            )
        show(GoalsUiState.Content(overview(paused = listOf(paused), completed = listOf(done))))

        composeRule.onNodeWithText("Mua xe").assertDoesNotExist()
        composeRule.onNodeWithText("Tạm dừng · 1").performScrollTo().performClick()
        composeRule.onNodeWithText("Mua xe").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Tạm dừng từ 01/12/2026").assertIsDisplayed()
        composeRule.onNodeWithText("25%").assertIsDisplayed()

        composeRule.onNodeWithText("Đã hoàn thành · 1").performScrollTo().performClick()
        composeRule.onNodeWithText("Hoàn thành 01/12/2026").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Học phí").performClick()
        assertEquals(listOf("edu"), opened)
    }

    @Test
    fun aFoldedSectionIsACardThatSaysXemUntilItIsOpenAndThuGonAfter() {
        val paused =
            summary(
                storedGoal(id = "car", name = "Mua xe", status = GoalStatus.PAUSED, statusChangedAt = firstOfDecember),
                fund,
            )
        show(GoalsUiState.Content(overview(paused = listOf(paused))))

        composeRule
            .onNode(hasText("Tạm dừng · 1") and hasAnyAncestor(hasTestTag(FOLDED_GOALS_CARD_TAG)))
            .assertExists()
        composeRule.onNodeWithText("Xem").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Thu gọn").assertDoesNotExist()

        composeRule.onNodeWithText("Tạm dừng · 1").performClick()

        composeRule.onNodeWithText("Thu gọn").assertIsDisplayed()
        composeRule.onNodeWithText("Xem").assertDoesNotExist()
        composeRule
            .onNode(hasText("Mua xe") and hasAnyAncestor(hasTestTag(FOLDED_GOALS_CARD_TAG)))
            .assertExists()
    }

    @Test
    fun theDeadlineLineCountsYearsAndMonthsAndNamesThisMonthAndPassedOnes() {
        fun goal(
            id: String,
            month: YearMonth?,
        ) = summary(storedGoal(id = id, name = id, month = month))
        show(
            GoalsUiState.Content(
                overview(
                    active =
                        listOf(
                            goal("a", YearMonth.of(2026, 10)),
                            goal("b", YearMonth.of(2026, 12)),
                            goal("c", YearMonth.of(2027, 12)),
                            goal("d", YearMonth.of(2028, 2)),
                            goal("e", null),
                        ),
                ),
            ),
        )

        composeRule.onNodeWithText("Hạn 10/2026 · đã quá hạn").performScrollTo().assertIsDisplayed()
        composeRule
            .onNodeWithText(
                "Đã quá hạn. Cân nhắc dời hạn hoặc giảm số tiền mục tiêu.",
            ).performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText("Hạn 12/2026 · tháng này").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Hạn 12/2027 · còn 1 năm").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Hạn 02/2028 · còn 1 năm 2 tháng").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Không đặt hạn").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun aGoalWithEnoughSaysSo() {
        val full = summary(storedGoal(target = "50000000"), fund)
        show(GoalsUiState.Content(overview(active = listOf(full))))

        composeRule.onNodeWithText("Đã đủ số tiền").assertIsDisplayed()
        composeRule.onNodeWithText("100%").assertIsDisplayed()
    }

    @Test
    fun hiddenAmountsLeaveThePercentsAndNothingElse() {
        composeRule.setContent { AhaTheme { GoalsScreen(GoalsUiState.Content(overview()), {}, {}) } }

        composeRule.onNodeWithText("85%").assertIsDisplayed()
        composeRule.onNodeWithText("50,7% tổng tài sản").assertIsDisplayed()
        composeRule.assertNoAmountShown()
    }

    @Test
    fun aGoalDeletedOnItsDetailIsAnnouncedOnce() {
        var shown = 0
        composeRule.setContent {
            AmountsVisible {
                GoalsScreen(
                    GoalsUiState.Content(overview(active = emptyList())),
                    onOpenGoal = {},
                    onCreateGoal = {},
                    deletedName = "Quỹ khẩn cấp",
                    onDeletedShown = { shown++ },
                )
            }
        }

        composeRule.onNodeWithText("Đã xoá mục tiêu Quỹ khẩn cấp").assertIsDisplayed()
        composeRule.mainClock.advanceTimeBy(10_000)
        composeRule.waitForIdle()
        assertEquals(1, shown)
    }
}
