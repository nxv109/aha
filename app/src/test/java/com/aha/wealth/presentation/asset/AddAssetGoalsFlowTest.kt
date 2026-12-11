package com.aha.wealth.presentation.asset

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.aha.wealth.MainActivity
import com.aha.wealth.domain.asset.testPlatform
import com.aha.wealth.domain.goal.GoalRepository
import com.aha.wealth.domain.goal.GoalStatus
import com.aha.wealth.domain.goal.storedGoal
import com.aha.wealth.domain.platform.PlatformRepository
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import javax.inject.Inject

/** F-011 rev 4, G-S7 "Phân bổ vào mục tiêu" inside the add flow, on the real database. */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(application = HiltTestApplication::class, qualifiers = "w411dp-h891dp-xxhdpi")
class AddAssetGoalsFlowTest {
    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Inject lateinit var platforms: PlatformRepository

    @Inject lateinit var goals: GoalRepository

    private val tabRole = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)

    @Before
    fun addAPlatformAndTwoGoals() {
        hiltRule.inject()
        runBlocking {
            platforms.insert(testPlatform("vcb", "Vietcombank"))
            goals.create(storedGoal())
            goals.create(storedGoal(id = "car", name = "Mua xe", status = GoalStatus.PAUSED))
        }
    }

    private fun waitFor(text: String) =
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(hasText(text), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }

    private fun typeADepositOf200Million() {
        composeRule.onNode(hasText("Tài sản") and isSelectable() and tabRole).performClick()
        waitFor("Thêm tài sản đầu tiên")
        composeRule.onNode(hasText("Thêm tài sản đầu tiên"), useUnmergedTree = true).performClick()
        waitFor("Chọn loại tài sản")
        composeRule.onNodeWithText("Tiền gửi", useUnmergedTree = true).performClick()
        waitFor("Vietcombank")
        composeRule.onNode(hasSetTextAction() and hasText("Tên tài sản")).performTextInput("Sổ tiết kiệm 12 tháng")
        composeRule.onNodeWithText("Vietcombank", useUnmergedTree = true).performClick()
        composeRule.onNode(hasSetTextAction() and hasText("Số dư gốc")).performTextInput("200000000")
        composeRule.onNodeWithText("Tiếp tục").performClick()
        waitFor("Phân bổ vào mục tiêu")
    }

    @Test
    fun onlyActiveGoalsAreOfferedAndTheShareIsSavedWithTheAsset() {
        typeADepositOf200Million()
        composeRule.onNodeWithText("Bước 3/4").assertExists()
        composeRule.onNodeWithText("Mua xe").assertDoesNotExist()

        composeRule.onNodeWithText("Quỹ khẩn cấp").performClick()
        composeRule.onNode(hasSetTextAction() and hasText("Phần trăm phân bổ")).performTextInput("60")
        composeRule.onNodeWithText("≈ 120.000.000 ₫").assertExists()
        composeRule.onNode(hasText("Chưa phân bổ") and hasText("40%")).assertExists()
        composeRule.onNodeWithText("Tiếp tục").performClick()

        waitFor("Xem lại và lưu")
        composeRule.onNodeWithText("Quỹ khẩn cấp 60%").assertExists()
        composeRule.onNodeWithText("Lưu tài sản").performClick()
        waitFor("Đã thêm tài sản")
        composeRule.onNodeWithText("Đã phân bổ 60% vào 1 mục tiêu").assertExists()
        composeRule.onNodeWithText("Về Tổng quan").performClick()

        composeRule.onNode(hasText("Mục tiêu") and isSelectable() and tabRole).performClick()
        waitFor("Quỹ khẩn cấp")
        composeRule.onNodeWithText("Quỹ khẩn cấp").performClick()
        waitFor("Tài sản đã phân bổ")
        composeRule.onNodeWithText("Sổ tiết kiệm 12 tháng", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText("60% giá trị tài sản", useUnmergedTree = true).assertExists()
    }

    @Test
    fun moreThanTheWholeAssetAndAnEmptyPercentAreReported() {
        runBlocking { goals.create(storedGoal(id = "house", name = "Mua nhà")) }
        typeADepositOf200Million()

        composeRule.onNodeWithText("Quỹ khẩn cấp").performClick()
        composeRule.onNodeWithText("Tiếp tục").performClick()
        composeRule.onNodeWithText("Nhập số nguyên từ 1 đến 100.").assertExists()

        composeRule.onNodeWithText("Mua nhà").performClick()
        val fields = composeRule.onAllNodes(hasSetTextAction() and hasText("Phần trăm phân bổ"))
        fields[0].performTextInput("60")
        fields[1].performTextInput("50")
        composeRule.onNodeWithText("Tổng phân bổ vượt 100%. Giảm ở một mục tiêu.").assertExists()
        composeRule.onNodeWithText("Tiếp tục").assertIsNotEnabled()
    }

    @Test
    fun skippingAfterPickingSavesNoShare() {
        typeADepositOf200Million()
        composeRule.onNodeWithText("Quỹ khẩn cấp").performClick()
        composeRule.onNode(hasSetTextAction() and hasText("Phần trăm phân bổ")).performTextInput("60")
        composeRule.onNodeWithText("Bỏ qua").performClick()

        waitFor("Xem lại và lưu")
        composeRule.onNodeWithText("Chưa phân bổ").assertExists()
        composeRule.onNodeWithText("Quỹ khẩn cấp 60%").assertDoesNotExist()
        composeRule.onNodeWithText("Lưu tài sản").performClick()
        waitFor("Chưa phân bổ vào mục tiêu nào")
        assertEquals(emptyList<Any>(), runBlocking { goals.allocations() })
    }
}
