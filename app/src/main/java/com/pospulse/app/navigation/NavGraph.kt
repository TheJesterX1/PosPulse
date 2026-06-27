package com.pospulse.app.navigation

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.*
import androidx.navigation.compose.*
import androidx.window.core.layout.WindowSizeClass
import androidx.window.core.layout.WindowWidthSizeClass
import com.pospulse.core.domain.model.StaffMember
import com.pospulse.core.ui.theme.*
import com.pospulse.feature.analytics.AnalyticsScreen
import com.pospulse.feature.inventory.InventoryScreen
import com.pospulse.feature.refund.RefundScreen
import com.pospulse.feature.register.RegisterScreen
import com.pospulse.feature.settings.SettingsScreen

sealed class Route(
    val path    : String,
    val label   : String,
    val icon    : ImageVector
) {
    object Register  : Route("register",  "Register",  Icons.Default.ShoppingCart)
    object Inventory : Route("inventory", "Inventory", Icons.Default.Inventory2)
    object Analytics : Route("analytics", "Analytics", Icons.Default.BarChart)
    object Refunds   : Route("refunds",   "Refunds",   Icons.Default.AssignmentReturn)
    object Settings  : Route("settings",  "Settings",  Icons.Default.Settings)
}

private val allRoutes = listOf(
    Route.Register,
    Route.Inventory,
    Route.Analytics,
    Route.Refunds,
    Route.Settings
)

@Composable
fun PosPulseNavHost(
    windowSizeClass: WindowSizeClass,
    currentStaff   : StaffMember?,
    lowStockCount  : Int
) {
    val navController = rememberNavController()
    val backStack     by navController.currentBackStackEntryAsState()
    val currentPath   = backStack?.destination?.route

    val isWide = windowSizeClass.windowWidthSizeClass != WindowWidthSizeClass.COMPACT

    fun go(path: String) = navController.navigate(path) {
        popUpTo(navController.graph.startDestinationId) { saveState = true }
        launchSingleTop = true
        restoreState    = true
    }

    if (isWide) {
        // Tablet: permanent navigation rail on left
        Row(Modifier.fillMaxSize()) {
            NavigationRail(
                containerColor = MaterialTheme.colorScheme.surface,
                modifier       = Modifier.fillMaxHeight()
            ) {
                Spacer(Modifier.weight(1f))
                allRoutes.forEach { route ->
                    NavigationRailItem(
                        selected    = currentPath == route.path,
                        onClick     = { go(route.path) },
                        icon        = {
                            BadgedBox(badge = {
                                if (route == Route.Inventory && lowStockCount > 0) {
                                    Badge { Text("$lowStockCount") }
                                }
                            }) {
                                Icon(route.icon, contentDescription = route.label)
                            }
                        },
                        label       = { Text(route.label) },
                        colors      = NavigationRailItemDefaults.colors(
                            selectedIconColor = PulseColors.Indigo400,
                            selectedTextColor = PulseColors.Indigo400,
                            indicatorColor    = PulseColors.IndigoGlow
                        )
                    )
                }
                Spacer(Modifier.weight(1f))
            }
            VerticalDivider(color = MaterialTheme.colorScheme.outline.copy(0.3f))
            NavHostContent(
                navController   = navController,
                windowSizeClass = windowSizeClass,
                currentStaff    = currentStaff,
                modifier        = Modifier.weight(1f)
            )
        }
    } else {
        // Phone: bottom navigation bar
        Scaffold(
            bottomBar = {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp
                ) {
                    allRoutes.forEach { route ->
                        NavigationBarItem(
                            selected = currentPath == route.path,
                            onClick  = { go(route.path) },
                            icon     = {
                                BadgedBox(badge = {
                                    if (route == Route.Inventory && lowStockCount > 0) {
                                        Badge { Text("$lowStockCount") }
                                    }
                                }) {
                                    Icon(route.icon, contentDescription = route.label)
                                }
                            },
                            label    = { Text(route.label) },
                            colors   = NavigationBarItemDefaults.colors(
                                selectedIconColor   = PulseColors.Indigo400,
                                selectedTextColor   = PulseColors.Indigo400,
                                indicatorColor      = PulseColors.IndigoGlow
                            )
                        )
                    }
                }
            }
        ) { innerPadding ->
            NavHostContent(
                navController   = navController,
                windowSizeClass = windowSizeClass,
                currentStaff    = currentStaff,
                modifier        = Modifier.padding(innerPadding)
            )
        }
    }
}

@Composable
private fun NavHostContent(
    navController  : NavHostController,
    windowSizeClass: WindowSizeClass,
    currentStaff   : StaffMember?,
    modifier       : Modifier = Modifier
) {
    NavHost(
        navController       = navController,
        startDestination    = Route.Register.path,
        modifier            = modifier,
        enterTransition     = {
            slideInHorizontally({ it / 5 }, tween(280)) + fadeIn(tween(280))
        },
        exitTransition      = {
            slideOutHorizontally({ -it / 5 }, tween(280)) + fadeOut(tween(280))
        },
        popEnterTransition  = {
            slideInHorizontally({ -it / 5 }, tween(280)) + fadeIn(tween(280))
        },
        popExitTransition   = {
            slideOutHorizontally({ it / 5 }, tween(280)) + fadeOut(tween(280))
        }
    ) {
        composable(Route.Register.path)  {
            RegisterScreen(windowSizeClass = windowSizeClass, currentStaff = currentStaff)
        }
        composable(Route.Inventory.path) { InventoryScreen() }
        composable(Route.Analytics.path) { AnalyticsScreen() }
        composable(Route.Refunds.path)   { RefundScreen() }
        composable(Route.Settings.path)  { SettingsScreen() }
    }
}
