package com.shadow.client.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.shadow.client.ui.screen.home.HomeScreen
import com.shadow.client.ui.screen.logs.LogsScreen
import com.shadow.client.ui.screen.routing.RoutingScreen
import com.shadow.client.ui.screen.scanner.QRScannerScreen
import com.shadow.client.ui.screen.server.ServerEditScreen
import com.shadow.client.ui.screen.server.ServerListScreen
import com.shadow.client.ui.screen.settings.SettingsScreen
import com.shadow.client.ui.screen.subscription.SubscriptionScreen

sealed class Screen(val route: String) {
    data object Home : Screen("home")
    data object Servers : Screen("servers")
    data object ServerEdit : Screen("server_edit/{serverId}") {
        fun createRoute(serverId: Long = -1L) = "server_edit/$serverId"
    }
    data object Subscriptions : Screen("subscriptions")
    data object QRScanner : Screen("qr_scanner")
    data object Routing : Screen("routing")
    data object Settings : Screen("settings")
    data object Logs : Screen("logs")
}

data class BottomNavItem(
    val screen: Screen,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

val bottomNavItems = listOf(
    BottomNavItem(Screen.Home, "首页", Icons.Filled.Home, Icons.Outlined.Home),
    BottomNavItem(Screen.Servers, "节点", Icons.Filled.Storage, Icons.Outlined.Storage),
    BottomNavItem(Screen.Routing, "分流", Icons.Filled.SwapVert, Icons.Outlined.SwapVert),
    BottomNavItem(Screen.Settings, "设置", Icons.Filled.Settings, Icons.Outlined.Settings),
)

@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val showBottomBar = bottomNavItems.any { item ->
        currentDestination?.hierarchy?.any { it.route == item.screen.route } == true
    }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    bottomNavItems.forEach { item ->
                        val selected = currentDestination?.hierarchy?.any {
                            it.route == item.screen.route
                        } == true

                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(item.screen.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = item.label
                                )
                            },
                            label = { Text(item.label) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        AppNavHost(
            navController = navController,
            modifier = Modifier.padding(innerPadding)
        )
    }
}

@Composable
fun AppNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = Screen.Home.route,
        modifier = modifier,
    ) {
        composable(Screen.Home.route) {
            HomeScreen(
                onNavigateToServers = {
                    navController.navigate(Screen.Servers.route)
                }
            )
        }

        composable(Screen.Servers.route) {
            ServerListScreen(
                onNavigateToEdit = { serverId ->
                    navController.navigate(Screen.ServerEdit.createRoute(serverId))
                },
                onNavigateToSubscriptions = {
                    navController.navigate(Screen.Subscriptions.route)
                },
                onNavigateToScanner = {
                    navController.navigate(Screen.QRScanner.route)
                }
            )
        }

        composable(
            route = Screen.ServerEdit.route,
            arguments = listOf(
                navArgument("serverId") { type = NavType.LongType; defaultValue = -1L }
            )
        ) {
            ServerEditScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Screen.Subscriptions.route) {
            SubscriptionScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Screen.QRScanner.route) {
            QRScannerScreen(
                onNavigateBack = { navController.popBackStack() },
                onServerAdded = { navController.popBackStack() }
            )
        }

        composable(Screen.Routing.route) {
            RoutingScreen()
        }

        composable(Screen.Settings.route) {
            SettingsScreen(
                onNavigateToLogs = {
                    navController.navigate(Screen.Logs.route)
                }
            )
        }

        composable(Screen.Logs.route) {
            LogsScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}
