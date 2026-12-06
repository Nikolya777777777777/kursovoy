package com.voltpoint.app.ui.navigation

object AuthRoutes {
    const val LOGIN = "auth/login"
    const val REGISTER = "auth/register"
}

object UserRoutes {
    const val HOME = "user/home"
    const val STATIONS = "user/stations"
    const val BOOKINGS = "user/bookings"
    const val ARG_RESERVATION_ID = "reservationId"
    const val RESERVATION_DETAIL = "user/bookings/{$ARG_RESERVATION_ID}"
    fun reservationDetail(id: Long) = "user/bookings/$id"
    const val ARG_SESSION_ID = "sessionId"
    const val SESSION_DETAIL = "user/charging/{$ARG_SESSION_ID}"
    fun sessionDetail(id: Long) = "user/charging/$id"
    const val RECEIPT = "user/receipt/{$ARG_SESSION_ID}"
    fun receipt(id: Long) = "user/receipt/$id"
    const val HISTORY = "user/history"
    const val PROFILE = "user/profile"
    const val CHANGE_PASSWORD = "user/profile/change-password"

    const val ARG_STATION_ID = "stationId"
    const val ARG_PORT_ID = "portId"
    const val ARG_VEHICLE_ID = "vehicleId"
    const val STATION_DETAIL = "user/stations/{$ARG_STATION_ID}"
    const val BOOKING_START = "user/booking-start/{$ARG_STATION_ID}/{$ARG_PORT_ID}"
    const val VEHICLES = "user/profile/vehicles"
    const val VEHICLE_CREATE = "user/profile/new-vehicle"
    const val VEHICLE_EDIT = "user/profile/vehicles/{$ARG_VEHICLE_ID}/edit"

    fun stationDetail(id: Long) = "user/stations/$id"
    fun bookingStart(stationId: Long, portId: Long) = "user/booking-start/$stationId/$portId"
    fun vehicleEdit(id: Long) = "user/profile/vehicles/$id/edit"

    val tabRoutes = listOf(HOME, STATIONS, BOOKINGS, HISTORY, PROFILE)
    val all = tabRoutes.toSet() + CHANGE_PASSWORD + STATION_DETAIL + BOOKING_START + VEHICLES + VEHICLE_CREATE + VEHICLE_EDIT + RESERVATION_DETAIL + SESSION_DETAIL + RECEIPT
}

object AdminRoutes {
    const val OVERVIEW = "admin/overview"
    const val STATIONS = "admin/stations"
    const val SESSIONS = "admin/sessions"
    const val ARG_RESERVATION_ID = "reservationId"
    const val RESERVATION_DETAIL = "admin/reservations/{$ARG_RESERVATION_ID}"
    fun reservationDetail(id: Long) = "admin/reservations/$id"
    const val ARG_SESSION_ID = "sessionId"
    const val SESSION_DETAIL = "admin/charging/{$ARG_SESSION_ID}"
    fun sessionDetail(id: Long) = "admin/charging/$id"
    const val CLIENTS = "admin/clients"
    const val ARG_CLIENT_ID = "clientId"
    const val CLIENT_DETAIL = "admin/clients/{$ARG_CLIENT_ID}"
    const val ACTIVE_SESSIONS = "admin/active-sessions"
    fun clientDetail(id: Long) = "admin/clients/$id"
    const val ANALYTICS = "admin/analytics"
    const val PROFILE = "admin/profile"
    const val CHANGE_PASSWORD = "admin/profile/change-password"

    const val ARG_STATION_ID = "stationId"
    const val ARG_PORT_ID = "portId"
    const val STATION_CREATE = "admin/new-station"
    const val STATION_DETAIL = "admin/stations/{$ARG_STATION_ID}"
    const val STATION_EDIT = "admin/stations/{$ARG_STATION_ID}/edit"
    const val PORT_TARIFFS = "admin/ports/{$ARG_PORT_ID}/tariffs"

    fun stationDetail(id: Long) = "admin/stations/$id"
    fun stationEdit(id: Long) = "admin/stations/$id/edit"
    fun portTariffs(portId: Long) = "admin/ports/$portId/tariffs"

    val tabRoutes = listOf(OVERVIEW, STATIONS, SESSIONS, CLIENTS, ANALYTICS)
    val all = tabRoutes.toSet() + PROFILE + CHANGE_PASSWORD + STATION_CREATE + STATION_DETAIL + STATION_EDIT + PORT_TARIFFS + RESERVATION_DETAIL + SESSION_DETAIL + CLIENT_DETAIL + ACTIVE_SESSIONS
}
