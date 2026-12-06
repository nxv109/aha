package com.aha.wealth.presentation.goal

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import com.aha.wealth.MainActivity
import com.aha.wealth.domain.asset.AssetRepository
import com.aha.wealth.domain.asset.AssetStatus
import com.aha.wealth.domain.goal.GoalAllocation
import com.aha.wealth.domain.goal.GoalRepository
import com.aha.wealth.domain.platform.PlatformRepository
import com.aha.wealth.domain.settings.AppSettingsRepository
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
import java.time.LocalDate
import javax.inject.Inject

/** F-011's Success Criteria end to end on [GoalFlowSample]. */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(application = HiltTestApplication::class, qualifiers = "w411dp-h891dp-xxhdpi")
class GoalAcceptanceFlowTest {
    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Inject lateinit var goals: GoalRepository

    @Inject lateinit var platforms: PlatformRepository

    @Inject lateinit var assets: AssetRepository

    @Inject lateinit var settings: AppSettingsRepository

    @Before
    fun addTheSample() {
        hiltRule.inject()
        runBlocking { GoalFlowSample.add(platforms, assets, goals) }
    }

    private fun allocateTheSample() = runBlocking { GoalFlowSample.allocate(goals) }

    private fun waitFor(
        text: String,
        substring: Boolean = false,
    ) = composeRule.waitUntil(timeoutMillis = 5_000) {
        composeRule.onAllNodes(hasText(text, substring)).fetchSemanticsNodes().isNotEmpty()
    }

    private fun tab(label: String) =
        composeRule.onNode(
            hasText(label) and isSelectable() and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab),
        )

    private fun openGoal() {
        tab("Mục tiêu").performClick()
        waitFor("Quỹ khẩn cấp")
        composeRule.onNodeWithText("Quỹ khẩn cấp").performClick()
        waitFor("Tài sản đã phân bổ")
    }

    private fun menu(item: String) {
        composeRule.onNodeWithContentDescription("Thêm thao tác").performClick()
        composeRule.onNodeWithText(item).performClick()
    }

    private fun allocate(
        assetName: String,
        percent: String,
    ) {
        composeRule.onNodeWithText("Phân bổ thêm tài sản").performScrollTo().performClick()
        composeRule.onNode(hasText(assetName, substring = true) and isSelectable()).performClick()
        composeRule.onNode(hasSetTextAction() and hasText("Phần trăm phân bổ")).performTextReplacement(percent)
        composeRule.onNode(hasText("Phân bổ") and hasClickAction()).performClick()
        waitFor("Đã phân bổ $percent% $assetName vào Quỹ khẩn cấp")
    }

    @Test
    fun twoAssetsAllocatedFromTheGoalFollowANewValuation() {
        openGoal()
        allocate("Sổ tiết kiệm A", "60")
        allocate("Quỹ mở B", "100")

        composeRule.onNodeWithText("trên mục tiêu 200.000.000 ₫ · 85%").assertExists()
        composeRule.onNodeWithText("Còn thiếu 30.000.000 ₫").assertExists()
        composeRule.onNodeWithText("Cần thêm khoảng 4.286.000 ₫ mỗi tháng để kịp hạn.").assertExists()

        runBlocking { assets.addValuation(GoalFlowSample.valuation("deposit", "210000000", LocalDate.now())) }
        waitFor("trên mục tiêu 200.000.000 ₫ · 88%")
    }

    @Test
    fun aStoppedAssetAddsNothingAndTheTotalFollowsOnlyTheStop() {
        allocateTheSample()
        waitFor("Tổng tài sản")
        composeRule.onNode(hasText("Tổng tài sản") and hasText("335.000.000 ₫")).assertExists()

        runBlocking { assets.update(GoalFlowSample.fund.copy(status = AssetStatus.STOPPED, stoppedAt = 2L)) }
        openGoal()

        waitFor("100% · Đã ngừng theo dõi")
        composeRule.onNodeWithText("trên mục tiêu 200.000.000 ₫ · 60%").assertExists()
        composeRule.onNodeWithContentDescription("Quay lại danh sách mục tiêu").performClick()
        tab("Tổng quan").performClick()
        waitFor("Tổng tài sản")
        composeRule.onNode(hasText("Tổng tài sản") and hasText("285.000.000 ₫")).assertExists()
    }

    @Test
    fun theOverviewGoalTabAddsUpToTheWholeAndOpensTheGoal() {
        allocateTheSample()
        waitFor("Tổng tài sản")

        composeRule
            .onNode(hasText("Mục tiêu") and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))
            .performScrollTo()
            .performClick()
        waitFor("Đạt 85% · mục tiêu 200.000.000 ₫")
        composeRule.onNodeWithText("50,7%").assertExists()
        composeRule.onNodeWithText("49,3%").assertExists()
        composeRule.onNode(hasText("Quỹ khẩn cấp") and hasClickAction()).performScrollTo().performClick()

        waitFor("Tài sản đã phân bổ")
    }

    @Test
    fun pausingAndCompletingKeepTheAllocationsAndAmountsCanBeHidden() {
        allocateTheSample()
        openGoal()

        menu("Tạm dừng")
        waitFor("Đang tạm dừng.", substring = true)
        composeRule.onNodeWithText("Tiếp tục").performClick()
        waitFor("Đã tiếp tục Quỹ khẩn cấp")
        menu("Đánh dấu hoàn thành")
        waitFor("Chúc mừng! Đã hoàn thành Quỹ khẩn cấp")
        composeRule.onNodeWithText("trên mục tiêu 200.000.000 ₫ · 85%").assertExists()

        runBlocking { settings.setHideAmounts(true) }
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(hasText("200.000.000", substring = true)).fetchSemanticsNodes().isEmpty()
        }
        composeRule.onNodeWithText("Đã hoàn thành.", substring = true).assertExists()
    }

    @Test
    fun deletingTheGoalFreesItsAssets() {
        allocateTheSample()
        openGoal()

        menu("Xoá mục tiêu")
        composeRule.onNodeWithText("Xoá").performClick()

        waitFor("Đã xoá mục tiêu Quỹ khẩn cấp")
        assertEquals(emptyList<GoalAllocation>(), runBlocking { goals.allocations() })
        tab("Tài sản").performClick()
        waitFor("Sổ tiết kiệm A")
        composeRule.onNodeWithText("Sổ tiết kiệm A").performClick()
        waitFor("Phân bổ vào mục tiêu")
        composeRule.onNodeWithText("Chưa phân bổ vào mục tiêu nào.").performScrollTo()
    }
}
