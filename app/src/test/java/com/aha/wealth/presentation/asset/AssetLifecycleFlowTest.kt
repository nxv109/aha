package com.aha.wealth.presentation.asset

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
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

@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(application = HiltTestApplication::class, qualifiers = "w411dp-h891dp-xxhdpi")
class AssetLifecycleFlowTest {
    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Inject lateinit var assets: AssetRepository

    @Inject lateinit var platforms: PlatformRepository

    private val tabRole = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)

    private fun valuation(
        assetId: String,
        value: String,
    ) = Valuation("v-$assetId", assetId, testToday, null, null, BigDecimal(value), "VND", ValuationSource.MANUAL, 1L)

    @Before
    fun openTheAssetList() {
        hiltRule.inject()
        runBlocking {
            platforms.insert(testPlatform("vcb", "Vietcombank"))
            assets.create(
                storedAsset("sav", "Sổ tiết kiệm", platformId = "vcb")
                    .copy(categoryId = "deposit", valuationMethod = ValuationMethod.TOTAL_VALUE, unit = null),
                valuation("sav", "200000000"),
            )
            assets.create(
                storedAsset("gold", "Vàng nhẫn", platformId = "vcb")
                    .copy(categoryId = "other", valuationMethod = ValuationMethod.TOTAL_VALUE, unit = null),
                valuation("gold", "85000000"),
            )
        }
        composeRule.onNode(hasText("Tài sản") and isSelectable() and tabRole).performClick()
        waitFor(hasText("285.000.000\u00A0₫"))
    }

    private fun waitFor(matcher: SemanticsMatcher) =
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(matcher, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }

    private fun waitGone(matcher: SemanticsMatcher) =
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(matcher, useUnmergedTree = true).fetchSemanticsNodes().isEmpty()
        }

    private fun openMenuItem(label: String) {
        composeRule.onNodeWithContentDescription("Thêm lựa chọn").performClick()
        composeRule.onNodeWithText(label).performClick()
    }

    private fun pressBack() {
        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()
    }

    @Test
    fun stoppingMovesTheAssetOutOfTheTotalAndReopeningBringsItBack() {
        composeRule.onNodeWithText("Sổ tiết kiệm").performClick()
        waitFor(hasText("Lịch sử định giá"))

        openMenuItem("Ngừng theo dõi")
        composeRule.onNode(hasText("Ngừng theo dõi") and hasClickAction()).performClick()
        waitFor(hasText("Đã ngừng theo dõi.", substring = true))

        pressBack()
        waitFor(hasText("85.000.000\u00A0₫"))
        composeRule.onNodeWithText("285.000.000\u00A0₫", useUnmergedTree = true).assertDoesNotExist()

        composeRule.onNodeWithText("Sổ tiết kiệm").assertDoesNotExist()
        showStoppedAssets(1)
        composeRule.onNodeWithText("Sổ tiết kiệm").performClick()
        waitFor(hasText("Lịch sử định giá"))
        composeRule.onNodeWithText("Mở lại").performClick()
        waitGone(hasText("Đã ngừng theo dõi.", substring = true))

        pressBack()
        waitFor(hasText("Không có tài sản phù hợp"))
        composeRule.onNodeWithText("Xoá tìm kiếm và bộ lọc").performClick()
        waitFor(hasText("285.000.000\u00A0₫"))
        composeRule.onNodeWithText("Sổ tiết kiệm").assertExists()
    }

    /** F-015: stopped assets are reached through "Lọc" and the "Đã ngừng theo dõi" status. */
    private fun showStoppedAssets(count: Int) {
        composeRule.onNodeWithContentDescription("Lọc và sắp xếp", substring = true).performClick()
        composeRule.onNode(hasText("Đã ngừng theo dõi") and hasClickAction()).performClick()
        composeRule.onNodeWithText("Xem $count tài sản").performClick()
        waitFor(hasText("$count tài sản đã ngừng theo dõi"))
    }

    @Test
    fun deletingAnAssetWithItsFirstValuationAloneReturnsToTheListWithoutIt() {
        composeRule.onNodeWithText("Vàng nhẫn").performClick()
        waitFor(hasText("Lịch sử định giá"))

        openMenuItem("Xoá")
        composeRule.onNodeWithText("Xoá vĩnh viễn «Vàng nhẫn»?").assertExists()
        composeRule.onNode(hasText("Xoá") and hasClickAction()).performClick()

        waitFor(hasText("200.000.000\u00A0₫"))
        composeRule.onNodeWithText("Lịch sử định giá").assertDoesNotExist()
        composeRule.onNodeWithText("Vàng nhẫn").assertDoesNotExist()
    }
}
