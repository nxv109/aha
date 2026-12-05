package com.aha.wealth.presentation.asset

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
import com.aha.wealth.domain.asset.Valuation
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
class AssetDetailFlowTest {
    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Inject lateinit var assets: AssetRepository

    @Inject lateinit var platforms: PlatformRepository

    private val tabRole = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)

    @Before
    fun addAnAsset() {
        hiltRule.inject()
        runBlocking {
            platforms.insert(testPlatform("tcbs", "TCBS"))
            assets.create(
                storedAsset("fpt", "FPT", platformId = "tcbs"),
                Valuation(
                    "v",
                    "fpt",
                    testToday,
                    BigDecimal("1000"),
                    BigDecimal("85000"),
                    BigDecimal("85000000"),
                    "VND",
                    ValuationSource.MANUAL,
                    1L,
                ),
            )
        }
        composeRule.onNode(hasText("Tài sản") and isSelectable() and tabRole).performClick()
        waitFor(hasText("FPT"))
    }

    private fun waitFor(matcher: SemanticsMatcher) =
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(matcher, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }

    private fun pressBack() {
        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()
    }

    @Test
    fun tappingAnAssetOpensItsDetailAndThePlatformRowOpensThePlatform() {
        composeRule.onNodeWithText("FPT").performClick()
        waitFor(hasText("Lịch sử định giá"))
        composeRule.onNode(hasText("Tài sản") and tabRole).assertDoesNotExist()

        composeRule.onNodeWithText("Nền tảng", useUnmergedTree = true).performScrollTo().performClick()
        waitFor(hasText("Tổng giá trị"))

        pressBack()
        waitFor(hasText("Lịch sử định giá"))
        pressBack()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(hasText("Tài sản") and tabRole).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Lịch sử định giá").assertDoesNotExist()
    }

    @Test
    fun theAddButtonStillOpensTheAddAssetRoute() {
        composeRule.onNodeWithContentDescription("Thêm tài sản").performClick()

        waitFor(hasText("Chọn loại tài sản"))
    }
}
