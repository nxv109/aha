package com.aha.wealth.core.designsystem

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AhaTypeShapeDimenTokenParityTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val tokens = DesignTokenFile.load()

    @Test
    fun everyTypographyToken_matchesItsTextStyle() {
        val mismatches =
            tokens.keys("typography").mapNotNull { key ->
                val path = "typography.$key"
                val expected =
                    listOf(
                        tokens.sp(path, "fontSize"),
                        tokens.sp(path, "lineHeight"),
                        FontWeight(tokens.textStyleField(path, "fontWeight") as Int),
                        tokens.sp(path, "letterSpacing"),
                    )
                val style = textStyleFor(key)
                val actual = listOf(style.fontSize, style.lineHeight, style.fontWeight, style.letterSpacing)
                if (actual == expected) null else "$key: code $actual, token $expected"
            }
        assertEquals(emptyList<String>(), mismatches)
    }

    @Test
    fun materialShapes_useTokenRadii() {
        lateinit var shapes: Shapes
        composeRule.setContent { AhaTheme { shapes = MaterialTheme.shapes } }
        composeRule.waitForIdle()

        val radius = { key: String -> RoundedCornerShape(tokens.dp("radius.$key")) }
        assertEquals(radius("xs"), shapes.extraSmall)
        assertEquals(radius("sm"), shapes.small)
        assertEquals(radius("md"), shapes.medium)
        assertEquals(radius("lg"), shapes.large)
        assertEquals(radius("bottomSheet"), shapes.extraLarge)
    }

    @Test
    fun spaceRadiusAndSizeConstants_matchTokens() {
        val holders = mapOf("space" to AhaSpace, "radius" to AhaRadius, "size" to AhaSize)
        val mismatches =
            holders.flatMap { (group, holder) ->
                tokens.keys(group).mapNotNull { key ->
                    val expected = tokens.dp("$group.$key")
                    val actual = dpProperty(holder, key)
                    if (actual == expected) null else "$group.$key: code $actual, token $expected"
                }
            }
        assertEquals(emptyList<String>(), mismatches)
    }

    private fun dpProperty(
        holder: Any,
        key: String,
    ): Dp? {
        val getter = "get" + key.replaceFirstChar { it.uppercase() }
        return holder.javaClass.methods
            .firstOrNull { it.parameterCount == 0 && (it.name == getter || it.name.startsWith("$getter-")) }
            ?.let { Dp(it.invoke(holder) as Float) }
    }

    private fun textStyleFor(key: String): TextStyle =
        when (key) {
            "amountHero" -> {
                AmountHero
            }

            "amountLarge" -> {
                AmountLarge
            }

            "amountMedium" -> {
                AmountMedium
            }

            else -> {
                AhaTypography.javaClass
                    .getMethod(
                        "get" +
                            key.replaceFirstChar {
                                it.uppercase()
                            },
                    ).invoke(AhaTypography) as TextStyle
            }
        }
}
