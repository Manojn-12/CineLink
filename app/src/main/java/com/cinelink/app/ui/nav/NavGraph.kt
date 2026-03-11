package com.cinelink.app.ui.nav

import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import androidx.navigation.NavType
import com.cinelink.app.data.AuthRepository
import com.cinelink.app.ui.SplashScreen
import com.cinelink.app.ui.auth.LoginScreen
import com.cinelink.app.ui.auth.OtpScreen
import com.cinelink.app.ui.auth.AuthViewModel
import com.cinelink.app.ui.MainScreen
import com.cinelink.app.ui.booking.SeatSelectionScreen
import com.cinelink.app.ui.booking.PaymentScreen
import com.cinelink.app.ui.booking.ShowsListScreen
import com.cinelink.app.ui.booking.BookingSuccessScreen
import com.cinelink.app.ui.referral.ReferralScreen
import com.cinelink.app.ui.referral.ReferralTreeScreen
import com.cinelink.app.ui.referral.ReferralLevelDetailScreen
import com.cinelink.app.ui.wallet.WalletScreen
import com.cinelink.app.ui.owner.OwnerDashboardScreen
import com.cinelink.app.ui.admin.AdminDashboardScreen
import com.cinelink.app.ui.profile.EditProfileScreen
import com.cinelink.app.ui.profile.OrderHistoryScreen
import com.cinelink.app.ui.referral.ReferralCodeDetailScreen

@Composable
fun CineNavGraph(authRepo: AuthRepository, startDestination: String = "splash") {

    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = startDestination) {

        // ---------------------------------------------------------------------
        // 1. Splash & System Entry
        // ---------------------------------------------------------------------
        composable("splash") {
            SplashScreen(authRepo = authRepo, onNavigate = { route ->
                val dest = if (route == "login") "auth" else route
                navController.navigate(dest) {
                    popUpTo("splash") { inclusive = true }
                }
            })
        }

        // ---------------------------------------------------------------------
        // 2. Authentication Flow (Shared ViewModel)
        // ---------------------------------------------------------------------
        navigation(startDestination = "login", route = "auth") {
            composable("login") { backStackEntry ->
                val parentEntry = remember(backStackEntry) { navController.getBackStackEntry("auth") }
                val viewModel: AuthViewModel = hiltViewModel(parentEntry)

                LoginScreen(
                    viewModel = viewModel,
                    onOtpSent = { verificationId ->
                        navController.navigate("otp/$verificationId")
                    }
                )
            }

            composable(
                route = "otp/{verificationId}",
                arguments = listOf(navArgument("verificationId") { type = NavType.StringType })
            ) { entry ->
                val parentEntry = remember(entry) { navController.getBackStackEntry("auth") }
                val viewModel: AuthViewModel = hiltViewModel(parentEntry)
                val verificationId = entry.arguments?.getString("verificationId") ?: ""

                OtpScreen(
                    viewModel = viewModel,
                    verificationId = verificationId,
                    onLoginSuccess = {
                        val role = viewModel.state.value.role
                        val targetRoute = when (role) {
                            "owner" -> "owner"
                            "admin" -> "admin"
                            else -> "home"
                        }
                        navController.navigate(targetRoute) {
                            popUpTo("auth") { inclusive = true }
                        }
                    }
                )
            }
        }

        // ---------------------------------------------------------------------
        // 3. User Primary Experience
        // ---------------------------------------------------------------------
        composable("home") {
            MainScreen(rootNavController = navController, role = "user")
        }

        // ---------------------------------------------------------------------
        // 4. Perfect Movie Booking Flow
        // ---------------------------------------------------------------------
        composable(
            route = "shows/{movieId}/{language}/{location}",
            arguments = listOf(
                navArgument("movieId") { type = NavType.StringType },
                navArgument("language") { type = NavType.StringType },
                navArgument("location") { type = NavType.StringType }
            )
        ) { entry ->
            ShowsListScreen(
                navController = navController,
                movieId = entry.arguments?.getString("movieId") ?: "",
                selectedLanguage = entry.arguments?.getString("language") ?: "Hindi",
                selectedCity = entry.arguments?.getString("location") ?: "Bengaluru"
            )
        }

        composable(
            route = "seats/{showId}",
            arguments = listOf(navArgument("showId") { type = NavType.StringType })
        ) { entry ->
            SeatSelectionScreen(
                showId = entry.arguments?.getString("showId") ?: "",
                navController = navController
            )
        }

        composable(
            route = "payment/{showId}/{seats}",
            arguments = listOf(
                navArgument("showId") { type = NavType.StringType },
                navArgument("seats") { type = NavType.StringType }
            )
        ) { entry ->
            PaymentScreen(
                navController = navController,
                showId = entry.arguments?.getString("showId") ?: "",
                seatsParam = entry.arguments?.getString("seats") ?: ""
            )
        }

        composable(
            route = "booking_success/{bookingId}",
            arguments = listOf(navArgument("bookingId") { type = NavType.StringType })
        ) { entry ->
            BookingSuccessScreen(
                navController = navController,
                bookingId = entry.arguments?.getString("bookingId") ?: ""
            )
        }

        // ---------------------------------------------------------------------
        // 5. Advanced 10-Level Referral Network
        // ---------------------------------------------------------------------
        composable("referral_network") {
            // Re-enabled navController for Dashboard-to-Level drill-down
            ReferralTreeScreen(navController = navController)
        }

        composable(
            route = "level_detail/{level}",
            arguments = listOf(navArgument("level") { type = NavType.IntType })
        ) { entry ->
            ReferralLevelDetailScreen(
                level = entry.arguments?.getInt("level") ?: 1,
                navController = navController
            )
        }

        composable("referral") {
            ReferralScreen(onFinished = {
                navController.navigate("home") { popUpTo("referral") { inclusive = true } }
            })
        }

        composable(
            route = "code_detail/{code}",
            arguments = listOf(navArgument("code") { type = NavType.StringType })
        ) { backStackEntry ->
            // Extract the code passed from the previous screen
            val code = backStackEntry.arguments?.getString("code") ?: ""

            ReferralCodeDetailScreen(
                code = code,
                navController = navController
            )
        }

        // ---------------------------------------------------------------------
        // 6. Wallets, Profiles & Business
        // ---------------------------------------------------------------------
        composable("wallet") { WalletScreen() }
        composable("edit_profile") { EditProfileScreen(navController = navController) }
        composable("order_history") { OrderHistoryScreen(navController = navController) }
        composable("owner") { OwnerDashboardScreen(navController = navController) }
        composable("admin") { AdminDashboardScreen(navController = navController) }
    }
}