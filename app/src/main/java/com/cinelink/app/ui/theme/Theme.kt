package com.cinelink.app.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

// Define the Dark Cinema Color Palette
private val DarkColorScheme = darkColorScheme(
    primary = CinemaGold,
    onPrimary = Color.Black, // Black text on Gold buttons
    primaryContainer = CinemaGoldDim,
    onPrimaryContainer = Color.White,
    background = DarkBackground,
    onBackground = Color.White, // White text on Dark background
    surface = SurfaceLight, // Card background color
    onSurface = Color.White, // White text on Cards
    error = ErrorRed
)

@Composable
fun CineLinkTheme(
    // We force darkTheme = true because this is a cinema app
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = DarkColorScheme
    val view = LocalView.current

    if (!view.isInEditMode) {
        SideEffect {
            // Set the status bar color to match the dark background
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.background.toArgb()
            // Tell the system the status bar is dark, so icons should be light
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}