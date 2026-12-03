package com.example.serveeasyops.navigation

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.navDeepLink
import com.example.serveeasyops.bottomNavItems
import com.example.serveeasyops.features.auth.screen.LoginScreen
import com.example.serveeasyops.features.auth.viewmodel.SessionViewModel
import com.example.serveeasyops.features.bookings.screen.BookingDetailScreen
import com.example.serveeasyops.features.bookings.screen.BookingListScreen
import com.example.serveeasyops.features.dashboard.screen.DashboardScreen
import com.example.serveeasyops.features.map.screen.MapScreen
import com.example.serveeasyops.features.services.screen.ServicesScreen

@Composable
fun AppNavigation(sessionViewModel: SessionViewModel = hiltViewModel()) {
    val navController = rememberNavController()
    val session by sessionViewModel.session.collectAsStateWithLifecycle()
    val startDestination = remember { if (sessionViewModel.session.value != null) Routes.DASHBOARD else Routes.LOGIN }
    val route = navController.currentBackStackEntryAsState().value?.destination?.route
    val loggedIn = session != null

    LaunchedEffect(loggedIn) {
        val current = navController.currentDestination?.route
        if (!loggedIn && current != Routes.LOGIN) {
            navController.navigate(Routes.LOGIN) {
                popUpTo(navController.graph.id) { inclusive = true }
            }
        } else if (loggedIn && current == Routes.LOGIN) {
            navController.navigate(Routes.DASHBOARD) {
                popUpTo(Routes.LOGIN) { inclusive = true }
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            if (route in bottomNavItems.map { it.route }) {
                NavigationBar {
                    bottomNavItems.forEach { item ->
                        NavigationBarItem(
                            selected = route == item.route,
                            onClick = { navController.openTab(item.route) },
                            icon = { Icon(item.icon, contentDescription = item.title) },
                            label = { Text(item.title) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Routes.LOGIN) { LoginScreen() }
            composable(Routes.DASHBOARD) { DashboardScreen() }
            composable(Routes.BOOKINGS) {
                BookingListScreen(onOpen = { navController.navigate(Routes.bookingDetail(it)) })
            }
            composable(Routes.MAP) {
                MapScreen(onOpen = { navController.navigate(Routes.bookingDetail(it)) })
            }
            composable(Routes.SERVICES) { ServicesScreen() }
            composable(
                route = Routes.BOOKING_DETAIL,
                arguments = listOf(navArgument(Routes.BOOKING_ID) { type = NavType.StringType }),
                deepLinks = listOf(navDeepLink { uriPattern = Routes.DEEP_LINK })
            ) {
                BookingDetailScreen(onBack = { navController.popBackStack() })
            }
        }
    }
}

private fun NavHostController.openTab(route: String) {
    navigate(route) {
        popUpTo(Routes.DASHBOARD) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
