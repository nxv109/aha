package com.aha.wealth.presentation

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.aha.wealth.core.designsystem.LocalAmountVisibility
import com.aha.wealth.core.navigation.AhaNavHost
import com.aha.wealth.core.navigation.TopLevelDestination
import com.aha.wealth.core.navigation.navigateToTopLevel

@Composable
fun AhaApp(
    navController: NavHostController = rememberNavController(),
    amountVisibility: AmountVisibilityViewModel = hiltViewModel(),
) {
    val visibility by amountVisibility.visibility.collectAsStateWithLifecycle()
    CompositionLocalProvider(LocalAmountVisibility provides visibility) {
        AhaScaffold(navController)
    }
}

@Composable
private fun AhaScaffold(navController: NavHostController) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val onTopLevel =
        currentDestination == null || TopLevelDestination.entries.any { it.route == currentDestination.route }

    Scaffold(
        bottomBar = {
            if (onTopLevel) {
                NavigationBar {
                    TopLevelDestination.entries.forEach { destination ->
                        val label = stringResource(destination.labelRes)
                        NavigationBarItem(
                            selected = currentDestination?.hierarchy?.any { it.route == destination.route } == true,
                            onClick = { navController.navigateToTopLevel(destination) },
                            icon = { Icon(destination.icon, contentDescription = null) },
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
