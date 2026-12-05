package com.aha.wealth.presentation

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.aha.wealth.core.designsystem.AhaTheme
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AhaNavigationTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun tab(label: String) = composeRule.onNode(hasText(label) and isSelectable() and hasTabRole())

    private fun hasTabRole() = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)

    @Before
    fun showApp() {
        composeRule.setContent { AhaTheme { AhaApp() } }
    }

    @Test
    fun showsFourTabsWithOverviewSelectedFirst() {
        tab("Tổng quan").assertIsDisplayed().assertIsSelected()
        tab("Tài sản").assertIsDisplayed().assertIsNotSelected()
        tab("Mục tiêu").assertIsDisplayed().assertIsNotSelected()
        tab("Lịch sử").assertIsDisplayed().assertIsNotSelected()
        composeRule.onNodeWithText("Sắp có").assertIsDisplayed()
    }

    @Test
    fun assetsTab_showsTheSwitchWithAssetsComingSoon() {
        tab("Tài sản").performClick()

        tab("Tài sản").assertIsSelected()
        composeRule.onNodeWithText("Nền tảng").assertIsDisplayed()
        composeRule.onNodeWithText("Sắp có").assertIsDisplayed()
    }

    @Test
    fun goalsAndHistoryTabs_showComingSoon() {
        tab("Tài sản").performClick()
        tab("Mục tiêu").performClick()

        tab("Mục tiêu").assertIsSelected()
        composeRule.onNodeWithText("Sắp có").assertIsDisplayed()
        composeRule.onNodeWithText("Nền tảng").assertDoesNotExist()

        tab("Lịch sử").performClick()

        tab("Lịch sử").assertIsSelected()
        tab("Mục tiêu").assertIsNotSelected()
        composeRule.onNodeWithText("Sắp có").assertIsDisplayed()
    }
}
