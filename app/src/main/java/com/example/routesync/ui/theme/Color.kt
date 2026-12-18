package com.example.routesync.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// ============================================================================
// RouteSync Design System Tokens (Coastal Daylight Light + Carbon Asphalt Dark)
// ============================================================================

// Daylight Light (Coastal Paper & Printed Bus-Stand Timetable)
val CanvasBackgroundLight = Color(0xFFF6F5F2)
val SurfaceCardLight = Color(0xFFFFFFFF)
val SurfaceSubtleLight = Color(0xFFECEAE4)
val InkPrimaryLight = Color(0xFF141413)
val InkSecondaryLight = Color(0xFF52514E)
val InkMutedLight = Color(0xFF787672)
val HairlineBorderLight = InkPrimaryLight.copy(alpha = 0.08f)
val HairlineHighlightLight = InkPrimaryLight.copy(alpha = 0.14f)

// Carbon Asphalt Dark (Warm Neutral Charcoal — Zero Blue Tint)
val CanvasBackgroundDark = Color(0xFF111110)
val SurfaceCardDark = Color(0xFF191918)
val SurfaceSubtleDark = Color(0xFF242422)
val InkPrimaryDark = Color(0xFFF2F1ED)
val InkSecondaryDark = Color(0xFFA3A19B)
val InkMutedDark = Color(0xFF73716C)
val HairlineBorderDark = InkPrimaryDark.copy(alpha = 0.08f)
val HairlineHighlightDark = InkPrimaryDark.copy(alpha = 0.14f)

// Brand Accent (Transit Cobalt for Light Mode, Map Polyline, & Semantic Status Dots)
val TransitAccentLight = Color(0xFF1D4ED8)
val TransitAccentDark = Color(0xFF60A5FA)
val BrandHeaderTitleColor = Color(0xFF60A5FA)
val TransitAccentContainerLight = Color(0xFFE8EFFD)
val TransitAccentContainerDark = SurfaceSubtleDark
val PrimaryActionLight = Color(0xFF2B2A28)

// Semantic Status Colors (Toned to sit naturally inside the coastal/asphalt ramp)
val StatusLiveLight = Color(0xFF15803D)
val StatusLiveDark = Color(0xFF34D399)
val StatusLiveContainerLight = Color(0xFFE9F3EC)
val StatusLiveContainerDark = Color(0xFF17261E)

val StatusOriginLight = Color(0xFFB45309)
val StatusOriginDark = Color(0xFFFBBF24)
val StatusOriginContainerLight = Color(0xFFFAF0E1)
val StatusOriginContainerDark = Color(0xFF262015)

val StatusAlertLight = Color(0xFFB91C1C)
val StatusAlertDark = Color(0xFFF87171)
val StatusAlertContainerLight = Color(0xFFF9E8E8)
val StatusAlertContainerDark = Color(0xFF291817)

/**
 * Theme-aware semantic color tokens exposed via [RouteSyncTheme.colors].
 */
@Immutable
data class RouteSyncSemanticColors(
    val canvasBackground: Color,
    val surfaceCard: Color,
    val surfaceSubtle: Color,
    val hairlineBorder: Color,
    val hairlineHighlight: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val transitAccent: Color,
    val transitAccentContainer: Color,
    val primaryActionContainer: Color,
    val primaryActionInk: Color,
    val activeSurface: Color,
    val activeSurfaceInk: Color,
    val statusLive: Color,
    val statusLiveContainer: Color,
    val statusOrigin: Color,
    val statusOriginContainer: Color,
    val statusAlert: Color,
    val statusAlertContainer: Color,
    val isDark: Boolean
)

val LightSemanticColors = RouteSyncSemanticColors(
    canvasBackground = CanvasBackgroundLight,
    surfaceCard = SurfaceCardLight,
    surfaceSubtle = SurfaceSubtleLight,
    hairlineBorder = HairlineBorderLight,
    hairlineHighlight = HairlineHighlightLight,
    inkPrimary = InkPrimaryLight,
    inkSecondary = InkSecondaryLight,
    inkMuted = InkMutedLight,
    transitAccent = TransitAccentLight,
    transitAccentContainer = TransitAccentContainerLight,
    primaryActionContainer = PrimaryActionLight,
    primaryActionInk = Color.White,
    activeSurface = TransitAccentContainerLight,
    activeSurfaceInk = TransitAccentLight,
    statusLive = StatusLiveLight,
    statusLiveContainer = StatusLiveContainerLight,
    statusOrigin = StatusOriginLight,
    statusOriginContainer = StatusOriginContainerLight,
    statusAlert = StatusAlertLight,
    statusAlertContainer = StatusAlertContainerLight,
    isDark = false
)

val DarkSemanticColors = RouteSyncSemanticColors(
    canvasBackground = CanvasBackgroundDark,
    surfaceCard = SurfaceCardDark,
    surfaceSubtle = SurfaceSubtleDark,
    hairlineBorder = HairlineBorderDark,
    hairlineHighlight = HairlineHighlightDark,
    inkPrimary = InkPrimaryDark,
    inkSecondary = InkSecondaryDark,
    inkMuted = InkMutedDark,
    transitAccent = TransitAccentDark,
    transitAccentContainer = TransitAccentContainerDark,
    primaryActionContainer = InkPrimaryDark,
    primaryActionInk = CanvasBackgroundDark,
    activeSurface = SurfaceSubtleDark,
    activeSurfaceInk = InkPrimaryDark,
    statusLive = StatusLiveDark,
    statusLiveContainer = StatusLiveContainerDark,
    statusOrigin = StatusOriginDark,
    statusOriginContainer = StatusOriginContainerDark,
    statusAlert = StatusAlertDark,
    statusAlertContainer = StatusAlertContainerDark,
    isDark = true
)

// Compatibility aliases
val TransitAccent = TransitAccentLight
val StatusDeparted = InkSecondaryLight
val StatusNextWindow = StatusOriginLight
val StatusUpcoming = TransitAccentLight
val StatusDelayed = StatusAlertLight
