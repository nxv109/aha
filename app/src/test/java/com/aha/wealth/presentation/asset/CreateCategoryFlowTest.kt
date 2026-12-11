package com.aha.wealth.presentation.asset

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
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

/** F-004 G1: a group made from the group picker opens the asset form in its place. */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(application = HiltTestApplication::class, qualifiers = "w411dp-h891dp-xxhdpi")
class CreateCategoryFlowTest {
    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Inject lateinit var platforms: PlatformRepository

    private val tabRole = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)

    @Before
    fun openTheGroupForm() {
        hiltRule.inject()
        runBlocking { platforms.insert(testPlatform("vcb", "Vietcombank")) }
        composeRule.onNode(hasText("Tài sản") and isSelectable() and tabRole).performClick()
        waitFor(hasText("Thêm tài sản đầu tiên"))
        composeRule.onNode(hasText("Thêm tài sản đầu tiên"), useUnmergedTree = true).performClick()
        waitFor(hasText("Chọn loại tài sản"))
        composeRule.onNodeWithText("Nhóm mới", useUnmergedTree = true).performScrollTo().performClick()
        waitFor(hasSetTextAction() and hasText("Tên nhóm"), unmerged = false)
        field("Tên nhóm").performTextInput("Tiền điện tử")
        composeRule.onNodeWithText("Số lượng × giá").performClick()
        composeRule.onNodeWithText("Lưu").performClick()
        waitFor(hasText("Loại: Tiền điện tử"))
    }

    private fun field(label: String) = composeRule.onNode(hasSetTextAction() and hasText(label))

    private fun waitFor(
        matcher: SemanticsMatcher,
        unmerged: Boolean = true,
    ) = composeRule.waitUntil(timeoutMillis = 5_000) {
        composeRule.onAllNodes(matcher, useUnmergedTree = unmerged).fetchSemanticsNodes().isNotEmpty()
    }

    private fun pressBack() {
        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()
    }

    @Test
    fun theNewGroupOpensTheAssetFormWithItsMethodAndBackLeadsToThePicker() {
        composeRule.onNodeWithText("Số lượng × giá").assertIsSelected()
        field("Giá hiện tại 1 đơn vị").assertExists()

        pressBack()

        waitFor(hasText("Chọn loại tài sản"))
        composeRule.onNodeWithText("Tên nhóm").assertDoesNotExist()
        composeRule.onNodeWithText("Tiền điện tử", useUnmergedTree = true).performScrollTo()
        val other = composeRule.onNodeWithText("Tài sản khác", useUnmergedTree = true).fetchSemanticsNode()
        val crypto = composeRule.onNodeWithText("Tiền điện tử", useUnmergedTree = true).fetchSemanticsNode()
        // Nine default cards fill four rows and a half: the new group sits beside "Tài sản khác".
        check(crypto.positionInRoot.y == other.positionInRoot.y && crypto.positionInRoot.x > other.positionInRoot.x) {
            "the new group comes after Tài sản khác"
        }
    }

    @Test
    fun anAssetSavedInTheNewGroupIsListedUnderIt() {
        field("Tên tài sản").performTextInput("Bitcoin")
        composeRule.onNodeWithText("Vietcombank", useUnmergedTree = true).performClick()
        field("Số lượng").performTextInput("2")
        field("Giá hiện tại 1 đơn vị").performTextInput("1000000")
        composeRule.onNodeWithText("Tiếp tục").performClick()
        waitFor(hasText("Xem lại và lưu"))
        composeRule.onNodeWithText("Lưu tài sản").performClick()

        waitFor(hasText("Đã thêm tài sản"))
        pressBack()

        waitFor(hasText("Tài sản") and tabRole, unmerged = false)
        waitFor(hasText("Tiền điện tử · 1"))
    }
}
