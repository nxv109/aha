package com.aha.wealth.presentation

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aha.wealth.core.designsystem.AhaTheme
import com.aha.wealth.domain.settings.ThemeMode
import com.aha.wealth.domain.settings.ThemeSettings

/**
 * R10 of F-019: the palette the owner chose, or the phone's night mode for [ThemeMode.SYSTEM]. A saved choice reaches
 * every screen at once. [onDarkChanged] hears whether the app is dark so the system bars can match the app, not the phone.
 */
@Composable
fun AhaThemeHost(
    themeSettings: ThemeSettings,
    onDarkChanged: (Boolean) -> Unit,
    content: @Composable () -> Unit,
) {
    val mode by themeSettings.themeMode.collectAsStateWithLifecycle()
    val systemDark = isSystemInDarkTheme()
    val dark =
        when (mode) {
            ThemeMode.SYSTEM -> systemDark
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
        }
    LaunchedEffect(dark) { onDarkChanged(dark) }
    AhaTheme(darkTheme = dark, content = content)
}
