package com.aha.wealth.presentation.history

import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.aha.wealth.core.designsystem.AhaSize
import com.aha.wealth.core.designsystem.AhaTheme
import com.aha.wealth.domain.transaction.CashFlow
import com.aha.wealth.domain.transaction.TransactionHistory
import com.aha.wealth.domain.transaction.TransactionMonth
import com.aha.wealth.domain.transaction.TransactionPeriod
import com.aha.wealth.domain.transaction.TransactionQuery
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
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class HistoryScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val searches = mutableListOf<String>()
    private val edited = mutableListOf<String>()
    private var canceledShown = 0
    private var assetCleared = 0
    private val periods = mutableListOf<TransactionPeriod>()
    private var cleared = 0

    private val actions =
        HistoryActions(
            onSearchChange = { searches += it },
            onPeriodChange = { periods += it },
            onClearAll = { cleared++ },
            onEdit = { edited += it },
            onCanceledShown = { canceledShown++ },
            onClearAsset = { assetCleared++ },
        )

    private val december =
        TransactionMonth(
            month = YearMonth.of(2026, 12),
            deposits = BigDecimal("20000000"),
            withdrawals = BigDecimal("1000000"),
            rows =
                listOf(
                    TransactionRow(
                        testTransaction(
                            TransactionType.TRANSFER,
                            "20000000",
                            id = "transfer",
                            assetId = "vcb-cash",
                            counterAssetId = "fund-b",
                            note = "Góp quỹ",
                        ),
                        assetName = "Tài khoản Vietcombank",
                        unit = null,
                        platformName = "Vietcombank",
                        targetName = "Quỹ mở B",
                        cashFlow = CashFlow.IN,
                    ),
                    TransactionRow(
                        testTransaction(TransactionType.WITHDRAW, "1000000", id = "withdraw", assetId = "vcb-cash"),
                        assetName = "Tài khoản Vietcombank",
                        unit = null,
                        platformName = "Vietcombank",
                        targetName = null,
                        cashFlow = CashFlow.OUT,
                    ),
                    TransactionRow(
                        testTransaction(
                            TransactionType.BUY,
                            "9013500",
                            id = "buy",
                            date = LocalDate.of(2026, 12, 3),
                            status = TransactionStatus.CANCELED,
                        ),
                        assetName = "FPT",
                        unit = null,
                        platformName = "TCBS",
                        targetName = null,
                        cashFlow = CashFlow.NONE,
                    ),
                ),
        )

    private fun loaded(
        months: List<TransactionMonth> = listOf(december),
        hasAny: Boolean = months.isNotEmpty(),
        query: TransactionQuery = TransactionQuery(),
    ) = HistoryUiState.Loaded(TransactionHistory(months, emptyList(), hasAny), query)

    private fun show(
        state: HistoryUiState,
        search: String = "",
        canceled: Boolean = false,
    ) = composeRule.setContent { AmountsVisible { HistoryScreen(state, search, actions, canceled = canceled) } }

    @Test
    fun aNewInstallSaysThereAreNoTransactionsYet() {
        show(loaded(emptyList()))

        composeRule.onNodeWithText("Chưa có giao dịch nào").assertIsDisplayed()
        composeRule
            .onNodeWithText("Giao dịch là tuỳ chọn. Ghi từ chi tiết tài sản hoặc nút + ở Tổng quan.")
            .assertIsDisplayed()
    }

    @Test
    fun aMonthShowsItsDepositsAndWithdrawals() {
        show(loaded())

        composeRule.onNodeWithText("Tháng 12/2026").assertIsDisplayed()
        composeRule.onNodeWithText("Nạp +20.000.000 ₫ · Rút −1.000.000 ₫").assertIsDisplayed()
    }

    @Test
    fun aTransferReadsFromSourceToTargetAndCountsAsADeposit() {
        show(loaded())

        composeRule.onNodeWithText("Chuyển nội bộ · Tài khoản Vietcombank → Quỹ mở B").assertIsDisplayed()
        composeRule.onNodeWithText("06/12 · Góp quỹ").assertIsDisplayed()
        composeRule.onNodeWithText("+20.000.000 ₫").assertIsDisplayed()
    }

    @Test
    fun aWithdrawalIsSignedMinusAndAnInternalBuyHasNoSign() {
        show(loaded())

        composeRule.onNodeWithText("Rút tiền · Tài khoản Vietcombank").assertIsDisplayed()
        composeRule.onNodeWithText("−1.000.000 ₫").assertIsDisplayed()
        composeRule.onNodeWithText("Mua · FPT").assertIsDisplayed()
        composeRule.onNodeWithText("9.013.500 ₫").assertIsDisplayed()
        composeRule.onNodeWithText("03/12").assertIsDisplayed()
    }

    @Test
    fun aCanceledTransactionIsLabelled() {
        show(loaded())

        composeRule.onNodeWithText("Đã huỷ").assertIsDisplayed()
    }

    @Test
    fun nothingMatchingOffersToClearTheSearchAndFilters() {
        show(loaded(emptyList(), hasAny = true, query = TransactionQuery(text = "abc")), search = "abc")

        composeRule.onNodeWithText("Không có giao dịch phù hợp").assertIsDisplayed()
        composeRule.onNodeWithText("Xoá tìm kiếm và bộ lọc").performClick()

        assertEquals(1, cleared)
    }

    @Test
    fun typingSearchesAndAPeriodChipPicksThePeriod() {
        show(loaded())

        composeRule.onNodeWithText("3 tháng").assertIsSelected()
        composeRule.onNodeWithContentDescription("Tìm giao dịch").performTextInput("fpt")
        composeRule.onNodeWithText("Năm nay").performClick()

        assertEquals(listOf("fpt"), searches)
        assertEquals(listOf(TransactionPeriod.THIS_YEAR), periods)
    }

    @Test
    fun hiddenAmountsStayHidden() {
        composeRule.setContent { AhaTheme { HistoryScreen(loaded(), "", actions) } }

        composeRule.onNodeWithText("Chuyển nội bộ · Tài khoản Vietcombank → Quỹ mở B").assertIsDisplayed()
        composeRule.assertNoAmountShown()
    }

    @Test
    fun theFilterButtonCountsTheChoicesAndOpensTheSheet() {
        show(loaded(query = TransactionQuery(type = TransactionType.BUY)))

        composeRule.onNodeWithText("Lọc · 1").performClick()

        composeRule.onNodeWithText("Lọc giao dịch").assertIsDisplayed()
        composeRule.onNodeWithText("Xem 3 giao dịch").assertIsDisplayed()
    }

    @Test
    fun theFilterButtonAnnouncesHowManyChoicesAreOn() {
        show(loaded(query = TransactionQuery(type = TransactionType.BUY)))

        composeRule.onNodeWithContentDescription("Lọc giao dịch, đang bật 1").assertIsDisplayed()
    }

    @Test
    fun theFilterButtonSaysNothingAboutChoicesWhenNoneAreOn() {
        show(loaded())

        composeRule.onNodeWithContentDescription("Lọc giao dịch").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Lọc giao dịch, đang bật 0").assertDoesNotExist()
    }

    @Test
    fun theEmptySearchShowsItsHintAndTheFieldIsStillNamedForScreenReaders() {
        show(loaded())

        composeRule.onNodeWithText("Tài sản, ghi chú").assertIsDisplayed()
        composeRule.onNodeWithText("Tìm giao dịch").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Tìm giao dịch").assertIsDisplayed()
    }

    @Test
    fun theSearchFieldAndTheFilterButtonAreAsTallAsAnInput() {
        show(loaded())

        composeRule.onNodeWithContentDescription("Tìm giao dịch").assertHeightIsEqualTo(AhaSize.inputHeight)
        composeRule.onNodeWithContentDescription("Lọc giao dịch").assertHeightIsEqualTo(AhaSize.inputHeight)
    }

    @Test
    fun theFilterButtonShowsTheFilterIcon() {
        show(loaded())

        composeRule.onNodeWithTag(HISTORY_FILTER_ICON_TAG, useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun aRowOpensItsDetailAndEditGoesToTheForm() {
        show(loaded())

        composeRule.onNodeWithText("Rút tiền · Tài khoản Vietcombank").performClick()
        composeRule.onNodeWithText("Rút khỏi phần đầu tư").assertIsDisplayed()
        composeRule.onNodeWithText("Sửa").performClick()

        assertEquals(listOf("withdraw"), edited)
        composeRule.onNodeWithText("Rút khỏi phần đầu tư").assertDoesNotExist()
    }

    @Test
    fun aCancelIsConfirmedWithASnackbar() {
        show(loaded(), canceled = true)

        composeRule.onNodeWithText("Đã huỷ giao dịch").assertIsDisplayed()
        composeRule.waitUntil(timeoutMillis = 10_000) { canceledShown == 1 }
    }

    @Test
    fun anAssetChipNamesTheAssetAndCanBeRemoved() {
        val query = TransactionQuery(period = TransactionPeriod.ALL, assetId = "vcb-cash")
        show(
            HistoryUiState.Loaded(
                TransactionHistory(listOf(december), emptyList(), true),
                query,
                "Tài khoản Vietcombank",
            ),
        )

        composeRule.onNodeWithText("Tài sản: Tài khoản Vietcombank").assertIsDisplayed()
        composeRule.onNodeWithText("Tất cả").assertIsSelected()
        composeRule.onNodeWithContentDescription("Bỏ lọc tài sản").performClick()

        assertEquals(1, assetCleared)
    }
}
