package com.aha.wealth.presentation.settings

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.aha.wealth.core.designsystem.AhaTheme
import com.aha.wealth.core.designsystem.AmountVisibility
import com.aha.wealth.core.designsystem.LocalAmountVisibility
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class SettingsScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val calls = mutableListOf<String>()

    private fun show(
        visibility: AmountVisibility = AmountVisibility.VISIBLE,
        pinChanged: Boolean = false,
    ) {
        composeRule.setContent {
            AhaTheme {
                CompositionLocalProvider(LocalAmountVisibility provides visibility) {
                    SettingsScreen(
                        versionName = "0.1.0",
                        databaseVersion = 5,
                        onBack = { calls += "back" },
                        onOpenStaleThresholds = { calls += "thresholds" },
                        onOpenCategories = { calls += "categories" },
                        onOpenChangePin = { calls += "change-pin" },
                        pinChanged = pinChanged,
                        onPinChangedShown = { calls += "pin-changed-shown" },
                        onHideAmounts = { calls += "hide:$it" },
                    )
                }
            }
        }
    }

    private fun top(text: String) =
        composeRule
            .onNodeWithText(text, useUnmergedTree = true)
            .fetchSemanticsNode()
            .boundsInRoot.top

    @Test
    fun theDisplayDataAndAboutGroupsComeInOrderWithTheirRowsAndValues() {
        show()

        composeRule.onNodeWithText("Cài đặt").assertIsDisplayed()
        val order =
            listOf(
                "Hiển thị",
                "Ẩn số tiền",
                "Bảo mật",
                "Đổi mã PIN",
                "Dữ liệu",
                "Ngưỡng số liệu cũ",
                "Nhóm tài sản",
                "Giới thiệu",
                "Phiên bản",
                "Cấu trúc dữ liệu",
            )
        assertEquals(order, order.sortedBy { top(it) })
        composeRule.onNode(hasText("Phiên bản") and hasText("0.1.0")).assertIsDisplayed()
        composeRule.onNode(hasText("Cấu trúc dữ liệu") and hasText("v5")).assertIsDisplayed()
        composeRule
            .onNodeWithText(
                "Dữ liệu chỉ nằm trên máy này. Aha dùng được khi không có mạng và không gửi số liệu của bạn đi đâu.",
            ).assertIsDisplayed()
    }

    @Test
    fun noRowOfAFeatureThatIsNotThereYet() {
        show()

        listOf("Nhắc nhở", "Sao lưu", "vân tay", "Tự khoá").forEach {
            composeRule.onNodeWithText(it, substring = true).assertDoesNotExist()
        }
    }

    @Test
    fun theRowsOpenTheirScreensAndBackLeaves() {
        show()

        composeRule.onNode(hasClickAction() and hasText("Ngưỡng số liệu cũ")).performClick()
        composeRule.onNode(hasClickAction() and hasText("Nhóm tài sản")).performClick()
        composeRule.onNodeWithContentDescription("Quay lại").performClick()

        assertEquals(listOf("thresholds", "categories", "back"), calls)
    }

    @Test
    fun theHideAmountsSwitchFollowsTheOneSettingAndChangesIt() {
        show(AmountVisibility.VISIBLE)

        composeRule
            .onNodeWithText("Che mọi số tiền bằng ••••••. Đổi nhanh bằng nút con mắt ở Tổng quan.", substring = true)
            .assertIsDisplayed()
        composeRule.onNode(isToggleable() and hasText("Ẩn số tiền")).assertIsOff().performClick()

        assertEquals(listOf("hide:true"), calls)
    }

    @Test
    fun whileAmountsAreHiddenTheSwitchIsOnAndTurnsItOff() {
        show(AmountVisibility.HIDDEN)

        composeRule.onNode(isToggleable() and hasText("Ẩn số tiền")).assertIsOn().performClick()

        assertEquals(listOf("hide:false"), calls)
    }

    @Test
    fun theChangePinRowOpensTheChangePinScreen() {
        show()

        composeRule.onNode(hasClickAction() and hasText("Đổi mã PIN")).performClick()

        assertEquals(listOf("change-pin"), calls)
    }

    @Test
    fun comingBackFromAChangedPinShowsTheSnackbarOnceAndSaysItWasShown() {
        show(pinChanged = true)

        composeRule.onNodeWithText("Đã đổi mã PIN").assertIsDisplayed()
        composeRule.waitForIdle()
        assertEquals(listOf("pin-changed-shown"), calls)
    }

    @Test
    fun noSnackbarUnlessThePinWasChanged() {
        show()

        composeRule.onNodeWithText("Đã đổi mã PIN").assertDoesNotExist()
    }
}
