package com.aha.wealth.presentation.platform

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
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
class AddPlatformFlowTest {
    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    private val tabRole = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)

    private fun waitFor(matcher: SemanticsMatcher) =
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty()
        }

    private fun pressBack() {
        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()
    }

    @Test
    fun addingAPlatformFromTheEmptyListOpensItsDetailAndListsIt() {
        composeRule.onNode(hasText("Tài sản") and isSelectable() and tabRole).performClick()
        waitFor(hasText("Chưa có tài sản nào"))
        composeRule.onNodeWithText("Nền tảng").performClick()
        waitFor(hasText("Thêm nền tảng"))
        composeRule.onNodeWithText("Chưa có tài sản nào").assertDoesNotExist()
        composeRule.onNodeWithText("Thêm nền tảng").performClick()

        composeRule.onNode(hasText("Tổng quan") and tabRole).assertDoesNotExist()
        composeRule.onNode(hasSetTextAction() and hasText("Tên")).performTextInput("Vietcombank")
        composeRule.onNodeWithText("Lưu").performClick()

        waitFor(hasText("Vietcombank") and !hasSetTextAction())
        composeRule.onNode(hasSetTextAction() and hasText("Tên")).assertDoesNotExist()

        pressBack()

        waitFor(hasText("Vietcombank") and hasText("0 tài sản"))
        composeRule.onNode(hasText("Tài sản") and tabRole).assertExists()
    }
}
