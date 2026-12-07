package com.aha.wealth.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.aha.wealth.presentation.ComingSoonScreen
import com.aha.wealth.presentation.asset.category.CategoryAssetsRoute
import com.aha.wealth.presentation.asset.category.CategoryPickerRoute
import com.aha.wealth.presentation.asset.category.form.CategoryFormRoute
import com.aha.wealth.presentation.asset.category.manage.CategoryListRoute
import com.aha.wealth.presentation.asset.detail.AssetDetailRoute
import com.aha.wealth.presentation.asset.form.AssetEditRoute
import com.aha.wealth.presentation.asset.form.AssetFormRoute
import com.aha.wealth.presentation.assets.AssetsSection
import com.aha.wealth.presentation.assets.AssetsTabScreen
import com.aha.wealth.presentation.dashboard.DashboardRoute
import com.aha.wealth.presentation.platform.detail.PlatformDetailRoute
import com.aha.wealth.presentation.platform.form.PlatformFormRoute
import com.aha.wealth.presentation.quickupdate.QuickUpdateRoute

@Composable
fun AhaNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier,
) {
    var assetsSection by rememberSaveable { mutableStateOf(AssetsSection.ASSETS) }
    // F-011: "Tạo mục tiêu" on G-S6 opens the goals tab with G-S3 open.
    var openGoalForm by rememberSaveable { mutableStateOf(false) }
    NavHost(
        navController = navController,
        startDestination = TopLevelDestination.OVERVIEW.route,
        modifier = modifier,
    ) {
        composable(TopLevelDestination.OVERVIEW.route) {
            DashboardRoute(
                onAddAsset = { navController.navigate(AssetRoutes.ADD) },
                onOpenCategory = { navController.navigate(AssetRoutes.category(it)) },
                onOpenPlatform = { navController.navigate(PlatformRoutes.detail(it)) },
                onOpenAssets = {
                    assetsSection = AssetsSection.ASSETS
                    navController.navigateToTopLevel(TopLevelDestination.ASSETS)
                },
                onOpenQuickUpdate = { navController.navigate(QuickUpdateRoutes.QUICK_UPDATE) },
                onOpenSettings = { navController.navigate(SettingsRoutes.SETTINGS) },
                onOpenGoal = { navController.navigate(GoalRoutes.detail(it)) },
            )
        }
        composable(TopLevelDestination.ASSETS.route) {
            AssetsTabScreen(
                section = assetsSection,
                onSectionChange = { assetsSection = it },
                onAddPlatform = { navController.navigate(PlatformRoutes.ADD) },
                onOpenPlatform = { navController.navigate(PlatformRoutes.detail(it)) },
                onAddAsset = { navController.navigate(AssetRoutes.ADD) },
                onOpenAsset = { navController.navigate(AssetRoutes.detail(it)) },
                onQuickUpdate = { navController.navigate(QuickUpdateRoutes.QUICK_UPDATE) },
            )
        }
        composable(QuickUpdateRoutes.QUICK_UPDATE) {
            QuickUpdateRoute(
                onClose = { navController.popBackStack() },
                onAddAsset = { navController.navigate(AssetRoutes.ADD) },
            )
        }
        composable(AssetRoutes.ADD) {
            CategoryPickerRoute(
                onPick = { navController.navigate(AssetRoutes.form(it)) },
                onClose = { navController.popBackStack() },
                onAddCategory = { navController.navigate(CategoryRoutes.NEW_TO_PICK) },
                onManageCategories = { navController.navigate(CategoryRoutes.MANAGE) },
            )
        }
        composable(CategoryRoutes.MANAGE) {
            CategoryListRoute(
                onBack = { navController.popBackStack() },
                onAddCategory = { navController.navigate(CategoryRoutes.NEW) },
                onOpenCategory = { navController.navigate(CategoryRoutes.edit(it)) },
            )
        }
        composable(CategoryRoutes.EDIT) {
            CategoryFormRoute(
                onSaved = { navController.popBackStack() },
                onExit = { navController.popBackStack() },
            )
        }
        composable(
            CategoryRoutes.NEW_PATTERN,
            arguments = listOf(navArgument(CategoryRoutes.ARG_PICK) { defaultValue = false }),
        ) { entry ->
            val pick = entry.arguments?.getBoolean(CategoryRoutes.ARG_PICK) == true
            CategoryFormRoute(
                onSaved = { id ->
                    if (pick) {
                        navController.navigate(AssetRoutes.form(id)) {
                            popUpTo(CategoryRoutes.NEW_PATTERN) { inclusive = true }
                        }
                    } else {
                        navController.popBackStack()
                    }
                },
                onExit = { navController.popBackStack() },
            )
        }
        composable(AssetRoutes.FORM) { entry ->
            val picked by entry.savedStateHandle.getStateFlow<String?>(PlatformRoutes.PICKED_ID, null).collectAsState()
            AssetFormRoute(
                onSaved = { id ->
                    navController.navigate(AssetRoutes.detail(id)) { popUpTo(AssetRoutes.ADD) { inclusive = true } }
                },
                onExit = { navController.popBackStack() },
                onAddPlatform = { navController.navigate(PlatformRoutes.ADD_TO_PICK) },
                pickedPlatformId = picked,
                onPickedPlatformHandled = { entry.savedStateHandle.remove<String>(PlatformRoutes.PICKED_ID) },
            )
        }
        composable(AssetRoutes.CATEGORY) {
            CategoryAssetsRoute(
                onBack = { navController.popBackStack() },
                onOpenAsset = { navController.navigate(AssetRoutes.detail(it)) },
            )
        }
        composable(AssetRoutes.DETAIL) {
            AssetDetailRoute(
                onBack = { navController.popBackStack() },
                onOpenPlatform = { navController.navigate(PlatformRoutes.detail(it)) },
                onEdit = { navController.navigate(AssetRoutes.edit(it)) },
                onOpenGoal = { navController.navigate(GoalRoutes.detail(it)) },
                onCreateGoal = {
                    openGoalForm = true
                    navController.navigateToTopLevel(TopLevelDestination.GOALS)
                },
            )
        }
        composable(AssetRoutes.EDIT) { entry ->
            val picked by entry.savedStateHandle.getStateFlow<String?>(PlatformRoutes.PICKED_ID, null).collectAsState()
            AssetEditRoute(
                onSaved = { navController.popBackStack() },
                onExit = { navController.popBackStack() },
                onAddPlatform = { navController.navigate(PlatformRoutes.ADD_TO_PICK) },
                pickedPlatformId = picked,
                onPickedPlatformHandled = { entry.savedStateHandle.remove<String>(PlatformRoutes.PICKED_ID) },
            )
        }
        goalGraph(navController, openForm = { openGoalForm }, onFormOpened = { openGoalForm = false })
        transactionGraph(navController)
        composable(TopLevelDestination.HISTORY.route) { ComingSoonScreen() }
        composable(
            PlatformRoutes.ADD_PATTERN,
            arguments = listOf(navArgument(PlatformRoutes.ARG_PICK) { defaultValue = false }),
        ) { entry ->
            val handBack: (String) -> Unit =
                if (entry.arguments?.getBoolean(PlatformRoutes.ARG_PICK) == true) {
                    { id -> navController.handBackPickedPlatform(id) }
                } else {
                    { id -> navController.openDetailInstead(PlatformRoutes.ADD_PATTERN, id) }
                }
            PlatformFormRoute(onSaved = handBack, onRestored = handBack, onExit = { navController.popBackStack() })
        }
        composable(PlatformRoutes.DETAIL) {
            PlatformDetailRoute(
                onBack = { navController.popBackStack() },
                onEdit = { navController.navigate(PlatformRoutes.edit(it)) },
                onOpenAsset = { navController.navigate(AssetRoutes.detail(it)) },
            )
        }
        composable(PlatformRoutes.EDIT) {
            PlatformFormRoute(
                onSaved = { navController.popBackStack() },
                onRestored = { id -> navController.openDetailInstead(PlatformRoutes.EDIT, id) },
                onExit = { navController.popBackStack() },
            )
        }
        settingsGraph(navController)
    }
}

private fun NavHostController.handBackPickedPlatform(platformId: String) {
    previousBackStackEntry?.savedStateHandle?.set(PlatformRoutes.PICKED_ID, platformId)
    popBackStack()
}

private fun NavHostController.openDetailInstead(
    formRoute: String,
    platformId: String,
) = navigate(PlatformRoutes.detail(platformId)) { popUpTo(formRoute) { inclusive = true } }
