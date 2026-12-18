package com.example.routesync.ui.theme

import android.app.Activity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.ui.Modifier

/**
 * Deterministic, single-curve motion tokens for crisp state feedback (zero springs/loops).
 */
object RouteSyncMotion {
    // Keep feedback ahead of a 120 Hz user's perception threshold while still giving
    // selection changes enough travel to read clearly.
    const val FEEDBACK_DURATION_MS = 110
    const val TRANSITION_DURATION_MS = 150
    const val LAYOUT_DURATION_MS = 180
    val StandardEasing = FastOutSlowInEasing

    fun <T> feedbackTween(): TweenSpec<T> = tween(
        durationMillis = FEEDBACK_DURATION_MS,
        easing = StandardEasing
    )

    fun <T> transitionTween(): TweenSpec<T> = tween(
        durationMillis = TRANSITION_DURATION_MS,
        easing = StandardEasing
    )

    fun <T> layoutTween(): TweenSpec<T> = tween(
        durationMillis = LAYOUT_DURATION_MS,
        easing = StandardEasing
    )
}

/** Lightweight, visible touch feedback that does not require a state change to play. */
@Composable
fun Modifier.pressScale(pressedScale: Float = 0.92f): Modifier {
    var isPressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = RouteSyncMotion.feedbackTween(),
        label = "press_scale"
    )
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
    }.pointerInput(Unit) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false)
            isPressed = true
            waitForUpOrCancellation()
            isPressed = false
        }
    }
}

@Composable
private fun animateThemeColor(target: Color, label: String): Color {
    val animated by animateColorAsState(
        targetValue = target,
        animationSpec = RouteSyncMotion.transitionTween(),
        label = label
    )
    return animated
}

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
    val targetSemantic = if (darkTheme) DarkSemanticColors else LightSemanticColors

    val animatedSemantic = RouteSyncSemanticColors(
        canvasBackground = animateThemeColor(targetSemantic.canvasBackground, "theme_canvas"),
        surfaceCard = animateThemeColor(targetSemantic.surfaceCard, "theme_surface"),
        surfaceSubtle = animateThemeColor(targetSemantic.surfaceSubtle, "theme_subtle"),
        hairlineBorder = animateThemeColor(targetSemantic.hairlineBorder, "theme_border"),
        hairlineHighlight = animateThemeColor(targetSemantic.hairlineHighlight, "theme_highlight"),
        inkPrimary = animateThemeColor(targetSemantic.inkPrimary, "theme_ink_primary"),
        inkSecondary = animateThemeColor(targetSemantic.inkSecondary, "theme_ink_secondary"),
        inkMuted = animateThemeColor(targetSemantic.inkMuted, "theme_ink_muted"),
        transitAccent = animateThemeColor(targetSemantic.transitAccent, "theme_accent"),
        transitAccentContainer = animateThemeColor(targetSemantic.transitAccentContainer, "theme_accent_container"),
        primaryActionContainer = animateThemeColor(targetSemantic.primaryActionContainer, "theme_cta_bg"),
        primaryActionInk = animateThemeColor(targetSemantic.primaryActionInk, "theme_cta_fg"),
        activeSurface = animateThemeColor(targetSemantic.activeSurface, "theme_active_bg"),
        activeSurfaceInk = animateThemeColor(targetSemantic.activeSurfaceInk, "theme_active_fg"),
        statusLive = animateThemeColor(targetSemantic.statusLive, "theme_live"),
        statusLiveContainer = animateThemeColor(targetSemantic.statusLiveContainer, "theme_live_container"),
        statusOrigin = animateThemeColor(targetSemantic.statusOrigin, "theme_origin"),
        statusOriginContainer = animateThemeColor(targetSemantic.statusOriginContainer, "theme_origin_container"),
        statusAlert = animateThemeColor(targetSemantic.statusAlert, "theme_alert"),
        statusAlertContainer = animateThemeColor(targetSemantic.statusAlertContainer, "theme_alert_container"),
        isDark = darkTheme
    )

    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = animatedSemantic.primaryActionContainer,
            onPrimary = animatedSemantic.primaryActionInk,
            primaryContainer = animatedSemantic.activeSurface,
            onPrimaryContainer = animatedSemantic.activeSurfaceInk,
            secondary = animatedSemantic.statusLive,
            onSecondary = Color(0xFF0A1F15),
            secondaryContainer = animatedSemantic.surfaceSubtle,
            onSecondaryContainer = animatedSemantic.inkSecondary,
            background = animatedSemantic.canvasBackground,
            onBackground = animatedSemantic.inkPrimary,
            surface = animatedSemantic.surfaceCard,
            onSurface = animatedSemantic.inkPrimary,
            surfaceVariant = animatedSemantic.surfaceSubtle,
            onSurfaceVariant = animatedSemantic.inkSecondary,
            outline = animatedSemantic.hairlineBorder,
            outlineVariant = animatedSemantic.hairlineBorder,
            error = animatedSemantic.statusAlert,
            onError = Color(0xFF1C0A09),
            errorContainer = animatedSemantic.statusAlertContainer,
            onErrorContainer = animatedSemantic.statusAlert
        )
    } else {
        lightColorScheme(
            primary = animatedSemantic.primaryActionContainer,
            onPrimary = animatedSemantic.primaryActionInk,
            primaryContainer = animatedSemantic.activeSurface,
            onPrimaryContainer = animatedSemantic.activeSurfaceInk,
            secondary = animatedSemantic.statusLive,
            onSecondary = Color.White,
            secondaryContainer = animatedSemantic.surfaceSubtle,
            onSecondaryContainer = animatedSemantic.inkSecondary,
            background = animatedSemantic.canvasBackground,
            onBackground = animatedSemantic.inkPrimary,
            surface = animatedSemantic.surfaceCard,
            onSurface = animatedSemantic.inkPrimary,
            surfaceVariant = animatedSemantic.surfaceSubtle,
            onSurfaceVariant = animatedSemantic.inkSecondary,
            outline = animatedSemantic.hairlineBorder,
            outlineVariant = animatedSemantic.hairlineBorder,
            error = animatedSemantic.statusAlert,
            onError = Color.White,
            errorContainer = animatedSemantic.statusAlertContainer,
            onErrorContainer = animatedSemantic.statusAlert
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    CompositionLocalProvider(LocalRouteSyncColors provides animatedSemantic) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
