package com.aha.wealth.presentation.lock

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.aha.wealth.core.designsystem.AhaTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class SetPinScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val calls = mutableListOf<String>()

    private fun show(state: SetPinUiState = SetPinUiState()) {
        composeRule.setContent {
            AhaTheme {
                SetPinScreen(
                    state = state,
                    onDigit = { calls += "digit:$it" },
                    onDelete = { calls += "delete" },
                    onReset = { calls += "reset" },
                    onFingerprintLater = { calls += "later" },
                    onFingerprintEnable = { calls += "enable" },
                )
            }
        }
    }

    @Test
    fun theFirstStepAsksForAPinAndHasNoResetButton() {
        show()

        composeRule.onNodeWithText("Đặt mã PIN").assertIsDisplayed()
        composeRule.onNodeWithText("Mã PIN 6 số dùng để mở Aha.").assertIsDisplayed()
        composeRule.onNodeWithText("Đặt lại").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Đã nhập 0 trên 6 số").assertIsDisplayed()
    }

    @Test
    fun theConfirmStepAsksToTypeItAgainAndOffersReset() {
        show(SetPinUiState(step = SetPinStep.CONFIRM, entered = 2))

        composeRule.onNodeWithText("Nhập lại mã PIN").assertIsDisplayed()
        composeRule.onNodeWithText("Nhập lại để chắc bạn nhớ đúng.").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Đã nhập 2 trên 6 số").assertIsDisplayed()

        composeRule.onNodeWithText("Đặt lại").performClick()
        assertEquals(listOf("reset"), calls)
    }

    @Test
    fun aMismatchShowsTheErrorUnderTheDots() {
        show(SetPinUiState(mismatch = true, errorCount = 1))

        composeRule.onNodeWithText("Hai lần nhập không khớp. Đặt lại mã PIN.").assertIsDisplayed()
    }

    @Test
    fun withoutAMismatchThereIsNoErrorText() {
        show()

        composeRule.onNodeWithText("Hai lần nhập không khớp. Đặt lại mã PIN.").assertDoesNotExist()
    }

    @Test
    fun thePadSendsDigitsAndDelete() {
        show()

        composeRule.onNodeWithText("7").performClick()
        composeRule.onNodeWithContentDescription("Xoá số vừa nhập").performClick()

        assertEquals(listOf("digit:7", "delete"), calls)
    }

    @Test
    fun theFingerprintQuestionHasItsTextAndTwoAnswers() {
        show(SetPinUiState(offerFingerprint = true))

        composeRule.onNodeWithText("Mở bằng vân tay?").assertIsDisplayed()
        composeRule.onNodeWithText("Lần sau bạn có thể mở Aha bằng vân tay thay cho mã PIN.").assertIsDisplayed()

        composeRule.onNodeWithText("Để sau").performClick()
        composeRule.onNodeWithText("Bật").performClick()

        assertEquals(listOf("later", "enable"), calls)
    }

    @Test
    fun noFingerprintQuestionUnlessItIsOffered() {
        show()

        composeRule.onNodeWithText("Mở bằng vân tay?").assertDoesNotExist()
    }
}
