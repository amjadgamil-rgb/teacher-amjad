package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.view.WindowCompat
import com.example.presentation.settings.ThemePreference

private val CleanDarkColorScheme = darkColorScheme(
    primary = DarkBentoPalette.primary,
    onPrimary = DarkBentoPalette.onPrimary,
    primaryContainer = DarkBentoPalette.primaryContainer,
    onPrimaryContainer = DarkBentoPalette.onPrimaryContainer,
    secondary = DarkBentoPalette.secondary,
    onSecondary = DarkBentoPalette.onSecondary,
    secondaryContainer = DarkBentoPalette.secondaryContainer,
    onSecondaryContainer = DarkBentoPalette.onSecondaryContainer,
    tertiary = DarkBentoPalette.info,
    onTertiary = Color.White,
    tertiaryContainer = DarkBentoPalette.infoContainer,
    onTertiaryContainer = DarkBentoPalette.textPrimary,
    background = DarkBentoPalette.background,
    onBackground = DarkBentoPalette.textPrimary,
    surface = DarkBentoPalette.surface,
    onSurface = DarkBentoPalette.textPrimary,
    surfaceVariant = DarkBentoPalette.surfaceSubtle,
    onSurfaceVariant = DarkBentoPalette.textSecondary,
    surfaceContainerLowest = DarkBentoPalette.background,
    surfaceContainerLow = DarkBentoPalette.background,
    surfaceContainer = DarkBentoPalette.surface,
    surfaceContainerHigh = DarkBentoPalette.surfaceSubtle,
    surfaceContainerHighest = DarkBentoPalette.outline,
    outline = DarkBentoPalette.outline,
    outlineVariant = DarkBentoPalette.outline,
    error = DarkBentoPalette.error,
    onError = Color.White,
    errorContainer = DarkBentoPalette.errorContainer,
    onErrorContainer = DarkBentoPalette.error
)

private val CleanLightColorScheme = lightColorScheme(
    primary = LightBentoPalette.primary,
    onPrimary = LightBentoPalette.onPrimary,
    primaryContainer = LightBentoPalette.primaryContainer,
    onPrimaryContainer = LightBentoPalette.onPrimaryContainer,
    secondary = LightBentoPalette.secondary,
    onSecondary = LightBentoPalette.onSecondary,
    secondaryContainer = LightBentoPalette.secondaryContainer,
    onSecondaryContainer = LightBentoPalette.onSecondaryContainer,
    tertiary = LightBentoPalette.info,
    onTertiary = Color.White,
    tertiaryContainer = LightBentoPalette.infoContainer,
    onTertiaryContainer = LightBentoPalette.textPrimary,
    background = LightBentoPalette.background,
    onBackground = LightBentoPalette.textPrimary,
    surface = LightBentoPalette.surface,
    onSurface = LightBentoPalette.textPrimary,
    surfaceVariant = LightBentoPalette.surfaceSubtle,
    onSurfaceVariant = LightBentoPalette.textSecondary,
    surfaceContainerLowest = LightBentoPalette.surface,
    surfaceContainerLow = LightBentoPalette.background,
    surfaceContainer = LightBentoPalette.surface,
    surfaceContainerHigh = LightBentoPalette.surfaceSubtle,
    surfaceContainerHighest = LightBentoPalette.outline,
    outline = LightBentoPalette.outline,
    outlineVariant = LightBentoPalette.outline,
    error = LightBentoPalette.error,
    onError = Color.White,
    errorContainer = LightBentoPalette.errorContainer,
    onErrorContainer = LightBentoPalette.error
)

@Composable
fun AmjadAppTheme(
    themePreference: ThemePreference = AppThemeManager.currentPreference,
    darkTheme: Boolean = when (themePreference) {
        ThemePreference.DARK -> true
        ThemePreference.LIGHT -> false
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
    },
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    // Synchronize snapshot palette immediately during composition so all tokens match
    AppThemeState.update(isDark = darkTheme)

    val colorScheme = if (darkTheme) CleanDarkColorScheme else CleanLightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            (view.context as? Activity)?.window?.let { window ->
                window.statusBarColor = colorScheme.background.toArgb()
                window.navigationBarColor = colorScheme.surface.toArgb()
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    val currentDensity = androidx.compose.ui.platform.LocalDensity.current
    val fontScaleMultiplier = AppThemeManager.currentFontScale.scale
    val scaledDensity = androidx.compose.runtime.remember(currentDensity, fontScaleMultiplier) {
        androidx.compose.ui.unit.Density(
            density = currentDensity.density,
            fontScale = currentDensity.fontScale * fontScaleMultiplier
        )
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        androidx.compose.ui.platform.LocalDensity provides scaledDensity
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = AppShapes,
            content = content
        )
    }
}
