package com.voltpoint.app.ui.admin

import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.voltpoint.app.ui.admin.stations.AdminStationListScreen
import com.voltpoint.app.ui.admin.stations.StationDetailScreen
import com.voltpoint.app.ui.admin.stations.StationFormScreen
import com.voltpoint.app.ui.admin.stations.TariffHistoryScreen
import com.voltpoint.app.ui.reservations.ReservationListScreen
import com.voltpoint.app.ui.reservations.ReservationDetailScreen
import com.voltpoint.app.ui.charging.ChargingDetailScreen
import com.voltpoint.app.ui.charging.AdminChargingList
import com.voltpoint.app.ui.components.VpScreen
import com.voltpoint.app.ui.admin.insights.AdminOverviewScreen
import com.voltpoint.app.ui.admin.insights.AdminAnalyticsScreen
import com.voltpoint.app.ui.admin.insights.AdminClientsScreen
import com.voltpoint.app.ui.admin.insights.ClientDetailScreen
import com.voltpoint.app.domain.model.User
import com.voltpoint.app.domain.model.UserRole
import com.voltpoint.app.ui.components.ConfirmDialog
import com.voltpoint.app.ui.components.VpBottomBar
import com.voltpoint.app.ui.navigation.AdminRoutes
import com.voltpoint.app.ui.navigation.AdminTabs
import com.voltpoint.app.ui.navigation.navigateToTab
import com.voltpoint.app.ui.navigation.startRouteFor
import com.voltpoint.app.ui.profile.ChangePasswordScreen
import com.voltpoint.app.ui.profile.ProfileScreen

@Composable
fun AdminShell(user: User, onLogout: () -> Unit) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    var confirmLogout by rememberSaveable { mutableStateOf(false) }

    val topActions: @Composable RowScope.() -> Unit = {
        IconButton(onClick = { navController.navigate(AdminRoutes.PROFILE) { launchSingleTop = true } }) {
            Icon(Icons.Outlined.AccountCircle, contentDescription = "Профіль")
        }
        IconButton(onClick = { confirmLogout = true }) {
            Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = "Вийти")
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (currentRoute in AdminRoutes.tabRoutes) {
                VpBottomBar(AdminTabs, currentRoute) { navController.navigateToTab(it.route) }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = startRouteFor(UserRole.ADMIN),
            modifier = Modifier.padding(padding).consumeWindowInsets(padding),
        ) {
            composable(AdminRoutes.OVERVIEW) { AdminOverviewScreen(topActions, onActive = { navController.navigate(AdminRoutes.ACTIVE_SESSIONS) }) }
            composable(AdminRoutes.STATIONS) {
                AdminStationListScreen(
                    topActions = topActions,
                    onOpenStation = { id -> navController.navigate(AdminRoutes.stationDetail(id)) },
                    onCreateStation = { navController.navigate(AdminRoutes.STATION_CREATE) },
                )
            }
            composable(AdminRoutes.STATION_CREATE) {
                StationFormScreen(
                    stationId = null,
                    onBack = { navController.popBackStack() },
                    onSaved = { id ->
                        navController.navigate(AdminRoutes.stationDetail(id)) {
                            popUpTo(AdminRoutes.STATION_CREATE) { inclusive = true }
                        }
                    },
                )
            }
            composable(
                AdminRoutes.STATION_DETAIL,
                arguments = listOf(navArgument(AdminRoutes.ARG_STATION_ID) { type = NavType.LongType }),
            ) { entry ->
                val stationId = entry.arguments?.getLong(AdminRoutes.ARG_STATION_ID) ?: return@composable
                StationDetailScreen(
                    stationId = stationId,
                    onBack = { navController.popBackStack() },
                    onEdit = { id -> navController.navigate(AdminRoutes.stationEdit(id)) },
                    onOpenTariffHistory = { portId -> navController.navigate(AdminRoutes.portTariffs(portId)) },
                )
            }
            composable(
                AdminRoutes.STATION_EDIT,
                arguments = listOf(navArgument(AdminRoutes.ARG_STATION_ID) { type = NavType.LongType }),
            ) { entry ->
                val stationId = entry.arguments?.getLong(AdminRoutes.ARG_STATION_ID) ?: return@composable
                StationFormScreen(
                    stationId = stationId,
                    onBack = { navController.popBackStack() },
                    onSaved = { navController.popBackStack() },
                )
            }
            composable(
                AdminRoutes.PORT_TARIFFS,
                arguments = listOf(navArgument(AdminRoutes.ARG_PORT_ID) { type = NavType.LongType }),
            ) { entry ->
                val portId = entry.arguments?.getLong(AdminRoutes.ARG_PORT_ID) ?: return@composable
                TariffHistoryScreen(portId = portId, onBack = { navController.popBackStack() })
            }
            composable(AdminRoutes.SESSIONS) {
                ReservationListScreen(admin = true, onOpen = { navController.navigate(AdminRoutes.reservationDetail(it)) }, actions = topActions,
                    onOpenSession = { navController.navigate(AdminRoutes.sessionDetail(it)) })
            }
            composable(AdminRoutes.RESERVATION_DETAIL, arguments = listOf(
                navArgument(AdminRoutes.ARG_RESERVATION_ID) { type = NavType.LongType },
            )) { entry ->
                val id = entry.arguments?.getLong(AdminRoutes.ARG_RESERVATION_ID) ?: return@composable
                ReservationDetailScreen(id, admin = true, onBack = { navController.popBackStack() },
                    onSession = { navController.navigate(AdminRoutes.sessionDetail(it)) })
            }
            composable(AdminRoutes.SESSION_DETAIL, arguments = listOf(
                navArgument(AdminRoutes.ARG_SESSION_ID) { type = NavType.LongType },
            )) { entry ->
                val id = entry.arguments?.getLong(AdminRoutes.ARG_SESSION_ID) ?: return@composable
                ChargingDetailScreen(id, admin = true, onBack = { navController.popBackStack() })
            }
            composable(AdminRoutes.CLIENTS) { AdminClientsScreen(topActions, onOpen = { navController.navigate(AdminRoutes.clientDetail(it)) }) }
            composable(AdminRoutes.CLIENT_DETAIL, arguments = listOf(navArgument(AdminRoutes.ARG_CLIENT_ID) { type = NavType.LongType })) { entry ->
                val id = entry.arguments?.getLong(AdminRoutes.ARG_CLIENT_ID) ?: return@composable
                ClientDetailScreen(id, user.id, onBack = { navController.popBackStack() })
            }
            composable(AdminRoutes.ACTIVE_SESSIONS) {
                VpScreen("Активні сеанси", onBack = { navController.popBackStack() }) { innerPadding ->
                    androidx.compose.foundation.layout.Box(Modifier.padding(innerPadding)) {
                        AdminChargingList(onOpen = { navController.navigate(AdminRoutes.sessionDetail(it)) })
                    }
                }
            }
            composable(AdminRoutes.ANALYTICS) { AdminAnalyticsScreen(topActions) }
            composable(AdminRoutes.PROFILE) {
                ProfileScreen(
                    onChangePassword = { navController.navigate(AdminRoutes.CHANGE_PASSWORD) },
                    onBack = { navController.popBackStack() },
                )
            }
            composable(AdminRoutes.CHANGE_PASSWORD) { ChangePasswordScreen(onBack = { navController.popBackStack() }) }
        }
    }

    if (confirmLogout) {
        ConfirmDialog(
            title = "Вийти з облікового запису?",
            message = "Для подальшої роботи потрібно буде увійти знову.",
            confirmLabel = "Вийти",
            onConfirm = {
                confirmLogout = false
                onLogout()
            },
            onDismiss = { confirmLogout = false },
            destructive = true,
        )
    }
}
