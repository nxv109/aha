package com.aha.wealth.core.designsystem

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.junit4.v2.createComposeRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.lang.reflect.Modifier

@RunWith(RobolectricTestRunner::class)
class AhaColorTokenParityTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val tokens = DesignTokenFile.load()

    @Test
    fun tokenFile_declaresEveryMaterialColorRoleAndNothingUnknown() {
        val roles = colorRoles(AhaLightColors).keys
        for (mode in listOf("light", "dark")) {
            val schemeKeys = tokens.keys("color.$mode").toSet() - AHA_ONLY_COLOR_KEYS
            assertEquals("color.$mode roles", roles, schemeKeys)
        }
    }

    @Test
    fun lightScheme_matchesTokensForEveryRole() = assertSchemeMatches("light", AhaLightColors)

    @Test
    fun darkScheme_matchesTokensForEveryRole() = assertSchemeMatches("dark", AhaDarkColors)

    @Test
    fun navigationIndicator_standsOutFromNavigationBar() {
        for (scheme in listOf(AhaLightColors, AhaDarkColors)) {
            assertNotEquals(scheme.surfaceContainer, scheme.secondaryContainer)
        }
    }

    @Test
    fun lightExtendedColors_matchTokens() = assertExtendedColorsMatch(darkTheme = false)

    @Test
    fun darkExtendedColors_matchTokens() = assertExtendedColorsMatch(darkTheme = true)

    private fun assertExtendedColorsMatch(darkTheme: Boolean) {
        lateinit var extended: AhaExtendedColors
        composeRule.setContent { AhaTheme(darkTheme = darkTheme) { extended = AhaTheme.extendedColors } }
        composeRule.waitForIdle()

        val mode = if (darkTheme) "dark" else "light"
        val color = { key: String -> tokens.color("color.$mode.$key") }
        val expected =
            listOf("gain", "loss", "warning", "accentText").associateWith(color) +
                ("modalScrim" to color("scrim").copy(alpha = tokens.number("color.$mode.scrimOpacity")))
        assertEquals(expected.mapValues { it.value.hex() }, colorRoles(extended).mapValues { it.value.hex() })

        val expectedChart = tokens.keys("chart.$mode").associateWith { tokens.color("chart.$mode.$it").hex() }
        assertEquals(expectedChart, colorRoles(extended.chart).mapValues { it.value.hex() })
    }

    private fun assertSchemeMatches(
        mode: String,
        scheme: ColorScheme,
    ) {
        val mismatches =
            colorRoles(scheme).mapNotNull { (role, actual) ->
                val expected = tokens.color("color.$mode.$role")
                if (actual == expected) null else "$role: code ${actual.hex()}, token ${expected.hex()}"
            }
        assertEquals("color.$mode mismatches", emptyList<String>(), mismatches)
    }

    companion object {
        fun Color.hex(): String = "#%08X".format(toArgb())

        private val AHA_ONLY_COLOR_KEYS =
            setOf("accent", "onAccent", "accentText", "gain", "loss", "warning", "scrimOpacity")

        /** Color is a value class, so its getters compile to `getRole-<hash>()` returning the packed long. */
        fun colorRoles(target: Any): Map<String, Color> =
            target.javaClass.methods
                .filter {
                    Modifier.isPublic(it.modifiers) &&
                        it.parameterCount == 0 &&
                        it.returnType == Long::class.javaPrimitiveType &&
                        it.name.startsWith("get") &&
                        '-' in it.name
                }.associate { method ->
                    val role =
                        method.name
                            .removePrefix("get")
                            .substringBefore('-')
                            .replaceFirstChar { it.lowercase() }
                    role to Color((method.invoke(target) as Long).toULong())
                }
    }
}
