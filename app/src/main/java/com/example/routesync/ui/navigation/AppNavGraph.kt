package com.example.routesync.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.routesync.RouteSyncApplication
import com.example.routesync.ui.commuter.CommuterScreen
import com.example.routesync.ui.commuter.CommuterViewModel
import com.example.routesync.ui.staff.BusAdminScreen
import com.example.routesync.ui.staff.DriverPortalScreen
import com.example.routesync.ui.staff.StaffLoginScreen
import com.example.routesync.ui.staff.StaffViewModel
import com.example.routesync.ui.staff.SuperAdminScreen

object NavDestinations {
    const val COMMUTER = "commuter"
    const val STAFF_LOGIN = "staff_login"
    const val DRIVER = "driver"
    const val BUS_ADMIN = "bus_admin"
    const val SUPER_ADMIN = "super_admin"
}

@Composable
fun AppNavGraph(
    isDarkTheme: Boolean = false,
    onToggleTheme: () -> Unit = {},
    navController: NavHostController = rememberNavController()
) {
    val context = LocalContext.current.applicationContext as RouteSyncApplication
    val currentBackStackEntry by navController.currentBackStackEntryAsState()
    var staffNavigationInFlight by remember { mutableStateOf(false) }

    // The commuter destination remains in the back stack while the staff flow is open.
    // Reset the tap lock only after the user returns to that destination.
    LaunchedEffect(currentBackStackEntry?.destination?.route) {
        if (currentBackStackEntry?.destination?.route == NavDestinations.COMMUTER) {
            staffNavigationInFlight = false
        }
    }

    val commuterViewModel: CommuterViewModel = viewModel(
        factory = CommuterViewModel.factory(
            transitRepository = context.container.transitRepository,
            reminderScheduler = context.container.reminderScheduler
        )
    )
    // One activity-scoped instance is shared by all staff destinations. This avoids resolving
    // a transient parent entry while a navigation transition is still being applied.
    val staffViewModel: StaffViewModel = viewModel(
        factory = StaffViewModel.factory(
            transitRepository = context.container.transitRepository
        )
    )

    NavHost(
        navController = navController,
        startDestination = NavDestinations.COMMUTER
    ) {
        composable(NavDestinations.COMMUTER) {
            CommuterScreen(
                viewModel = commuterViewModel,
                isDarkTheme = isDarkTheme,
                onToggleTheme = onToggleTheme,
                onStaffPortalClick = {
                    // Lock before navigating. Checking the destination alone leaves a short
                    // in-flight window where repeated touch events can enqueue the nested graph.
                    val alreadyInStaffFlow = navController.currentDestination?.route
                        ?.let { it != NavDestinations.COMMUTER } ?: false
                    if (!staffNavigationInFlight && !alreadyInStaffFlow) {
                        staffNavigationInFlight = true
                        navController.navigate(NavDestinations.STAFF_LOGIN) {
                            launchSingleTop = true
                        }
                    }
                }
            )
        }

        composable(NavDestinations.STAFF_LOGIN) {
            StaffLoginScreen(
                viewModel = staffViewModel,
                onNavigateBack = { navController.popBackStack() },
                onDriverAuthenticated = {
                    navController.navigate(NavDestinations.DRIVER) {
                        popUpTo(NavDestinations.STAFF_LOGIN) { inclusive = true }
                    }
                },
                onBusAdminAuthenticated = {
                    navController.navigate(NavDestinations.BUS_ADMIN) {
                        popUpTo(NavDestinations.STAFF_LOGIN) { inclusive = true }
                    }
                },
                onSuperAdminAuthenticated = {
                    navController.navigate(NavDestinations.SUPER_ADMIN) {
                        popUpTo(NavDestinations.STAFF_LOGIN) { inclusive = true }
                    }
                }
            )
        }

        composable(NavDestinations.DRIVER) {
            DriverPortalScreen(
                viewModel = staffViewModel,
                onLogout = { navController.popBackStack() }
            )
        }

        composable(NavDestinations.BUS_ADMIN) {
            BusAdminScreen(
                viewModel = staffViewModel,
                onLogout = { navController.popBackStack() }
            )
        }

        composable(NavDestinations.SUPER_ADMIN) {
            SuperAdminScreen(
                viewModel = staffViewModel,
                onLogout = { navController.popBackStack() }
            )
        }
    }
}
