package com.aha.wealth.presentation.quickupdate

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.aha.wealth.core.designsystem.AhaTheme
import com.aha.wealth.domain.asset.testToday
import com.aha.wealth.domain.quickupdate.QuickUpdateRow
import com.aha.wealth.domain.quickupdate.RowEntry
import com.aha.wealth.domain.quickupdate.depositRow
import com.aha.wealth.domain.quickupdate.stockRow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** F-005 S8: the cards, rows, locked rows and the empty state. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class QuickUpdateScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var closeClicks = 0
    private var addClicks = 0

    private fun show(state: QuickUpdateUiState) {
        composeRule.setContent {
            AhaTheme {
                QuickUpdateScreen(state, QuickUpdateActions(onClose = { closeClicks++ }, onAddAsset = { addClicks++ }))
            }
        }
    }

    private fun card(
        id: String,
        name: String,
        vararg rows: Pair<QuickUpdateRow, Boolean>,
    ) = QuickUpdateCardState(
        id,
        name,
        rows.map { (row, locked) ->
            QuickUpdateRowState(row, RowEntry.Untouched, locked)
        },
    )

    private fun top(text: String) =
        composeRule
            .onNodeWithText(text)
            .fetchSemanticsNode()
            .boundsInRoot.top

    @Test
    fun eachPlatformIsACardInOrderAndEachRowShowsTheLastValuation() {
        show(
            QuickUpdateUiState.Editing(
                testToday,
                listOf(
                    card("tcbs", "TCBS", stockRow("fpt") to false),
                    card("vcb", "Vietcombank", depositRow("sav") to false),
                ),
            ),
        )

        composeRule.onNodeWithText("Ngày cập nhật: 06/12/2026").assertExists()
        composeRule.onNodeWithText("Nguồn: nhập tay").assertExists()
        assertTrue(top("TCBS") < top("Vietcombank"))
        composeRule.onNodeWithText("FPT").assertExists()
        composeRule
            .onNodeWithText("Lần trước: 85.000.000 ₫ · 06/11/2026 · 1.000 cổ phiếu × 85.000 ₫")
            .assertExists()
        composeRule.onNodeWithText("SAV").assertExists()
        composeRule.onNodeWithText("Lần trước: 200.000.000 ₫ · 06/11/2026").assertExists()
    }

    @Test
    fun aLockedRowKeepsItsLastValuationAndSaysWhyItIsLocked() {
        show(
            QuickUpdateUiState.Editing(
                testToday,
                listOf(card("vcb", "Vietcombank", depositRow("new", date = testToday.plusDays(1)) to true)),
            ),
        )

        composeRule.onNodeWithText("Lần trước: 200.000.000\u00A0₫ · 07/12/2026").assertExists()
        composeRule.onNodeWithText("Đã có mốc ngày 07/12/2026, sau ngày cập nhật").assertExists()
    }

    @Test
    fun withoutATrackedAssetTheScreenOffersToAddOne() {
        show(QuickUpdateUiState.Empty)

        composeRule.onNodeWithText("Chưa có tài sản nào đang theo dõi").assertExists()
        composeRule.onNodeWithText("Thêm tài sản để cập nhật giá trị mỗi tháng tại đây.").assertExists()
        composeRule.onNodeWithText("Thêm tài sản").performClick()
        assertEquals(1, addClicks)
    }

    @Test
    fun theCloseButtonLeavesTheScreen() {
        show(QuickUpdateUiState.Empty)

        composeRule.onNodeWithText("Cập nhật nhanh").assertExists()
        composeRule.onNodeWithContentDescription("Đóng").performClick()
        assertEquals(1, closeClicks)
    }
}
