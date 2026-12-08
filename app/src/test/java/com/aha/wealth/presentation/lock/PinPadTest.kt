package com.aha.wealth.presentation.lock

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.aha.wealth.core.designsystem.AhaSize
import com.aha.wealth.core.designsystem.AhaTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class PinPadTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val digits = mutableListOf<Int>()
    private var deletes = 0

    private fun show(
        height: Int = 600,
        enabled: Boolean = true,
        fontScale: Float = 1f,
        bottomStart: (@Composable () -> Unit)? = null,
    ) {
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                AhaTheme {
                    Box(Modifier.fillMaxWidth().height(height.dp)) {
                        PinPad(
                            onDigit = { digits += it },
                            onDelete = { deletes++ },
                            enabled = enabled,
                            bottomStart = bottomStart,
                        )
                    }
                }
            }
        }
    }

    @Test
    fun everyDigitKeyReportsItsDigit() {
        show()

        (0..9).forEach { composeRule.onNodeWithText("$it").performClick() }

        assertEquals((0..9).toList(), digits)
    }

    @Test
    fun theDeleteKeyIsDescribedAndCallsOnDelete() {
        show()

        composeRule.onNodeWithContentDescription("Xoá số vừa nhập").performClick()

        assertEquals(1, deletes)
    }

    @Test
    fun aDisabledPadIgnoresTouchAndShowsEveryKeyDisabled() {
        show(enabled = false)

        composeRule.onNodeWithText("5").assertIsNotEnabled().performClick()
        composeRule.onNodeWithContentDescription("Xoá số vừa nhập").assertIsNotEnabled().performClick()

        assertEquals(emptyList<Int>(), digits)
        assertEquals(0, deletes)
    }

    @Test
    fun theBottomStartSlotHoldsTheExtraKey() {
        show(bottomStart = { Text("vân tay") })

        composeRule.onNodeWithText("vân tay").assertIsDisplayed()
    }

    @Test
    fun keysShrinkWithTheScreenHeightButStayTouchSized() {
        show(height = 240)

        composeRule.onNodeWithText("5").assertHeightIsEqualTo(60.dp)
        composeRule.onNodeWithText("5").assertHeightIsAtLeast(AhaSize.touchTarget)
        composeRule.onNodeWithText("0").assertIsDisplayed()
    }

    @Test
    fun keysStopGrowingOnATallScreen() {
        show(height = 800)

        composeRule.onNodeWithText("5").assertHeightIsEqualTo(72.dp)
    }

    @Test
    fun withTheSystemFontAtTwoHundredPercentEveryKeyIsStillShown() {
        show(height = 300, fontScale = 2f)

        (0..9).forEach { composeRule.onNodeWithText("$it").assertIsDisplayed() }
        composeRule.onNode(hasContentDescription("Xoá số vừa nhập")).assertIsDisplayed()
    }
}
