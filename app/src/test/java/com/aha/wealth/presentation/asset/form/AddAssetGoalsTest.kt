package com.aha.wealth.presentation.asset.form

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.aha.wealth.core.designsystem.AhaTheme
import com.aha.wealth.domain.asset.ValuationMethod
import com.aha.wealth.domain.asset.defaultCategory
import com.aha.wealth.domain.asset.testToday
import com.aha.wealth.testing.AmountsVisible
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.math.BigDecimal

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class AddAssetGoalsTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val masked = "••••••\u00A0₫"

    private val emergency = GoalChoice("emergency", "Quỹ khẩn cấp", BigDecimal("170000000"), BigDecimal("200000000"))
    private val car = GoalChoice("car", "Mua xe", BigDecimal.ZERO, BigDecimal("500000000"))

    private fun state(goals: GoalStep) =
        AssetFormUiState(
            category = defaultCategory("deposit"),
            today = testToday,
            draft =
                AssetDraft(
                    name = "Sổ tiết kiệm 12 tháng",
                    valuationMethod = ValuationMethod.TOTAL_VALUE,
                    totalValue = "200000000",
                    valuationDate = testToday,
                ),
            isLoading = false,
            step = AddAssetStep.GOALS,
            goals = goals,
        )

    private fun actions(
        toggled: MutableList<String> = mutableListOf(),
        skipped: MutableList<Unit> = mutableListOf(),
    ) = GoalStepActions(
        onBack = {},
        onToggle = { toggled += it },
        onPercentChange = { _, _ -> },
        onSkip = { skipped += Unit },
        onContinue = {},
    )

    @Test
    fun aPickedGoalShowsItsPercentAndWhatItIsWorth() {
        val toggled = mutableListOf<String>()
        val goals = GoalStep(listOf(emergency, car), picked = mapOf("emergency" to "60"))
        composeRule.setContent { AmountsVisible { AddAssetGoals(state(goals), actions(toggled)) } }

        composeRule.onNodeWithText("Bước 3/4").assertExists()
        composeRule.onNodeWithText("Đang có 170.000.000 ₫ / 200.000.000 ₫").assertExists()
        composeRule.onNodeWithText("≈ 120.000.000 ₫").assertExists()
        composeRule.onNode(hasText("Giá trị tài sản") and hasText("200.000.000 ₫")).assertExists()
        composeRule.onNode(hasText("Đã phân bổ") and hasText("60% · ≈ 120.000.000 ₫")).assertExists()
        composeRule.onNode(hasText("Chưa phân bổ") and hasText("40%")).assertExists()

        composeRule.onNodeWithText("Mua xe").performClick()
        assertEquals(listOf("car"), toggled)
    }

    @Test
    fun moreThanTheWholeAssetIsAnErrorAndCannotContinue() {
        val goals = GoalStep(listOf(emergency, car), picked = mapOf("emergency" to "60", "car" to "50"))
        composeRule.setContent { AmountsVisible { AddAssetGoals(state(goals), actions()) } }

        composeRule.onNodeWithText("Tổng phân bổ vượt 100%. Giảm ở một mục tiêu.").assertExists()
        composeRule.onNodeWithText("Tiếp tục").assertIsNotEnabled()
    }

    @Test
    fun aPickedGoalLeftEmptyAsksForAWholePercentAndSkipIsOffered() {
        val skipped = mutableListOf<Unit>()
        val goals = GoalStep(listOf(emergency), picked = mapOf("emergency" to ""), attempted = true)
        composeRule.setContent { AmountsVisible { AddAssetGoals(state(goals), actions(skipped = skipped)) } }

        composeRule.onNodeWithText("Nhập số nguyên từ 1 đến 100.").assertExists()
        composeRule.onNodeWithText("Bỏ qua").performClick()
        assertEquals(1, skipped.size)
    }

    @Test
    fun hiddenAmountsAreMaskedButNotThePercents() {
        val goals = GoalStep(listOf(emergency), picked = mapOf("emergency" to "60"))
        composeRule.setContent { AhaTheme { AddAssetGoals(state(goals), actions()) } }

        composeRule.onNodeWithText("Đang có $masked / $masked").assertExists()
        composeRule.onNodeWithText("≈ $masked").assertExists()
        composeRule.onNode(hasText("Giá trị tài sản") and hasText(masked)).assertExists()
        composeRule.onNode(hasText("Đã phân bổ") and hasText("60% · ≈ $masked")).assertExists()
        composeRule.onNodeWithText("200.000.000", substring = true).assertDoesNotExist()
    }
}
