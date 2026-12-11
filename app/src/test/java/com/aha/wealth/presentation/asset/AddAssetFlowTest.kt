package com.aha.wealth.presentation.asset

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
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
import com.aha.wealth.testing.pressAmountKeys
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
import java.time.LocalDate
import javax.inject.Inject

@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(application = HiltTestApplication::class, qualifiers = "w411dp-h891dp-xxhdpi")
class AddAssetFlowTest {
    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Inject lateinit var platforms: PlatformRepository

    private val tabRole = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)

    @Before
    fun addAPlatform() {
        hiltRule.inject()
        runBlocking { platforms.insert(testPlatform("vcb", "Vietcombank")) }
    }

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

    private fun openTheFormOf(group: String) {
        composeRule.onNode(hasText("Tài sản") and isSelectable() and tabRole).performClick()
        waitFor(hasText("Thêm tài sản đầu tiên"))
        composeRule.onNode(hasText("Thêm tài sản đầu tiên"), useUnmergedTree = true).performClick()
        waitFor(hasText("Chọn loại tài sản"))
        composeRule.onNodeWithText(group, useUnmergedTree = true).performClick()
        waitFor(hasText("Vietcombank"))
    }

    private fun typeFpt() {
        composeRule.onNode(hasSetTextAction() and hasText("Tên tài sản")).performTextInput("FPT")
        composeRule.onNodeWithText("Vietcombank", useUnmergedTree = true).performClick()
        composeRule.onNode(hasSetTextAction() and hasText("Số lượng")).performTextInput("1000")
    }

    @Test
    fun aDepositIsReviewedSavedAndThenOpenFromTheList() {
        openTheFormOf("Tiền gửi")
        composeRule.onNode(hasSetTextAction() and hasText("Tên tài sản")).performTextInput("Sổ tiết kiệm 12 tháng")
        composeRule.onNodeWithText("Vietcombank", useUnmergedTree = true).performClick()
        composeRule.onNode(hasSetTextAction() and hasText("Số dư gốc")).performTextInput("200000000")
        composeRule.onNodeWithText("Tiếp tục").performClick()

        waitFor(hasText("Xem lại và lưu"))
        composeRule.onNodeWithText("Bước 4/4").assertExists()
        composeRule.onNodeWithText("0\u00A0₫ → 200.000.000\u00A0₫").assertExists()
        composeRule.onNodeWithText("▲ +200.000.000\u00A0₫").assertExists()
        composeRule.onNodeWithText("Lưu tài sản").performClick()

        waitFor(hasText("Đã thêm tài sản"))
        composeRule.onNodeWithText("Sổ tiết kiệm 12 tháng · 200.000.000\u00A0₫").assertExists()
        composeRule.onNodeWithText("Chưa phân bổ vào mục tiêu nào").assertExists()

        pressBack()

        waitFor(hasText("Tiền gửi · 1"))
        composeRule.onNodeWithText("Chọn loại tài sản").assertDoesNotExist()
        composeRule.onNodeWithText("Sổ tiết kiệm 12 tháng", useUnmergedTree = true).performClick()
        waitFor(hasText("Lịch sử định giá"))
        val today = AssetFormat.date(LocalDate.now())
        composeRule.onNodeWithText("Định giá $today · nhập tay", useUnmergedTree = true).assertExists()
    }

    @Test
    fun aStockIsReviewedWithItsQuantityAndPriceAndGoesBackToTheOverview() {
        openTheFormOf("Cổ phiếu")
        typeFpt()
        composeRule.onNode(hasSetTextAction() and hasText("Giá hiện tại 1 cổ phiếu")).performTextInput("85000")
        composeRule.onNodeWithText("Tiếp tục").performClick()

        waitFor(hasText("Xem lại và lưu"))
        composeRule.onNodeWithText("1.000 cổ phiếu").assertExists()
        composeRule.onNodeWithText("85.000\u00A0₫").assertExists()
        composeRule.onNodeWithText("Lưu tài sản").performClick()

        waitFor(hasText("Đã thêm tài sản"))
        composeRule.onNodeWithText("FPT · 85.000.000\u00A0₫").assertExists()
        composeRule.onNodeWithText("Về Tổng quan").performClick()

        waitFor(hasText("Tổng quan") and tabRole, unmerged = false)
        composeRule.onNodeWithText("Đã thêm tài sản").assertDoesNotExist()
    }

    @Test
    fun backFromTheReviewKeepsWhatWasTypedAndAnotherAssetStartsOver() {
        openTheFormOf("Cổ phiếu")
        typeFpt()
        composeRule.onNode(hasSetTextAction() and hasText("Giá hiện tại 1 cổ phiếu")).performClick()
        composeRule.pressAmountKeys("1", "7", "0", "000", "chia", "2")
        composeRule.onNodeWithText("Tiếp tục").performClick()
        waitFor(hasText("Xem lại và lưu"))
        composeRule.onNodeWithText("85.000\u00A0₫").assertExists()

        pressBack()

        waitFor(hasText("Thông tin tài sản"))
        composeRule.onNode(hasSetTextAction() and hasText("Tên tài sản")).assert(hasText("FPT"))
        composeRule.onNodeWithText("Tiếp tục").performClick()
        waitFor(hasText("Xem lại và lưu"))
        composeRule.onNodeWithText("Lưu tài sản").performClick()
        waitFor(hasText("Đã thêm tài sản"))
        composeRule.onNodeWithText("Thêm tài sản khác").performClick()

        waitFor(hasText("Chọn loại tài sản"))
        composeRule.onNodeWithText("Bước 1/4").assertExists()
    }
}
