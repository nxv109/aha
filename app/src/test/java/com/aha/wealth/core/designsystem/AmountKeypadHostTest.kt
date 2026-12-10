package com.aha.wealth.core.designsystem

import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.dp
import com.aha.wealth.domain.amount.AmountKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class AmountKeypadHostTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val keys = mutableListOf<AmountKey>()
    private val commits = mutableListOf<String>()
    private var screenBacks = 0
    private lateinit var keypad: AmountKeypadState

    private fun show(vararg fields: Pair<String, Boolean>) {
        composeRule.setContent {
            AhaTheme {
                BackHandler { screenBacks++ }
                AmountKeypadHost(Modifier.fillMaxSize()) {
                    keypad = LocalAmountKeypad.current!!
                    Column(Modifier.fillMaxSize()) {
                        fields.forEach { (label, ok) -> FakeAmountField(label, ok) }
                        Spacer(Modifier.fillMaxWidth().height(200.dp).testTag("blank"))
                    }
                }
            }
        }
    }

    @Composable
    private fun FakeAmountField(
        label: String,
        commitSucceeds: Boolean,
    ) {
        val keypad = LocalAmountKeypad.current!!
        val handle =
            remember {
                object : AmountFieldHandle {
                    override val action = KeypadAction.DONE

                    override fun onKey(key: AmountKey) {
                        keys += key
                    }

                    override fun onEquals() = Unit

                    override fun onAction() = Unit

                    override fun commit(): Boolean {
                        commits += label
                        return commitSucceeds
                    }
                }
            }
        DisposableEffect(handle) {
            keypad.register(handle)
            onDispose { keypad.unregister(handle) }
        }
        Spacer(
            Modifier
                .size(48.dp)
                .onFocusChanged { if (it.isFocused) keypad.open(handle) else keypad.close(handle) }
                .focusable()
                .semantics { contentDescription = label },
        )
    }

    private fun pressBack() {
        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()
    }

    @Test
    fun theKeypadShowsOnlyWhileAnAmountFieldIsFocusedAndSendsKeysToIt() {
        show("a" to true)
        composeRule.onNodeWithText("Xong").assertDoesNotExist()

        composeRule.onNodeWithContentDescription("a").requestFocus()
        composeRule.onNodeWithText("Xong").assertIsDisplayed()
        composeRule.onNodeWithText("1").performClick()

        assertEquals(listOf(AmountKey.Digit(1)), keys)
    }

    @Test
    fun backFirstClosesTheKeypadThenReachesTheScreen() {
        show("a" to true)
        composeRule.onNodeWithContentDescription("a").requestFocus()
        composeRule.onNodeWithText("Xong").assertIsDisplayed()

        pressBack()
        composeRule.onNodeWithText("Xong").assertDoesNotExist()
        assertEquals(0, screenBacks)

        pressBack()
        assertEquals(1, screenBacks)
    }

    @Test
    fun tappingABlankAreaClosesTheKeypad() {
        show("a" to true)
        composeRule.onNodeWithContentDescription("a").requestFocus()
        composeRule.onNodeWithText("Xong").assertIsDisplayed()

        composeRule.onNodeWithTag("blank").performClick()

        composeRule.onNodeWithText("Xong").assertDoesNotExist()
    }

    @Test
    fun commitAllCommitsEveryFieldAndFailsWhenOneCannot() {
        show("a" to true, "b" to false)

        val committed = composeRule.runOnIdle { keypad.commitAll() }

        assertFalse(committed)
        assertEquals(listOf("a", "b"), commits)
    }
}
