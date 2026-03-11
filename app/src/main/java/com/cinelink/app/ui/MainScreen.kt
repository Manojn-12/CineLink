package com.cinelink.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.cinelink.app.ui.auth.AuthViewModel
import com.cinelink.app.ui.profile.ProfileScreen
import com.cinelink.app.ui.referral.ReferralTreeScreen
import com.cinelink.app.ui.theme.CinemaGold
import com.cinelink.app.ui.theme.DarkBackground
import com.cinelink.app.ui.theme.SurfaceLight
import com.cinelink.app.ui.wallet.WalletScreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    rootNavController: NavController,
    role: String?,
    authViewModel: AuthViewModel = hiltViewModel()
) {
    // This controller manages ONLY the bottom tabs
    val tabNavController = rememberNavController()

    val navBackStackEntry by tabNavController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    Scaffold(
        bottomBar = {
            NavigationBar(
                containerColor = SurfaceLight,
                contentColor = CinemaGold
            ) {
                // 1. NETWORK
                NavigationBarItem(
                    selected = currentRoute == "tab_network",
                    onClick = { tabNavController.navigate("tab_network") },
                    icon = { Icon(Icons.Default.People, null) },
                    label = { Text("Network") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color.Black,
                        selectedTextColor = CinemaGold,
                        indicatorColor = CinemaGold,
                        unselectedIconColor = Color.Gray,
                        unselectedTextColor = Color.Gray
                    )
                )

                // 2. MOVIES
                NavigationBarItem(
                    selected = currentRoute == "tab_browse",
                    onClick = { tabNavController.navigate("tab_browse") },
                    icon = { Icon(Icons.Default.Movie, null) },
                    label = { Text("Movies") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color.Black,
                        selectedTextColor = CinemaGold,
                        indicatorColor = CinemaGold,
                        unselectedIconColor = Color.Gray,
                        unselectedTextColor = Color.Gray
                    )
                )

                // 3. HOME
                NavigationBarItem(
                    selected = currentRoute == "tab_home",
                    onClick = { tabNavController.navigate("tab_home") },
                    icon = { Icon(Icons.Default.Home, null) },
                    label = { Text("Home") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color.Black,
                        selectedTextColor = CinemaGold,
                        indicatorColor = CinemaGold,
                        unselectedIconColor = Color.Gray,
                        unselectedTextColor = Color.Gray
                    )
                )

                // 4. WALLET
                NavigationBarItem(
                    selected = currentRoute == "tab_wallet",
                    onClick = { tabNavController.navigate("tab_wallet") },
                    icon = { Icon(Icons.Default.AccountBalanceWallet, null) },
                    label = { Text("Wallet") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color.Black,
                        selectedTextColor = CinemaGold,
                        indicatorColor = CinemaGold,
                        unselectedIconColor = Color.Gray,
                        unselectedTextColor = Color.Gray
                    )
                )

                // 5. PROFILE
                NavigationBarItem(
                    selected = currentRoute == "tab_profile",
                    onClick = { tabNavController.navigate("tab_profile") },
                    icon = { Icon(Icons.Default.Person, null) },
                    label = { Text("Profile") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color.Black,
                        selectedTextColor = CinemaGold,
                        indicatorColor = CinemaGold,
                        unselectedIconColor = Color.Gray,
                        unselectedTextColor = Color.Gray
                    )
                )
            }
        },
        containerColor = DarkBackground
    ) { padding ->
        // NESTED NAV HOST FOR TABS
        NavHost(
            navController = tabNavController,
            startDestination = "tab_home",
            modifier = Modifier.padding(padding)
        ) {
            composable("tab_home") {
                HomeDashboardContent(role = role)
            }

            composable("tab_browse") {
                com.cinelink.app.ui.booking.MoviesScreen(navController = rootNavController)
            }

            composable("tab_wallet") {
                WalletScreen()
            }

            composable("tab_network") {
                // FIX: Pass the rootNavController here so the ReferralTree can navigate
                // to the LevelDetailScreen (which lives in the CineNavGraph)
                ReferralTreeScreen(navController = rootNavController)
            }

            composable("tab_profile") {
                ProfileScreen(
                    authViewModel = authViewModel,
                    role = role,
                    rootNavController = rootNavController,
                    onSignOut = {
                        rootNavController.navigate("auth") {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                )
            }
        }
    }
}

@Composable
fun HomeDashboardContent(role: String?) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Default.Movie, null, tint = CinemaGold, modifier = Modifier.size(80.dp))
        Spacer(Modifier.height(16.dp))
        Text(
            "CINE LINK",
            style = MaterialTheme.typography.headlineLarge,
            color = CinemaGold,
            fontWeight = FontWeight.Bold,
            letterSpacing = 4.sp
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "Welcome, ${role?.uppercase() ?: "USER"}",
            color = Color.Gray
        )
        Spacer(Modifier.height(32.dp))
        Text(
            "Tap the icons below to navigate.",
            color = Color.DarkGray,
            style = MaterialTheme.typography.bodySmall
        )
    }
}