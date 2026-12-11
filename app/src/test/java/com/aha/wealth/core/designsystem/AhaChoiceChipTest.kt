package com.aha.wealth.core.designsystem

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTouchHeightIsEqualTo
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
class AhaChoiceChipTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val clicks = mutableListOf<String>()

    private fun show(selected: String) {
        composeRule.setContent {
            AhaTheme {
                Row {
                    listOf("Mua", "Bán").forEach { label ->
                        AhaChoiceChip(selected = label == selected, onClick = { clicks += label }, label = label)
                    }
                }
            }
        }
    }

    @Test
    fun theSelectedChipReadsAsSelected() {
        show(selected = "Bán")

        composeRule.onNodeWithText("Bán").assertIsSelected()
        composeRule.onNodeWithText("Mua").assertIsNotSelected()
    }

    @Test
    fun tappingAChipCallsItsOnClick() {
        show(selected = "Bán")

        composeRule.onNodeWithText("Mua").performClick()

        assertEquals(listOf("Mua"), clicks)
    }

    @Test
    fun aChipIsDrawnChipHighWithATouchTargetAroundIt() {
        show(selected = "Bán")

        composeRule
            .onNodeWithText("Mua")
            .assertHeightIsEqualTo(AhaSize.chip)
            .assertTouchHeightIsEqualTo(AhaSize.touchTarget)
    }
}
