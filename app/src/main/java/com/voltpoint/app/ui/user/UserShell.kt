package com.voltpoint.app.ui.user

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.voltpoint.app.ui.reservations.BookingStartScreen
import com.voltpoint.app.ui.reservations.ReservationListScreen
import com.voltpoint.app.ui.reservations.ReservationDetailScreen
import com.voltpoint.app.ui.charging.ChargingDetailScreen
import com.voltpoint.app.ui.history.UserHistoryScreen
import com.voltpoint.app.ui.history.ReceiptScreen
import com.voltpoint.app.ui.user.home.UserHomeScreen
import com.voltpoint.app.ui.user.stations.CatalogScreen
import com.voltpoint.app.ui.user.stations.UserStationDetailScreen
import com.voltpoint.app.ui.user.vehicles.VehicleFormScreen
import com.voltpoint.app.ui.user.vehicles.VehicleListScreen
import com.voltpoint.app.domain.model.User
import com.voltpoint.app.domain.model.UserRole
import com.voltpoint.app.ui.components.VpBottomBar
import com.voltpoint.app.ui.navigation.UserRoutes
import com.voltpoint.app.ui.navigation.UserTabs
import com.voltpoint.app.ui.navigation.navigateToTab
import com.voltpoint.app.ui.navigation.startRouteFor
import com.voltpoint.app.ui.profile.ChangePasswordScreen
import com.voltpoint.app.ui.profile.ProfileScreen

@Composable
fun UserShell(user: User) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = currentRoute in UserRoutes.tabRoutes

    Scaffold(

        contentWindowInsets = WindowInsets(0),
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBottomBar) {
                VpBottomBar(UserTabs, currentRoute) { navController.navigateToTab(it.route) }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = startRouteFor(UserRole.USER),
            modifier = Modifier.padding(padding).consumeWindowInsets(padding),
        ) {
            composable(UserRoutes.HOME) { UserHomeScreen(user,
                onSession = { navController.navigate(UserRoutes.sessionDetail(it)) },
                onReservation = { navController.navigate(UserRoutes.reservationDetail(it)) },
                onStation = { navController.navigate(UserRoutes.stationDetail(it)) },
                onStations = { navController.navigateToTab(UserRoutes.STATIONS) },
                onVehicles = { navController.navigate(UserRoutes.VEHICLES) },
                onBookings = { navController.navigateToTab(UserRoutes.BOOKINGS) },
                onHistory = { navController.navigateToTab(UserRoutes.HISTORY) }) }
            composable(UserRoutes.STATIONS) {
                CatalogScreen(userId = user.id, onOpenStation = { navController.navigate(UserRoutes.stationDetail(it)) })
            }
            composable(
                UserRoutes.STATION_DETAIL,
                arguments = listOf(navArgument(UserRoutes.ARG_STATION_ID) { type = NavType.LongType }),
            ) { entry ->
                val stationId = entry.arguments?.getLong(UserRoutes.ARG_STATION_ID) ?: return@composable
                UserStationDetailScreen(
                    userId = user.id,
                    stationId = stationId,
                    onBack = { navController.popBackStack() },
                    onBook = { sId, portId -> navController.navigate(UserRoutes.bookingStart(sId, portId)) },
                )
            }
            composable(
                UserRoutes.BOOKING_START,
                arguments = listOf(
                    navArgument(UserRoutes.ARG_STATION_ID) { type = NavType.LongType },
                    navArgument(UserRoutes.ARG_PORT_ID) { type = NavType.LongType },
                ),
            ) { entry ->
                val args = entry.arguments ?: return@composable
                BookingStartScreen(
                    userId = user.id,
                    stationId = args.getLong(UserRoutes.ARG_STATION_ID),
                    portId = args.getLong(UserRoutes.ARG_PORT_ID),
                    onBack = { navController.popBackStack() },
                    onVehicles = { navController.navigate(UserRoutes.VEHICLES) },
                    onSaved = { id ->
                        navController.navigate(UserRoutes.reservationDetail(id)) {
                            popUpTo(UserRoutes.BOOKING_START) { inclusive = true }
                        }
                    },
                )
            }
            composable(UserRoutes.BOOKINGS) {
                ReservationListScreen(admin = false, onOpen = { navController.navigate(UserRoutes.reservationDetail(it)) })
            }
            composable(UserRoutes.RESERVATION_DETAIL, arguments = listOf(
                navArgument(UserRoutes.ARG_RESERVATION_ID) { type = NavType.LongType },
            )) { entry ->
                val id = entry.arguments?.getLong(UserRoutes.ARG_RESERVATION_ID) ?: return@composable
                ReservationDetailScreen(id, admin = false, onBack = { navController.popBackStack() },
                    onSession = { navController.navigate(UserRoutes.sessionDetail(it)) { launchSingleTop = true } })
            }
            composable(UserRoutes.SESSION_DETAIL, arguments = listOf(
                navArgument(UserRoutes.ARG_SESSION_ID) { type = NavType.LongType },
            )) { entry ->
                val id = entry.arguments?.getLong(UserRoutes.ARG_SESSION_ID) ?: return@composable
                ChargingDetailScreen(id, admin = false, onBack = { navController.popBackStack() },
                    onReceipt = { navController.navigate(UserRoutes.receipt(it)) },
                    onHistory = { navController.navigateToTab(UserRoutes.HISTORY) })
            }
            composable(UserRoutes.HISTORY) {
                UserHistoryScreen(onSession = { navController.navigate(UserRoutes.sessionDetail(it)) },
                    onReceipt = { navController.navigate(UserRoutes.receipt(it)) })
            }
            composable(UserRoutes.RECEIPT, arguments = listOf(
                navArgument(UserRoutes.ARG_SESSION_ID) { type = NavType.LongType },
            )) { entry ->
                val id = entry.arguments?.getLong(UserRoutes.ARG_SESSION_ID) ?: return@composable
                ReceiptScreen(id, onBack = { navController.popBackStack() }, onHistory = { navController.navigateToTab(UserRoutes.HISTORY) })
            }
            composable(UserRoutes.PROFILE) {
                ProfileScreen(
                    onChangePassword = { navController.navigate(UserRoutes.CHANGE_PASSWORD) },
                    onOpenVehicles = { navController.navigate(UserRoutes.VEHICLES) },
                )
            }
            composable(UserRoutes.CHANGE_PASSWORD) { ChangePasswordScreen(onBack = { navController.popBackStack() }) }
            composable(UserRoutes.VEHICLES) {
                VehicleListScreen(
                    userId = user.id,
                    onBack = { navController.popBackStack() },
                    onAdd = { navController.navigate(UserRoutes.VEHICLE_CREATE) },
                    onEdit = { navController.navigate(UserRoutes.vehicleEdit(it)) },
                )
            }
            composable(UserRoutes.VEHICLE_CREATE) {
                VehicleFormScreen(vehicleId = null, onBack = { navController.popBackStack() }, onSaved = { navController.popBackStack() })
            }
            composable(
                UserRoutes.VEHICLE_EDIT,
                arguments = listOf(navArgument(UserRoutes.ARG_VEHICLE_ID) { type = NavType.LongType }),
            ) { entry ->
                val vehicleId = entry.arguments?.getLong(UserRoutes.ARG_VEHICLE_ID) ?: return@composable
                VehicleFormScreen(vehicleId = vehicleId, onBack = { navController.popBackStack() }, onSaved = { navController.popBackStack() })
            }
        }
    }
}
