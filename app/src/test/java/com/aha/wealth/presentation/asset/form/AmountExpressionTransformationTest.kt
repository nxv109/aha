package com.aha.wealth.presentation.asset.form

import androidx.compose.ui.text.AnnotatedString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AmountExpressionTransformationTest {
    private fun transform(expression: String) = AmountExpressionTransformation.filter(AnnotatedString(expression))

    @Test
    fun eachNumberIsGroupedAndOperatorsAreSpaced() {
        assertEquals("1.200.000 + 350.000", transform("1200000+350000").text.text)
        assertEquals("100.000 ÷ 3 × 2 − 1.000", transform("100000÷3×2−1000").text.text)
        assertEquals("100.000 ÷", transform("100000÷").text.text)
    }

    @Test
    fun aPlainNumberLooksAsBefore() {
        listOf("", "999", "1000", "200000000").forEach {
            assertEquals(AmountVisualTransformation.filter(AnnotatedString(it)).text.text, transform(it).text.text)
        }
    }

    @Test
    fun theCursorMapsBothWaysAtEveryOffset() {
        val original = "1234+56000×7"
        val transformed = transform(original)
        val mapping = transformed.offsetMapping

        (0..original.length).forEach {
            assertEquals(
                it,
                mapping.transformedToOriginal(mapping.originalToTransformed(it)),
            )
        }
        assertEquals(transformed.text.length, mapping.originalToTransformed(original.length))
        val back = (0..transformed.text.length).map(mapping::transformedToOriginal)
        assertTrue(back.zipWithNext().all { (a, b) -> a <= b })
        assertEquals(original.length, back.last())
    }
}
