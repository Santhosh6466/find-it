package com.example.project.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val LightColorScheme = lightColorScheme(
    primary = TextPrimary,
    onPrimary = Color.White,
    primaryContainer = AppColors.PrimaryUltra,
    onPrimaryContainer = TextPrimary,
    secondary = SecondaryColor,
    onSecondary = Color.White,
    secondaryContainer = AppColors.SecondaryBackground,
    onSecondaryContainer = AppColors.Secondary,
    background = BackgroundColor,
    surface = SurfaceColor,
    surfaceVariant = SecondaryBackground,
    onSurface = TextPrimary,
    onSurfaceVariant = TextSecondary,
    surfaceTint = Color.Transparent,
    onBackground = TextPrimary,
    error = StatusError,
    outline = BorderColor,
    outlineVariant = AppColors.BorderDefault
)

@Composable
fun PROJECTTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = LightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.background.toArgb()
            window.navigationBarColor = colorScheme.surface.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = true
            WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = true
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
