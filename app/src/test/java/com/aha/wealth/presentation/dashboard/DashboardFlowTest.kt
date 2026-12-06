package com.aha.wealth.presentation.dashboard

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import com.aha.wealth.MainActivity
import com.aha.wealth.domain.asset.AssetRepository
import com.aha.wealth.domain.asset.Valuation
import com.aha.wealth.domain.asset.ValuationMethod
import com.aha.wealth.domain.asset.ValuationSource
import com.aha.wealth.domain.asset.storedAsset
import com.aha.wealth.domain.asset.testPlatform
import com.aha.wealth.domain.platform.PlatformRepository
import com.aha.wealth.presentation.asset.AssetFormat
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
import java.math.BigDecimal
import java.time.LocalDate
import javax.inject.Inject

@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(application = HiltTestApplication::class, qualifiers = "w411dp-h891dp-xxhdpi")
class DashboardFlowTest {
    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Inject lateinit var platforms: PlatformRepository

    @Inject lateinit var assets: AssetRepository

    private val today = LocalDate.now()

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
    fun theAppOpensOnTheEmptyOverviewAndItsFirstAssetBringsTheTotal() {
        composeRule.onNode(hasText("Tổng quan") and isSelectable() and tabRole).assertIsSelected()
        waitFor(hasText("Thêm tài sản đầu tiên để thấy tổng tài sản của bạn."))
        composeRule.onNode(hasText("Thêm tài sản đầu tiên"), useUnmergedTree = true).performClick()

        waitFor(hasText("Chọn loại tài sản"))
        composeRule.onNodeWithText("Tiền gửi", useUnmergedTree = true).performClick()
        waitFor(hasText("Vietcombank"))
        composeRule.onNode(hasSetTextAction() and hasText("Tên tài sản")).performTextInput("Sổ tiết kiệm 12 tháng")
        composeRule.onNodeWithText("Vietcombank", useUnmergedTree = true).performClick()
        composeRule.onNode(hasSetTextAction() and hasText("Số dư gốc")).performTextInput("200000000")
        composeRule.onNodeWithText("Lưu", useUnmergedTree = true).performScrollTo().performClick()
        waitFor(hasText("Lịch sử định giá"))

        pressBack()

        waitFor(hasText("Tổng tài sản"))
        composeRule.onNode(hasText("Tổng tài sản") and hasText("200.000.000\u00A0₫")).assertExists()
        composeRule.onNode(hasText("Tổng quan") and isSelectable() and tabRole).assertIsSelected()
    }

    @Test
    fun aQuickUpdateFromTheAssetsTabBringsTheChangeLineToTheOverview() {
        runBlocking {
            assets.create(
                storedAsset("sav", "Sổ tiết kiệm", platformId = "vcb")
                    .copy(categoryId = "deposit", valuationMethod = ValuationMethod.TOTAL_VALUE, unit = null),
                Valuation(
                    "sav-v",
                    "sav",
                    today.minusDays(30),
                    null,
                    null,
                    BigDecimal("200000000"),
                    "VND",
                    ValuationSource.MANUAL,
                    1L,
                ),
            )
        }
        waitFor(hasText("Tổng tài sản"))
        composeRule.onNodeWithText("so với trước lần cập nhật nhanh", substring = true).assertDoesNotExist()

        composeRule.onNode(hasText("Tài sản") and isSelectable() and tabRole).performClick()
        waitFor(hasText("Sổ tiết kiệm"))
        composeRule.onNode(hasText("Cập nhật nhanh") and hasClickAction()).performClick()
        waitFor(hasText("Ngày cập nhật: ${AssetFormat.date(today)}"))
        composeRule.onNode(hasSetTextAction() and hasText("Số dư gốc")).performTextReplacement("210000000")
        composeRule.onNodeWithText("Lưu (1)").performClick()
        waitFor(hasText("Đã cập nhật 1 tài sản"))
        composeRule.onNodeWithText("Xong").performClick()

        composeRule.onNode(hasText("Tổng quan") and isSelectable() and tabRole).performClick()
        val line = "▲ +10.000.000\u00A0₫ (+5,0%) so với trước lần cập nhật nhanh ${AssetFormat.date(today)}"
        waitFor(hasText(line))
        composeRule.onNode(hasText("Tổng tài sản") and hasText("210.000.000\u00A0₫")).assertExists()
    }

    @Test
    fun aGroupRowOpensItsAssetsAndBackReturnsToTheGroupTab() {
        runBlocking {
            assets.create(
                storedAsset("sav", "Sổ tiết kiệm 12 tháng", platformId = "vcb")
                    .copy(categoryId = "deposit", valuationMethod = ValuationMethod.TOTAL_VALUE, unit = null),
                Valuation(
                    "sav-v",
                    "sav",
                    today,
                    null,
                    null,
                    BigDecimal("200000000"),
                    "VND",
                    ValuationSource.MANUAL,
                    1L,
                ),
            )
        }
        waitFor(hasText("Phân bổ tài sản"))
        composeRule.onNode(hasClickAction() and hasText("Tiền gửi")).performScrollTo().performClick()

        waitFor(hasText("1 tài sản · 100,0% tổng tài sản"))
        composeRule.onNodeWithText("Sổ tiết kiệm 12 tháng", useUnmergedTree = true).performClick()
        waitFor(hasText("Lịch sử định giá"))

        pressBack()
        waitFor(hasText("1 tài sản · 100,0% tổng tài sản"))
        pressBack()

        waitFor(hasText("Phân bổ tài sản"))
        composeRule.onNode(hasText("Nhóm") and isSelectable()).assertIsSelected()
    }

    @Test
    fun aPlatformRowOpensItsDetailAndBackKeepsThePlatformTab() {
        runBlocking {
            assets.create(
                storedAsset("sav", "Sổ tiết kiệm 12 tháng", platformId = "vcb")
                    .copy(categoryId = "deposit", valuationMethod = ValuationMethod.TOTAL_VALUE, unit = null),
                Valuation(
                    "sav-v",
                    "sav",
                    today,
                    null,
                    null,
                    BigDecimal("200000000"),
                    "VND",
                    ValuationSource.MANUAL,
                    1L,
                ),
            )
        }
        waitFor(hasText("Phân bổ tài sản"))
        composeRule.onNode(hasText("Nền tảng") and isSelectable()).performScrollTo().performClick()
        composeRule.onNode(hasClickAction() and hasText("Vietcombank")).performScrollTo().performClick()

        waitFor(hasText("Ngân hàng"))
        composeRule.onNodeWithText("Phân bổ tài sản").assertDoesNotExist()

        pressBack()
        waitFor(hasText("Phân bổ tài sản"))
        composeRule.onNode(hasText("Nền tảng") and isSelectable()).assertIsSelected()
    }

    private fun addASaving() =
        runBlocking {
            assets.create(
                storedAsset("sav", "Sổ tiết kiệm 12 tháng", platformId = "vcb")
                    .copy(categoryId = "deposit", valuationMethod = ValuationMethod.TOTAL_VALUE, unit = null),
                Valuation(
                    "sav-v",
                    "sav",
                    today,
                    null,
                    null,
                    BigDecimal("200000000"),
                    "VND",
                    ValuationSource.MANUAL,
                    1L,
                ),
            )
        }

    private fun section(label: String) = composeRule.onNode(hasText(label) and isSelectable() and !tabRole)

    @Test
    fun theTotalOpensTheAssetsSectionEvenWhenPlatformsWasLeftOpen() {
        addASaving()
        waitFor(hasText("Tổng tài sản"))
        composeRule.onNode(hasText("Tài sản") and isSelectable() and tabRole).performClick()
        section("Nền tảng").performClick()
        waitFor(hasText("1 tài sản · Tiền gửi"))
        composeRule.onNode(hasText("Tổng quan") and isSelectable() and tabRole).performClick()
        waitFor(hasText("Tổng tài sản"))

        composeRule.onNode(hasClickAction() and hasText("Tổng tài sản")).performClick()

        waitFor(hasText("Sổ tiết kiệm 12 tháng"))
        composeRule.onNode(hasText("Tài sản") and isSelectable() and tabRole).assertIsSelected()
        section("Tài sản").assertIsSelected()
        section("Nền tảng").assertIsNotSelected()
    }

    @Test
    fun theBottomBarKeepsTheSectionLastChosenOnTheAssetsTab() {
        addASaving()
        waitFor(hasText("Tổng tài sản"))
        composeRule.onNode(hasText("Tài sản") and isSelectable() and tabRole).performClick()
        section("Nền tảng").performClick()
        composeRule.onNode(hasText("Tổng quan") and isSelectable() and tabRole).performClick()
        waitFor(hasText("Tổng tài sản"))

        composeRule.onNode(hasText("Tài sản") and isSelectable() and tabRole).performClick()

        waitFor(hasText("1 tài sản · Tiền gửi"))
        section("Nền tảng").assertIsSelected()
    }
}
