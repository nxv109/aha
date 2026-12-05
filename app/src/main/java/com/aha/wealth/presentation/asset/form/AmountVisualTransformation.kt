package com.aha.wealth.presentation.asset.form

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation

/** Shows a string of digits with a dot between each group of three, as Vietnamese amounts are written. */
object AmountVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val digits = text.text
        val grouped = group(digits)
        val mapping =
            object : OffsetMapping {
                override fun originalToTransformed(offset: Int): Int = offset + separatorsBefore(digits.length, offset)

                override fun transformedToOriginal(offset: Int): Int = grouped.take(offset).count { it != SEPARATOR }
            }
        return TransformedText(AnnotatedString(grouped), mapping)
    }

    fun group(digits: String): String =
        buildString {
            digits.forEachIndexed { index, digit ->
                if (index > 0 && (digits.length - index) % GROUP == 0) append(SEPARATOR)
                append(digit)
            }
        }

    private fun separatorsBefore(
        length: Int,
        offset: Int,
    ): Int = (1 until offset).count { (length - it) % GROUP == 0 }

    private const val GROUP = 3
    private const val SEPARATOR = '.'
}
