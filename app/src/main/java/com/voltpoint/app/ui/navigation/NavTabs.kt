package com.voltpoint.app.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.EventNote
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.ElectricBolt
import androidx.compose.material.icons.outlined.EvStation
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import com.voltpoint.app.ui.components.BottomNavItem

val UserTabs: List<BottomNavItem> = listOf(
    BottomNavItem(UserRoutes.HOME, "Головна", Icons.Outlined.Home),
    BottomNavItem(UserRoutes.STATIONS, "Станції", Icons.Outlined.EvStation),
    BottomNavItem(UserRoutes.BOOKINGS, "Бронювання", Icons.AutoMirrored.Outlined.EventNote),
    BottomNavItem(UserRoutes.HISTORY, "Історія", Icons.Outlined.History),
    BottomNavItem(UserRoutes.PROFILE, "Профіль", Icons.Outlined.Person),
)

val AdminTabs: List<BottomNavItem> = listOf(
    BottomNavItem(AdminRoutes.OVERVIEW, "Огляд", Icons.Outlined.Dashboard),
    BottomNavItem(AdminRoutes.STATIONS, "Станції", Icons.Outlined.EvStation),
    BottomNavItem(AdminRoutes.SESSIONS, "Сеанси", Icons.Outlined.ElectricBolt),
    BottomNavItem(AdminRoutes.CLIENTS, "Клієнти", Icons.Outlined.Groups),
    BottomNavItem(AdminRoutes.ANALYTICS, "Аналітика", Icons.Outlined.Analytics),
)
