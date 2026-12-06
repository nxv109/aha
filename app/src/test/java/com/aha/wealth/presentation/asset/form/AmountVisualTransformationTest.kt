package com.aha.wealth.presentation.asset.form

import androidx.compose.ui.text.AnnotatedString
import org.junit.Assert.assertEquals
import org.junit.Test

class AmountVisualTransformationTest {
    private fun transform(digits: String) = AmountVisualTransformation.filter(AnnotatedString(digits))

    @Test
    fun digitsAreGroupedByThousandsWithDots() {
        assertEquals("", transform("").text.text)
        assertEquals("999", transform("999").text.text)
        assertEquals("1.000", transform("1000").text.text)
        assertEquals("200.000.000", transform("200000000").text.text)
    }

    @Test
    fun theCursorKeepsItsPlaceAmongTheDigits() {
        val mapping = transform("1234567").offsetMapping

        assertEquals(listOf(0, 1, 3, 4, 5, 7, 8, 9), (0..7).map(mapping::originalToTransformed))
        assertEquals(listOf(0, 1, 1, 2, 3, 4, 4, 5, 6, 7), (0..9).map(mapping::transformedToOriginal))
    }

    @Test
    fun aDecimalPartAfterTheCommaIsLeftAsTyped() {
        val transformed = transform("12345,678")

        assertEquals("12.345,678", transformed.text.text)
        assertEquals(10, transformed.offsetMapping.originalToTransformed(9))
        assertEquals(6, transformed.offsetMapping.originalToTransformed(5))
        assertEquals(9, transformed.offsetMapping.transformedToOriginal(10))
    }
}
