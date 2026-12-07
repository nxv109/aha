package com.aha.wealth.presentation.quickupdate

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.aha.wealth.core.designsystem.AhaTheme
import com.aha.wealth.domain.quickupdate.BigSwing
import com.aha.wealth.testing.AmountsVisible
import com.aha.wealth.testing.assertNoAmountShown
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.math.BigDecimal

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class BigSwingCardTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val calls = mutableListOf<String>()
    private val actions =
        BigSwingActions(
            onRecord = { calls += "record:${it.assetId}" },
            onUndo = { calls += "undo:$it" },
            onDismiss = { calls += "dismiss:$it" },
        )

    private val rise =
        BigSwing(
            "fund-b",
            "Quỹ mở B",
            BigDecimal("50000000"),
            BigDecimal("70000000"),
            BigDecimal("20000000"),
            BigDecimal("40.0"),
        )
    private val drop =
        BigSwing(
            "gold",
            "Vàng SJC",
            BigDecimal("50000000"),
            BigDecimal("30000000"),
            BigDecimal("-20000000"),
            BigDecimal("-40.0"),
        )

    private fun show(
        swings: List<BigSwing>,
        statuses: Map<String, SwingStatus> = emptyMap(),
    ) = composeRule.setContent { AmountsVisible { BigSwingCard(swings, statuses, actions) } }

    private fun text(value: String) = composeRule.onNodeWithText(value).assertIsDisplayed()

    @Test
    fun aRiseAsksToRecordADeposit() {
        show(listOf(rise))

        text("Giá trị thay đổi lớn")
        text("Có phải bạn nạp hoặc rút tiền? Ghi lại để báo cáo dòng tiền đúng.")
        text("Quỹ mở B")
        text("50.000.000 ₫ → 70.000.000 ₫ (+40,0%)")
        composeRule.onNodeWithText("Ghi nạp 20.000.000 ₫").performClick()
        composeRule.onNodeWithText("Không phải").performClick()

        assertEquals(listOf("record:fund-b", "dismiss:fund-b"), calls)
    }

    @Test
    fun aDropAsksToRecordAWithdrawal() {
        show(listOf(drop))

        text("50.000.000 ₫ → 30.000.000 ₫ (−40,0%)")
        text("Ghi rút 20.000.000 ₫")
    }

    @Test
    fun aRecordedRowSaysSoAndCanBeUndone() {
        show(
            listOf(rise, drop),
            mapOf("fund-b" to SwingStatus.Recorded("tx-1"), "gold" to SwingStatus.Recorded("tx-2")),
        )

        text("Đã ghi nạp 20.000.000 ₫")
        text("Đã ghi rút 20.000.000 ₫")
        composeRule.onAllNodesWithText("Hoàn tác")[0].performClick()

        assertEquals(listOf("undo:fund-b"), calls)
    }

    @Test
    fun aDismissedRowGoesAndNoRowsMeansNoCard() {
        show(listOf(rise, drop), mapOf("fund-b" to SwingStatus.Dismissed, "gold" to SwingStatus.Dismissed))

        composeRule.onNodeWithText("Giá trị thay đổi lớn").assertDoesNotExist()
    }

    @Test
    fun hiddenAmountsAreMaskedButThePercentStays() {
        composeRule.setContent { AhaTheme { BigSwingCard(listOf(rise), emptyMap(), actions) } }

        text("Quỹ mở B")
        composeRule.onNodeWithText("(+40,0%)", substring = true).assertIsDisplayed()
        composeRule.assertNoAmountShown()
    }
}
