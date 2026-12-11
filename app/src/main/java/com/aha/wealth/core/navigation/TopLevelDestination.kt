package com.aha.wealth.core.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.aha.wealth.R

enum class TopLevelDestination(
    val route: String,
    @param:StringRes val labelRes: Int,
    @param:DrawableRes val icon: Int,
) {
    OVERVIEW("overview", R.string.tab_overview, R.drawable.ic_tab_overview),
    ASSETS("assets", R.string.tab_assets, R.drawable.ic_tab_assets),
    GOALS("goals", R.string.tab_goals, R.drawable.ic_tab_goals),
    HISTORY("history", R.string.tab_history, R.drawable.ic_tab_history),
}
