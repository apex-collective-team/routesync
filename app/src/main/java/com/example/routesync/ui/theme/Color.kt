package com.example.routesync.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// ============================================================================
// RouteSync Design System Tokens (Daylight-First Light + True Neutral Carbon)
// ============================================================================

// Light Theme (Primary Outdoor Default)
val CanvasBackgroundLight = Color(0xFFF4F5F7)
val SurfaceCardLight = Color(0xFFFFFFFF)
val SurfaceSubtleLight = Color(0xFFECEEF2)
val HairlineBorderLight = Color(0xFFDCE0E8)
val InkPrimaryLight = Color(0xFF111318)
val InkSecondaryLight = Color(0xFF4B5262)
val InkMutedLight = Color(0xFF767E90)

// Dark Theme (True Neutral Carbon — Zero Blue Tint)
val CanvasBackgroundDark = Color(0xFF101113)
val SurfaceCardDark = Color(0xFF181A1E)
val SurfaceSubtleDark = Color(0xFF22252B)
val HairlineBorderDark = Color(0xFF2B2F37)
val InkPrimaryDark = Color(0xFFF3F4F6)
val InkSecondaryDark = Color(0xFFA1A7B4)
val InkMutedDark = Color(0xFF6E7585)

// Brand & Semantic Tokens
val TransitAccentLight = Color(0xFF1D4ED8)
val TransitAccentDark = Color(0xFF4F83FF)
val TransitAccentContainerLight = Color(0xFFE8EFFD)
val TransitAccentContainerDark = Color(0xFF1A2744)

val StatusLiveLight = Color(0xFF15803D)
val StatusLiveDark = Color(0xFF34D399)
val StatusLiveContainerLight = Color(0xFFE7F5EC)
val StatusLiveContainerDark = Color(0xFF132A21)

val StatusOriginLight = Color(0xFFB45309)
val StatusOriginDark = Color(0xFFFBBF24)
val StatusOriginContainerLight = Color(0xFFFEF3E2)
val StatusOriginContainerDark = Color(0xFF2B2212)

val StatusAlertLight = Color(0xFFB91C1C)
val StatusAlertDark = Color(0xFFF87171)
val StatusAlertContainerLight = Color(0xFFFCEAEA)
val StatusAlertContainerDark = Color(0xFF2D1719)

/**
 * Theme-aware semantic color tokens exposed via [RouteSyncTheme.colors].
 */
@Immutable
data class RouteSyncSemanticColors(
    val canvasBackground: Color,
    val surfaceCard: Color,
    val surfaceSubtle: Color,
    val hairlineBorder: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val transitAccent: Color,
    val transitAccentContainer: Color,
    val statusLive: Color,
    val statusLiveContainer: Color,
    val statusOrigin: Color,
    val statusOriginContainer: Color,
    val statusAlert: Color,
    val statusAlertContainer: Color
)

val LightSemanticColors = RouteSyncSemanticColors(
    canvasBackground = CanvasBackgroundLight,
    surfaceCard = SurfaceCardLight,
    surfaceSubtle = SurfaceSubtleLight,
    hairlineBorder = HairlineBorderLight,
    inkPrimary = InkPrimaryLight,
    inkSecondary = InkSecondaryLight,
    inkMuted = InkMutedLight,
    transitAccent = TransitAccentLight,
    transitAccentContainer = TransitAccentContainerLight,
    statusLive = StatusLiveLight,
    statusLiveContainer = StatusLiveContainerLight,
    statusOrigin = StatusOriginLight,
    statusOriginContainer = StatusOriginContainerLight,
    statusAlert = StatusAlertLight,
    statusAlertContainer = StatusAlertContainerLight
)

val DarkSemanticColors = RouteSyncSemanticColors(
    canvasBackground = CanvasBackgroundDark,
    surfaceCard = SurfaceCardDark,
    surfaceSubtle = SurfaceSubtleDark,
    hairlineBorder = HairlineBorderDark,
    inkPrimary = InkPrimaryDark,
    inkSecondary = InkSecondaryDark,
    inkMuted = InkMutedDark,
    transitAccent = TransitAccentDark,
    transitAccentContainer = TransitAccentContainerDark,
    statusLive = StatusLiveDark,
    statusLiveContainer = StatusLiveContainerDark,
    statusOrigin = StatusOriginDark,
    statusOriginContainer = StatusOriginContainerDark,
    statusAlert = StatusAlertDark,
    statusAlertContainer = StatusAlertContainerDark
)

// Compatibility aliases for staff screens outside Pass 1
val TransitAccent = TransitAccentLight
val StatusDeparted = InkSecondaryLight
val StatusNextWindow = StatusOriginLight
val StatusUpcoming = TransitAccentLight
val StatusDelayed = StatusAlertLight
