package com.aha.wealth.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable

@Composable
fun AhaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalAhaExtendedColors provides if (darkTheme) AhaDarkExtendedColors else AhaLightExtendedColors,
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) AhaDarkColors else AhaLightColors,
            typography = AhaTypography,
            shapes = AhaShapes,
            content = content,
        )
    }
}

object AhaTheme {
    val extendedColors: AhaExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalAhaExtendedColors.current
}
