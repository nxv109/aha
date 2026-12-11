package com.aha.wealth.core.designsystem

import androidx.activity.ComponentActivity
import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class AhaDoneLayoutTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val calls = mutableListOf<String>()

    private fun show() {
        composeRule.setContent {
            AhaTheme {
                AhaDoneLayout(
                    title = "Đã thêm tài sản",
                    subtitle = { Text("Sổ tiết kiệm · 200.000.000 ₫") },
                    primaryLabel = "Về Tổng quan",
                    onPrimary = { calls += "primary" },
                    secondaryLabel = "Thêm tài sản khác",
                    onSecondary = { calls += "secondary" },
                ) {
                    Text("Tổng tài sản mới")
                }
            }
        }
    }

    @Test
    fun showsTheResultAndItsCard() {
        show()

        composeRule.onNodeWithText("Đã thêm tài sản").assertIsDisplayed()
        composeRule.onNodeWithText("Sổ tiết kiệm · 200.000.000 ₫").assertIsDisplayed()
        composeRule.onNodeWithText("Tổng tài sản mới").assertIsDisplayed()
    }

    @Test
    fun bothButtonsAct() {
        show()

        composeRule.onNodeWithText("Về Tổng quan").performClick()
        composeRule.onNodeWithText("Thêm tài sản khác").performClick()

        assertEquals(listOf("primary", "secondary"), calls)
    }
}
