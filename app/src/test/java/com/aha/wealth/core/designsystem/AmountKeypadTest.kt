package com.aha.wealth.core.designsystem

import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import com.aha.wealth.domain.amount.AmountKey
import com.aha.wealth.domain.amount.AmountOperator
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class AmountKeypadTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val keys = mutableListOf<AmountKey>()
    private var equals = 0
    private var actions = 0

    private fun show(action: KeypadAction = KeypadAction.DONE) {
        composeRule.setContent {
            AhaTheme {
                AmountKeypad(
                    action = action,
                    onKey = { keys += it },
                    onEquals = { equals++ },
                    onAction = { actions++ },
                )
            }
        }
    }

    @Test
    fun everyDigitKeyReportsItsDigit() {
        show()

        (0..9).forEach { composeRule.onNodeWithText("$it").performClick() }

        assertEquals((0..9).map { AmountKey.Digit(it) }, keys)
    }

    @Test
    fun operatorKeysAreDescribedForScreenReadersAndReportTheirOperator() {
        show()

        composeRule.onNodeWithContentDescription("cộng").performClick()
        composeRule.onNodeWithContentDescription("trừ").performClick()
        composeRule.onNodeWithContentDescription("nhân").performClick()
        composeRule.onNodeWithContentDescription("chia").performClick()
        composeRule.onNodeWithContentDescription("ba số không").performClick()

        assertEquals(
            AmountOperator.entries.map { AmountKey.Operator(it) } + AmountKey.TripleZero,
            keys,
        )
    }

    @Test
    fun deleteRemovesOneCharacterAndALongPressClearsTheField() {
        show()

        composeRule.onNodeWithContentDescription("xoá").performClick()
        composeRule.onNodeWithContentDescription("xoá").performTouchInput { longClick() }

        assertEquals(listOf(AmountKey.Delete, AmountKey.Clear), keys)
    }

    @Test
    fun equalsAndTheActionKeyCallTheirOwnHandlers() {
        show()

        composeRule.onNodeWithContentDescription("bằng").performClick()
        composeRule.onNodeWithText("Xong").performClick()

        assertEquals(1, equals)
        assertEquals(1, actions)
        assertEquals(emptyList<AmountKey>(), keys)
    }

    @Test
    fun theActionKeyReadsTiepWhenItMovesToTheNextField() {
        show(action = KeypadAction.NEXT)

        composeRule.onNodeWithText("Tiếp").assertIsDisplayed().performClick()

        assertEquals(1, actions)
    }

    @Test
    fun everyKeyIsAtLeastOneTouchTargetTall() {
        show()

        listOf("1", "0", "Xong").forEach { composeRule.onNodeWithText(it).assertHeightIsAtLeast(AhaSize.touchTarget) }
        listOf("chia", "xoá", "bằng").forEach {
            composeRule.onNodeWithContentDescription(it).assertHeightIsAtLeast(AhaSize.touchTarget)
        }
    }
}
