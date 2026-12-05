package com.inventtrack.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val DarkColorScheme = darkColorScheme(
    primary = TealPrimary,
    onPrimary = Slate900,
    secondary = TealPrimary,
    onSecondary = Slate900,
    tertiary = TealPrimary,
    onTertiary = Slate900,
    background = Slate900,
    onBackground = Slate50,
    surface = Slate800,
    onSurface = Slate50,
    surfaceVariant = Slate700,
    onSurfaceVariant = Slate200,
    error = CriticalRed,
    onError = SurfaceLight,
    outline = Slate700
)

private val LightColorScheme = lightColorScheme(
    primary = TealPrimary,
    onPrimary = SurfaceLight,
    secondary = TealPrimary,
    onSecondary = SurfaceLight,
    tertiary = TealPrimary,
    onTertiary = SurfaceLight,
    background = BackgroundLight,
    onBackground = Slate800,
    surface = SurfaceLight,
    onSurface = Slate800,
    surfaceVariant = Slate100,
    onSurfaceVariant = Slate700,
    error = CriticalRed,
    onError = SurfaceLight,
    outline = Slate200
)

val ColorScheme.criticalRed: Color get() = CriticalRed
val ColorScheme.lowOrange: Color get() = LowOrange
val ColorScheme.availableGreen: Color get() = AvailableGreen
val ColorScheme.chatBubbleBot: Color get() = if (background == Slate900) Slate700 else ChatBubbleBot
val ColorScheme.chatBubbleUser: Color get() = ChatBubbleUser

@Composable
fun InventTrackTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = Color.Transparent.toArgb()
            window.navigationBarColor = Color.Transparent.toArgb()
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !darkTheme
            insetsController.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = Shapes,
        content = content
    )
}
