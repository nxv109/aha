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
class TurnOffLockScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val calls = mutableListOf<String>()

    private fun show(state: TurnOffLockUiState = TurnOffLockUiState()) {
        composeRule.setContent {
            AhaTheme {
                TurnOffLockScreen(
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

        composeRule.onNodeWithText("Tắt khoá ứng dụng").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Quay lại").performClick()

        assertEquals(listOf("back"), calls)
    }

    @Test
    fun itAsksForTheCurrentPinWithNoError() {
        show()

        composeRule.onNodeWithText("Nhập mã PIN hiện tại").assertIsDisplayed()
        composeRule.onNodeWithText("Mã PIN không đúng.", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("5").assertIsEnabled()
    }

    @Test
    fun aWrongPinSaysHowManyTriesRemain() {
        show(TurnOffLockUiState(message = UnlockMessage.AttemptsLeft(3), errorCount = 2))

        composeRule.onNodeWithText("Mã PIN không đúng. Còn 3 lần thử.").assertIsDisplayed()
    }

    @Test
    fun aLockoutCountsDownInPlaceAndDimsThePad() {
        show(TurnOffLockUiState(lockedSeconds = 30))

        composeRule.onNodeWithText("Nhập sai quá nhiều lần. Thử lại sau 0:30.").assertIsDisplayed()
        composeRule.onNodeWithText("5").assertIsNotEnabled()
        composeRule.onNodeWithContentDescription("Xoá số vừa nhập").assertIsNotEnabled()
    }

    @Test
    fun thePadSendsDigitsAndDelete() {
        show()

        composeRule.onNodeWithText("7").performClick()
        composeRule.onNodeWithContentDescription("Xoá số vừa nhập").performClick()

        assertEquals(listOf("digit:7", "delete"), calls)
    }
}
