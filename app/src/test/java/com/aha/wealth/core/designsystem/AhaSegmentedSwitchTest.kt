package com.aha.wealth.core.designsystem

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTouchHeightIsEqualTo
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class AhaSegmentedSwitchTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val picked = mutableListOf<String>()

    private fun show(selected: String) {
        composeRule.setContent {
            AhaTheme {
                AhaSegmentedSwitch(
                    options = listOf("Nhóm", "Nền tảng", "Mục tiêu"),
                    selected = selected,
                    onSelect = { picked += it },
                    label = { it },
                )
            }
        }
    }

    @Test
    fun onlyTheSelectedOptionReadsAsSelected() {
        show(selected = "Nền tảng")

        composeRule.onNodeWithText("Nền tảng").assertIsSelected()
        composeRule.onNodeWithText("Nhóm").assertIsNotSelected()
        composeRule.onNodeWithText("Mục tiêu").assertIsNotSelected()
    }

    @Test
    fun tappingAnOptionPicksIt() {
        show(selected = "Nhóm")

        composeRule.onNodeWithText("Mục tiêu").performClick()

        assertEquals(listOf("Mục tiêu"), picked)
    }

    @Test
    fun theOptionsFormOneGroupForScreenReaders() {
        show(selected = "Nhóm")

        val parent = composeRule.onNodeWithText("Nhóm").fetchSemanticsNode().parent
        assertNotNull(parent?.config?.getOrNull(SemanticsProperties.SelectableGroup))
    }

    @Test
    fun eachOptionIsDrawnChipHighWithATouchTargetAroundIt() {
        show(selected = "Nhóm")

        composeRule
            .onNodeWithText("Nền tảng")
            .assertHeightIsEqualTo(AhaSize.chip)
            .assertTouchHeightIsEqualTo(AhaSize.touchTarget)
    }
}
