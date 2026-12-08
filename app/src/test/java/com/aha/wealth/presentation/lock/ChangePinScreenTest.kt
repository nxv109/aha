package com.aha.wealth.presentation.lock

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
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
class ChangePinScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val calls = mutableListOf<String>()

    private fun show(state: ChangePinUiState = ChangePinUiState()) {
        composeRule.setContent {
            AhaTheme {
                ChangePinScreen(
                    state = state,
                    onBack = { calls += "back" },
                    onDigit = { calls += "digit:$it" },
                    onDelete = { calls += "delete" },
                )
            }
        }
    }

    @Test
    fun theTopBarHasTheTitleAndABackButton() {
        show()

        composeRule.onNodeWithText("Đổi mã PIN").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Quay lại").performClick()

        assertEquals(listOf("back"), calls)
    }

    @Test
    fun theFirstStepAsksForTheCurrentPinWithNoErrorAndNoSubtitle() {
        show()

        composeRule.onNodeWithText("Nhập mã PIN hiện tại").assertIsDisplayed()
        composeRule.onNodeWithText("Mã PIN 6 số dùng để mở Aha.").assertDoesNotExist()
        composeRule.onNodeWithText("Mã PIN không đúng.", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("5").assertIsEnabled()
    }

    @Test
    fun aWrongCurrentPinSaysHowManyTriesRemain() {
        show(ChangePinUiState(message = UnlockMessage.AttemptsLeft(3), errorCount = 2))

        composeRule.onNodeWithText("Mã PIN không đúng. Còn 3 lần thử.").assertIsDisplayed()
    }

    @Test
    fun aLockoutCountsDownInPlaceAndDimsThePad() {
        show(ChangePinUiState(lockedSeconds = 30))

        composeRule.onNodeWithText("Nhập sai quá nhiều lần. Thử lại sau 0:30.").assertIsDisplayed()
        composeRule.onNodeWithText("5").assertIsNotEnabled()
        composeRule.onNodeWithContentDescription("Xoá số vừa nhập").assertIsNotEnabled()
    }

    @Test
    fun theNewPinStepHasItsTitleAndSubtitle() {
        show(ChangePinUiState(step = ChangePinStep.NEW))

        composeRule.onNodeWithText("Mã PIN mới").assertIsDisplayed()
        composeRule.onNodeWithText("Mã PIN 6 số dùng để mở Aha.").assertIsDisplayed()
    }

    @Test
    fun theConfirmStepAsksToTypeTheNewPinAgain() {
        show(ChangePinUiState(step = ChangePinStep.CONFIRM))

        composeRule.onNodeWithText("Nhập lại mã PIN mới").assertIsDisplayed()
        composeRule.onNodeWithText("Nhập lại để chắc bạn nhớ đúng.").assertIsDisplayed()
    }

    @Test
    fun aMismatchBringsTheNewPinStepBackWithTheMismatchError() {
        show(ChangePinUiState(step = ChangePinStep.NEW, mismatch = true, errorCount = 1))

        composeRule.onNodeWithText("Mã PIN mới").assertIsDisplayed()
        composeRule.onNodeWithText("Hai lần nhập không khớp. Đặt lại mã PIN.").assertIsDisplayed()
    }

    @Test
    fun thePadSendsDigits() {
        show()

        composeRule.onNodeWithText("7").performClick()

        assertEquals(listOf("digit:7"), calls)
    }
}
