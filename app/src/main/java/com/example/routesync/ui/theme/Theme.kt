package com.example.routesync.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val DarkColorScheme = darkColorScheme(
    primary = TransitAccentDark,
    onPrimary = Color(0xFF0A0D14),
    primaryContainer = TransitAccentContainerDark,
    onPrimaryContainer = TransitAccentDark,
    secondary = StatusLiveDark,
    onSecondary = Color(0xFF062016),
    secondaryContainer = SurfaceSubtleDark,
    onSecondaryContainer = InkSecondaryDark,
    background = CanvasBackgroundDark,
    onBackground = InkPrimaryDark,
    surface = SurfaceCardDark,
    onSurface = InkPrimaryDark,
    surfaceVariant = SurfaceSubtleDark,
    onSurfaceVariant = InkSecondaryDark,
    outline = HairlineBorderDark,
    outlineVariant = HairlineBorderDark,
    error = StatusAlertDark,
    onError = Color(0xFF1A0707),
    errorContainer = StatusAlertContainerDark,
    onErrorContainer = StatusAlertDark
)

private val LightColorScheme = lightColorScheme(
    primary = TransitAccentLight,
    onPrimary = Color.White,
    primaryContainer = TransitAccentContainerLight,
    onPrimaryContainer = TransitAccentLight,
    secondary = StatusLiveLight,
    onSecondary = Color.White,
    secondaryContainer = SurfaceSubtleLight,
    onSecondaryContainer = InkSecondaryLight,
    background = CanvasBackgroundLight,
    onBackground = InkPrimaryLight,
    surface = SurfaceCardLight,
    onSurface = InkPrimaryLight,
    surfaceVariant = SurfaceSubtleLight,
    onSurfaceVariant = InkSecondaryLight,
    outline = HairlineBorderLight,
    outlineVariant = HairlineBorderLight,
    error = StatusAlertLight,
    onError = Color.White,
    errorContainer = StatusAlertContainerLight,
    onErrorContainer = StatusAlertLight
)

val LocalRouteSyncColors = staticCompositionLocalOf { LightSemanticColors }

object RouteSyncTheme {
    val colors: RouteSyncSemanticColors
        @Composable
        @ReadOnlyComposable
        get() = LocalRouteSyncColors.current
}

@Composable
fun RouteSyncTheme(
    darkTheme: Boolean = false, // Daylight Light is the primary outdoor default
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val semanticColors = if (darkTheme) DarkSemanticColors else LightSemanticColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    CompositionLocalProvider(LocalRouteSyncColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
