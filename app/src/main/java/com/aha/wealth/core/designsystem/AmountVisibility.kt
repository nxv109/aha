package com.aha.wealth.core.designsystem

import androidx.compose.runtime.staticCompositionLocalOf

/** F-009 H1: one state for the whole app, whether read-only amounts show their numbers. */
enum class AmountVisibility { VISIBLE, HIDDEN }

/** H2: hidden until the app has read the setting, so a real number never flashes on screen. */
val LocalAmountVisibility = staticCompositionLocalOf { AmountVisibility.HIDDEN }

/** H3: what every hidden amount shows, whatever its size or sign. */
object MaskedAmount {
    const val TEXT = "\u2022\u2022\u2022\u2022\u2022\u2022\u00A0₫"
}
