package com.aha.wealth.presentation.asset.form

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.aha.wealth.core.designsystem.AhaTheme
import com.aha.wealth.core.designsystem.AmountKeypadHost
import com.aha.wealth.core.designsystem.AmountKeypadState
import com.aha.wealth.core.designsystem.AmountVisibility
import com.aha.wealth.core.designsystem.LocalAmountKeypad
import com.aha.wealth.core.designsystem.LocalAmountVisibility
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class AmountTextFieldTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var first by mutableStateOf("")
    private var second by mutableStateOf("")
    private lateinit var keypad: AmountKeypadState

    private fun show(initial: String = "") {
        first = initial
        composeRule.setContent {
            AhaTheme {
                AmountKeypadHost(Modifier.fillMaxSize()) {
                    keypad = LocalAmountKeypad.current!!
                    Column {
                        AssetTextField(
                            value = first,
                            onValueChange = { first = it },
                            label = "Số tiền",
                            error = null,
                            numeric = NumericInput.AMOUNT,
                        )
                        AssetTextField(
                            value = second,
                            onValueChange = { second = it },
                            label = "Phí",
                            error = null,
                            numeric = NumericInput.AMOUNT,
                        )
                    }
                }
            }
        }
    }

    private fun field(label: String) = composeRule.onNode(hasSetTextAction() and hasText(label))

    private fun shown(text: String) = composeRule.onNode(hasSetTextAction() and hasText(text))

    private fun key(text: String): SemanticsNodeInteraction =
        composeRule.onNode((hasText(text) or hasContentDescription(text)) and hasClickAction() and !hasSetTextAction())

    private fun press(vararg keys: String) = keys.forEach { key(it).performClick() }

    @Test
    fun typingOnTheKeypadShowsTheExpressionWithAPreviewAndSendsTheResult() {
        show()
        field("Số tiền").performClick()

        press("1", "2", "000", "000", "cộng", "3", "5", "0", "000")

        shown("12.000.000 + 350.000").assertExists()
        composeRule.onNodeWithText("= 12.350.000\u00A0₫").assertIsDisplayed()
        assertEquals("12350000", first)
    }

    @Test
    fun aFieldThatAlreadyHoldsANumberIsTypedOnto() {
        show(initial = "5000000")
        field("Số tiền").performClick()

        press("cộng", "2", "000", "000")

        shown("5.000.000 + 2.000.000").assertExists()
        assertEquals("7000000", first)
    }

    @Test
    fun equalsReplacesTheExpressionWithItsRoundedResultAndKeepsTheKeypadOpen() {
        show()
        field("Số tiền").performTextInput("100000÷3")

        press("bằng")

        shown("33.333").assertExists()
        assertEquals("33333", first)
        key("Xong").assertIsDisplayed()
    }

    @Test
    fun doneCommitsAndClosesTheKeypad() {
        show()
        field("Số tiền").performTextInput("100000+50000×2")

        press("Xong")

        shown("200.000").assertExists()
        assertEquals("200000", first)
        composeRule.onNodeWithText("Xong").assertDoesNotExist()
    }

    @Test
    fun leavingTheFieldCommitsIt() {
        show()
        field("Số tiền").performTextInput("5+5")

        field("Phí").performClick()

        shown("10").assertExists()
        assertEquals("10", first)
    }

    @Test
    fun dividingByZeroKeepsTheExpressionShowsAnErrorAndStopsASave() {
        show()
        field("Số tiền").performTextInput("100000")
        field("Số tiền").performTextInput("÷0")

        press("Xong")

        shown("100.000 ÷ 0").assertExists()
        composeRule.onNodeWithText("Không chia được cho 0.").assertIsDisplayed()
        assertEquals("100000", first)
        assertFalse(composeRule.runOnIdle { keypad.commitAll() })
    }

    @Test
    fun aNegativeResultReachesTheViewModelWithItsSignAndTheExpressionStays() {
        show()
        field("Số tiền").performTextInput("50-100")

        press("Xong")

        shown("50 − 100").assertExists()
        assertEquals("-50", first)
    }

    @Test
    fun aResultOverFifteenDigitsIsTooLarge() {
        show()
        field("Số tiền").performTextInput("999999999999999+1")

        press("Xong")

        composeRule.onNodeWithText("Số tiền quá lớn.").assertIsDisplayed()
    }

    @Test
    fun aValueChangedByTheViewModelReplacesTheExpression() {
        show()
        field("Số tiền").performTextInput("1+2")

        composeRule.runOnIdle { first = "777" }

        shown("777").assertExists()
    }

    @Test
    fun commitAllWorksOutEveryFieldBeforeASave() {
        show()
        field("Số tiền").performTextInput("2×3")

        val committed = composeRule.runOnIdle { keypad.commitAll() }

        assertEquals(true, committed)
        shown("6").assertExists()
        assertEquals("6", first)
    }

    @Test
    fun whileAmountsAreHiddenTheFieldAndItsPreviewShowRealNumbers() {
        composeRule.setContent {
            AhaTheme {
                CompositionLocalProvider(LocalAmountVisibility provides AmountVisibility.HIDDEN) {
                    AmountKeypadHost(Modifier.fillMaxSize()) {
                        AssetTextField(
                            value = first,
                            onValueChange = { first = it },
                            label = "Số tiền",
                            error = null,
                            numeric = NumericInput.AMOUNT,
                        )
                    }
                }
            }
        }

        field("Số tiền").performTextInput("1000+2000")

        shown("1.000 + 2.000").assertExists()
        composeRule.onNodeWithText("= 3.000\u00A0₫").assertIsDisplayed()
    }

    @Test
    fun aMoneyFieldOutsideAKeypadHostFailsFast() {
        assertThrows(IllegalStateException::class.java) {
            composeRule.setContent {
                AhaTheme {
                    AssetTextField(
                        value = "",
                        onValueChange = {},
                        label = "Số tiền",
                        error = null,
                        numeric = NumericInput.AMOUNT,
                    )
                }
            }
        }
    }
}
