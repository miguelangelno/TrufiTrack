package com.example.trufitrack.ui.navigation

sealed class Screen(val route: String) {
    object Splash : Screen("splash")
    object Welcome : Screen("welcome")

    // Pasajero
    object PassengerHome : Screen("passenger_home")
    object LineList : Screen("line_list")
    object LineDetail : Screen("line_detail/{lineId}") {
        fun createRoute(lineId: String) = "line_detail/$lineId"
    }
    object LiveMap : Screen("live_map/{lineId}") {
        fun createRoute(lineId: String) = "live_map/$lineId"
    }

    // Conductor
    object DriverLogin : Screen("driver_login")
    object DriverRegister : Screen("driver_register")
    object DriverVerification : Screen("driver_verification")
    object DriverDashboard : Screen("driver_dashboard")

    companion object {
        const val PASSENGER_GRAPH = "passenger_graph"
        const val DRIVER_GRAPH = "driver_graph"
    }
}
