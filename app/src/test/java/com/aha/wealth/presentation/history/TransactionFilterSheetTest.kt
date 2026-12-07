package com.aha.wealth.presentation.history

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.aha.wealth.domain.asset.testPlatform
import com.aha.wealth.domain.transaction.TransactionQuery
import com.aha.wealth.domain.transaction.TransactionType
import com.aha.wealth.testing.AmountsVisible
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class TransactionFilterSheetTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val types = mutableListOf<TransactionType?>()
    private val platforms = mutableListOf<String?>()
    private var resets = 0
    private var done = 0

    private fun show(query: TransactionQuery = TransactionQuery()) =
        composeRule.setContent {
            AmountsVisible {
                TransactionFilterContent(
                    query = query,
                    platforms = listOf(testPlatform("tcbs", "TCBS"), testPlatform()),
                    count = 4,
                    actions =
                        TransactionFilterActions(
                            onTypeChange = { types += it },
                            onPlatformChange = { platforms += it },
                            onReset = { resets++ },
                            onDone = { done++ },
                        ),
                )
            }
        }

    @Test
    fun everyTypeAndEveryPlatformWithTransactionsCanBePicked() {
        show()

        composeRule.onNodeWithText("Lọc giao dịch").assertIsDisplayed()
        composeRule.onNodeWithText("Loại giao dịch").assertIsDisplayed()
        composeRule.onNodeWithText("Mua").performClick()
        composeRule.onNodeWithText("Nhận cổ tức").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("TCBS").performScrollTo().performClick()

        assertEquals(listOf<TransactionType?>(TransactionType.BUY), types)
        assertEquals(listOf<String?>("tcbs"), platforms)
    }

    @Test
    fun allClearsAChoice() {
        show(TransactionQuery(type = TransactionType.BUY, platformId = "vcb"))

        composeRule.onNodeWithText("Mua").assertIsSelected()
        composeRule.onNodeWithText("Vietcombank").assertIsSelected()
        composeRule.onAllNodesWithText("Tất cả")[0].performClick()

        assertEquals(listOf<TransactionType?>(null), types)
    }

    @Test
    fun resetAndShowCloseTheChoices() {
        show()

        composeRule.onNodeWithText("Đặt lại").performScrollTo().performClick()
        composeRule.onNodeWithText("Xem 4 giao dịch").performScrollTo().performClick()

        assertEquals(1, resets)
        assertEquals(1, done)
    }
}
