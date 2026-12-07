package com.aha.wealth.presentation.history

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.aha.wealth.core.designsystem.AhaTheme
import com.aha.wealth.domain.asset.AssetUnit
import com.aha.wealth.domain.transaction.CashFlow
import com.aha.wealth.domain.transaction.TransactionRow
import com.aha.wealth.domain.transaction.TransactionStatus
import com.aha.wealth.domain.transaction.TransactionType
import com.aha.wealth.domain.transaction.testTransaction
import com.aha.wealth.testing.AmountsVisible
import com.aha.wealth.testing.assertNoAmountShown
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class TransactionDetailSheetTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val edited = mutableListOf<String>()
    private val canceled = mutableListOf<String>()

    private fun buy(
        status: TransactionStatus = TransactionStatus.ACTIVE,
        cashFlow: CashFlow = CashFlow.NONE,
    ) = TransactionRow(
        testTransaction(
            TransactionType.BUY,
            "9013500",
            id = "buy",
            date = LocalDate.of(2026, 12, 3),
            quantity = "100",
            unitPrice = "90000",
            fee = "13500",
            costDelta = "9013500",
            note = "Mua thêm",
            status = status,
        ),
        assetName = "FPT",
        unit = AssetUnit.SHARE,
        platformName = "TCBS",
        targetName = null,
        cashFlow = cashFlow,
    )

    private fun show(row: TransactionRow) =
        composeRule.setContent {
            AmountsVisible { TransactionDetailContent(row, onEdit = { edited += it }, onCancel = { canceled += it }) }
        }

    private fun text(value: String) = composeRule.onNodeWithText(value).assertIsDisplayed()

    @Test
    fun aBuyShowsItsTradeAndHowItCounts() {
        show(buy())

        text("Mua")
        text("03/12/2026")
        text("FPT")
        text("TCBS")
        text("100 cổ phiếu")
        text("90.000 ₫")
        text("13.500 ₫")
        text("9.013.500 ₫")
        text("Không tính là nạp/rút")
        text("Giá vốn")
        text("+9.013.500 ₫")
        text("Mua thêm")
    }

    @Test
    fun aBuyWithNewMoneyCountsAsADeposit() {
        show(buy(cashFlow = CashFlow.IN))

        text("Nạp vào phần đầu tư")
    }

    @Test
    fun aDepositHasNoTradeLinesAndLeavesTheCostAlone() {
        show(
            TransactionRow(
                testTransaction(TransactionType.DEPOSIT, "10000000", assetId = "vcb-cash"),
                assetName = "Tài khoản Vietcombank",
                unit = null,
                platformName = "Vietcombank",
                targetName = null,
                cashFlow = CashFlow.IN,
            ),
        )

        text("Nạp tiền")
        text("Không đổi")
        composeRule.onNodeWithText("Số lượng").assertDoesNotExist()
        composeRule.onNodeWithText("Ghi chú").assertDoesNotExist()
    }

    @Test
    fun editOpensTheTransaction() {
        show(buy())

        composeRule.onNodeWithText("Sửa").performClick()

        assertEquals(listOf("buy"), edited)
    }

    @Test
    fun cancelingAsksFirst() {
        show(buy())

        composeRule.onNodeWithText("Huỷ giao dịch").performClick()
        text("Huỷ giao dịch này?")
        text(
            "Báo cáo dòng tiền và giá vốn sẽ tính lại. Giá trị hiện tại của tài sản không đổi. " +
                "Giao dịch vẫn hiện trong lịch sử với nhãn \"Đã huỷ\".",
        )
        composeRule.onNodeWithText("Giữ lại").performClick()
        assertEquals(emptyList<String>(), canceled)

        composeRule.onNodeWithText("Huỷ giao dịch").performClick()
        composeRule.onNode(hasText("Huỷ giao dịch") and hasAnyAncestor(isDialog())).performClick()

        assertEquals(listOf("buy"), canceled)
    }

    @Test
    fun aCanceledTransactionSaysSoAndOffersNothing() {
        show(buy(status = TransactionStatus.CANCELED))

        text("Giao dịch đã huỷ, không còn tính vào báo cáo và giá vốn.")
        composeRule.onNodeWithText("Sửa").assertDoesNotExist()
        composeRule.onNodeWithText("Huỷ giao dịch").assertDoesNotExist()
    }

    @Test
    fun hiddenAmountsStayHidden() {
        composeRule.setContent { AhaTheme { TransactionDetailContent(buy(), onEdit = {}, onCancel = {}) } }

        text("Mua thêm")
        composeRule.assertNoAmountShown()
    }
}
