package com.aha.wealth.presentation.asset.category

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.aha.wealth.domain.asset.AssetGroup
import com.aha.wealth.domain.asset.AssetListItem
import com.aha.wealth.domain.asset.customCategory
import com.aha.wealth.domain.asset.defaultCategory
import com.aha.wealth.domain.dashboard.DashboardSample
import com.aha.wealth.testing.AmountsVisible
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.math.BigDecimal

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class CategoryAssetsScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val opened = mutableListOf<String>()
    private var backs = 0

    private val deposit =
        AssetGroup(
            defaultCategory("deposit"),
            listOf(AssetListItem(DashboardSample.saving, DashboardSample.valuations.first(), "Vietcombank")),
            BigDecimal("200000000"),
            BigDecimal("63.5"),
        )

    private fun show(state: CategoryAssetsUiState) {
        composeRule.setContent {
            AmountsVisible {
                CategoryAssetsScreen(state = state, onBack = { backs++ }, onOpenAsset = { opened += it })
            }
        }
    }

    @Test
    fun aGroupShowsItsTotalShareAndAssetsAndOpensOne() {
        show(CategoryAssetsUiState.Loaded(deposit.category, deposit))

        composeRule.onNodeWithText("Tiền gửi").assertIsDisplayed()
        // The group's total in the header and the one asset's value in its row.
        assertEquals(
            2,
            composeRule.onAllNodesWithText("200.000.000\u00A0₫", useUnmergedTree = true).fetchSemanticsNodes().size,
        )
        composeRule.onNodeWithText("1 tài sản · 63,5% tổng tài sản").assertIsDisplayed()
        composeRule.onNodeWithText("Sổ tiết kiệm 12 tháng", useUnmergedTree = true).performClick()
        composeRule.onNodeWithText("Đã ngừng theo dõi", substring = true).assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Thêm tài sản").assertDoesNotExist()
        assertEquals(listOf("sav"), opened)
    }

    @Test
    fun aStaleAssetOfTheGroupReadsItsAge() {
        val stale = deposit.copy(items = deposit.items.map { it.copy(staleDays = 38) })
        show(CategoryAssetsUiState.Loaded(stale.category, stale))

        composeRule
            .onNode(hasClickAction() and hasText("Sổ tiết kiệm 12 tháng") and hasText("Số liệu cũ 38 ngày"))
            .assertExists()
    }

    @Test
    fun aGroupWithNoTrackedAssetSaysSoWithZeroAndNoShare() {
        show(CategoryAssetsUiState.Loaded(defaultCategory("gold"), null))

        composeRule.onNodeWithText("Vàng").assertIsDisplayed()
        composeRule.onNodeWithText("Nhóm này không còn tài sản đang theo dõi.").assertIsDisplayed()
        composeRule.onNodeWithText("0\u00A0₫").assertIsDisplayed()
        composeRule.onNodeWithText("tổng tài sản", substring = true).assertDoesNotExist()
    }

    @Test
    fun aCustomGroupShowsTheOwnersNameAndBackLeaves() {
        show(CategoryAssetsUiState.Loaded(customCategory("crypto", "Tiền điện tử"), null))

        composeRule.onNodeWithText("Tiền điện tử").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Quay lại").performClick()
        assertEquals(1, backs)
    }
}
