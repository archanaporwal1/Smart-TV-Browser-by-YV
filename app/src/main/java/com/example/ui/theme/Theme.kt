package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme as TvMaterialTheme
import androidx.tv.material3.darkColorScheme as tvDarkColorScheme

@OptIn(ExperimentalTvMaterial3Api::class)
private val TvDarkScheme = tvDarkColorScheme(
    primary = ElectricCyan,
    onPrimary = TheaterVoid,
    primaryContainer = ElectricCyanDim,
    onPrimaryContainer = CrispWhite,
    secondary = GoldAccent,
    onSecondary = TheaterVoid,
    tertiary = EmeraldShield,
    onTertiary = TheaterVoid,
    background = TheaterVoid,
    onBackground = CrispWhite,
    surface = TheaterSurface,
    onSurface = CrispWhite,
    surfaceVariant = TheaterSurfaceElevated,
    onSurfaceVariant = MutedSlate,
    error = CoralDanger,
    onError = TheaterVoid,
    border = SubtleBorder
)

private val MaterialDarkScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = TheaterVoid,
    primaryContainer = ElectricCyanDim,
    onPrimaryContainer = CrispWhite,
    secondary = GoldAccent,
    onSecondary = TheaterVoid,
    tertiary = EmeraldShield,
    onTertiary = TheaterVoid,
    background = TheaterVoid,
    onBackground = CrispWhite,
    surface = TheaterSurface,
    onSurface = CrispWhite,
    surfaceVariant = TheaterSurfaceElevated,
    onSurfaceVariant = MutedSlate,
    error = CoralDanger,
    onError = TheaterVoid,
    outline = SubtleBorder
)

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun SmartTvBrowserTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MaterialDarkScheme,
        typography = AppMaterialTypography
    ) {
        TvMaterialTheme(
            colorScheme = TvDarkScheme,
            typography = TvAppTypography,
            content = content
        )
    }
}
