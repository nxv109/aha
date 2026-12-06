package com.aha.wealth.core.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import com.aha.wealth.presentation.settings.SettingsRoute
import com.aha.wealth.presentation.settings.stale.StaleThresholdsRoute

/** F-019's settings, opened from the gear on S0; F-008 brings its first screens. */
object SettingsRoutes {
    const val SETTINGS = "settings"
    const val STALE_THRESHOLDS = "settings/stale-thresholds"
}

internal fun NavGraphBuilder.settingsGraph(navController: NavHostController) {
    composable(SettingsRoutes.SETTINGS) {
        SettingsRoute(
            onBack = { navController.popBackStack() },
            onOpenStaleThresholds = { navController.navigate(SettingsRoutes.STALE_THRESHOLDS) },
            onOpenCategories = { navController.navigate(CategoryRoutes.MANAGE) },
        )
    }
    composable(SettingsRoutes.STALE_THRESHOLDS) {
        StaleThresholdsRoute(onBack = { navController.popBackStack() })
    }
}
