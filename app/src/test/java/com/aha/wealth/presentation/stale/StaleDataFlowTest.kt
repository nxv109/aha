package com.aha.wealth.presentation.stale

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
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
import kotlin.math.abs

/**
 * The sample of F-008's success criteria, dated from today: the savings 4 days old, "Quỹ trái phiếu D" 38, "Trái phiếu
 * E" 46 (under the 365 days of bonds) and FPT today, 420.000.000 ₫ in all.
 */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(application = HiltTestApplication::class, qualifiers = "w411dp-h891dp-xxhdpi")
class StaleDataFlowTest {
    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Inject lateinit var platforms: PlatformRepository

    @Inject lateinit var assets: AssetRepository

    private val today = LocalDate.now()

    private val tabRole = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)

    private val oneStale = "1 tài sản số liệu cũ · 14,3% tổng tài sản"

    @Before
    fun addTheSample() {
        hiltRule.inject()
        runBlocking {
            platforms.insert(testPlatform("vcb", "Vietcombank"))
            platforms.insert(testPlatform("tcbs", "TCBS"))
            add("sav", "Sổ tiết kiệm 12 tháng", "deposit", "vcb", "200000000", 4)
            add("fundD", "Quỹ trái phiếu D", "fund", "vcb", "60000000", 38)
            add("bondE", "Trái phiếu E", "bond", "tcbs", "75000000", 46)
            add("fpt", "FPT", "stock", "tcbs", "85000000", 0)
        }
    }

    private suspend fun add(
        id: String,
        name: String,
        categoryId: String,
        platformId: String,
        value: String,
        daysAgo: Long,
    ) = assets.create(
        storedAsset(id, name, platformId)
            .copy(categoryId = categoryId, valuationMethod = ValuationMethod.TOTAL_VALUE, unit = null),
        Valuation(
            "$id-v",
            id,
            today.minusDays(daysAgo),
            null,
            null,
            BigDecimal(value),
            "VND",
            ValuationSource.MANUAL,
            1L,
        ),
    )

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

    private fun openTab(label: String) =
        composeRule.onNode(hasText(label) and isSelectable() and tabRole).performClick()

    private fun openThresholds() {
        composeRule.onNodeWithContentDescription("Cài đặt").performClick()
        waitFor(hasText("Cấu trúc dữ liệu"))
        composeRule.onNode(hasText("Ngưỡng số liệu cũ") and hasClickAction()).performClick()
        waitFor(hasText("Tài sản chưa có mốc định giá mới quá số ngày này sẽ được đánh dấu số liệu cũ."))
    }

    private fun staleTexts() =
        composeRule
            .onAllNodes(hasText("số liệu cũ", substring = true, ignoreCase = true), useUnmergedTree = true)
            .fetchSemanticsNodes()
            .size

    private fun openFundD() {
        openTab("Tài sản")
        waitFor(hasText("Số liệu cũ 38 ngày"))
        composeRule.onNodeWithText("Quỹ trái phiếu D").performClick()
        waitFor(hasText("Số liệu đã cũ 38 ngày"))
    }

    @Test
    fun bondsAt35DaysMarkTheBondAndResetBringsTheSampleBack() {
        waitFor(hasText(oneStale))

        openThresholds()
        composeRule
            .onNode(
                hasClickAction() and hasText("Trái phiếu") and hasText("365 ngày"),
            ).performScrollTo()
            .performClick()
        composeRule.onNode(hasText("35 ngày") and hasAnyAncestor(isDialog())).performClick()
        composeRule.onNodeWithText("Lưu").performClick()
        waitFor(hasClickAction() and hasText("Trái phiếu") and hasText("35 ngày"), unmerged = false)
        pressBack()
        pressBack()

        waitFor(hasText("2 tài sản số liệu cũ · 32,1% tổng tài sản"))
        openTab("Tài sản")
        waitFor(hasText("Số liệu cũ 46 ngày"))
        composeRule.onNodeWithText("Số liệu cũ 38 ngày", useUnmergedTree = true).assertExists()

        openTab("Tổng quan")
        waitFor(hasText("2 tài sản số liệu cũ · 32,1% tổng tài sản"))
        openThresholds()
        composeRule.onNodeWithText("Đặt lại mặc định").performScrollTo().performClick()
        composeRule.onNodeWithText("Đặt lại").performClick()
        waitFor(hasText("Đã đặt lại ngưỡng mặc định"))
        waitFor(hasClickAction() and hasText("Trái phiếu") and hasText("365 ngày"), unmerged = false)
        pressBack()
        pressBack()

        waitFor(hasText(oneStale))
    }

    @Test
    fun aValuationOfTodayOnTheDetailClearsTheMarkAndTheBanner() {
        waitFor(hasText(oneStale))
        openFundD()

        composeRule.onNode(hasText("Cập nhật giá trị") and hasClickAction()).performClick()
        waitFor(hasText("Lưu giá trị mới"))
        composeRule.onNode(hasSetTextAction() and hasText("Giá trị hiện tại")).performTextReplacement("61000000")
        composeRule.onNodeWithText("Lưu giá trị mới").performScrollTo().performClick()
        waitFor(hasText("Đã lưu giá trị 61.000.000 ₫ ngày ${AssetFormat.date(today)}"))
        composeRule.onNodeWithText("Số liệu đã cũ", substring = true).assertDoesNotExist()

        pressBack()
        waitFor(hasText("61.000.000 ₫"))
        assertEquals(0, staleTexts())
        openTab("Tổng quan")
        waitFor(hasText("Tổng tài sản") and hasText("421.000.000 ₫"), unmerged = false)
        assertEquals(0, staleTexts())
    }

    @Test
    fun anUnchangedFundInTheQuickUpdateIsNoLongerStale() {
        waitFor(hasText(oneStale))
        composeRule
            .onNodeWithContentDescription("1 tài sản số liệu cũ, 14,3 phần trăm tổng tài sản. Mở cập nhật nhanh")
            .performClick()
        waitFor(hasText("Ngày cập nhật: ${AssetFormat.date(today)}"))

        tapUnchangedOf("Quỹ trái phiếu D")
        composeRule.onNodeWithText("Lưu (1)").performClick()
        waitFor(hasText("Đã cập nhật 1 tài sản"))
        composeRule.onNodeWithText("Xong").performClick()

        waitFor(hasText("Tổng tài sản"))
        assertEquals(0, staleTexts())
        openTab("Tài sản")
        waitFor(hasText("Quỹ trái phiếu D"))
        assertEquals(0, staleTexts())
    }

    @Test
    fun stoppingTheFundRemovesItsMarkAndTheBanner() {
        waitFor(hasText(oneStale))
        openFundD()

        composeRule.onNodeWithContentDescription("Thêm lựa chọn").performClick()
        composeRule.onNodeWithText("Ngừng theo dõi").performClick()
        composeRule.onNode(hasText("Ngừng theo dõi") and hasClickAction()).performClick()
        waitFor(hasText("Đã ngừng theo dõi.", substring = true))
        composeRule.onNodeWithText("Số liệu đã cũ", substring = true).assertDoesNotExist()

        pressBack()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(hasText("Quỹ trái phiếu D"), useUnmergedTree = true).fetchSemanticsNodes().isEmpty()
        }
        assertEquals(0, staleTexts())
        openTab("Tổng quan")
        waitFor(hasText("Tổng tài sản") and hasText("360.000.000 ₫"), unmerged = false)
        assertEquals(0, staleTexts())
    }

    /** The "Không đổi" chip sits on the row's header line, so it is the one level with the asset's name. */
    private fun tapUnchangedOf(name: String) {
        val header =
            composeRule
                .onNode(hasText(name) and hasText("Lần trước", substring = true))
                .performScrollTo()
                .fetchSemanticsNode()
                .boundsInRoot
        val chips = composeRule.onAllNodes(hasText("Không đổi") and hasClickAction())
        val nodes = chips.fetchSemanticsNodes()
        val index = nodes.indices.minBy { abs(nodes[it].boundsInRoot.center.y - header.center.y) }
        chips[index].performClick()
    }
}
