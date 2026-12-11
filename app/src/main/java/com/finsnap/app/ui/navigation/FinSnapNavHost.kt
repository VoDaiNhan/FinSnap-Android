package com.finsnap.app.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.finsnap.app.ui.add.AddTransactionScreen
import com.finsnap.app.ui.budget.BudgetScreen
import com.finsnap.app.ui.dashboard.DashboardScreen
import com.finsnap.app.ui.settings.SettingsScreen
import com.finsnap.app.ui.transactions.TransactionsScreen

sealed class TopLevelDestination(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    data object Overview : TopLevelDestination("overview", "Overview", Icons.Outlined.Dashboard)
    data object Activity : TopLevelDestination("activity", "Activity", Icons.Outlined.ReceiptLong)
    data object Budget : TopLevelDestination("budget", "Budget", Icons.Outlined.AccountBalanceWallet)
    data object Settings : TopLevelDestination("settings", "Settings", Icons.Outlined.Settings)

    companion object {
        val items = listOf(Overview, Activity, Budget, Settings)
    }
}

private const val ROUTE_ADD = "add?transactionId={transactionId}&scan={scan}"

@Composable
fun FinSnapNavHost() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val showBottomBar = TopLevelDestination.items.any { item ->
        currentDestination?.hierarchy?.any { it.route == item.route } == true
    }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    TopLevelDestination.items.forEach { destination ->
                        val selected = currentDestination?.hierarchy?.any { it.route == destination.route } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(destination.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(destination.icon, contentDescription = destination.label) },
                            label = { Text(destination.label) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = TopLevelDestination.Overview.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(TopLevelDestination.Overview.route) {
                DashboardScreen(
                    onAddClick = { navController.navigate("add?transactionId=0&scan=false") },
                    onScanReceiptClick = { navController.navigate("add?transactionId=0&scan=true") },
                    onSeeAllClick = { navController.navigate(TopLevelDestination.Activity.route) },
                    onTransactionClick = { id -> navController.navigate("add?transactionId=$id&scan=false") }
                )
            }
            composable(TopLevelDestination.Activity.route) {
                TransactionsScreen(
                    onAddClick = { navController.navigate("add?transactionId=0&scan=false") },
                    onTransactionClick = { id -> navController.navigate("add?transactionId=$id&scan=false") }
                )
            }
            composable(TopLevelDestination.Budget.route) {
                BudgetScreen()
            }
            composable(TopLevelDestination.Settings.route) {
                SettingsScreen()
            }
            composable(
                route = ROUTE_ADD,
                arguments = listOf(
                    navArgument("transactionId") {
                        type = NavType.LongType
                        defaultValue = 0L
                    },
                    navArgument("scan") {
                        type = NavType.BoolType
                        defaultValue = false
                    }
                )
            ) { entry ->
                val autoScan = entry.arguments?.getBoolean("scan") ?: false
                AddTransactionScreen(
                    autoLaunchScanner = autoScan,
                    onDone = { navController.popBackStack() }
                )
            }
        }
    }
}
