package com.aha.wealth.presentation.quickupdate

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import com.aha.wealth.MainActivity
import com.aha.wealth.domain.asset.Asset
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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.math.BigDecimal
import java.time.LocalDate
import javax.inject.Inject

/** F-005: a quick update from the assets tab reaches S4, S7 and the stored valuations. */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(application = HiltTestApplication::class, qualifiers = "w411dp-h891dp-xxhdpi")
class QuickUpdateFlowTest {
    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Inject lateinit var assets: AssetRepository

    @Inject lateinit var platforms: PlatformRepository

    private val tabRole = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)
    private val today = LocalDate.now()
    private val lastMonth = today.minusDays(30)

    private fun byTotal(
        id: String,
        name: String,
        categoryId: String,
        platformId: String,
    ): Asset =
        storedAsset(id, name, platformId = platformId)
            .copy(categoryId = categoryId, valuationMethod = ValuationMethod.TOTAL_VALUE, unit = null)

    private fun total(
        assetId: String,
        value: String,
    ) = Valuation("$assetId-v", assetId, lastMonth, null, null, BigDecimal(value), "VND", ValuationSource.MANUAL, 1L)

    @Before
    fun openQuickUpdate() {
        hiltRule.inject()
        runBlocking {
            platforms.insert(testPlatform("vcb", "Vietcombank"))
            platforms.insert(testPlatform("tcbs", "TCBS"))
            assets.create(byTotal("sav", "Sổ tiết kiệm", "deposit", "vcb"), total("sav", "200000000"))
            assets.create(byTotal("idle", "Ví tiền mặt", "cash", "vcb"), total("idle", "5000000"))
            assets.create(
                storedAsset("fpt", "FPT", platformId = "tcbs"),
                Valuation(
                    "fpt-v",
                    "fpt",
                    lastMonth,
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
        composeRule.onNode(hasText("Cập nhật nhanh") and hasClickAction()).performClick()
        waitFor(hasText("Ngày cập nhật: ${AssetFormat.date(today)}"))
    }

    private fun waitFor(
        matcher: SemanticsMatcher,
        unmerged: Boolean = true,
    ) = composeRule.waitUntil(timeoutMillis = 5_000) {
        composeRule.onAllNodes(matcher, useUnmergedTree = unmerged).fetchSemanticsNodes().isNotEmpty()
    }

    private fun pressBack() = composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }

    private suspend fun valuationsOf(assetId: String) = assets.observeValuations(assetId).first()

    @Test
    fun oneEditedOneUnchangedAndOneLeftBlankAreSavedAndShownEverywhere() {
        composeRule.onNode(hasSetTextAction() and hasText("Số dư gốc")).performTextReplacement("201000000")
        waitFor(hasText("▲ +1.000.000 ₫ · +0,5%"))
        // Cards: Vietcombank (Sổ tiết kiệm, Ví tiền mặt), then TCBS (FPT); the third chip is FPT's.
        composeRule.onAllNodes(hasText("Không đổi") and hasClickAction())[2].performClick()
        waitFor(hasText("Đã xong 2/3"))
        composeRule.onNodeWithText("Lưu (2)").performClick()

        waitFor(hasText("Đã cập nhật 2 tài sản"))
        composeRule.onNodeWithText("1 đã sửa · 1 không đổi · ngày ${AssetFormat.date(today)}").assertExists()
        composeRule.onNodeWithText("290.000.000 ₫ → 291.000.000 ₫").assertExists()
        composeRule.onNodeWithText("▲ +1.000.000 ₫ · +0,3%").assertExists()
        composeRule.onNodeWithText("Xong").performClick()

        waitFor(hasText("Sổ tiết kiệm"))
        waitFor(hasText("201.000.000 ₫"))
        composeRule.onNodeWithText("Sổ tiết kiệm").performClick()
        waitFor(hasText("Lịch sử định giá"))
        waitFor(hasText(AssetFormat.date(today)))
        runBlocking {
            assertEquals(listOf(today, lastMonth), valuationsOf("sav").map { it.valuationDate })
            val copied = valuationsOf("fpt").first()
            assertEquals(today, copied.valuationDate)
            assertEquals(BigDecimal("85000000"), copied.value)
            assertNotNull(copied.quickUpdateId)
            assertEquals(1, valuationsOf("idle").size)
        }
    }

    @Test
    fun theResultOffersABackupAndTheButtonOpensTheExportSheetOverIt() {
        composeRule.onNode(hasSetTextAction() and hasText("Số dư gốc")).performTextReplacement("201000000")
        waitFor(hasText("Đã xong 1/3"))
        composeRule.onNodeWithText("Lưu (1)").performClick()
        waitFor(hasText("Đã cập nhật 1 tài sản"))

        composeRule.onNodeWithText("Chưa sao lưu lần nào").assertExists()
        composeRule.onNodeWithText("Sao lưu ngay").performClick()

        waitFor(hasText("Xuất file sao lưu"))
        composeRule.onNodeWithText("Đã cập nhật 1 tài sản").assertExists()
    }

    @Test
    fun backWithChangesAsksAndDiscardingLeavesNothingWritten() {
        composeRule.onNode(hasSetTextAction() and hasText("Số dư gốc")).performTextReplacement("1")
        waitFor(hasText("Đã xong 1/3"))

        // F-027 K8: the first Back only closes the amount keypad of the field just typed in.
        pressBack()
        composeRule.waitForIdle()
        pressBack()
        waitFor(hasText("Bỏ thay đổi?"))
        composeRule.onNodeWithText("Bỏ").performClick()

        waitFor(hasText("FPT"))
        composeRule.onNodeWithText("Ngày cập nhật: ${AssetFormat.date(today)}").assertDoesNotExist()
        runBlocking { assertEquals(1, valuationsOf("sav").size) }
    }
}
