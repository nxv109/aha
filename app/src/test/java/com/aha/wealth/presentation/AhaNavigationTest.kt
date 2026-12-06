package com.aha.wealth.presentation

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.aha.wealth.MainActivity
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(application = HiltTestApplication::class, qualifiers = "w411dp-h891dp-xxhdpi")
class AhaNavigationTest {
    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun tab(label: String) = composeRule.onNode(hasText(label) and isSelectable() and hasTabRole())

    private fun hasTabRole() = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)

    private fun waitFor(text: String) =
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty()
        }

    @Test
    fun showsFourTabsWithOverviewSelectedFirst() {
        tab("Tổng quan").assertIsDisplayed().assertIsSelected()
        tab("Tài sản").assertIsDisplayed().assertIsNotSelected()
        tab("Mục tiêu").assertIsDisplayed().assertIsNotSelected()
        tab("Lịch sử").assertIsDisplayed().assertIsNotSelected()
        waitFor("Thêm tài sản đầu tiên để thấy tổng tài sản của bạn.")
        composeRule.onNodeWithText("Sắp có").assertDoesNotExist()
    }

    @Test
    fun assetsTab_opensOnTheEmptyAssetListWithTheAddButton() {
        tab("Tài sản").performClick()

        tab("Tài sản").assertIsSelected()
        composeRule.onNodeWithText("Nền tảng").assertIsDisplayed()
        waitFor("Chưa có tài sản nào")
        composeRule.onNodeWithContentDescription("Thêm tài sản").assertIsDisplayed()
    }

    @Test
    fun theAddAssetButtonBelongsToTheAssetsSectionOnly() {
        tab("Tài sản").performClick()
        composeRule.onNodeWithText("Nền tảng").performClick()

        composeRule.onNodeWithContentDescription("Thêm tài sản").assertDoesNotExist()
    }

    @Test
    fun goalsTabShowsTheGoalsAndHistoryTabShowsComingSoon() {
        tab("Tài sản").performClick()
        tab("Mục tiêu").performClick()

        tab("Mục tiêu").assertIsSelected()
        waitFor("Chưa có mục tiêu nào")
        composeRule.onNodeWithText("Sắp có").assertDoesNotExist()
        composeRule.onNodeWithText("Nền tảng").assertDoesNotExist()

        tab("Lịch sử").performClick()

        tab("Lịch sử").assertIsSelected()
        tab("Mục tiêu").assertIsNotSelected()
        composeRule.onNodeWithText("Sắp có").assertIsDisplayed()
    }

    @Test
    fun quickUpdateOpensFromBothSectionsOfTheAssetsTabAndClosesBack() {
        tab("Tài sản").performClick()

        composeRule.onNode(hasText("Cập nhật nhanh") and hasClickAction()).performClick()
        waitFor("Chưa có tài sản nào đang theo dõi")
        composeRule.onNodeWithContentDescription("Đóng").performClick()
        waitFor("Chưa có tài sản nào")

        composeRule.onNodeWithText("Nền tảng").performClick()
        composeRule.onNode(hasText("Cập nhật nhanh") and hasClickAction()).performClick()
        waitFor("Chưa có tài sản nào đang theo dõi")
        composeRule.onNodeWithContentDescription("Đóng").performClick()
        waitFor("Nền tảng")
        tab("Tài sản").assertIsSelected()
    }
}
