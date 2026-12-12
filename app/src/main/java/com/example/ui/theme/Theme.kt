package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme as TvMaterialTheme
import androidx.tv.material3.darkColorScheme as tvDarkColorScheme
import androidx.tv.material3.lightColorScheme as tvLightColorScheme

@OptIn(ExperimentalTvMaterial3Api::class)
private val TvDarkScheme = tvDarkColorScheme(
    primary = DarkBrowserPalette.electricCyan,
    onPrimary = DarkBrowserPalette.void,
    primaryContainer = DarkBrowserPalette.electricCyanDim,
    onPrimaryContainer = DarkBrowserPalette.crispWhite,
    secondary = DarkBrowserPalette.goldAccent,
    onSecondary = DarkBrowserPalette.void,
    tertiary = DarkBrowserPalette.emeraldShield,
    onTertiary = DarkBrowserPalette.void,
    background = DarkBrowserPalette.void,
    onBackground = DarkBrowserPalette.crispWhite,
    surface = DarkBrowserPalette.surface,
    onSurface = DarkBrowserPalette.crispWhite,
    surfaceVariant = DarkBrowserPalette.surfaceElevated,
    onSurfaceVariant = DarkBrowserPalette.mutedSlate,
    error = DarkBrowserPalette.coralDanger,
    onError = DarkBrowserPalette.void,
    border = DarkBrowserPalette.subtleBorder
)

@OptIn(ExperimentalTvMaterial3Api::class)
private val TvLightScheme = tvLightColorScheme(
    primary = LightBrowserPalette.electricCyan,
    onPrimary = LightBrowserPalette.void,
    primaryContainer = LightBrowserPalette.electricCyanDim,
    onPrimaryContainer = LightBrowserPalette.crispWhite,
    secondary = LightBrowserPalette.goldAccent,
    onSecondary = LightBrowserPalette.void,
    tertiary = LightBrowserPalette.emeraldShield,
    onTertiary = LightBrowserPalette.void,
    background = LightBrowserPalette.void,
    onBackground = LightBrowserPalette.crispWhite,
    surface = LightBrowserPalette.surface,
    onSurface = LightBrowserPalette.crispWhite,
    surfaceVariant = LightBrowserPalette.surfaceElevated,
    onSurfaceVariant = LightBrowserPalette.mutedSlate,
    error = LightBrowserPalette.coralDanger,
    onError = LightBrowserPalette.void,
    border = LightBrowserPalette.subtleBorder
)

private val MaterialDarkScheme = darkColorScheme(
    primary = DarkBrowserPalette.electricCyan,
    onPrimary = DarkBrowserPalette.void,
    primaryContainer = DarkBrowserPalette.electricCyanDim,
    onPrimaryContainer = DarkBrowserPalette.crispWhite,
    secondary = DarkBrowserPalette.goldAccent,
    onSecondary = DarkBrowserPalette.void,
    tertiary = DarkBrowserPalette.emeraldShield,
    onTertiary = DarkBrowserPalette.void,
    background = DarkBrowserPalette.void,
    onBackground = DarkBrowserPalette.crispWhite,
    surface = DarkBrowserPalette.surface,
    onSurface = DarkBrowserPalette.crispWhite,
    surfaceVariant = DarkBrowserPalette.surfaceElevated,
    onSurfaceVariant = DarkBrowserPalette.mutedSlate,
    error = DarkBrowserPalette.coralDanger,
    onError = DarkBrowserPalette.void,
    outline = DarkBrowserPalette.subtleBorder
)

private val MaterialLightScheme = lightColorScheme(
    primary = LightBrowserPalette.electricCyan,
    onPrimary = LightBrowserPalette.void,
    primaryContainer = LightBrowserPalette.electricCyanDim,
    onPrimaryContainer = LightBrowserPalette.crispWhite,
    secondary = LightBrowserPalette.goldAccent,
    onSecondary = LightBrowserPalette.void,
    tertiary = LightBrowserPalette.emeraldShield,
    onTertiary = LightBrowserPalette.void,
    background = LightBrowserPalette.void,
    onBackground = LightBrowserPalette.crispWhite,
    surface = LightBrowserPalette.surface,
    onSurface = LightBrowserPalette.crispWhite,
    surfaceVariant = LightBrowserPalette.surfaceElevated,
    onSurfaceVariant = LightBrowserPalette.mutedSlate,
    error = LightBrowserPalette.coralDanger,
    onError = LightBrowserPalette.void,
    outline = LightBrowserPalette.subtleBorder
)

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun SmartTvBrowserTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) DarkBrowserPalette else LightBrowserPalette
    CompositionLocalProvider(LocalBrowserPalette provides palette) {
        MaterialTheme(
            colorScheme = if (darkTheme) MaterialDarkScheme else MaterialLightScheme,
            typography = AppMaterialTypography
        ) {
            TvMaterialTheme(
                colorScheme = if (darkTheme) TvDarkScheme else TvLightScheme,
                typography = TvAppTypography,
                content = content
            )
        }
    }
}
