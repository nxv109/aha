package com.aha.wealth.core.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import com.aha.wealth.presentation.ComingSoonScreen
import com.aha.wealth.presentation.goal.GoalsRoute

/** F-011: the goals tab (G-S1) and one goal (G-S2). */
object GoalRoutes {
    const val ARG_ID = "goalId"
    const val DETAIL = "goals/{$ARG_ID}"

    fun detail(goalId: String) = "goals/$goalId"
}

internal fun NavGraphBuilder.goalGraph(navController: NavHostController) {
    composable(TopLevelDestination.GOALS.route) {
        GoalsRoute(
            onOpenGoal = { navController.navigate(GoalRoutes.detail(it)) },
            onCreateGoal = {},
        )
    }
    composable(GoalRoutes.DETAIL) { ComingSoonScreen() }
}
