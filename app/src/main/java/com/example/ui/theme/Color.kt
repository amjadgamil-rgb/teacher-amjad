package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

/**
 * Unified palette model backing Clean Material 3 + Bento UI across both Dark (default) and Light modes.
 */
@Immutable
data class AppColorPalette(
    val primary: Color,
    val primaryContainer: Color,
    val onPrimary: Color,
    val onPrimaryContainer: Color,
    val secondary: Color,
    val secondaryContainer: Color,
    val onSecondary: Color,
    val onSecondaryContainer: Color,
    val background: Color,
    val surface: Color,
    val surfaceSubtle: Color,
    val outline: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val success: Color,
    val successContainer: Color,
    val error: Color,
    val errorContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val info: Color,
    val infoContainer: Color,
    val accentPurple: Color,
    val accentPurpleContainer: Color
)

/**
 * Default Premium Dark Bento Palette (Obsidian Slate + Luminous Academic Teal + Warm Amber)
 */
val DarkBentoPalette = AppColorPalette(
    primary = Color(0xFF14B8A6),                  // Luminous Academic Teal (crisp on dark surfaces)
    primaryContainer = Color(0xFF113537),         // Deep Teal pill/badge container
    onPrimary = Color(0xFFFFFFFF),                // High-contrast button content
    onPrimaryContainer = Color(0xFF5EEAD4),       // Mint-teal highlight on container
    secondary = Color(0xFFF59E0B),                // Warm Luminous Amber
    secondaryContainer = Color(0xFF31220C),       // Deep Warm Amber well
    onSecondary = Color(0xFFFFFFFF),
    onSecondaryContainer = Color(0xFFFDE68A),
    background = Color(0xFF0B1120),               // Deep Obsidian Slate canvas
    surface = Color(0xFF131C2E),                  // Elevated Midnight Slate Bento Card
    surfaceSubtle = Color(0xFF1C273D),            // Inner metric wells, search inputs & chip tracks
    outline = Color(0xFF283650),                  // Crisp 1dp Bento border
    textPrimary = Color(0xFFF1F5F9),              // Crisp Slate-White headings & body
    textSecondary = Color(0xFF94A3B8),            // Soft Muted Slate captions & metadata
    success = Color(0xFF22C55E),                  // Vibrant Emerald Green
    successContainer = Color(0xFF0F2D1E),         // Deep Emerald pill container
    error = Color(0xFFEF4444),                    // Clear Coral-Red
    errorContainer = Color(0xFF33151A),           // Deep Red container
    warning = Color(0xFFF97316),                  // Warm Sunset Orange
    warningContainer = Color(0xFF331B0E),         // Deep Orange container
    info = Color(0xFF38BDF8),                     // Crisp Sky Blue
    infoContainer = Color(0xFF0E273D),            // Deep Sky container
    accentPurple = Color(0xFFA78BFA),             // Luminous Soft Violet
    accentPurpleContainer = Color(0xFF241B3E)     // Deep Violet container
)

/**
 * Clean Material 3 + Bento UI Official Light Design System Palette
 */
val LightBentoPalette = AppColorPalette(
    primary = Color(0xFF0F766E),                  // Deep Academic Teal
    primaryContainer = Color(0xFFCCFBF1),
    onPrimary = Color(0xFFFFFFFF),
    onPrimaryContainer = Color(0xFF115E59),
    secondary = Color(0xFFD97706),                // Warm Educational Amber
    secondaryContainer = Color(0xFFFEF3C7),
    onSecondary = Color(0xFFFFFFFF),
    onSecondaryContainer = Color(0xFF92400E),
    background = Color(0xFFF8FAFC),               // Crisp Light Canvas
    surface = Color(0xFFFFFFFF),                  // Pure White Bento Cards & Sheets
    surfaceSubtle = Color(0xFFF1F5F9),            // Inner wells / dividers / chips
    outline = Color(0xFFE2E8F0),                  // 1dp thin card borders
    textPrimary = Color(0xFF0F172A),              // Crisp dark slate headings & body
    textSecondary = Color(0xFF64748B),            // Muted metadata & captions
    success = Color(0xFF16A34A),
    successContainer = Color(0xFFDCFCE7),
    error = Color(0xFFDC2626),
    errorContainer = Color(0xFFFEE2E2),
    warning = Color(0xFFEA580C),
    warningContainer = Color(0xFFFFEDD5),
    info = Color(0xFF0284C7),
    infoContainer = Color(0xFFE0F2FE),
    accentPurple = Color(0xFF7C3AED),
    accentPurpleContainer = Color(0xFFEDE9FE)
)

/**
 * Compose snapshot-backed theme state so every color token dynamically switches
 * across all screens, cards, dialogs, and custom Canvas drawings in real time.
 */
object AppThemeState {
    var isDark by mutableStateOf(true)
        private set

    var palette by mutableStateOf(DarkBentoPalette)
        private set

    fun update(isDark: Boolean) {
        if (this.isDark != isDark) {
            this.isDark = isDark
            this.palette = if (isDark) DarkBentoPalette else LightBentoPalette
        }
    }
}

// =========================================================================
// Reactive Semantic Color Tokens (Auto-switch between Dark [default] & Light)
// =========================================================================

val PrimaryTeal: Color get() = AppThemeState.palette.primary
val PrimaryContainerTeal: Color get() = AppThemeState.palette.primaryContainer
val OnPrimaryWhite: Color get() = AppThemeState.palette.onPrimary
val OnPrimaryContainerTeal: Color get() = AppThemeState.palette.onPrimaryContainer

val SecondaryAmber: Color get() = AppThemeState.palette.secondary
val SecondaryContainerAmber: Color get() = AppThemeState.palette.secondaryContainer
val OnSecondaryWhite: Color get() = AppThemeState.palette.onSecondary
val OnSecondaryContainerAmber: Color get() = AppThemeState.palette.onSecondaryContainer

val BackgroundLight: Color get() = AppThemeState.palette.background
val SurfaceWhite: Color get() = AppThemeState.palette.surface
val SurfaceSubtle: Color get() = AppThemeState.palette.surfaceSubtle
val OutlineBorder: Color get() = AppThemeState.palette.outline

val TextPrimary: Color get() = AppThemeState.palette.textPrimary
val TextSecondary: Color get() = AppThemeState.palette.textSecondary

val SuccessGreen: Color get() = AppThemeState.palette.success
val SuccessContainer: Color get() = AppThemeState.palette.successContainer
val ErrorRed: Color get() = AppThemeState.palette.error
val ErrorContainer: Color get() = AppThemeState.palette.errorContainer
val WarningAmber: Color get() = AppThemeState.palette.warning
val WarningContainer: Color get() = AppThemeState.palette.warningContainer

val InfoBlue: Color get() = AppThemeState.palette.info
val InfoContainer: Color get() = AppThemeState.palette.infoContainer
val AccentPurple: Color get() = AppThemeState.palette.accentPurple
val AccentPurpleContainer: Color get() = AppThemeState.palette.accentPurpleContainer

// =========================================================================
// Reactive Semantic Aliases (100% live-switching across all screens)
// =========================================================================
val BackgroundDark: Color get() = BackgroundLight
val SurfaceDark: Color get() = SurfaceWhite
val SurfaceVariantDark: Color get() = SurfaceSubtle
val OutlineDark: Color get() = OutlineBorder

val PrimaryBlue: Color get() = PrimaryTeal
val OnPrimaryBlue: Color get() = OnPrimaryWhite
val PrimaryContainer: Color get() = PrimaryContainerTeal
val OnPrimaryContainer: Color get() = OnPrimaryContainerTeal

val SecondaryViolet: Color get() = SecondaryAmber
val OnSecondaryViolet: Color get() = OnSecondaryWhite
val SecondaryContainer: Color get() = SecondaryContainerAmber
val OnSecondaryContainer: Color get() = OnSecondaryContainerAmber

val TertiaryCyan: Color get() = PrimaryTeal
val OnTertiaryCyan: Color get() = OnPrimaryWhite
val TertiaryContainer: Color get() = PrimaryContainerTeal
val OnTertiaryContainer: Color get() = OnPrimaryContainerTeal

val NeonBlue: Color get() = PrimaryTeal
val NeonCyan: Color get() = PrimaryTeal
val NeonPurple: Color get() = AccentPurple
val NeonGreen: Color get() = SuccessGreen
val DarkSurface: Color get() = SurfaceWhite
val DarkSurfaceVariant: Color get() = SurfaceSubtle
