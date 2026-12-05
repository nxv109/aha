package com.aha.wealth.presentation.asset

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.aha.wealth.MainActivity
import com.aha.wealth.domain.asset.testPlatform
import com.aha.wealth.domain.platform.PlatformRepository
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import javax.inject.Inject

@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(application = HiltTestApplication::class, qualifiers = "w411dp-h891dp-xxhdpi")
class PickPlatformFlowTest {
    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Inject lateinit var platforms: PlatformRepository

    private val tabRole = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)

    @Before
    fun openTheDepositForm() {
        hiltRule.inject()
        runBlocking { platforms.insert(testPlatform("vcb", "Vietcombank")) }
        composeRule.onNode(hasText("Tài sản") and isSelectable() and tabRole).performClick()
        waitFor(hasText("Thêm tài sản đầu tiên"))
        composeRule.onNode(hasText("Thêm tài sản đầu tiên"), useUnmergedTree = true).performClick()
        waitFor(hasText("Chọn loại tài sản"))
        composeRule.onNodeWithText("Tiền gửi", useUnmergedTree = true).performClick()
        waitFor(hasText("Vietcombank"))
        field("Tên tài sản").performTextInput("Sổ tiết kiệm 12 tháng")
        field("Số dư gốc").performTextInput("200000000")
    }

    private fun field(label: String) = composeRule.onNode(hasSetTextAction() and hasText(label))

    private fun chip(name: String) = composeRule.onNode(hasText(name) and isSelectable())

    private fun waitFor(matcher: SemanticsMatcher) =
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(matcher, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }

    private fun pressBack() {
        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()
    }

    @Test
    fun aPlatformMadeFromTheAssetFormIsPickedAndTheTypedFieldsStay() {
        composeRule.onNodeWithText("Nền tảng mới", useUnmergedTree = true).performClick()
        waitFor(hasText("Thêm nền tảng"))
        field("Tên").performTextInput("TCBS")
        composeRule.onNodeWithText("Lưu").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(hasText("TCBS") and isSelectable()).fetchSemanticsNodes().isNotEmpty()
        }
        chip("TCBS").assertIsSelected()
        chip("Vietcombank").assertIsNotSelected()
        field("Tên tài sản").assert(hasText("Sổ tiết kiệm 12 tháng"))
        field("Số dư gốc").assert(hasText("200.000.000"))
    }

    @Test
    fun leavingThePlatformFormKeepsTheChoiceAsItWas() {
        chip("Vietcombank").performClick()
        composeRule.onNodeWithText("Nền tảng mới", useUnmergedTree = true).performClick()
        waitFor(hasText("Thêm nền tảng"))

        pressBack()

        waitFor(hasText("Loại: Tiền gửi"))
        chip("Vietcombank").assertIsSelected()
        field("Tên tài sản").assert(hasText("Sổ tiết kiệm 12 tháng"))
    }
}
