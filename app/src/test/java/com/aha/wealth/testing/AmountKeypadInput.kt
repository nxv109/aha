package com.aha.wealth.testing

import androidx.activity.findViewTreeOnBackPressedDispatcherOwner
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.SemanticsNodeInteractionsProvider
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.performClick

/** A key of the amount keypad (F-027), by its label ("1", "000", "Xong") or its spoken name ("cộng", "bằng"). */
fun SemanticsNodeInteractionsProvider.amountKey(name: String): SemanticsNodeInteraction =
    onNode((hasText(name) or hasContentDescription(name)) and hasClickAction() and !hasSetTextAction())

fun SemanticsNodeInteractionsProvider.pressAmountKeys(vararg names: String) =
    names.forEach {
        amountKey(it).performClick()
    }

/** A text field by its label or by what it shows. */
fun SemanticsNodeInteractionsProvider.textField(text: String): SemanticsNodeInteraction =
    onNode(hasSetTextAction() and hasText(text))

/**
 * Presses Back in the window that shows [node]: a bottom sheet has its own window, whose Back goes to the sheet
 * before the activity.
 */
fun ComposeTestRule.pressBackIn(node: SemanticsNodeInteraction) {
    val view = (node.fetchSemanticsNode().root as ViewRootForTest).view
    runOnUiThread {
        checkNotNull(
            view.findViewTreeOnBackPressedDispatcherOwner(),
        ).onBackPressedDispatcher.onBackPressed()
    }
    waitForIdle()
}
