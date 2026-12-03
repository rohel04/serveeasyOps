package com.example.serveeasyops

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Share
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.serveeasyops.navigation.Routes

data class BottomNavItem(
    val title: String,
    val route: String,
    val icon: ImageVector
)

val bottomNavItems = listOf(
    BottomNavItem("Home", Routes.DASHBOARD, Icons.Default.Dashboard),
    BottomNavItem("Bookings", Routes.BOOKINGS, Icons.Default.Menu),
    BottomNavItem("Map", Routes.MAP, Icons.Default.Map),
    BottomNavItem("Services", Routes.SERVICES, Icons.Default.Share)
)
