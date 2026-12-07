package com.aha.wealth.core.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.aha.wealth.presentation.platform.detail.PlatformDetailRoute
import com.aha.wealth.presentation.platform.form.PlatformFormRoute

object PlatformRoutes {
    const val ADD = "platform/new"
    const val ARG_PICK = "pick"
    const val ADD_PATTERN = "platform/new?$ARG_PICK={$ARG_PICK}"
    const val ADD_TO_PICK = "platform/new?$ARG_PICK=true"

    /** Key under which a platform made in pick mode hands its id back to the screen that asked for it. */
    const val PICKED_ID = "pickedPlatformId"
    const val ARG_ID = "platformId"
    const val DETAIL = "platform/{$ARG_ID}"
    const val EDIT = "platform/{$ARG_ID}/edit"

    fun detail(platformId: String) = "platform/$platformId"

    fun edit(platformId: String) = "platform/$platformId/edit"
}

/** Adding a platform (also to pick it for an asset), its detail and editing it. */
internal fun NavGraphBuilder.platformGraph(navController: NavHostController) {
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
}

private fun NavHostController.handBackPickedPlatform(platformId: String) {
    previousBackStackEntry?.savedStateHandle?.set(PlatformRoutes.PICKED_ID, platformId)
    popBackStack()
}

private fun NavHostController.openDetailInstead(
    formRoute: String,
    platformId: String,
) = navigate(PlatformRoutes.detail(platformId)) { popUpTo(formRoute) { inclusive = true } }
