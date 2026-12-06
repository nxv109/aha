package com.aha.wealth.presentation.asset.detail

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.aha.wealth.core.designsystem.AhaTheme
import com.aha.wealth.domain.goal.GoalStatus
import com.aha.wealth.domain.goal.storedGoal
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class AssetAllocationsSheetTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val calls = mutableListOf<String>()
    private val actions =
        AssetAllocationsActions(
            onPercentChange = { goalId, text -> calls += "$goalId:$text" },
            onSave = { calls += "save" },
            onCreateGoal = { calls += "create" },
        )

    private val emergency = storedGoal()
    private val car = storedGoal(id = "car", name = "Mua xe", month = null)

    private fun state(vararg rows: AssetAllocationRow) = AssetAllocationsSheetState(rows.toList(), stopped = false)

    private fun show(state: AssetAllocationsSheetState) =
        composeRule.setContent { AhaTheme { AssetAllocationsSheetContent("Sổ tiết kiệm A", state, actions) } }

    @Test
    fun eachGoalHasAPercentAndTheTotalFollows() {
        show(state(AssetAllocationRow(emergency, "60", 60), AssetAllocationRow(car, "", 0)))

        composeRule.onNodeWithText("Phân bổ Sổ tiết kiệm A").assertIsDisplayed()
        composeRule.onNodeWithText("Quỹ khẩn cấp").assertIsDisplayed()
        composeRule.onNodeWithText("Đã phân bổ 60% · Còn trống 40%").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Mua xe").performTextInput("40")
        composeRule.onNodeWithText("Lưu").performClick()

        assertEquals(listOf("car:40", "save"), calls)
    }

    @Test
    fun overOneHundredPercentCannotBeSaved() {
        show(state(AssetAllocationRow(emergency, "60", 60), AssetAllocationRow(car, "70", 0)))

        composeRule.onNodeWithText("Tổng phân bổ vượt 100%. Giảm ở một mục tiêu.").assertIsDisplayed()
        composeRule.onNodeWithText("Lưu").assertIsNotEnabled()
    }

    @Test
    fun aGoalNotActiveSaysSo() {
        val paused = storedGoal(id = "house", name = "Nhà", status = GoalStatus.PAUSED, statusChangedAt = 1L)
        show(state(AssetAllocationRow(emergency, "60", 60), AssetAllocationRow(paused, "10", 10)))

        composeRule.onNodeWithText("Nhà · Tạm dừng").assertIsDisplayed()
    }

    @Test
    fun withoutGoalsTheSheetOffersToCreateOne() {
        show(state())

        composeRule.onNodeWithText("Chưa có mục tiêu nào.").assertIsDisplayed()
        composeRule.onNodeWithText("Lưu").assertDoesNotExist()
        composeRule.onNodeWithText("Tạo mục tiêu").performClick()
        assertEquals(listOf("create"), calls)
    }
}
