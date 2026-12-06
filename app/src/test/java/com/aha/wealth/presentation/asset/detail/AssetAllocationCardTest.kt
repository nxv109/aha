package com.aha.wealth.presentation.asset.detail

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.aha.wealth.core.designsystem.AhaTheme
import com.aha.wealth.domain.asset.AssetStatus
import com.aha.wealth.domain.goal.AssetAllocations
import com.aha.wealth.domain.goal.AssetGoalShare
import com.aha.wealth.domain.goal.GoalStatus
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
class AssetAllocationCardTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val calls = mutableListOf<String>()

    /** Sổ tiết kiệm A (200.000.000 ₫): 60% in "Quỹ khẩn cấp". */
    private val deposit =
        AssetAllocations(
            shares = listOf(AssetGoalShare(storedGoal(), 60, BigDecimal("120000000"))),
            freePercent = 40,
            freeAmount = BigDecimal("80000000"),
            editableGoals = listOf(storedGoal()),
        )

    private fun show(
        allocations: AssetAllocations,
        status: AssetStatus = AssetStatus.TRACKED,
        visible: Boolean = true,
    ) = composeRule.setContent {
        val card = @androidx.compose.runtime.Composable {
            AssetAllocationCard(allocations, status, onEdit = { calls += "edit" }, onOpenGoal = { calls += "goal:$it" })
        }
        if (visible) AmountsVisible { card() } else AhaTheme { card() }
    }

    @Test
    fun eachGoalAndTheUnallocatedPartHaveARow() {
        show(deposit)

        composeRule.onNodeWithText("Phân bổ vào mục tiêu").assertIsDisplayed()
        composeRule.onNodeWithText("60%").assertIsDisplayed()
        composeRule.onNodeWithText("120.000.000 ₫").assertIsDisplayed()
        composeRule.onNodeWithText("Chưa phân bổ").assertIsDisplayed()
        composeRule.onNodeWithText("40%").assertIsDisplayed()
        composeRule.onNodeWithText("80.000.000 ₫").assertIsDisplayed()

        composeRule.onNodeWithText("Quỹ khẩn cấp").performClick()
        composeRule.onNodeWithText("Sửa").performClick()
        assertEquals(listOf("goal:emergency", "edit"), calls)
    }

    @Test
    fun aGoalNotActiveSaysSo() {
        val paused = storedGoal(id = "house", name = "Nhà", status = GoalStatus.PAUSED, statusChangedAt = 1L)
        val done = storedGoal(id = "car", name = "Mua xe", status = GoalStatus.COMPLETED, statusChangedAt = 1L)
        show(
            deposit.copy(
                shares =
                    listOf(
                        AssetGoalShare(paused, 10, BigDecimal("20000000")),
                        AssetGoalShare(done, 5, BigDecimal("10000000")),
                    ),
            ),
        )

        composeRule.onNodeWithText("Nhà · Tạm dừng").assertIsDisplayed()
        composeRule.onNodeWithText("Mua xe · Đã xong").assertIsDisplayed()
    }

    @Test
    fun aTrackedAssetWithoutGoalsInvitesToAllocate() {
        show(deposit.copy(shares = emptyList(), freePercent = 100, freeAmount = BigDecimal("200000000")))

        composeRule.onNodeWithText("Chưa phân bổ vào mục tiêu nào.").assertIsDisplayed()
        composeRule.onNodeWithText("Sửa").assertDoesNotExist()
        composeRule.onNodeWithText("Phân bổ").performClick()
        assertEquals(listOf("edit"), calls)
    }

    @Test
    fun aStoppedAssetWithoutGoalsHasNoCard() {
        show(deposit.copy(shares = emptyList(), freePercent = 100), AssetStatus.STOPPED)

        composeRule.onNodeWithText("Phân bổ vào mục tiêu").assertDoesNotExist()
    }

    @Test
    fun hiddenAmountsLeaveThePercents() {
        show(deposit, visible = false)

        composeRule.onNodeWithText("60%").assertIsDisplayed()
        composeRule.assertNoAmountShown()
    }
}
