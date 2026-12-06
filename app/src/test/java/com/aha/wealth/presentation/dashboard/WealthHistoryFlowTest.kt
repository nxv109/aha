package com.aha.wealth.presentation.dashboard

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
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
import com.aha.wealth.domain.asset.storedAsset
import com.aha.wealth.domain.dashboard.DashboardSample
import com.aha.wealth.domain.dashboard.DashboardSample.valuation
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
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import javax.inject.Inject

/**
 * F-010 Success Criteria through the app. The spec's sample is moved to the current month, so the app's own clock
 * stays in charge: its four months are 215, 295, 284 and 294 million, as on 05/12/2026.
 */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(application = HiltTestApplication::class, qualifiers = "w411dp-h891dp-xxhdpi")
class WealthHistoryFlowTest {
    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Inject lateinit var platforms: PlatformRepository

    @Inject lateinit var assets: AssetRepository

    private val today = LocalDate.now()
    private val month = YearMonth.from(today)
    private val firstMonth = month.minusMonths(3)
    private val savingRaised = month.minusMonths(1).atDay(20)
    private val tabRole = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)

    private fun monthLabel(month: YearMonth) = month.format(DateTimeFormatter.ofPattern("MM/yyyy"))

    @Before
    fun inject() = hiltRule.inject()

    private fun addTheSample() =
        runBlocking {
            DashboardSample.platforms.forEach { platforms.insert(it) }
            assets.create(DashboardSample.saving, valuation("sav-1", "sav", firstMonth.atDay(15), "200000000"))
            assets.addValuation(valuation("sav-2", "sav", savingRaised, "204000000"))
            assets.create(
                DashboardSample.fpt,
                valuation("fpt-1", "fpt", month.minusMonths(2).atDay(10), "80000000", "1000", "80000"),
            )
            assets.addValuation(valuation("fpt-2", "fpt", today, "90000000", "1000", "90000"))
            assets.create(
                DashboardSample.gold,
                valuation("gold-1", "gold", firstMonth.atDay(1), "15000000", "2", "7500000"),
            )
            val stoppedAt =
                month
                    .minusMonths(1)
                    .atDay(15)
                    .atTime(LocalTime.of(10, 0))
                    .atZone(ZoneId.systemDefault())
                    .toInstant()
                    .toEpochMilli()
            assets.update(DashboardSample.stopped(DashboardSample.gold, stoppedAt))
        }

    private fun waitFor(
        matcher: SemanticsMatcher,
        unmerged: Boolean = true,
    ) = composeRule.waitUntil(timeoutMillis = 5_000) {
        composeRule.onAllNodes(matcher, useUnmergedTree = unmerged).fetchSemanticsNodes().isNotEmpty()
    }

    private fun chart(
        label: String,
        last: String,
    ) = hasContentDescription("Biểu đồ tổng tài sản $label, từ 215.000.000 ₫ đến $last ₫")

    @Test
    fun theSampleShowsItsYearAndTheLastPointIsTheTotal() {
        addTheSample()

        waitFor(hasText("12 tháng qua · ▲ +79.000.000 ₫ (+36,7%)"))
        composeRule.onNode(hasText("Tổng tài sản") and hasText("294.000.000 ₫")).assertExists()
        composeRule.onNode(chart("12 tháng qua", "294.000.000")).assertExists()
        composeRule.onNodeWithText(monthLabel(firstMonth)).assertExists()
        composeRule.onNodeWithText(monthLabel(month)).assertExists()
        composeRule.onNodeWithText("Thấp nhất 215.000.000 ₫ · Cao nhất 295.000.000 ₫").assertExists()
        composeRule.onNodeWithText("1 năm").assertIsSelected()
    }

    @Test
    fun allSaysSinceTheFirstMonth() {
        addTheSample()
        waitFor(hasText("12 tháng qua", substring = true))

        composeRule.onNodeWithText("Tất cả").performScrollTo().performClick()

        waitFor(hasText("Từ ${monthLabel(firstMonth)} · ▲ +79.000.000 ₫ (+36,7%)"))
        composeRule.onNodeWithText("Tất cả").assertIsSelected()
    }

    @Test
    fun editingTheSavingOnItsDetailRedrawsTheCard() {
        addTheSample()
        waitFor(hasText("12 tháng qua · ▲ +79.000.000 ₫ (+36,7%)"))

        composeRule.onNode(hasText("Tài sản") and isSelectable() and tabRole).performClick()
        waitFor(hasText("Sổ tiết kiệm 12 tháng"))
        composeRule.onNodeWithText("Sổ tiết kiệm 12 tháng").performClick()
        waitFor(hasText("Lịch sử định giá"))
        composeRule
            .onNode(
                hasText(AssetFormat.date(savingRaised)) and hasClickAction(),
            ).performScrollTo()
            .performClick()
        waitFor(hasText("Sửa mốc định giá"))
        composeRule.onNode(hasSetTextAction() and hasText("Số dư gốc")).performTextReplacement("200000000")
        composeRule.onNodeWithText("Lưu").performScrollTo().performClick()
        waitFor(hasText("Đã lưu mốc ngày ${AssetFormat.date(savingRaised)}"))

        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        waitFor(hasText("Tổng quan") and isSelectable() and tabRole, unmerged = false)
        composeRule.onNode(hasText("Tổng quan") and isSelectable() and tabRole).performClick()

        // 11/2026 becomes 280 million and the last month 290 million, still the total of S0 (W5).
        waitFor(hasText("12 tháng qua · ▲ +75.000.000 ₫ (+34,9%)"))
        composeRule.onNode(hasText("Tổng tài sản") and hasText("290.000.000 ₫")).assertExists()
        composeRule.onNode(chart("12 tháng qua", "290.000.000")).assertExists()
        composeRule.onNodeWithText("Thấp nhất 215.000.000 ₫ · Cao nhất 295.000.000 ₫").assertExists()
    }

    @Test
    fun aFirstAssetAddedTodayAsksForMoreData() {
        runBlocking {
            platforms.insert(DashboardSample.vcb)
            assets.create(
                storedAsset("sav", "Sổ tiết kiệm 12 tháng", platformId = "vcb").copy(
                    categoryId = "deposit",
                    valuationMethod = DashboardSample.saving.valuationMethod,
                    unit = null,
                ),
                valuation("sav-1", "sav", today, "200000000"),
            )
        }

        waitFor(hasText("Cần ít nhất 2 tháng dữ liệu để vẽ biểu đồ."))
        composeRule.onNodeWithText("Biến động tổng tài sản").assertExists()
        composeRule.onNodeWithText("1 năm").assertDoesNotExist()
        composeRule.onNode(hasText("Tổng tài sản") and hasText("200.000.000 ₫")).assertExists()
    }
}
