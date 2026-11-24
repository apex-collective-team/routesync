package com.example.routesync.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.routesync.RouteSyncApplication
import com.example.routesync.ui.commuter.CommuterScreen
import com.example.routesync.ui.commuter.CommuterViewModel
import com.example.routesync.ui.staff.StaffLoginScreen

object NavDestinations {
    const val COMMUTER = "commuter"
    const val STAFF_LOGIN = "staff_login"
    const val DRIVER = "driver"
    const val BUS_ADMIN = "bus_admin"
    const val SUPER_ADMIN = "super_admin"
}

@Composable
fun AppNavGraph(
    navController: NavHostController = rememberNavController()
) {
    val context = LocalContext.current.applicationContext as RouteSyncApplication
    val commuterViewModel: CommuterViewModel = viewModel(
        factory = CommuterViewModel.factory(
            transitRepository = context.container.transitRepository,
            reminderScheduler = context.container.reminderScheduler
        )
    )

    NavHost(
        navController = navController,
        startDestination = NavDestinations.COMMUTER
    ) {
        composable(NavDestinations.COMMUTER) {
            CommuterScreen(
                viewModel = commuterViewModel,
                onStaffPortalClick = {
                    navController.navigate(NavDestinations.STAFF_LOGIN)
                }
            )
        }

        composable(NavDestinations.STAFF_LOGIN) {
            StaffLoginScreen(
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }
    }
}
