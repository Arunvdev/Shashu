package com.arun.ammaroutine

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val LightColors = lightColorScheme(
    primary = Color(0xFF2E7D32),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD7F4D8),
    onPrimaryContainer = Color(0xFF0B3D0F),
    secondary = Color(0xFF456A49),
    secondaryContainer = Color(0xFFD7E8D8),
    background = Color(0xFFF8FAF7),
    surface = Color(0xFFFFFBFE),
    surfaceVariant = Color(0xFFE3E8E1),
    error = Color(0xFFB3261E)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF8BD88F),
    onPrimary = Color(0xFF003912),
    primaryContainer = Color(0xFF15511F),
    onPrimaryContainer = Color(0xFFD7F4D8),
    secondary = Color(0xFFB8CCB9),
    secondaryContainer = Color(0xFF304E34)
)

@Composable
fun AmmaRoutineTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val view = LocalView.current
    if (!view.isInEditMode) {
        val window = (view.context as? Activity)?.window
        if (window != null) {
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !dark
            WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !dark
        }
    }
    MaterialTheme(
        colorScheme = if (dark) DarkColors else LightColors,
        typography = MaterialTheme.typography,
        content = content
    )
}
