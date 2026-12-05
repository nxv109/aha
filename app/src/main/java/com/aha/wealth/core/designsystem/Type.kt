package com.aha.wealth.core.designsystem

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.aha.wealth.R

private fun manropeWeight(weight: Int) =
    Font(
        resId = R.font.manrope_variable,
        weight = FontWeight(weight),
        variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
    )

val Manrope: FontFamily = FontFamily(listOf(400, 500, 600, 700).map(::manropeWeight))

private fun manrope(
    size: Int,
    lineHeight: Int,
    weight: Int,
    letterSpacing: TextUnit = 0.sp,
) = TextStyle(
    fontFamily = Manrope,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    fontWeight = FontWeight(weight),
    letterSpacing = letterSpacing,
)

private val default = Typography()

val AhaTypography =
    Typography(
        displayLarge = default.displayLarge.copy(fontFamily = Manrope),
        displayMedium = default.displayMedium.copy(fontFamily = Manrope),
        displaySmall = default.displaySmall.copy(fontFamily = Manrope),
        headlineLarge = manrope(28, 36, 600),
        headlineMedium = manrope(24, 32, 600),
        headlineSmall = default.headlineSmall.copy(fontFamily = Manrope),
        titleLarge = manrope(20, 28, 600),
        titleMedium = manrope(16, 24, 600, 0.15.sp),
        titleSmall = default.titleSmall.copy(fontFamily = Manrope),
        bodyLarge = manrope(16, 24, 400, 0.15.sp),
        bodyMedium = manrope(14, 20, 400, 0.25.sp),
        bodySmall = manrope(12, 16, 400, 0.4.sp),
        labelLarge = manrope(14, 20, 500, 0.1.sp),
        labelMedium = manrope(12, 16, 500, 0.5.sp),
        labelSmall = manrope(11, 16, 500, 0.5.sp),
    )

private const val TABULAR_FIGURES = "tnum"

val AmountHero = manrope(36, 44, 700, (-0.5).sp).copy(fontFeatureSettings = TABULAR_FIGURES)
val AmountLarge = manrope(24, 32, 700, (-0.25).sp).copy(fontFeatureSettings = TABULAR_FIGURES)
val AmountMedium = manrope(16, 24, 600).copy(fontFeatureSettings = TABULAR_FIGURES)
