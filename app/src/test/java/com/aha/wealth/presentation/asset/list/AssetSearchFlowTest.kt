package com.aha.wealth.presentation.asset.list

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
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

/** F-015 on the real S4: the filter sheet, wired to the list behind it. */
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
        add("sav", "Sổ tiết kiệm", "vcb", "deposit", "200000000")
        add("fpt", "FPT", "tcbs", "stock", "50000000")
        add("e1", "E1VFVN30", "tcbs", "etf", "40000000")
        composeRule.onNode(hasText("Tài sản") and isSelectable() and tabRole).performClick()
        waitFor(hasText("290.000.000 ₫"))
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

    private fun chip(label: String) = composeRule.onNode(hasText(label) and isSelectable())

    @Test
    fun aPlatformChipFiltersTheListBehindAndShowClosesTheSheet() {
        openFilters()
        chip("TCBS").performClick()

        waitFor(hasText("Xem 2 tài sản"))
        composeRule.onNodeWithText("Sổ tiết kiệm").assertDoesNotExist()
        composeRule.onNodeWithText("FPT").assertExists()
        composeRule.onNodeWithText("E1VFVN30").assertExists()

        composeRule.onNodeWithText("Xem 2 tài sản").performClick()
        waitGone(hasText("Lọc và sắp xếp"))
        composeRule.onNodeWithText("Lọc · 1").assertExists()
        composeRule.onNodeWithText("90.000.000", substring = true, useUnmergedTree = true).assertExists()
    }

    @Test
    fun resetClearsTheSheetButKeepsTheGroupChipAndCloseShutsTheSheet() {
        chip("Cổ phiếu").performClick()
        waitGone(hasText("Sổ tiết kiệm"))
        openFilters()
        chip("TCBS").performClick()
        waitFor(hasText("Xem 1 tài sản"))

        composeRule.onNodeWithText("Đặt lại").performClick()
        chip("TCBS").assertIsNotSelected()

        composeRule.onNodeWithContentDescription("Đóng bộ lọc").performClick()
        waitGone(hasText("Lọc và sắp xếp"))
        composeRule.onNodeWithText("Lọc").assertExists()
        chip("Cổ phiếu").assertIsSelected()
        composeRule.onNodeWithText("FPT").assertExists()
        composeRule.onNodeWithText("Sổ tiết kiệm").assertDoesNotExist()
    }
}
