package com.aha.wealth.presentation.platform

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.aha.wealth.MainActivity
import com.aha.wealth.domain.asset.AssetRepository
import com.aha.wealth.domain.asset.AssetStatus
import com.aha.wealth.domain.asset.Valuation
import com.aha.wealth.domain.asset.ValuationMethod
import com.aha.wealth.domain.asset.ValuationSource
import com.aha.wealth.domain.asset.storedAsset
import com.aha.wealth.domain.asset.testPlatform
import com.aha.wealth.domain.asset.testToday
import com.aha.wealth.domain.platform.PlatformRepository
import com.aha.wealth.domain.platform.PlatformStatus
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
import java.math.BigDecimal
import javax.inject.Inject

/** A10: the platform screens read the real assets. */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(application = HiltTestApplication::class, qualifiers = "w411dp-h891dp-xxhdpi")
class PlatformAssetsFlowTest {
    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Inject lateinit var assets: AssetRepository

    @Inject lateinit var platforms: PlatformRepository

    private val tabRole = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)

    private fun deposit(
        id: String,
        name: String,
        status: AssetStatus = AssetStatus.TRACKED,
    ) = storedAsset(id, name, platformId = "vcb", status = status)
        .copy(categoryId = "deposit", valuationMethod = ValuationMethod.TOTAL_VALUE, unit = null)

    private fun valuation(
        assetId: String,
        value: String,
    ) = Valuation("v-$assetId", assetId, testToday, null, null, BigDecimal(value), "VND", ValuationSource.MANUAL, 1L)

    @Before
    fun openThePlatforms() {
        hiltRule.inject()
        runBlocking {
            platforms.insert(testPlatform("vcb", "Vietcombank"))
            assets.create(deposit("sav", "Sổ tiết kiệm 12 tháng"), valuation("sav", "200000000"))
            assets.create(deposit("old", "Sổ cũ", AssetStatus.STOPPED), valuation("old", "50000000"))
        }
        composeRule.onNode(hasText("Tài sản") and isSelectable() and tabRole).performClick()
        composeRule.onNodeWithText("Nền tảng").performClick()
        waitFor(hasText("1 tài sản · Tiền gửi"))
    }

    private fun waitFor(matcher: SemanticsMatcher) =
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(matcher, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }

    private fun openMenu() = composeRule.onNodeWithContentDescription("Thêm lựa chọn").performClick()

    @Test
    fun theRowCountsOnlyTrackedAssetsAndTheDetailListsThemDownToTheAsset() {
        composeRule
            .onNode(
                hasText("Vietcombank") and hasText("200.000.000\u00A0₫") and hasText("1 tài sản · Tiền gửi") and
                    hasText("100,0%"),
            ).assertExists()

        composeRule.onNodeWithText("Vietcombank").performClick()
        waitFor(hasText("Sổ tiết kiệm 12 tháng"))
        composeRule.onNodeWithText("Đã ngừng theo dõi (1)").performScrollTo().assertExists()
        composeRule.onNodeWithText("Sổ cũ").assertDoesNotExist()

        composeRule.onNodeWithText("Sổ tiết kiệm 12 tháng").performClick()
        waitFor(hasText("Lịch sử định giá"))
    }

    @Test
    fun aPlatformWithATrackedAssetCannotBeArchivedNorDeleted() {
        composeRule.onNodeWithText("Vietcombank").performClick()
        waitFor(hasText("Sổ tiết kiệm 12 tháng"))

        openMenu()
        composeRule.onNodeWithText("Xoá").assertDoesNotExist()
        composeRule.onNodeWithText("Lưu trữ").performClick()

        waitFor(hasText("Còn 1 tài sản đang theo dõi. Hãy ngừng theo dõi chúng trước."))
        composeRule.onNodeWithText("Đã hiểu").performClick()
        runBlocking { assertEquals(PlatformStatus.ACTIVE, platforms.getById("vcb")?.status) }
    }
}
