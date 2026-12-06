package com.aha.wealth.presentation.asset.form

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation

/**
 * Shows digits with a dot between each group of three in the whole part, as Vietnamese numbers are
 * written; a decimal part after the comma is left as typed.
 */
object AmountVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val original = text.text
        val whole = original.substringBefore(DECIMAL)
        val grouped = group(whole) + original.substring(whole.length)
        val mapping =
            object : OffsetMapping {
                override fun originalToTransformed(offset: Int): Int =
                    offset + separatorsBefore(whole.length, minOf(offset, whole.length))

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
    private const val DECIMAL = ','
}
