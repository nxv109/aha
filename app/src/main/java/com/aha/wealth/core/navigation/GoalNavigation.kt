package com.aha.wealth.core.navigation

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import com.aha.wealth.presentation.goal.GoalDetailRoute
import com.aha.wealth.presentation.goal.GoalsRoute

/** F-011: the goals tab (G-S1) and one goal (G-S2). */
object GoalRoutes {
    const val ARG_ID = "goalId"
    const val DETAIL = "goals/{$ARG_ID}"

    /** Set on G-S1's entry by G-S2 after a delete: the deleted goal's name, for "Đã xoá mục tiêu {tên}". */
    const val DELETED_NAME = "deletedGoalName"

    /** Set on a new goal's G-S2 entry right after G-S1 opens it: its name, for "Đã tạo mục tiêu {tên}". */
    const val CREATED_NAME = "createdGoalName"

    fun detail(goalId: String) = "goals/$goalId"
}

internal fun NavGraphBuilder.goalGraph(navController: NavHostController) {
    composable(TopLevelDestination.GOALS.route) { entry ->
        val deleted by entry.savedStateHandle.getStateFlow<String?>(GoalRoutes.DELETED_NAME, null).collectAsState()
        GoalsRoute(
            onOpenGoal = { navController.navigate(GoalRoutes.detail(it)) },
            onCreated = { goalId, name ->
                navController.navigate(GoalRoutes.detail(goalId))
                navController.currentBackStackEntry?.savedStateHandle?.set(GoalRoutes.CREATED_NAME, name)
            },
            deletedName = deleted,
            onDeletedShown = { entry.savedStateHandle.remove<String>(GoalRoutes.DELETED_NAME) },
        )
    }
    composable(GoalRoutes.DETAIL) { entry ->
        val created by entry.savedStateHandle.getStateFlow<String?>(GoalRoutes.CREATED_NAME, null).collectAsState()
        GoalDetailRoute(
            onBack = { navController.popBackStack() },
            onDeleted = { name ->
                navController.previousBackStackEntry?.savedStateHandle?.set(GoalRoutes.DELETED_NAME, name)
                navController.popBackStack()
            },
            createdName = created,
            onCreatedShown = { entry.savedStateHandle.remove<String>(GoalRoutes.CREATED_NAME) },
        )
    }
}
