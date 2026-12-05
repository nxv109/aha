package com.aha.wealth.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.aha.wealth.presentation.ComingSoonScreen
import com.aha.wealth.presentation.asset.category.CategoryPickerScreen
import com.aha.wealth.presentation.asset.detail.AssetDetailRoute
import com.aha.wealth.presentation.asset.form.AssetFormRoute
import com.aha.wealth.presentation.assets.AssetsTabScreen
import com.aha.wealth.presentation.platform.detail.PlatformDetailRoute
import com.aha.wealth.presentation.platform.form.PlatformFormRoute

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
        composable(TopLevelDestination.ASSETS.route) {
            AssetsTabScreen(
                onAddPlatform = { navController.navigate(PlatformRoutes.ADD) },
                onOpenPlatform = { navController.navigate(PlatformRoutes.detail(it)) },
                onAddAsset = { navController.navigate(AssetRoutes.ADD) },
                onOpenAsset = { navController.navigate(AssetRoutes.detail(it)) },
            )
        }
        composable(AssetRoutes.ADD) {
            CategoryPickerScreen(
                onPick = { navController.navigate(AssetRoutes.form(it)) },
                onClose = { navController.popBackStack() },
            )
        }
        composable(AssetRoutes.FORM) {
            AssetFormRoute(
                onSaved = { id ->
                    navController.navigate(AssetRoutes.detail(id)) { popUpTo(AssetRoutes.ADD) { inclusive = true } }
                },
                onExit = { navController.popBackStack() },
            )
        }
        composable(AssetRoutes.DETAIL) {
            AssetDetailRoute(
                onBack = { navController.popBackStack() },
                onOpenPlatform = { navController.navigate(PlatformRoutes.detail(it)) },
            )
        }
        composable(TopLevelDestination.GOALS.route) { ComingSoonScreen() }
        composable(TopLevelDestination.HISTORY.route) { ComingSoonScreen() }
        composable(PlatformRoutes.ADD) {
            PlatformFormRoute(
                onSaved = { id -> navController.openDetailInstead(PlatformRoutes.ADD, id) },
                onRestored = { id -> navController.openDetailInstead(PlatformRoutes.ADD, id) },
                onExit = { navController.popBackStack() },
            )
        }
        composable(PlatformRoutes.DETAIL) {
            PlatformDetailRoute(
                onBack = { navController.popBackStack() },
                onEdit = { navController.navigate(PlatformRoutes.edit(it)) },
            )
        }
        composable(PlatformRoutes.EDIT) {
            PlatformFormRoute(
                onSaved = { navController.popBackStack() },
                onRestored = { id -> navController.openDetailInstead(PlatformRoutes.EDIT, id) },
                onExit = { navController.popBackStack() },
            )
        }
    }
}

private fun NavHostController.openDetailInstead(
    formRoute: String,
    platformId: String,
) = navigate(PlatformRoutes.detail(platformId)) { popUpTo(formRoute) { inclusive = true } }
