package com.aha.wealth.core.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Star
import androidx.compose.ui.graphics.vector.ImageVector
import com.aha.wealth.R

enum class TopLevelDestination(
    val route: String,
    @param:StringRes val labelRes: Int,
    val icon: ImageVector,
) {
    OVERVIEW("overview", R.string.tab_overview, Icons.Filled.Home),
    ASSETS("assets", R.string.tab_assets, Icons.AutoMirrored.Filled.List),
    GOALS("goals", R.string.tab_goals, Icons.Filled.Star),
    HISTORY("history", R.string.tab_history, Icons.Filled.DateRange),
}
