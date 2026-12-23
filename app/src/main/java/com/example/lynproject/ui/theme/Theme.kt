package com.example.lynproject.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.dp

/*
 * Where each palette colour goes (same roles in both modes):
 *  primary          = lavender buttons            onPrimary          = text on them
 *  secondary        = lavender text / icons       primaryContainer   = subtle lavender tint
 *  surface / surfaceContainer / surfaceContainerHigh = bars / cards / raised surfaces
 *  outline          = card borders                outlineVariant     = secondary button borders
 *  tertiary         = success                     error              = muted red for delete
 * Dynamic (wallpaper) colours are never used, so these palettes always win.
 */

private val MidnightLavenderColors = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkTint,
    onPrimaryContainer = DarkHighlight,
    secondary = DarkHighlight,
    onSecondary = DarkOnPrimary,
    secondaryContainer = DarkTint,
    onSecondaryContainer = DarkHighlight,
    tertiary = DarkSuccess,
    onTertiary = DarkOnPrimary,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkCard,
    onSurfaceVariant = DarkTextSecondary,
    surfaceTint = DarkPrimary,
    surfaceContainerLowest = DarkBackground,
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkCard,
    surfaceContainerHigh = DarkElevated,
    surfaceContainerHighest = DarkElevated,
    outline = DarkTint,
    outlineVariant = DarkDeep,
    error = DarkError,
    onError = DarkOnPrimary
)

private val SoftLavenderColors = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    primaryContainer = LightTint,
    onPrimaryContainer = LightHighlight,
    secondary = LightHighlight,
    onSecondary = LightOnPrimary,
    secondaryContainer = LightTint,
    onSecondaryContainer = LightHighlight,
    tertiary = LightSuccess,
    onTertiary = LightOnPrimary,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightCard,
    onSurfaceVariant = LightTextSecondary,
    surfaceTint = LightPrimary,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = LightBackground,
    surfaceContainer = LightCard,
    surfaceContainerHigh = LightElevated,
    surfaceContainerHighest = LightElevated,
    outline = LightBorder,
    outlineVariant = LightDeep,
    error = LightError,
    onError = LightOnPrimary
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

/**
 * The app's theme. [darkTheme] comes from the user's choice (System default / Light / Dark),
 * worked out in MainActivity. Previews use dark by default.
 */
@Composable
fun LynProjectTheme(darkTheme: Boolean = true, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalAppColors provides if (darkTheme) DarkAppColors else LightAppColors) {
        MaterialTheme(
            colorScheme = if (darkTheme) MidnightLavenderColors else SoftLavenderColors,
            typography = Typography,
            shapes = AppShapes,
            content = content
        )
    }
}
