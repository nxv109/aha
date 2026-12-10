package com.aha.wealth.presentation

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.aha.wealth.R
import com.aha.wealth.core.designsystem.LocalAmountVisibility
import com.aha.wealth.core.navigation.AhaNavHost
import com.aha.wealth.core.navigation.TopLevelDestination
import com.aha.wealth.core.navigation.navigateToTopLevel
import com.aha.wealth.domain.backup.RestoreNotice
import kotlinx.coroutines.launch

@Composable
fun AhaApp(
    navController: NavHostController = rememberNavController(),
    amountVisibility: AmountVisibilityViewModel = hiltViewModel(),
    restoreNotice: RestoreNoticeViewModel = hiltViewModel(),
    pendingDestination: PendingDestinationViewModel = hiltViewModel(),
) {
    PendingDestinationEffect(pendingDestination, navController)
    val visibility by amountVisibility.visibility.collectAsStateWithLifecycle()
    CompositionLocalProvider(LocalAmountVisibility provides visibility) {
        AhaScaffold(navController, restoreNotice)
    }
}

/** R6 of F-019: this runs only once the lock is open, because the lock gate draws [AhaApp] only then. */
@Composable
private fun PendingDestinationEffect(
    viewModel: PendingDestinationViewModel,
    navController: NavHostController,
) {
    val destination by viewModel.destination.collectAsStateWithLifecycle()
    LaunchedEffect(destination) {
        val route = destination ?: return@LaunchedEffect
        navController.navigate(route) { launchSingleTop = true }
        viewModel.consume()
    }
}

@Composable
private fun RestoreNoticeEffect(
    viewModel: RestoreNoticeViewModel,
    snackbar: SnackbarHostState,
) {
    val notice by viewModel.notice.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val text =
        when (val current = notice) {
            null -> null
            RestoreNotice.Undone -> stringResource(R.string.restore_notice_undone)
            is RestoreNotice.Restored -> stringResource(R.string.restore_notice_restored, current.fileName)
        }
    LaunchedEffect(text) {
        if (text != null) {
            viewModel.onShown()
            // onShown() changes the key of this effect, which cancels it: show the snackbar in the screen's scope.
            scope.launch { snackbar.showSnackbar(text) }
        }
    }
}

@Composable
private fun AhaScaffold(
    navController: NavHostController,
    restoreNotice: RestoreNoticeViewModel,
) {
    val snackbar = remember { SnackbarHostState() }
    RestoreNoticeEffect(restoreNotice, snackbar)
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val onTopLevel =
        currentDestination == null || TopLevelDestination.entries.any { it.route == currentDestination.route }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            if (onTopLevel) {
                NavigationBar {
                    TopLevelDestination.entries.forEach { destination ->
                        val label = stringResource(destination.labelRes)
                        NavigationBarItem(
                            selected = currentDestination?.hierarchy?.any { it.route == destination.route } == true,
                            onClick = { navController.navigateToTopLevel(destination) },
                            icon = { Icon(painterResource(destination.icon), contentDescription = null) },
                            label = { Text(label) },
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        AhaNavHost(navController = navController, modifier = Modifier.padding(innerPadding))
    }
}
