package com.aha.wealth.core.navigation

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import com.aha.wealth.presentation.asset.detail.AssetDetailRoute

object AssetRoutes {
    const val ADD = "asset/new"
    const val ARG_ID = "assetId"
    const val DETAIL = "asset/{$ARG_ID}"
    const val EDIT = "asset/{$ARG_ID}/edit"
    const val ARG_CATEGORY = "categoryId"
    const val FORM = "asset/new/{$ARG_CATEGORY}"

    /** S8 of F-007: the tracked assets of one group. */
    const val CATEGORY = "asset/category/{$ARG_CATEGORY}"

    fun detail(assetId: String) = "asset/$assetId"

    fun edit(assetId: String) = "asset/$assetId/edit"

    fun form(categoryId: String) = "asset/new/$categoryId"

    fun category(categoryId: String) = "asset/category/$categoryId"
}

/**
 * S7; [onCreateGoal] opens G-S3 on the goals tab (F-011). A transaction TX-S1 records comes back as its id, and
 * [onSeeAllTransactions] opens the history tab on the asset (F-013).
 */
internal fun NavGraphBuilder.assetDetail(
    navController: NavHostController,
    onCreateGoal: () -> Unit,
    onSeeAllTransactions: (assetId: String) -> Unit,
) {
    composable(AssetRoutes.DETAIL) { entry ->
        val recorded by entry.savedStateHandle
            .getStateFlow<String?>(
                TransactionRoutes.RECORDED_ID,
                null,
            ).collectAsState()
        AssetDetailRoute(
            onBack = { navController.popBackStack() },
            onOpenPlatform = { navController.navigate(PlatformRoutes.detail(it)) },
            onEdit = { navController.navigate(AssetRoutes.edit(it)) },
            onOpenGoal = { navController.navigate(GoalRoutes.detail(it)) },
            onCreateGoal = onCreateGoal,
            onRecordTransaction = { navController.navigate(TransactionRoutes.new(it)) },
            recordedTransactionId = recorded,
            onRecordedHandled = { entry.savedStateHandle.remove<String>(TransactionRoutes.RECORDED_ID) },
            onEditTransaction = { navController.navigate(TransactionRoutes.edit(it)) },
            onSeeAllTransactions = onSeeAllTransactions,
        )
    }
}
