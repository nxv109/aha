package com.aha.wealth.presentation.asset.form

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import com.aha.wealth.core.designsystem.AhaTheme
import com.aha.wealth.domain.asset.ValuationMethod
import com.aha.wealth.domain.asset.defaultCategory
import com.aha.wealth.domain.asset.testPlatform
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
class AddAssetReviewTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val masked = "•••••• ₫"

    private val state =
        AssetFormUiState(
            category = defaultCategory("deposit"),
            today = testToday,
            draft =
                AssetDraft(
                    name = "Sổ tiết kiệm 12 tháng",
                    platformId = "vcb",
                    valuationMethod = ValuationMethod.TOTAL_VALUE,
                    totalValue = "200000000",
                    valuationDate = testToday,
                ),
            platforms = listOf(testPlatform("vcb", "Vietcombank")),
            isLoading = false,
            step = AddAssetStep.REVIEW,
            totalBefore = BigDecimal("335000000"),
        )

    @Test
    fun theReviewListsWhatWillBeSavedAndTheTotalItBrings() {
        composeRule.setContent { AmountsVisible { AddAssetReview(state, onBack = {}, onSave = {}) } }

        composeRule.onNodeWithText("Tiền gửi").assertExists()
        composeRule.onNodeWithText("Vietcombank").assertExists()
        composeRule.onNodeWithText("06/12/2026 · nhập tay").assertExists()
        composeRule.onNodeWithText("Chưa phân bổ").assertExists()
        composeRule.onNodeWithText("335.000.000 ₫ → 535.000.000 ₫").assertExists()
        composeRule.onNodeWithText("▲ +200.000.000 ₫").assertExists()
    }

    @Test
    fun hiddenAmountsAreMaskedOnTheReview() {
        composeRule.setContent { AhaTheme { AddAssetReview(state, onBack = {}, onSave = {}) } }
        composeRule.onNodeWithText("200.000.000", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("$masked → $masked").assertExists()
    }

    @Test
    fun hiddenAmountsAreMaskedOnTheSavedScreen() {
        composeRule.setContent {
            AhaTheme { AddAssetDone(state.copy(savedAssetId = "a1"), onOverview = {}, onAddAnother = {}, onLeave = {}) }
        }

        composeRule.onNodeWithText("Sổ tiết kiệm 12 tháng · $masked").assertExists()
        assertEquals(1, composeRule.onAllNodesWithText(masked).fetchSemanticsNodes().size)
        composeRule.onNodeWithText("535.000.000", substring = true).assertDoesNotExist()
    }

    private val twoGoals =
        GoalStep(
            choices =
                listOf(
                    GoalChoice("emergency", "Quỹ khẩn cấp", BigDecimal.ZERO, BigDecimal("200000000")),
                    GoalChoice("car", "Mua xe", BigDecimal.ZERO, BigDecimal("500000000")),
                ),
            picked = mapOf("emergency" to "60", "car" to "40"),
        )

    @Test
    fun thePickedGoalsAreListedOnTheReview() {
        composeRule.setContent {
            AmountsVisible {
                AddAssetReview(
                    state.copy(goals = twoGoals),
                    onBack = {},
                    onSave = {},
                )
            }
        }

        composeRule.onNodeWithText("Quỹ khẩn cấp 60%\nMua xe 40%").assertExists()
    }

    @Test
    fun theSavedScreenCountsThePickedGoals() {
        composeRule.setContent {
            AmountsVisible {
                AddAssetDone(
                    state.copy(goals = twoGoals, savedAssetId = "a1"),
                    onOverview = {},
                    onAddAnother = {},
                    onLeave = {},
                )
            }
        }

        composeRule.onNodeWithText("Đã phân bổ 100% vào 2 mục tiêu").assertExists()
    }
}
