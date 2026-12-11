package com.aha.wealth.presentation.asset.list

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import com.aha.wealth.core.designsystem.AhaTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AssetSearchBarTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun theFilterButtonBorderHasTheSameColourAsOnTheHistoryTab() {
        var outline = Color.Unspecified
        composeRule.setContent {
            AhaTheme {
                outline = MaterialTheme.colorScheme.outline
                AssetSearchBar(text = "", onTextChange = {}, filterCount = 0, onOpenFilters = {})
            }
        }

        val button =
            composeRule
                .onNodeWithContentDescription(
                    "Lọc và sắp xếp, đang bật 0",
                ).captureToImage()
                .toPixelMap()

        // The middle of the top edge is the border; a pill is flat there.
        assertEquals(outline.toArgb(), button[button.width / 2, 1].toArgb())
    }
}
