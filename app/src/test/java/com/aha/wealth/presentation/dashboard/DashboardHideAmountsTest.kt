package com.aha.wealth.presentation.dashboard

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.aha.wealth.core.designsystem.AhaTheme
import com.aha.wealth.core.designsystem.AmountVisibility
import com.aha.wealth.core.designsystem.LocalAmountVisibility
import com.aha.wealth.core.designsystem.MaskedAmount
import com.aha.wealth.domain.asset.AssetGroup
import com.aha.wealth.domain.asset.AssetListItem
import com.aha.wealth.domain.asset.defaultCategory
import com.aha.wealth.domain.dashboard.Dashboard
import com.aha.wealth.domain.dashboard.DashboardSample
import com.aha.wealth.domain.dashboard.TotalChange
import com.aha.wealth.testing.assertNoAmountShown
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.math.BigDecimal

/** F-009 on S0: the eye button, and what the total card and the allocation show while amounts are hidden. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class DashboardHideAmountsTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val day5 = DashboardSample.day(5)
    private val hideRequests = mutableListOf<Boolean>()

    private val dashboard =
        Dashboard(
            total = BigDecimal("315000000"),
            lastValuationDate = day5,
            byCategory =
                listOf(
                    AssetGroup(
                        defaultCategory("deposit"),
                        listOf(
                            AssetListItem(DashboardSample.saving, DashboardSample.valuations.first(), "Vietcombank"),
                        ),
                        BigDecimal("200000000"),
                        BigDecimal("63.5"),
                    ),
                ),
            byPlatform = emptyList(),
            hasStoppedOnly = false,
            change = TotalChange(BigDecimal("5000000"), BigDecimal("1.6"), day5),
        )

    private fun show(
        visibility: AmountVisibility,
        state: DashboardUiState = DashboardUiState.Content(dashboard),
    ) = composeRule.setContent {
        AhaTheme {
            CompositionLocalProvider(LocalAmountVisibility provides visibility) {
                DashboardScreen(state = state, onAddAsset = {}, onHideAmounts = { hideRequests += it })
            }
        }
    }

    @Test
    fun hiddenAmountsLeaveTheSharesDatesAndChangePercent() {
        show(AmountVisibility.HIDDEN)

        composeRule.assertNoAmountShown()
        composeRule.onNodeWithText("Cập nhật 05/12/2026").assertIsDisplayed()
        composeRule.onNodeWithText("63,5%", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("▲ +1,6% so với trước lần cập nhật nhanh 05/12/2026").assertIsDisplayed()
        // The total and the deposit row.
        composeRule.onAllNodesWithText(MaskedAmount.TEXT).assertCountEquals(2)
    }

    @Test
    fun aHiddenChangeWithNoPercentKeepsOnlyItsArrow() {
        show(
            AmountVisibility.HIDDEN,
            DashboardUiState.Content(dashboard.copy(change = TotalChange(BigDecimal("100"), null, day5))),
        )

        composeRule.onNodeWithText("▲ so với trước lần cập nhật nhanh 05/12/2026").assertIsDisplayed()
    }

    @Test
    fun whileShownTheOpenEyeHidesTheAmounts() {
        show(AmountVisibility.VISIBLE)

        composeRule.onNodeWithText("315.000.000 ₫").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Ẩn số tiền").assertIsOff().performClick()

        assertEquals(listOf(true), hideRequests)
    }

    @Test
    fun whileHiddenTheCrossedEyeShowsTheAmounts() {
        show(AmountVisibility.HIDDEN)

        composeRule.onNodeWithContentDescription("Hiện số tiền").assertIsOn().performClick()

        assertEquals(listOf(false), hideRequests)
    }

    @Test
    fun theEyeSitsLeftOfTheGearAndIsThereWithNoAssetToo() {
        show(AmountVisibility.VISIBLE, DashboardUiState.Empty(stoppedOnly = false))

        val eye = composeRule.onNodeWithContentDescription("Ẩn số tiền").fetchSemanticsNode().boundsInRoot
        val gear = composeRule.onNodeWithContentDescription("Cài đặt").fetchSemanticsNode().boundsInRoot
        assertTrue(eye.right <= gear.left)
    }
}
