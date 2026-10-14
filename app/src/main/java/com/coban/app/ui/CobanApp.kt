package com.coban.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.coban.app.ui.scene.CobanScene
import com.coban.app.ui.scene.SceneBackground
import com.coban.app.ui.components.bouncyClickable
import com.coban.app.ui.dashboard.DashboardScreen
import com.coban.app.ui.history.HistoryScreen
import com.coban.app.ui.leaderboard.LeaderboardScreen
import com.coban.app.ui.mindmap.MindMapScreen
import com.coban.app.ui.riskyapps.RiskyAppsScreen
import com.coban.app.ui.session.SessionScreen
import com.coban.app.ui.sofra.SofraScreen
import com.coban.app.ui.theme.CobanColors

private enum class CobanDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val accent: Color,
    val scene: CobanScene
) {
    Session("session", "Sürü", Icons.Filled.Home, CobanColors.Meadow, CobanScene.Odak),
    Sofra("sofra", "Sofra", Icons.Filled.Face, CobanColors.LanternDeep, CobanScene.Sofra),
    Dashboard("dashboard", "Panom", Icons.Filled.List, CobanColors.Sky, CobanScene.Giris),
    History("history", "Geçmiş", Icons.Filled.DateRange, CobanColors.Lavender, CobanScene.Tamamlandi),
    Leaderboard("leaderboard", "Liderlik", Icons.Filled.Star, CobanColors.Lantern, CobanScene.Liderlik)
}

private const val RISKY_APPS_ROUTE = "risky_apps"
private const val MIND_MAP_ROUTE = "mind_map"
private val tabRoutes = CobanDestination.entries.map { it.route }.toSet()

/**
 * Yüzen alt gezinme çubuğunun kapladığı yükseklik. Sekme ekranları kaydırılabilir içeriğin
 * sonuna bu kadar boşluk ekler; böylece içerik çubuğun arkasından akar ama son öğe gizlenmez.
 */
val LocalBottomBarPadding = compositionLocalOf { 0.dp }
private val BottomBarHeight: Dp = 112.dp

@Composable
fun CobanApp() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = currentRoute == null || currentRoute in tabRoutes
    val scene = when (currentRoute) {
        RISKY_APPS_ROUTE -> CobanScene.Kurt
        MIND_MAP_ROUTE -> CobanScene.Zihin
        else -> CobanDestination.entries.find { it.route == currentRoute }?.scene ?: CobanScene.Odak
    }

    SceneBackground(scene = scene) {
        CompositionLocalProvider(LocalBottomBarPadding provides BottomBarHeight) {
            NavHost(
                navController = navController,
                startDestination = CobanDestination.Session.route,
                modifier = Modifier.fillMaxSize(),
                enterTransition = {
                    if (targetState.destination.route in tabRoutes) {
                        fadeIn(tween(260, delayMillis = 60)) + scaleIn(tween(320, easing = FastOutSlowInEasing), initialScale = 0.96f)
                    } else {
                        slideInHorizontally(tween(380, easing = FastOutSlowInEasing)) { it / 3 } + fadeIn(tween(300))
                    }
                },
                exitTransition = {
                    if (targetState.destination.route in tabRoutes) {
                        fadeOut(tween(140))
                    } else {
                        slideOutHorizontally(tween(380, easing = FastOutSlowInEasing)) { -it / 6 } + fadeOut(tween(250))
                    }
                },
                popEnterTransition = {
                    slideInHorizontally(tween(380, easing = FastOutSlowInEasing)) { -it / 6 } + fadeIn(tween(300))
                },
                popExitTransition = {
                    if (initialState.destination.route in tabRoutes) {
                        fadeOut(tween(140))
                    } else {
                        slideOutHorizontally(tween(340, easing = FastOutSlowInEasing)) { it / 3 } + fadeOut(tween(220))
                    }
                }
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

        AnimatedVisibility(
            visible = showBottomBar,
            enter = slideInVertically(spring(dampingRatio = 0.8f, stiffness = 300f)) { it } + fadeIn(),
            exit = slideOutVertically(tween(220)) { it } + fadeOut(tween(180)),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            FloatingNavBar(
                currentRoute = currentRoute,
                onSelect = { destination ->
                    navController.navigate(destination.route) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            )
        }
    }
}

@Composable
private fun FloatingNavBar(currentRoute: String?, onSelect: (CobanDestination) -> Unit) {
    val shape = RoundedCornerShape(32.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color.Transparent, CobanColors.Night.copy(alpha = 0.85f), CobanColors.Night)))
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .shadow(24.dp, shape, ambientColor = Color.Black, spotColor = Color.Black)
                .clip(shape)
                .background(CobanColors.NightRaised)
                .border(1.dp, CobanColors.GlassBorder, shape)
                .padding(6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CobanDestination.entries.forEach { destination ->
                NavItem(
                    destination = destination,
                    selected = currentRoute == destination.route,
                    onClick = { onSelect(destination) }
                )
            }
        }
    }
}

@Composable
private fun NavItem(destination: CobanDestination, selected: Boolean, onClick: () -> Unit) {
    val background by animateColorAsState(
        if (selected) destination.accent.copy(alpha = 0.16f) else Color.Transparent,
        tween(260),
        label = "navBg"
    )
    val tint by animateColorAsState(
        if (selected) destination.accent else CobanColors.TextMuted,
        tween(260),
        label = "navTint"
    )
    val iconScale by animateFloatAsState(
        if (selected) 1.12f else 1f,
        spring(dampingRatio = 0.4f, stiffness = 500f),
        label = "navIcon"
    )
    Row(
        modifier = Modifier
            .bouncyClickable(pressedScale = 0.9f, onClick = onClick)
            .clip(RoundedCornerShape(26.dp))
            .background(background)
            .height(52.dp)
            .padding(horizontal = 12.dp)
            .animateContentSize(spring(dampingRatio = 0.75f, stiffness = 400f)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            destination.icon,
            contentDescription = destination.label,
            tint = tint,
            modifier = Modifier
                .size(22.dp)
                .graphicsLayer { scaleX = iconScale; scaleY = iconScale }
        )
        AnimatedVisibility(
            visible = selected,
            enter = fadeIn(tween(200, delayMillis = 80)) + expandHorizontally(),
            exit = fadeOut(tween(100)) + shrinkHorizontally()
        ) {
            Row {
                Spacer(Modifier.width(8.dp))
                Text(destination.label, style = MaterialTheme.typography.labelLarge, color = tint)
            }
        }
    }
}
