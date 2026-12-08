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
class UnlockScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val calls = mutableListOf<String>()

    private fun show(state: UnlockUiState = UnlockUiState()) {
        composeRule.setContent {
            AhaTheme {
                UnlockScreen(
                    state,
                    onDigit = { calls += "digit:$it" },
                    onDelete = { calls += "delete" },
                    onBiometric = { calls += "fingerprint" },
                )
            }
        }
    }

    @Test
    fun showsTheTitleAndTheForgottenPinHintAndNoError() {
        show()

        composeRule.onNodeWithText("Nhập mã PIN để mở Aha").assertIsDisplayed()
        composeRule
            .onNodeWithText("Quên mã PIN? Xoá dữ liệu của Aha trong Cài đặt Android, rồi khôi phục từ file sao lưu.")
            .assertIsDisplayed()
        composeRule.onNodeWithText("Mã PIN không đúng.", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("5").assertIsEnabled()
    }

    @Test
    fun aWrongPinWithTriesLeftSaysHowManyRemain() {
        show(UnlockUiState(message = UnlockMessage.AttemptsLeft(1), errorCount = 4))

        composeRule.onNodeWithText("Mã PIN không đúng. Còn 1 lần thử.").assertIsDisplayed()
    }

    @Test
    fun afterTheFirstLockoutTheMessageIsJustWrong() {
        show(UnlockUiState(message = UnlockMessage.Wrong, errorCount = 6))

        composeRule.onNodeWithText("Mã PIN không đúng.").assertIsDisplayed()
    }

    @Test
    fun aLockoutShowsTheCountdownAndDimsThePad() {
        show(UnlockUiState(lockedSeconds = 30))

        composeRule.onNodeWithText("Nhập sai quá nhiều lần. Thử lại sau 0:30.").assertIsDisplayed()
        composeRule.onNodeWithText("5").assertIsNotEnabled()
        composeRule.onNodeWithContentDescription("Xoá số vừa nhập").assertIsNotEnabled()
    }

    @Test
    fun theCountdownIsWrittenMinutesAndSeconds() {
        show(UnlockUiState(lockedSeconds = 75))

        composeRule.onNodeWithText("Nhập sai quá nhiều lần. Thử lại sau 1:15.").assertIsDisplayed()
    }

    @Test
    fun theLockoutLineReplacesAnyWrongPinMessage() {
        show(UnlockUiState(message = UnlockMessage.Wrong, lockedSeconds = 30))

        composeRule.onNodeWithText("Mã PIN không đúng.").assertDoesNotExist()
        composeRule.onNodeWithText("Nhập sai quá nhiều lần. Thử lại sau 0:30.").assertIsDisplayed()
    }

    @Test
    fun thePadSendsDigits() {
        show()

        composeRule.onNodeWithText("3").performClick()

        assertEquals(listOf("digit:3"), calls)
    }

    @Test
    fun theFingerprintKeyIsInTheBottomLeftOfThePadWhenOffered() {
        show(UnlockUiState(biometricAvailable = true))

        composeRule.onNodeWithContentDescription("Mở bằng vân tay").assertIsDisplayed().performClick()

        assertEquals(listOf("fingerprint"), calls)
    }

    @Test
    fun noFingerprintKeyWhenNotOffered() {
        show(UnlockUiState(biometricAvailable = false))

        composeRule.onNodeWithContentDescription("Mở bằng vân tay").assertDoesNotExist()
    }

    @Test
    fun aLockoutHidesTheFingerprintKey() {
        show(UnlockUiState(biometricAvailable = true, lockedSeconds = 30))

        composeRule.onNodeWithContentDescription("Mở bằng vân tay").assertDoesNotExist()
    }
}
