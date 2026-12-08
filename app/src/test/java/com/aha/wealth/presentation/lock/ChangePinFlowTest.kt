package com.aha.wealth.presentation.lock

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.aha.wealth.MainActivity
import com.aha.wealth.domain.lock.DeviceSettings
import com.aha.wealth.domain.lock.SetPinUseCase
import com.aha.wealth.domain.lock.VerifyPinUseCase
import com.aha.wealth.domain.lock.VerifyResult
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import javax.inject.Inject

/** F-018 L3 through `MainActivity`: Settings → Đổi mã PIN → three PIN entries → back on Settings with a snackbar. */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(application = HiltTestApplication::class, qualifiers = "w411dp-h891dp-xxhdpi")
class ChangePinFlowTest {
    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Inject lateinit var setPin: SetPinUseCase

    @Inject lateinit var verifyPin: VerifyPinUseCase

    @Inject lateinit var settings: DeviceSettings

    @Before
    fun givenAPin() {
        hiltRule.inject()
        runBlocking { setPin("123456") }
    }

    private fun waitFor(matcher: SemanticsMatcher) =
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(matcher, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }

    private fun typePin(pin: String) = pin.forEach { composeRule.onNodeWithText("$it").performClick() }

    private fun openChangePin() {
        waitFor(hasContentDescription("Cài đặt"))
        composeRule.onNodeWithContentDescription("Cài đặt").performClick()
        waitFor(hasText("Đổi mã PIN"))
        composeRule.onNodeWithText("Đổi mã PIN").performClick()
        waitFor(hasText("Nhập mã PIN hiện tại"))
    }

    @Test
    fun changingThePinReturnsToSettingsWithTheSnackbarAndTheOldPinNoLongerWorks() {
        openChangePin()

        typePin("123456")
        waitFor(hasText("Mã PIN mới"))
        typePin("654321")
        waitFor(hasText("Nhập lại mã PIN mới"))
        typePin("654321")

        waitFor(hasText("Đã đổi mã PIN"))
        composeRule.onNodeWithText("Bảo mật").assertExists()
        runBlocking {
            assertTrue(verifyPin("123456") is VerifyResult.Wrong)
            assertEquals(VerifyResult.Success, verifyPin("654321"))
        }
    }

    @Test
    fun aWrongCurrentPinStaysOnTheScreenAndBackLeavesWithoutAChange() {
        openChangePin()

        typePin("000000")
        waitFor(hasText("Mã PIN không đúng. Còn 4 lần thử."))
        composeRule.onNodeWithContentDescription("Quay lại").performClick()

        waitFor(hasText("Bảo mật"))
        composeRule.onNodeWithText("Đã đổi mã PIN").assertDoesNotExist()
        assertEquals(1, settings.failedAttempts)
    }
}
