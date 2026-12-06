package com.aha.wealth.testing

import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onRoot
import org.junit.Assert.assertTrue

/** A real amount as the app writes it: "1.234.567 ₫", "+5.000 ₫" (F-009 spec, UI tests). */
private val shownAmount = Regex("""\d{1,3}(\.\d{3})+ ₫""")

/** F-009: no text or description on screen shows a real amount; the screen's amounts are all masked. */
fun ComposeContentTestRule.assertNoAmountShown() {
    val texts = onRoot(useUnmergedTree = true).fetchSemanticsNode().allTexts()
    val shown = texts.filter { shownAmount.containsMatchIn(it) }
    assertTrue("Amounts still shown: $shown", shown.isEmpty())
}

private fun SemanticsNode.allTexts(): List<String> {
    val own =
        config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text } +
            config.getOrNull(SemanticsProperties.EditableText)?.text.let(::listOfNotNull) +
            config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
    return own + children.flatMap { it.allTexts() }
}
