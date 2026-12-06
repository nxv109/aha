package com.aha.wealth.core.designsystem

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.math.BigDecimal

/** F-009 H3, H6, H7: read-only amounts follow the hide setting; an amount being typed never does. */
@RunWith(RobolectricTestRunner::class)
class MoneyTextTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val amount = BigDecimal("1234567")

    private fun show(
        visibility: AmountVisibility,
        content: @Composable () -> Unit,
    ) = composeRule.setContent {
        AhaTheme { CompositionLocalProvider(LocalAmountVisibility provides visibility, content = content) }
    }

    @Test
    fun aHiddenAmountShowsTheMaskAndReadsAsHidden() {
        show(AmountVisibility.HIDDEN) { MoneyText(amount) }

        composeRule
            .onNode(hasText(MaskedAmount.TEXT) and hasContentDescription("Số tiền đã ẩn"))
            .assertIsDisplayed()
        composeRule.onNodeWithText("1.234.567 ₫").assertDoesNotExist()
    }

    @Test
    fun aShownAmountShowsTheNumber() {
        show(AmountVisibility.VISIBLE) { MoneyText(amount) }

        composeRule.onNodeWithText("1.234.567 ₫").assertIsDisplayed()
        composeRule.onNodeWithText(MaskedAmount.TEXT).assertDoesNotExist()
    }

    @Test
    fun anAmountBeingEnteredShowsTheNumberEvenWhenHidden() {
        show(AmountVisibility.HIDDEN) { MoneyText(amount, entered = true) }

        composeRule.onNodeWithText("1.234.567 ₫").assertIsDisplayed()
    }

    @Test
    fun theFormatterForTextFollowsTheSetting() {
        show(AmountVisibility.HIDDEN) {
            Text("Đã lưu giá trị ${rememberMoneyFormatter()(amount)}")
            Text("Giá trị mới ${rememberEnteredMoneyFormatter()(amount)}")
        }

        composeRule.onNodeWithText("Đã lưu giá trị ${MaskedAmount.TEXT}").assertIsDisplayed()
        composeRule.onNodeWithText("Giá trị mới 1.234.567 ₫").assertIsDisplayed()
    }

    @Test
    fun theFormatterForTextShowsTheNumberWhenShown() {
        show(AmountVisibility.VISIBLE) { Text("Đã lưu giá trị ${rememberMoneyFormatter()(amount)}") }

        composeRule.onNodeWithText("Đã lưu giá trị 1.234.567 ₫").assertIsDisplayed()
    }
}
