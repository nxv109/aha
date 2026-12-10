package com.aha.wealth.presentation.asset.list

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isNotSelected
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.aha.wealth.MainActivity
import com.aha.wealth.domain.asset.AssetRepository
import com.aha.wealth.domain.asset.Valuation
import com.aha.wealth.domain.asset.ValuationMethod
import com.aha.wealth.domain.asset.ValuationSource
import com.aha.wealth.domain.asset.storedAsset
import com.aha.wealth.domain.asset.testPlatform
import com.aha.wealth.domain.asset.testToday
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
import java.math.BigDecimal
import javax.inject.Inject

/** F-015 on the real S4: the filter sheet wired to the list, and the search kept across S7, S0 and a new activity. */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(application = HiltTestApplication::class, qualifiers = "w411dp-h891dp-xxhdpi")
class AssetSearchFlowTest {
    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Inject lateinit var assets: AssetRepository

    @Inject lateinit var platforms: PlatformRepository

    private val tabRole = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)

    private fun add(
        id: String,
        name: String,
        platformId: String,
        categoryId: String,
        value: String,
    ) = runBlocking {
        assets.create(
            storedAsset(id, name, platformId = platformId)
                .copy(categoryId = categoryId, valuationMethod = ValuationMethod.TOTAL_VALUE, unit = null),
            Valuation("v-$id", id, testToday, null, null, BigDecimal(value), "VND", ValuationSource.MANUAL, 1L),
        )
    }

    @Before
    fun openTheAssetList() {
        hiltRule.inject()
        runBlocking {
            platforms.insert(testPlatform("vcb", "Vietcombank"))
            platforms.insert(testPlatform("tcbs", "TCBS"))
        }
        add("s12", "Sổ tiết kiệm 12 tháng", "vcb", "deposit", "200000000")
        add("sol", "Sổ tiết kiệm online", "vcb", "deposit", "100000000")
        add("fpt", "FPT", "tcbs", "stock", "50000000")
        add("e1", "E1VFVN30", "tcbs", "etf", "40000000")
        composeRule.onNode(hasText("Tài sản") and isSelectable() and tabRole).performClick()
        waitFor(hasText("390.000.000\u00A0₫"))
    }

    private fun waitFor(matcher: SemanticsMatcher) =
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(matcher, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }

    private fun waitGone(matcher: SemanticsMatcher) =
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(matcher, useUnmergedTree = true).fetchSemanticsNodes().isEmpty()
        }

    private fun openFilters() {
        composeRule.onNodeWithContentDescription("Lọc và sắp xếp", substring = true).performClick()
        waitFor(hasText("Lọc và sắp xếp"))
    }

    /** The sheet's text leaves before its window does; a tap in between is lost, so wait for the window too. */
    private fun waitForSheetClosed() {
        waitGone(hasText("Lọc và sắp xếp"))
        composeRule.waitUntil(
            timeoutMillis = 5_000,
        ) { composeRule.onAllNodes(isRoot()).fetchSemanticsNodes().size == 1 }
    }

    private fun chip(label: String) = composeRule.onNode(hasText(label) and isSelectable())

    /**
     * The sheet's state goes through the ViewModel, so its button label and chips settle a frame after a tap.
     * Wait in the merged tree, the one performClick and the chip asserts search.
     */
    private fun waitForMerged(matcher: SemanticsMatcher) =
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty()
        }

    private fun show(label: String) {
        waitForMerged(hasText(label))
        composeRule.onNodeWithText(label).performClick()
    }

    @Test
    fun aPlatformChipFiltersTheListBehindAndShowClosesTheSheet() {
        openFilters()
        chip("TCBS").performClick()

        waitFor(hasText("Xem 2 tài sản"))
        composeRule.onNodeWithText("Sổ tiết kiệm", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("FPT").assertExists()
        composeRule.onNodeWithText("E1VFVN30").assertExists()

        show("Xem 2 tài sản")
        waitForSheetClosed()
        composeRule.onNodeWithText("Lọc · 1").assertExists()
        composeRule.onNodeWithText("90.000.000", substring = true, useUnmergedTree = true).assertExists()
    }

    @Test
    fun resetClearsTheSheetButKeepsTheGroupChipAndCloseShutsTheSheet() {
        chip("Cổ phiếu").performClick()
        waitGone(hasText("Sổ tiết kiệm", substring = true))
        openFilters()
        chip("TCBS").performClick()
        waitFor(hasText("Xem 1 tài sản"))

        composeRule.onNodeWithText("Đặt lại").performClick()
        waitForMerged(hasText("TCBS") and isSelectable() and isNotSelected())
        chip("TCBS").assertIsNotSelected()

        composeRule.onNodeWithContentDescription("Đóng bộ lọc").performClick()
        waitForSheetClosed()
        composeRule.onNodeWithText("Lọc").assertExists()
        chip("Cổ phiếu").assertIsSelected()
        composeRule.onNodeWithText("FPT").assertExists()
        composeRule.onNodeWithText("Sổ tiết kiệm", substring = true).assertDoesNotExist()
    }

    @Test
    fun aSearchWithoutMarksStaysAfterOpeningAnAssetAndComingBack() {
        searchField().performTextInput("tiet kiem")
        waitGone(hasText("FPT"))
        composeRule.onNodeWithText("2 tài sản").assertExists()

        composeRule.onNodeWithText("Sổ tiết kiệm online").performClick()
        waitFor(hasText("Lịch sử định giá"))
        pressBack()

        waitFor(hasText("Sổ tiết kiệm 12 tháng"))
        searchField().assert(hasText("tiet kiem"))
        composeRule.onNodeWithText("Sổ tiết kiệm online").assertExists()
        composeRule.onNodeWithText("FPT").assertDoesNotExist()
    }

    @Test
    fun theTotalOnTheOverviewBringsBackTheListWithItsFilters() {
        openFilters()
        chip("TCBS").performClick()
        show("Xem 2 tài sản")
        waitForSheetClosed()

        composeRule.onNode(hasText("Tổng quan") and isSelectable() and tabRole).performClick()
        waitFor(hasText("Tổng tài sản"))
        composeRule.onNode(hasClickAction() and hasText("Tổng tài sản")).performClick()

        waitFor(hasText("Lọc · 1"))
        composeRule.onNodeWithText("FPT").assertExists()
        composeRule.onNodeWithText("Sổ tiết kiệm", substring = true).assertDoesNotExist()
    }

    @Test
    fun aRecreatedActivityKeepsTheSearchAndTheFilters() {
        searchField().performTextInput("fpt")
        waitGone(hasText("E1VFVN30"))
        openFilters()
        chip("Cập nhật lâu nhất").performClick()
        show("Xem 1 tài sản")
        waitForSheetClosed()

        composeRule.activityRule.scenario.recreate()

        waitFor(hasText("Lọc · 1"))
        searchField().assert(hasText("fpt"))
        composeRule.onNodeWithText("FPT").assertExists()
        composeRule.onNodeWithText("E1VFVN30").assertDoesNotExist()
    }

    private fun searchField() = composeRule.onNode(hasSetTextAction())

    private fun pressBack() {
        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()
    }
}
