package com.aha.wealth.core.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.aha.wealth.presentation.history.HistoryRoute
import com.aha.wealth.presentation.transaction.RecordTransactionRoute

/** F-013: TX-S1, recording a new transaction or editing one. */
object TransactionRoutes {
    const val ARG_ASSET_ID = "assetId"
    const val ARG_ID = "transactionId"

    /** [ARG_ASSET_ID] set (from S7): the asset is chosen and locked; absent (from S0): the user picks one. */
    const val NEW = "transaction/new?$ARG_ASSET_ID={$ARG_ASSET_ID}"
    const val EDIT = "transaction/{$ARG_ID}/edit"

    /** Set on the previous entry after a new transaction is saved: its id, for the snackbar and T7's dialog. */
    const val RECORDED_ID = "recordedTransactionId"

    fun new(assetId: String? = null) = assetId?.let { "transaction/new?$ARG_ASSET_ID=$it" } ?: "transaction/new"

    fun edit(transactionId: String) = "transaction/$transactionId/edit"
}

internal fun NavGraphBuilder.transactionGraph(navController: NavHostController) {
    composable(
        TransactionRoutes.NEW,
        arguments =
            listOf(
                navArgument(TransactionRoutes.ARG_ASSET_ID) {
                    nullable = true
                    defaultValue = null
                },
            ),
    ) {
        RecordTransactionRoute(
            onSaved = { saved ->
                navController.previousBackStackEntry?.savedStateHandle?.set(
                    TransactionRoutes.RECORDED_ID,
                    saved.transaction.id,
                )
                navController.popBackStack()
            },
            onExit = { navController.popBackStack() },
        )
    }
    composable(TransactionRoutes.EDIT) {
        RecordTransactionRoute(onSaved = { navController.popBackStack() }, onExit = { navController.popBackStack() })
    }
}

/** F-013: H-S1, the history tab; [showAssetId] is S7's "Xem tất cả", cleared through [onAssetShown]. */
internal fun NavGraphBuilder.historyGraph(
    navController: NavHostController,
    showAssetId: () -> String?,
    onAssetShown: () -> Unit,
) {
    composable(TopLevelDestination.HISTORY.route) {
        HistoryRoute(
            onEditTransaction = { navController.navigate(TransactionRoutes.edit(it)) },
            onOpenAsset = { navController.navigate(AssetRoutes.detail(it)) },
            showAssetId = showAssetId(),
            onAssetShown = onAssetShown,
        )
    }
}
