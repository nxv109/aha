package com.aha.wealth.presentation.asset.form

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation

/**
 * Shows an amount expression (F-027) as "1.200.000 + 350.000": each number grouped like
 * [AmountVisualTransformation], a space on each side of an operator.
 */
object AmountExpressionTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val original = text.text
        val positions = IntArray(original.length + 1)
        val shown = StringBuilder()
        var index = 0
        while (index < original.length) {
            if (!original[index].isDigit()) {
                positions[index] = shown.length
                shown.append(' ').append(original[index])
                index++
                continue
            }
            val end = (index until original.length).firstOrNull { !original[it].isDigit() } ?: original.length
            if (shown.isNotEmpty()) shown.append(' ')
            AmountVisualTransformation.group(original.substring(index, end)).forEach { char ->
                if (char.isDigit()) positions[index++] = shown.length
                shown.append(char)
            }
        }
        positions[original.length] = shown.length
        val mapping =
            object : OffsetMapping {
                override fun originalToTransformed(offset: Int): Int = positions[offset]

                override fun transformedToOriginal(offset: Int): Int = positions.indexOfLast { it <= offset }
            }
        return TransformedText(AnnotatedString(shown.toString()), mapping)
    }
}
