package com.aha.wealth.core.designsystem

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.sp
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class AhaThemeTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun schemeOf(darkTheme: Boolean?): ColorScheme {
        lateinit var scheme: ColorScheme
        composeRule.setContent {
            if (darkTheme == null) {
                AhaTheme { scheme = MaterialTheme.colorScheme }
            } else {
                AhaTheme(darkTheme = darkTheme) { scheme = MaterialTheme.colorScheme }
            }
        }
        composeRule.waitForIdle()
        return scheme
    }

    @Test
    fun lightScheme_usesBrandRoleColors() {
        val scheme = schemeOf(darkTheme = false)

        assertEquals(Color(0xFF202C28), scheme.primary)
        assertEquals(Color(0xFFEAE7DC), scheme.onPrimary)
        assertEquals(Color(0xFFEAE7DC), scheme.background)
        assertEquals(Color(0xFFF6F4EE), scheme.surface)
        assertEquals(Color(0xFF202C28), scheme.onSurface)
        assertEquals(Color(0xFFB89A70), scheme.tertiary)
    }

    @Test
    fun darkScheme_isItsOwnPaletteNotAnInversion() {
        val scheme = schemeOf(darkTheme = true)

        assertEquals(Color(0xFFA9B6A9), scheme.primary)
        assertEquals(Color(0xFF141C19), scheme.onPrimary)
        assertEquals(Color(0xFF141C19), scheme.background)
        assertEquals(Color(0xFF202C28), scheme.surface)
        assertEquals(Color(0xFFEAE7DC), scheme.onSurface)
        assertEquals(Color(0xFFB89A70), scheme.tertiary)
    }

    @Test
    @Config(qualifiers = "night")
    fun defaultFollowsSystemNightMode() {
        assertEquals(Color(0xFF141C19), schemeOf(darkTheme = null).background)
    }

    @Test
    @Config(qualifiers = "notnight")
    fun defaultFollowsSystemDayMode() {
        assertEquals(Color(0xFFEAE7DC), schemeOf(darkTheme = null).background)
    }

    @Test
    fun typography_usesBundledManropeAtTokenSizes() {
        lateinit var typography: Typography
        composeRule.setContent { AhaTheme { typography = MaterialTheme.typography } }
        composeRule.waitForIdle()

        assertEquals(Manrope, typography.bodyLarge.fontFamily)
        assertEquals(16.sp, typography.bodyLarge.fontSize)
        assertEquals(24.sp, typography.bodyLarge.lineHeight)
        assertEquals(Manrope, typography.titleLarge.fontFamily)
        assertEquals(20.sp, typography.titleLarge.fontSize)
    }

    @Test
    fun amountStyles_useTabularFigures() {
        assertEquals("tnum", AmountMedium.fontFeatureSettings)
        assertEquals(36.sp, AmountHero.fontSize)
    }
}
