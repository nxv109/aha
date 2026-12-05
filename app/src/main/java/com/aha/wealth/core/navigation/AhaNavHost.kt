package com.aha.wealth.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.aha.wealth.presentation.ComingSoonScreen
import com.aha.wealth.presentation.assets.AssetsTabScreen

@Composable
fun AhaNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier,
) {
    NavHost(
        navController = navController,
        startDestination = TopLevelDestination.OVERVIEW.route,
        modifier = modifier,
    ) {
        composable(TopLevelDestination.OVERVIEW.route) { ComingSoonScreen() }
        composable(TopLevelDestination.ASSETS.route) { AssetsTabScreen(onAddPlatform = {}) }
        composable(TopLevelDestination.GOALS.route) { ComingSoonScreen() }
        composable(TopLevelDestination.HISTORY.route) { ComingSoonScreen() }
    }
}
