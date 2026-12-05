package com.aha.wealth.core.designsystem

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

private val Forest = Color(0xFF202C28)
private val ForestDeep = Color(0xFF141C19)
private val Ivory = Color(0xFFEAE7DC)
private val Sage = Color(0xFFA9B6A9)
private val Gold = Color(0xFFB89A70)

private val LightSurface = Color(0xFFF6F4EE)
private val LightSurfaceLowest = Color(0xFFFBFAF6)
private val LightSurfaceContainer = Color(0xFFE1DDD0)
private val LightTertiaryContainer = Color(0xFFEADBC4)
private val LightOnTertiaryContainer = Color(0xFF4A3517)

private val DarkSurfaceLowest = Color(0xFF0F1613)
private val DarkSurfaceContainer = Color(0xFF2A3833)
private val DarkOutlineVariant = Color(0xFF34433D)
private val DarkSelectedContainer = Color(0xFF44564E)

val AhaLightColors =
    lightColorScheme(
        primary = Forest,
        onPrimary = Ivory,
        primaryContainer = Sage,
        onPrimaryContainer = Forest,
        inversePrimary = Sage,
        secondary = Forest,
        onSecondary = Ivory,
        secondaryContainer = Sage,
        onSecondaryContainer = Forest,
        tertiary = Gold,
        onTertiary = Forest,
        tertiaryContainer = LightTertiaryContainer,
        onTertiaryContainer = LightOnTertiaryContainer,
        background = Ivory,
        onBackground = Forest,
        surface = LightSurface,
        onSurface = Forest,
        surfaceVariant = LightSurfaceContainer,
        onSurfaceVariant = Color(0xFF56625C),
        surfaceTint = Forest,
        inverseSurface = Forest,
        inverseOnSurface = Ivory,
        error = Color(0xFFB3261E),
        onError = Color(0xFFFFFFFF),
        errorContainer = Color(0xFFF9DEDC),
        onErrorContainer = Color(0xFF410E0B),
        outline = Color(0xFF76837B),
        outlineVariant = Color(0xFFD6D2C5),
        scrim = ForestDeep,
        surfaceBright = LightSurfaceLowest,
        surfaceContainer = LightSurfaceContainer,
        surfaceContainerHigh = LightSurface,
        surfaceContainerHighest = LightSurfaceContainer,
        surfaceContainerLow = LightSurface,
        surfaceContainerLowest = LightSurfaceLowest,
        surfaceDim = LightSurfaceContainer,
        primaryFixed = Sage,
        primaryFixedDim = Sage,
        onPrimaryFixed = Forest,
        onPrimaryFixedVariant = Forest,
        secondaryFixed = Sage,
        secondaryFixedDim = Sage,
        onSecondaryFixed = Forest,
        onSecondaryFixedVariant = Forest,
        tertiaryFixed = LightTertiaryContainer,
        tertiaryFixedDim = LightTertiaryContainer,
        onTertiaryFixed = LightOnTertiaryContainer,
        onTertiaryFixedVariant = LightOnTertiaryContainer,
    )

val AhaDarkColors =
    darkColorScheme(
        primary = Sage,
        onPrimary = ForestDeep,
        primaryContainer = DarkSurfaceContainer,
        onPrimaryContainer = Ivory,
        inversePrimary = DarkSelectedContainer,
        secondary = Sage,
        onSecondary = ForestDeep,
        secondaryContainer = DarkSelectedContainer,
        onSecondaryContainer = Ivory,
        tertiary = Gold,
        onTertiary = Forest,
        tertiaryContainer = Color(0xFF4A3D2A),
        onTertiaryContainer = Color(0xFFEAD9BF),
        background = ForestDeep,
        onBackground = Ivory,
        surface = Forest,
        onSurface = Ivory,
        surfaceVariant = DarkSurfaceContainer,
        onSurfaceVariant = Sage,
        surfaceTint = Sage,
        inverseSurface = Ivory,
        inverseOnSurface = Forest,
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005),
        errorContainer = Color(0xFF8C1D18),
        onErrorContainer = Color(0xFFF9DEDC),
        outline = Color(0xFF7A8A82),
        outlineVariant = DarkOutlineVariant,
        scrim = Color(0xFF000000),
        surfaceBright = DarkOutlineVariant,
        surfaceContainer = DarkSurfaceContainer,
        surfaceContainerHigh = Forest,
        surfaceContainerHighest = DarkSurfaceContainer,
        surfaceContainerLow = Forest,
        surfaceContainerLowest = DarkSurfaceLowest,
        surfaceDim = ForestDeep,
        primaryFixed = Sage,
        primaryFixedDim = Sage,
        onPrimaryFixed = Forest,
        onPrimaryFixedVariant = Forest,
        secondaryFixed = Sage,
        secondaryFixedDim = Sage,
        onSecondaryFixed = Forest,
        onSecondaryFixedVariant = Forest,
        tertiaryFixed = LightTertiaryContainer,
        tertiaryFixedDim = LightTertiaryContainer,
        onTertiaryFixed = LightOnTertiaryContainer,
        onTertiaryFixedVariant = LightOnTertiaryContainer,
    )
