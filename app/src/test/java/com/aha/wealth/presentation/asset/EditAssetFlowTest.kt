package com.aha.wealth.presentation.asset

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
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
import kotlinx.coroutines.flow.first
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

@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(application = HiltTestApplication::class, qualifiers = "w411dp-h891dp-xxhdpi")
class EditAssetFlowTest {
    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Inject lateinit var assets: AssetRepository

    @Inject lateinit var platforms: PlatformRepository

    private val tabRole = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)

    @Before
    fun openTheAsset() {
        hiltRule.inject()
        runBlocking {
            platforms.insert(testPlatform("tcbs", "TCBS"))
            platforms.insert(testPlatform("vcb", "Vietcombank"))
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
        composeRule.onNodeWithText("FPT").performClick()
        waitFor(hasText("Lịch sử định giá"))
    }

    private fun waitFor(matcher: SemanticsMatcher) =
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(matcher, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }

    @Test
    fun editingTheNameAndPlatformReturnsToTheDetailWithTheSameValue() {
        composeRule.onNodeWithContentDescription("Thêm lựa chọn").performClick()
        composeRule.onNodeWithText("Sửa").performClick()
        waitFor(hasText("Sửa tài sản"))
        // The title shows before the stored asset fills the form; type only once the name is there.
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(hasSetTextAction() and hasText("FPT")).fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNode(hasSetTextAction() and hasText("FPT")).performTextReplacement("FPT Telecom")
        composeRule.onNodeWithText("Vietcombank").performClick()
        composeRule.onNodeWithText("Lưu").performScrollTo().performClick()

        waitFor(hasText("Cổ phiếu · Vietcombank"))
        composeRule.onNodeWithText("Sửa tài sản").assertDoesNotExist()
        composeRule.onNodeWithText("FPT Telecom", useUnmergedTree = true).assertExists()
        assertEquals(
            2,
            composeRule.onAllNodesWithText("85.000.000\u00A0₫", useUnmergedTree = true).fetchSemanticsNodes().size,
        )
        runBlocking { assertEquals(1, assets.observeValuations("fpt").first().size) }
    }

    @Test
    fun leavingTheEditFormWithoutChangesGoesBackToTheDetail() {
        composeRule.onNodeWithContentDescription("Thêm lựa chọn").performClick()
        composeRule.onNodeWithText("Sửa").performClick()
        waitFor(hasText("Sửa tài sản"))

        composeRule.onNodeWithContentDescription("Quay lại").performClick()

        waitFor(hasText("Lịch sử định giá"))
        composeRule.onNodeWithText("Sửa tài sản").assertDoesNotExist()
    }
}
