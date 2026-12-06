package com.aha.wealth.presentation.quickupdate

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.aha.wealth.core.designsystem.AhaTheme
import com.aha.wealth.core.designsystem.MaskedAmount
import com.aha.wealth.domain.asset.testToday
import com.aha.wealth.domain.quickupdate.Progress
import com.aha.wealth.domain.quickupdate.QuickUpdateSummary
import com.aha.wealth.domain.quickupdate.RowChange
import com.aha.wealth.domain.quickupdate.RowEntry
import com.aha.wealth.domain.quickupdate.depositRow
import com.aha.wealth.domain.quickupdate.stockRow
import com.aha.wealth.testing.assertNoAmountShown
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.math.BigDecimal

/** F-009 on the quick update: last values and the result are hidden; what is being typed is not (H6). */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class QuickUpdateHideAmountsTest {
    @get:Rule
    val composeRule = createComposeRule()

    /** Nothing provides the setting, so amounts are hidden as before it is read (H2). */
    private fun showHidden(state: QuickUpdateUiState) =
        composeRule.setContent {
            AhaTheme { QuickUpdateScreen(state, QuickUpdateActions(onClose = {}, onAddAsset = {})) }
        }

    private fun editing(vararg rows: QuickUpdateRowState) =
        QuickUpdateUiState.Editing(
            testToday,
            listOf(QuickUpdateCardState("vcb", "Vietcombank", rows.toList())),
            Progress(0, rows.size),
        )

    @Test
    fun untouchedAndUnchangedRowsHideTheirLastValuesButKeepQuantitiesAndDates() {
        showHidden(
            editing(
                QuickUpdateRowState(stockRow("fpt"), RowEntry.Untouched, false),
                QuickUpdateRowState(depositRow("sav"), RowEntry.Unchanged, false),
            ),
        )

        composeRule.assertNoAmountShown()
        val mask = MaskedAmount.TEXT
        composeRule.onNodeWithText("Lần trước: $mask · 06/11/2026 · 1.000 cổ phiếu × $mask").assertExists()
        composeRule.onNodeWithText("Không đổi · $mask").assertExists()
    }

    @Test
    fun anEditedRowKeepsItsTypedNumbersItsNewValueAndItsChange() {
        showHidden(
            editing(
                QuickUpdateRowState(
                    stockRow("fpt"),
                    RowEntry.Edited("", "90000"),
                    false,
                    RowChange(BigDecimal("5000000"), BigDecimal("5.9"), false),
                    BigDecimal("90000000"),
                ),
            ),
        )

        composeRule.onNodeWithText("= 90.000.000 ₫").assertExists()
        composeRule.onNodeWithText("▲ +5.000.000 ₫ · +5,9%").assertExists()
    }

    @Test
    fun theResultHidesTheTotalsAndKeepsThePercent() {
        showHidden(
            QuickUpdateUiState.Saved(
                QuickUpdateSummary(testToday, 1, 1, BigDecimal("285000000"), BigDecimal("286000000")),
            ),
        )

        composeRule.assertNoAmountShown()
        composeRule.onNodeWithText("${MaskedAmount.TEXT} → ${MaskedAmount.TEXT}").assertExists()
        composeRule.onNodeWithText("▲ +0,4%").assertExists()
    }
}
