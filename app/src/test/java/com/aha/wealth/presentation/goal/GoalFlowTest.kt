package com.aha.wealth.presentation.goal

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import com.aha.wealth.MainActivity
import com.aha.wealth.domain.asset.AssetRepository
import com.aha.wealth.domain.asset.Valuation
import com.aha.wealth.domain.asset.ValuationSource
import com.aha.wealth.domain.asset.storedAsset
import com.aha.wealth.domain.asset.testPlatform
import com.aha.wealth.domain.goal.GoalRepository
import com.aha.wealth.domain.goal.storedGoal
import com.aha.wealth.domain.platform.PlatformRepository
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import javax.inject.Inject

/** F-011 end to end on the real database and clock: the deadline is always six months from now. */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(application = HiltTestApplication::class, qualifiers = "w411dp-h891dp-xxhdpi")
class GoalFlowTest {
    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Inject lateinit var goals: GoalRepository

    @Inject lateinit var platforms: PlatformRepository

    @Inject lateinit var assets: AssetRepository

    private val deadline = YearMonth.now().plusMonths(6)

    private fun waitFor(text: String) =
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty()
        }

    private fun tab(label: String) =
        composeRule.onNode(
            hasText(label) and isSelectable() and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab),
        )

    private fun openGoalsTab() = tab("Mục tiêu").performClick()

    /** FPT on TCBS, 85.000.000 ₫ today; its S7 open. */
    private fun openFpt() {
        runBlocking {
            platforms.insert(testPlatform("tcbs", "TCBS"))
            assets.create(
                storedAsset("fpt", "FPT", "tcbs"),
                Valuation(
                    "fpt-v",
                    "fpt",
                    LocalDate.now(),
                    BigDecimal("1000"),
                    BigDecimal("85000"),
                    BigDecimal("85000000"),
                    "VND",
                    ValuationSource.MANUAL,
                    1L,
                ),
            )
        }
        tab("Tài sản").performClick()
        waitFor("FPT")
        composeRule.onNodeWithText("FPT").performClick()
        waitFor("Phân bổ vào mục tiêu")
    }

    private fun fillAmount(amount: String) = composeRule.onNodeWithText("Số tiền mục tiêu").performTextInput(amount)

    private fun pickDeadline() {
        composeRule.onNodeWithText("Hạn (tuỳ chọn)").performClick()
        composeRule.onNodeWithText(deadline.year.toString()).performClick()
        val month = "Tháng ${deadline.monthValue}"
        composeRule
            .onAllNodes(hasScrollToIndexAction() and hasAnyDescendant(hasText("Tháng", substring = true)))
            .onFirst()
            .performScrollToNode(hasText(month))
        composeRule.onNodeWithText(month).performClick()
        composeRule.onNodeWithText("Chọn").performClick()
    }

    private fun create() = composeRule.onNode(hasText("Tạo mục tiêu") and hasClickAction()).performClick()

    @Test
    fun aNewGoalOpensOnItsDetailWithItsDeadline() {
        openGoalsTab()
        waitFor("Chưa có mục tiêu nào")
        composeRule.onNodeWithText("Tạo mục tiêu đầu tiên").performClick()

        composeRule.onNodeWithText("Quỹ khẩn cấp").performClick()
        fillAmount("200000000")
        composeRule.onNodeWithText("200.000.000").assertExists()
        pickDeadline()
        create()

        waitFor("Đã tạo mục tiêu Quỹ khẩn cấp")
        composeRule
            .onNodeWithText("Hạn ${deadline.format(DateTimeFormatter.ofPattern("MM/yyyy"))} · còn 6 tháng")
            .assertExists()
        composeRule.onNodeWithContentDescription("Quay lại danh sách mục tiêu").assertExists()
    }

    @Test
    fun aTakenNameIsRefused() {
        hiltRule.inject()
        runBlocking { goals.create(storedGoal()) }
        openGoalsTab()
        waitFor("Quỹ khẩn cấp")
        composeRule.onNodeWithContentDescription("Tạo mục tiêu").performClick()

        composeRule.onNodeWithText("Tên mục tiêu").performTextInput("quỹ khẩn cấp")
        fillAmount("1000000")
        create()

        waitFor("Đã có mục tiêu tên này.")
    }

    @Test
    fun anAssetIsSplitBetweenGoalsFromItsDetail() {
        hiltRule.inject()
        runBlocking { goals.create(storedGoal()) }
        openFpt()

        composeRule.onNodeWithText("Chưa phân bổ vào mục tiêu nào.").performScrollTo()
        composeRule.onNodeWithText("Phân bổ").performClick()
        composeRule.onNodeWithText("Phân bổ FPT").assertExists()
        composeRule.onNodeWithContentDescription("Quỹ khẩn cấp").performTextInput("50")
        composeRule.onNodeWithText("Đã phân bổ 50% · Còn trống 50%").assertExists()
        composeRule.onNodeWithText("Lưu").performClick()

        waitFor("Đã lưu phân bổ")
        composeRule.onNode(hasText("Quỹ khẩn cấp") and hasText("50%")).assertExists()
    }

    @Test
    fun withoutGoalsTheAssetLeadsToCreatingOne() {
        hiltRule.inject()
        openFpt()

        composeRule.onNodeWithText("Chưa phân bổ vào mục tiêu nào.").performScrollTo()
        composeRule.onNodeWithText("Phân bổ").performClick()
        composeRule.onNodeWithText("Chưa có mục tiêu nào.").assertExists()
        composeRule.onNodeWithText("Tạo mục tiêu").performClick()

        waitFor("Tên mục tiêu")
        tab("Mục tiêu").assertIsSelected()
        composeRule.onNode(hasText("Tạo mục tiêu") and isHeading()).assertExists()
    }
}
