package com.cinelink.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.cinelink.app.data.AuthRepository
import com.cinelink.app.ui.components.CineLinkLogo
import com.cinelink.app.ui.theme.CinemaGold
import com.cinelink.app.ui.theme.DarkBackground
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    authRepo: AuthRepository,
    onNavigate: (String) -> Unit
) {
    // We add a small artificial delay (e.g., 2 seconds) so the user
    // actually sees your beautiful branding before navigation happens.
    LaunchedEffect(Unit) {
        val minSplashTime = 2000L
        val start = System.currentTimeMillis()

        val user = authRepo.getCurrentUser()
        var nextRoute = "login"

        if (user != null) {
            val role = try {
                authRepo.fetchUserRole(user.uid)
            } catch (e: Exception) {
                null
            }
            nextRoute = when (role) {
                "owner" -> "owner"
                "admin" -> "admin"
                else -> "home"
            }
        }

        // Wait out the remaining time if loading was too fast
        val elapsed = System.currentTimeMillis() - start
        if (elapsed < minSplashTime) {
            delay(minSplashTime - elapsed)
        }

        onNavigate(nextRoute)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground), // Dark Cinema Background
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            // Your new Vector Logo
            CineLinkLogo(size = 180.dp, showText = true)

            Spacer(Modifier.height(48.dp))

            // Gold Loading Indicator
            CircularProgressIndicator(
                color = CinemaGold,
                strokeWidth = 3.dp,
                modifier = Modifier.size(32.dp)
            )
        }

        // Version number at bottom
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 32.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            Text(
                text = "v1.0.0",
                style = MaterialTheme.typography.labelSmall,
                color = Color.Gray
            )
        }
    }
}