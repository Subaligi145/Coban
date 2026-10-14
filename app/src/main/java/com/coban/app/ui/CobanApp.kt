package com.coban.app.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.coban.app.ui.dashboard.DashboardScreen
import com.coban.app.ui.history.HistoryScreen
import com.coban.app.ui.leaderboard.LeaderboardScreen
import com.coban.app.ui.mindmap.MindMapScreen
import com.coban.app.ui.riskyapps.RiskyAppsScreen
import com.coban.app.ui.session.SessionScreen
import com.coban.app.ui.sofra.SofraScreen

private enum class CobanDestination(val route: String, val label: String, val icon: ImageVector) {
    Session("session", "Sürü", Icons.Filled.Home),
    Sofra("sofra", "Sofra", Icons.Filled.Face),
    Dashboard("dashboard", "Panom", Icons.Filled.List),
    History("history", "Geçmiş", Icons.Filled.DateRange),
    Leaderboard("leaderboard", "Liderlik", Icons.Filled.Star)
}

private const val RISKY_APPS_ROUTE = "risky_apps"
private const val MIND_MAP_ROUTE = "mind_map"

@Composable
fun CobanApp() {
    val navController = rememberNavController()
    Scaffold(
        bottomBar = {
            val backStackEntry by navController.currentBackStackEntryAsState()
            val currentRoute = backStackEntry?.destination?.route
            NavigationBar {
                CobanDestination.entries.forEach { destination ->
                    NavigationBarItem(
                        selected = currentRoute == destination.route,
                        onClick = {
                            navController.navigate(destination.route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = destination.icon,
                                contentDescription = destination.label
                            )
                        },
                        label = { Text(destination.label) }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = CobanDestination.Session.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(CobanDestination.Session.route) {
                SessionScreen(onOpenMindMap = { navController.navigate(MIND_MAP_ROUTE) })
            }
            composable(CobanDestination.Sofra.route) { SofraScreen() }
            composable(CobanDestination.Dashboard.route) {
                DashboardScreen(onManageRiskyApps = { navController.navigate(RISKY_APPS_ROUTE) })
            }
            composable(CobanDestination.History.route) { HistoryScreen() }
            composable(CobanDestination.Leaderboard.route) { LeaderboardScreen() }
            composable(RISKY_APPS_ROUTE) {
                RiskyAppsScreen(onBack = { navController.popBackStack() })
            }
            composable(MIND_MAP_ROUTE) {
                MindMapScreen(onBack = { navController.popBackStack() })
            }
        }
    }
}
