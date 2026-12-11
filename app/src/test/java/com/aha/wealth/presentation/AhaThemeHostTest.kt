package com.aha.wealth.presentation

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.aha.wealth.domain.settings.InMemoryThemeSettings
import com.aha.wealth.domain.settings.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** R10 of F-019: the saved mode picks the palette, whatever the phone's night mode says. */
@RunWith(RobolectricTestRunner::class)
class AhaThemeHostTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val lightBackground = Color(0xFFEAE7DC)
    private val darkBackground = Color(0xFF141C19)
    private val bars = mutableListOf<Boolean>()

    private fun background(theme: InMemoryThemeSettings): () -> Color {
        var seen = Color.Unspecified
        composeRule.setContent {
            AhaThemeHost(theme, onDarkChanged = { bars += it }) { seen = MaterialTheme.colorScheme.background }
        }
        composeRule.waitForIdle()
        return { seen }
    }

    @Test
    @Config(qualifiers = "night")
    fun lightModeForcesTheLightPaletteOnANightPhone() {
        assertEquals(lightBackground, background(InMemoryThemeSettings(ThemeMode.LIGHT))())
    }

    @Test
    @Config(qualifiers = "notnight")
    fun darkModeForcesTheDarkPaletteOnADayPhone() {
        assertEquals(darkBackground, background(InMemoryThemeSettings(ThemeMode.DARK))())
    }

    @Test
    @Config(qualifiers = "night")
    fun followSystemIsDarkOnANightPhone() {
        assertEquals(darkBackground, background(InMemoryThemeSettings(ThemeMode.SYSTEM))())
    }

    @Test
    @Config(qualifiers = "notnight")
    fun followSystemIsLightOnADayPhone() {
        assertEquals(lightBackground, background(InMemoryThemeSettings(ThemeMode.SYSTEM))())
    }

    @Test
    @Config(qualifiers = "notnight")
    fun aSavedChoiceChangesThePaletteAtOnceWithoutRestarting() {
        val theme = InMemoryThemeSettings(ThemeMode.SYSTEM)
        val seen = background(theme)
        assertEquals(lightBackground, seen())

        theme.setThemeMode(ThemeMode.DARK)
        composeRule.waitForIdle()

        assertEquals(darkBackground, seen())
    }

    @Test
    @Config(qualifiers = "night")
    fun theSystemBarsAreToldWhetherTheAppIsDarkNotWhetherThePhoneIs() {
        val theme = InMemoryThemeSettings(ThemeMode.LIGHT)
        background(theme)
        theme.setThemeMode(ThemeMode.DARK)
        composeRule.waitForIdle()

        assertEquals(listOf(false, true), bars)
    }
}
