package com.aha.wealth.presentation.asset.detail

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.aha.wealth.domain.transaction.CashFlow
import com.aha.wealth.domain.transaction.TransactionRow
import com.aha.wealth.domain.transaction.TransactionType
import com.aha.wealth.domain.transaction.testTransaction
import com.aha.wealth.testing.AmountsVisible
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class AssetTransactionsCardTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val opened = mutableListOf<String>()
    private var seeAll = 0

    private fun deposit(id: String) =
        TransactionRow(
            testTransaction(TransactionType.DEPOSIT, "1000000", id = id, assetId = "fund-b"),
            assetName = "Quỹ mở B",
            unit = null,
            platformName = "Vietcombank",
            targetName = null,
            cashFlow = CashFlow.IN,
        )

    private fun show(rows: List<TransactionRow>) =
        composeRule.setContent {
            AmountsVisible { AssetTransactionsCard(rows, onOpen = { opened += it }, onSeeAll = { seeAll++ }) }
        }

    @Test
    fun rowsReadAsInTheHistoryAndOpenTheirDetail() {
        show(listOf(deposit("a"), deposit("b")))

        composeRule.onNodeWithText("Giao dịch").assertIsDisplayed()
        assertEquals(2, composeRule.onAllNodesWithText("Nạp tiền · Quỹ mở B").fetchSemanticsNodes().size)
        composeRule.onAllNodesWithText("Nạp tiền · Quỹ mở B")[1].performClick()
        composeRule.onNodeWithText("Xem tất cả").performClick()

        assertEquals(listOf("b"), opened)
        assertEquals(1, seeAll)
    }

    @Test
    fun anAssetWithoutTransactionsStillShowsTheCard() {
        show(emptyList())

        composeRule.onNodeWithText("Giao dịch").assertIsDisplayed()
        composeRule.onNodeWithText("Chưa có giao dịch nào.").assertIsDisplayed()
        composeRule.onNodeWithText("Xem tất cả").assertDoesNotExist()
    }
}
