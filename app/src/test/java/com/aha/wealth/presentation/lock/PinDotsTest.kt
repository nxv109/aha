package com.aha.wealth.presentation.lock

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import com.aha.wealth.core.designsystem.AhaTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class PinDotsTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun describesHowManyOfSixDigitsWereEntered() {
        var entered by mutableIntStateOf(0)
        composeRule.setContent { AhaTheme { PinDots(entered = entered) } }

        composeRule.onNodeWithContentDescription("Đã nhập 0 trên 6 số").assertIsDisplayed()

        entered = 3
        composeRule.onNodeWithContentDescription("Đã nhập 3 trên 6 số").assertIsDisplayed()

        entered = 6
        composeRule.onNodeWithContentDescription("Đã nhập 6 trên 6 số").assertIsDisplayed()
    }
}
