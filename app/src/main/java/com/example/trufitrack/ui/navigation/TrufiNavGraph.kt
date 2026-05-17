package com.example.trufitrack.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.trufitrack.ui.screens.SplashScreen
import com.example.trufitrack.ui.screens.WelcomeScreen
import com.example.trufitrack.ui.screens.driver.DriverDashboardScreen
import com.example.trufitrack.ui.screens.driver.DriverLoginScreen
import com.example.trufitrack.ui.screens.driver.DriverRegisterScreen
import com.example.trufitrack.ui.screens.driver.DriverVerificationScreen
import com.example.trufitrack.ui.screens.passenger.LineDetailScreen
import com.example.trufitrack.ui.screens.passenger.LineListScreen
import com.example.trufitrack.ui.screens.passenger.LiveMapScreen
import com.example.trufitrack.ui.screens.passenger.PassengerHomeScreen
import com.example.trufitrack.ui.viewmodel.DriverViewModel
import com.example.trufitrack.ui.viewmodel.PassengerViewModel

@Composable
fun TrufiNavGraph() {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = Screen.Splash.route
    ) {
        // Splash
        composable(Screen.Splash.route) {
            SplashScreen(
                onSplashComplete = {
                    navController.navigate(Screen.Welcome.route) {
                        popUpTo(Screen.Splash.route) { inclusive = true }
                    }
                }
            )
        }

        // Welcome
        composable(Screen.Welcome.route) {
            WelcomeScreen(
                onPassengerSelected = {
                    navController.navigate(Screen.PASSENGER_GRAPH)
                },
                onDriverSelected = {
                    navController.navigate(Screen.DRIVER_GRAPH)
                }
            )
        }

        // ─── Flujo Pasajero ──────────────────────────────────────────────────
        navigation(
            startDestination = Screen.PassengerHome.route,
            route = Screen.PASSENGER_GRAPH
        ) {
            composable(Screen.PassengerHome.route) { entry ->
                val parentEntry = remember(entry) {
                    navController.getBackStackEntry(Screen.PASSENGER_GRAPH)
                }
                val viewModel: PassengerViewModel = viewModel(parentEntry)
                PassengerHomeScreen(
                    viewModel = viewModel,
                    onSearchClick = { navController.navigate(Screen.LineList.route) },
                    onLineClick = { lineId ->
                        navController.navigate(Screen.LineDetail.createRoute(lineId))
                    },
                    onBack = { navController.popBackStack(Screen.Welcome.route, false) }
                )
            }

            composable(Screen.LineList.route) { entry ->
                val parentEntry = remember(entry) {
                    navController.getBackStackEntry(Screen.PASSENGER_GRAPH)
                }
                val viewModel: PassengerViewModel = viewModel(parentEntry)
                LineListScreen(
                    viewModel = viewModel,
                    onLineClick = { lineId ->
                        navController.navigate(Screen.LineDetail.createRoute(lineId))
                    },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(
                route = Screen.LineDetail.route,
                arguments = listOf(navArgument("lineId") { type = NavType.StringType })
            ) { entry ->
                val lineId = entry.arguments?.getString("lineId") ?: return@composable
                val parentEntry = remember(entry) {
                    navController.getBackStackEntry(Screen.PASSENGER_GRAPH)
                }
                val viewModel: PassengerViewModel = viewModel(parentEntry)
                LineDetailScreen(
                    lineId = lineId,
                    viewModel = viewModel,
                    onViewMap = { navController.navigate(Screen.LiveMap.createRoute(lineId)) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(
                route = Screen.LiveMap.route,
                arguments = listOf(navArgument("lineId") { type = NavType.StringType })
            ) { entry ->
                val lineId = entry.arguments?.getString("lineId") ?: return@composable
                val parentEntry = remember(entry) {
                    navController.getBackStackEntry(Screen.PASSENGER_GRAPH)
                }
                val viewModel: PassengerViewModel = viewModel(parentEntry)
                LiveMapScreen(
                    lineId = lineId,
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }
        }

        // ─── Flujo Conductor ─────────────────────────────────────────────────
        navigation(
            startDestination = Screen.DriverLogin.route,
            route = Screen.DRIVER_GRAPH
        ) {
            composable(Screen.DriverLogin.route) { entry ->
                val parentEntry = remember(entry) {
                    navController.getBackStackEntry(Screen.DRIVER_GRAPH)
                }
                val viewModel: DriverViewModel = viewModel(parentEntry)
                DriverLoginScreen(
                    viewModel = viewModel,
                    onLoginSuccess = { driver ->
                        if (driver.verificationStatus ==
                            com.example.trufitrack.data.model.DriverVerificationStatus.VERIFIED
                        ) {
                            navController.navigate(Screen.DriverDashboard.route) {
                                popUpTo(Screen.DriverLogin.route) { inclusive = true }
                            }
                        } else {
                            navController.navigate(Screen.DriverVerification.route) {
                                popUpTo(Screen.DriverLogin.route) { inclusive = true }
                            }
                        }
                    },
                    onRegisterClick = { navController.navigate(Screen.DriverRegister.route) },
                    onBack = { navController.popBackStack(Screen.Welcome.route, false) }
                )
            }

            composable(Screen.DriverRegister.route) { entry ->
                val parentEntry = remember(entry) {
                    navController.getBackStackEntry(Screen.DRIVER_GRAPH)
                }
                val viewModel: DriverViewModel = viewModel(parentEntry)
                DriverRegisterScreen(
                    viewModel = viewModel,
                    onRegisterSuccess = {
                        navController.navigate(Screen.DriverDashboard.route) {
                            popUpTo(Screen.DriverRegister.route) { inclusive = true }
                        }
                    },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Screen.DriverVerification.route) { entry ->
                val parentEntry = remember(entry) {
                    navController.getBackStackEntry(Screen.DRIVER_GRAPH)
                }
                val viewModel: DriverViewModel = viewModel(parentEntry)
                DriverVerificationScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack(Screen.Welcome.route, false) }
                )
            }

            composable(Screen.DriverDashboard.route) { entry ->
                val parentEntry = remember(entry) {
                    navController.getBackStackEntry(Screen.DRIVER_GRAPH)
                }
                val viewModel: DriverViewModel = viewModel(parentEntry)
                DriverDashboardScreen(
                    viewModel = viewModel,
                    onLogout = {
                        navController.navigate(Screen.Welcome.route) {
                            popUpTo(Screen.DRIVER_GRAPH) { inclusive = true }
                        }
                    }
                )
            }
        }
    }
}
