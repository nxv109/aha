package com.aha.wealth.core.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class AhaChartColors(
    val cash: Color,
    val deposit: Color,
    val gold: Color,
    val stock: Color,
    val etf: Color,
    val fund: Color,
    val bond: Color,
    val realEstate: Color,
    val other: Color,
)

@Immutable
data class AhaExtendedColors(
    val gain: Color,
    val loss: Color,
    val warning: Color,
    val accentText: Color,
    val modalScrim: Color,
    val chart: AhaChartColors,
)

val AhaLightExtendedColors =
    AhaExtendedColors(
        gain = Color(0xFF276B4A),
        loss = Color(0xFFA3432F),
        warning = Color(0xFF86570C),
        accentText = Color(0xFF7A5C30),
        modalScrim = AhaLightColors.scrim.copy(alpha = 0.6f),
        chart =
            AhaChartColors(
                cash = Color(0xFF448C56),
                deposit = Color(0xFF2C6FAE),
                gold = Color(0xFFB97F2B),
                stock = Color(0xFF0083A0),
                etf = Color(0xFFC06240),
                fund = Color(0xFF7457A3),
                bond = Color(0xFF808F3B),
                realEstate = Color(0xFFAA5478),
                other = Color(0xFF8C877D),
            ),
    )

val AhaDarkExtendedColors =
    AhaExtendedColors(
        gain = Color(0xFF6FC59A),
        loss = Color(0xFFEE9480),
        warning = Color(0xFFE8B866),
        accentText = Color(0xFFC9AE86),
        modalScrim = AhaDarkColors.scrim.copy(alpha = 0.7f),
        chart =
            AhaChartColors(
                cash = Color(0xFF63AB74),
                deposit = Color(0xFF5590CC),
                gold = Color(0xFFC69449),
                stock = Color(0xFF009BB1),
                etf = Color(0xFFD07758),
                fund = Color(0xFF9076BE),
                bond = Color(0xFF92A24A),
                realEstate = Color(0xFFC06F8F),
                other = Color(0xFF8E9A93),
            ),
    )

internal val LocalAhaExtendedColors =
    staticCompositionLocalOf<AhaExtendedColors> { error("AhaExtendedColors is only available inside AhaTheme") }
