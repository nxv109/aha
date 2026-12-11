package com.aha.wealth.presentation.assets

import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.aha.wealth.core.designsystem.AhaSpace
import com.aha.wealth.core.designsystem.AhaTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class AssetsSectionSwitchTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val chosen = mutableListOf<AssetsSection>()

    private fun show(section: AssetsSection) =
        composeRule.setContent { AhaTheme { AssetsSectionSwitch(section) { chosen += it } } }

    @Test
    fun theChosenSectionReadsAsSelected() {
        show(AssetsSection.ASSETS)

        composeRule.onNodeWithText("Tài sản").assertIsSelected()
        composeRule.onNodeWithText("Nền tảng").assertIsNotSelected()
    }

    @Test
    fun tappingTheOtherSectionAsksForIt() {
        show(AssetsSection.ASSETS)

        composeRule.onNodeWithText("Nền tảng").performClick()

        assertEquals(listOf(AssetsSection.PLATFORMS), chosen)
    }

    @Test
    fun theOptionsSitInAPillTrackWithAGapBetweenThem() {
        show(AssetsSection.ASSETS)

        // As on the dashboard: separate options on a track, not segments sharing one outline.
        val first = composeRule.onNodeWithText("Tài sản").getBoundsInRoot()
        val second = composeRule.onNodeWithText("Nền tảng").getBoundsInRoot()
        assertEquals(AhaSpace.xs, second.left - first.right)
    }
}
