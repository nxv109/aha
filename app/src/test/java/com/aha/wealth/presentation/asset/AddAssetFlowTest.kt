package com.aha.wealth.presentation.asset

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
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

    @Test
    fun addingADepositFromTheEmptyListOpensItsDetailAndBackLeadsToTheList() {
        composeRule.onNode(hasText("Tài sản") and isSelectable() and tabRole).performClick()
        waitFor(hasText("Thêm tài sản đầu tiên"))
        composeRule.onNode(hasText("Thêm tài sản đầu tiên"), useUnmergedTree = true).performClick()

        waitFor(hasText("Chọn loại tài sản"))
        composeRule.onNodeWithText("Tiền gửi", useUnmergedTree = true).performClick()

        waitFor(hasText("Vietcombank"))
        composeRule.onNode(hasSetTextAction() and hasText("Tên tài sản")).performTextInput("Sổ tiết kiệm 12 tháng")
        composeRule.onNodeWithText("Vietcombank", useUnmergedTree = true).performClick()
        composeRule.onNode(hasSetTextAction() and hasText("Số dư gốc")).performTextInput("200000000")
        composeRule.onNodeWithText("Lưu", useUnmergedTree = true).performScrollTo().performClick()

        waitFor(hasText("Lịch sử định giá"))
        val today = AssetFormat.date(LocalDate.now())
        composeRule.onNodeWithText("Định giá $today · nhập tay", useUnmergedTree = true).assertExists()
        composeRule.onAllNodes(hasText("200.000.000 ₫"), useUnmergedTree = true).fetchSemanticsNodes().let {
            check(it.size == 2) { "value in the header and in the one valuation row, got ${it.size}" }
        }

        pressBack()

        waitFor(hasText("Tài sản") and tabRole, unmerged = false)
        waitFor(hasText("Tiền gửi · 1"))
        composeRule.onNodeWithText("Chọn loại tài sản").assertDoesNotExist()
    }

    @Test
    fun addingAStockShowsItsPricePerShareOnTheDetail() {
        composeRule.onNode(hasText("Tài sản") and isSelectable() and tabRole).performClick()
        waitFor(hasText("Thêm tài sản đầu tiên"))
        composeRule.onNode(hasText("Thêm tài sản đầu tiên"), useUnmergedTree = true).performClick()
        waitFor(hasText("Chọn loại tài sản"))
        composeRule.onNodeWithText("Cổ phiếu", useUnmergedTree = true).performClick()

        waitFor(hasText("Vietcombank"))
        composeRule.onNode(hasSetTextAction() and hasText("Tên tài sản")).performTextInput("FPT")
        composeRule.onNodeWithText("Vietcombank", useUnmergedTree = true).performClick()
        composeRule.onNode(hasSetTextAction() and hasText("Số lượng")).performTextInput("1000")
        composeRule.onNode(hasSetTextAction() and hasText("Giá hiện tại 1 cổ phiếu")).performTextInput("85000")
        composeRule.onNodeWithText("Lưu", useUnmergedTree = true).performScrollTo().performClick()

        waitFor(hasText("Lịch sử định giá"))
        val today = AssetFormat.date(LocalDate.now())
        composeRule
            .onNodeWithText("Định giá 85.000\u00A0₫ / cổ phiếu · $today · nhập tay", useUnmergedTree = true)
            .assertExists()
        composeRule.onNodeWithText("1.000 cổ phiếu", useUnmergedTree = true).assertExists()
    }

    @Test
    fun aPriceTypedAsAnExpressionOnTheKeypadIsSavedAsItsResult() {
        composeRule.onNode(hasText("Tài sản") and isSelectable() and tabRole).performClick()
        waitFor(hasText("Thêm tài sản đầu tiên"))
        composeRule.onNode(hasText("Thêm tài sản đầu tiên"), useUnmergedTree = true).performClick()
        waitFor(hasText("Chọn loại tài sản"))
        composeRule.onNodeWithText("Cổ phiếu", useUnmergedTree = true).performClick()

        waitFor(hasText("Vietcombank"))
        composeRule.onNode(hasSetTextAction() and hasText("Tên tài sản")).performTextInput("FPT")
        composeRule.onNodeWithText("Vietcombank", useUnmergedTree = true).performClick()
        composeRule.onNode(hasSetTextAction() and hasText("Số lượng")).performTextInput("1000")
        composeRule.onNode(hasSetTextAction() and hasText("Giá hiện tại 1 cổ phiếu")).performClick()
        composeRule.pressAmountKeys("1", "7", "0", "000", "chia", "2")
        composeRule.onNodeWithText("Lưu", useUnmergedTree = true).performScrollTo().performClick()

        waitFor(hasText("Lịch sử định giá"))
        val today = AssetFormat.date(LocalDate.now())
        composeRule
            .onNodeWithText("Định giá 85.000\u00A0₫ / cổ phiếu · $today · nhập tay", useUnmergedTree = true)
            .assertExists()
    }
}
