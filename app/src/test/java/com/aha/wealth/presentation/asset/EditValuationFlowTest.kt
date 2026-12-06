package com.aha.wealth.presentation.asset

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
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import com.aha.wealth.MainActivity
import com.aha.wealth.domain.asset.AssetRepository
import com.aha.wealth.domain.asset.AssetStatus
import com.aha.wealth.domain.asset.Valuation
import com.aha.wealth.domain.asset.ValuationSource
import com.aha.wealth.domain.asset.storedAsset
import com.aha.wealth.domain.asset.testPlatform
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
import java.time.LocalDate
import javax.inject.Inject

/** F-006 S9: editing and deleting a valuation from the history of S7 reaches S7, S4 and S1. */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(application = HiltTestApplication::class, qualifiers = "w411dp-h891dp-xxhdpi")
class EditValuationFlowTest {
    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Inject lateinit var assets: AssetRepository

    @Inject lateinit var platforms: PlatformRepository

    private val tabRole = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)
    private val older = LocalDate.now().minusDays(9)
    private val latest = LocalDate.now().minusDays(5)

    private fun stock(
        id: String,
        date: LocalDate,
        price: String,
    ) = Valuation(
        id,
        "fpt",
        date,
        BigDecimal("1000"),
        BigDecimal(price),
        BigDecimal(price).multiply(BigDecimal("1000")),
        "VND",
        ValuationSource.CSV_IMPORT,
        1L,
    )

    @Before
    fun openTheAsset() {
        hiltRule.inject()
        runBlocking {
            platforms.insert(testPlatform("tcbs", "TCBS"))
            assets.create(storedAsset("fpt", "FPT", platformId = "tcbs"), stock("v0", older, "85000"))
            assets.addValuation(stock("v1", latest, "90000"))
        }
        composeRule.onNode(hasText("Tài sản") and isSelectable() and tabRole).performClick()
        waitFor(hasText("FPT"))
        composeRule.onNodeWithText("FPT").performClick()
        waitFor(hasText("Lịch sử định giá"))
        waitFor(hasText("90.000.000\u00A0₫"))
    }

    private fun waitFor(
        matcher: SemanticsMatcher,
        unmerged: Boolean = true,
    ) = composeRule.waitUntil(timeoutMillis = 5_000) {
        composeRule.onAllNodes(matcher, useUnmergedTree = unmerged).fetchSemanticsNodes().isNotEmpty()
    }

    private fun pressBack() = composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }

    private fun openTheLatestValuation() {
        composeRule.onNode(hasText(AssetFormat.date(latest)) and hasClickAction()).performScrollTo().performClick()
        waitFor(hasText("Sửa mốc định giá"))
    }

    private fun deleteTheOpenValuation() {
        composeRule.onNodeWithText("Xoá mốc").performScrollTo().performClick()
        waitFor(hasText("Xoá mốc ngày ${AssetFormat.date(latest)}?"))
        composeRule.onNodeWithText("Xoá").performClick()
        waitFor(hasText("Đã xoá mốc ngày ${AssetFormat.date(latest)}"))
    }

    @Test
    fun anEditedThenDeletedValuationChangesTheValueOnTheDetailTheListAndThePlatform() {
        openTheLatestValuation()
        composeRule.onNode(hasSetTextAction() and hasText("Giá 1 cổ phiếu")).performTextReplacement("95000")
        composeRule.onNodeWithText("Lưu").performScrollTo().performClick()

        waitFor(hasText("Đã lưu mốc ngày ${AssetFormat.date(latest)}"))
        waitFor(hasText("95.000.000\u00A0₫"))
        val edited = runBlocking { assets.getValuation("v1")!! }
        assertEquals(BigDecimal("95000"), edited.unitPrice)
        assertEquals(ValuationSource.MANUAL, edited.source)

        openTheLatestValuation()
        deleteTheOpenValuation()
        waitFor(hasText("85.000.000\u00A0₫"))
        runBlocking { assertEquals(listOf("v0"), assets.observeValuations("fpt").first().map { it.id }) }

        pressBack()
        waitFor(hasText("85.000.000\u00A0₫"))
        composeRule.onNodeWithText("Nền tảng").performClick()
        waitFor(hasText("TCBS") and hasText("85.000.000\u00A0₫"), unmerged = false)
    }

    @Test
    fun aStoppedAssetStillDeletesAValuationButNotItsLastOne() {
        runBlocking { assets.update(storedAsset("fpt", "FPT", platformId = "tcbs", status = AssetStatus.STOPPED)) }
        waitFor(hasText("Mở lại"))

        openTheLatestValuation()
        deleteTheOpenValuation()
        waitFor(hasText("85.000.000\u00A0₫"))

        composeRule.onNode(hasText(AssetFormat.date(older)) and hasClickAction()).performScrollTo().performClick()
        waitFor(hasText("Sửa mốc định giá"))
        composeRule.onNodeWithText("Xoá mốc").assertDoesNotExist()
    }
}
